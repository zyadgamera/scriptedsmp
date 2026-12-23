package com.scriptedsmp;

import com.mojang.authlib.properties.PropertyMap;
import com.mojang.authlib.properties.Property;
import com.google.common.collect.Multimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.message.SentMessage;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.network.packet.s2c.play.ExperienceBarUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class ScriptedSmp implements ModInitializer {

    /** Per-player saved changes. */
    public static class Override {
        public String nick;       // null = real name
        public String skinValue;  // null = real skin
        public String skinSig;
        public String skinFrom;   // for display only
        transient GameProfile built;
        transient GameProfile builtFrom;
    }

    /** Items + XP held for a keepinv player between death and respawn. */
    static class Stash {
        final List<ItemStack> items = new ArrayList<>();
        int level; float progress; int total;
    }

    /** Global on/off switches. */
    public static class Settings {
        public boolean proximity = false;   // /smp proximitychat
        public boolean totemClear = true;   // /smp totemeffectclear (true = vanilla)
    }
    static final Settings SETTINGS = new Settings();
    static final double RANGE = 500.0;

    public static boolean proximityOn() { return SETTINGS.proximity; }
    public static boolean totemClearOn() { return SETTINGS.totemClear; }

    /** Join / leave / death broadcasts, which proximity chat takes over. */
    public static boolean isLocalOnly(Text t) {
        if (t.getContent() instanceof TranslatableTextContent tc) {
            String k = tc.getKey();
            return k.startsWith("multiplayer.player.joined") || k.equals("multiplayer.player.left") || k.startsWith("death.");
        }
        return false;
    }

    static boolean near(ServerPlayerEntity a, ServerPlayerEntity b) {
        return a == b || (a.getEntityWorld() == b.getEntityWorld() && a.squaredDistanceTo(b) <= RANGE * RANGE);
    }

    static void sendNearby(ServerPlayerEntity origin, Text text) {
        MinecraftServer srv = origin.getEntityWorld().getServer();
        for (ServerPlayerEntity r : srv.getPlayerManager().getPlayerList()) {
            if (near(origin, r)) r.sendMessage(text, false);
        }
        srv.sendMessage(text); // console still sees everything
    }

    LiteralArgumentBuilder<ServerCommandSource> toggle(String name, java.util.function.Consumer<Boolean> set, String label) {
        return CommandManager.literal(name)
            .then(CommandManager.literal("on").executes(ctx -> {
                set.accept(true); save();
                ctx.getSource().sendFeedback(() -> Text.literal(label + " ON"), true);
                return 1;
            }))
            .then(CommandManager.literal("off").executes(ctx -> {
                set.accept(false); save();
                ctx.getSource().sendFeedback(() -> Text.literal(label + " OFF"), true);
                return 1;
            }));
    }

    static final Set<UUID> IMMORTAL = ConcurrentHashMap.newKeySet();
    static final Set<UUID> KEEPINV = ConcurrentHashMap.newKeySet();
    static final Map<UUID, Stash> STASH = new ConcurrentHashMap<>();
    static final Map<UUID, Override> OVERRIDES = new ConcurrentHashMap<>();
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static Path immortalFile() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-immortal.json"); }
    static Path keepinvFile() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-keepinv.json"); }
    static Path settingsFile() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-settings.json"); }
    static Path overrideFile() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-profiles.json"); }

    // ---- hooks used by the mixin ----
    public static String nickFor(UUID id) {
        Override o = OVERRIDES.get(id);
        return o == null ? null : o.nick;
    }

    public static GameProfile overrideProfile(GameProfile orig) {
        Override o = OVERRIDES.get(orig.id());
        if (o == null || (o.nick == null && o.skinValue == null)) return null;
        if (o.built != null && o.builtFrom == orig) return o.built;
        String name = o.nick != null ? o.nick : orig.name();
        PropertyMap props = orig.properties();
        if (o.skinValue != null) {
            Multimap<String, Property> m = LinkedHashMultimap.create();
            for (Property p : orig.properties().values()) {
                if (!"textures".equals(p.name())) m.put(p.name(), p);
            }
            m.put("textures", new Property("textures", o.skinValue, o.skinSig));
            props = new PropertyMap(m);
        }
        GameProfile g = new GameProfile(orig.id(), name, props);
        o.built = g;
        o.builtFrom = orig;
        return g;
    }

    /** Runs the first command string that parses (lets us support different VexBot versions). */
    static boolean runFirst(MinecraftServer server, ServerCommandSource src, String... cmds) {
        String lastErr = null;
        for (String c : cmds) {
            try {
                server.getCommandManager().getDispatcher().execute(c, src);
                return true;
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                lastErr = e.getMessage();
            }
        }
        src.sendError(Text.literal("VexBot command failed: " + lastErr));
        return false;
    }

    /** Stasis was removed: stop force-loading the chunks its chambers used, once. */
    static void releaseOldStasis(MinecraftServer server) {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-stasis.json");
        if (!Files.exists(file)) return;
        try {
            for (var entry : com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject().entrySet()) {
                var o = entry.getValue().getAsJsonObject();
                ServerWorld w = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(o.get("dim").getAsString())));
                if (w != null) w.setChunkForced(o.get("x").getAsInt() >> 4, o.get("z").getAsInt() >> 4, false);
            }
            Files.delete(file);
        } catch (Exception e) { e.printStackTrace(); }
    }

    static boolean hasTotem(ServerPlayerEntity p) {
        for (Hand h : Hand.values()) {
            if (p.getStackInHand(h).get(DataComponentTypes.DEATH_PROTECTION) != null) return true;
        }
        return false;
    }

    @java.lang.Override
    public void onInitialize() {
        load();
        Manhunt.init();
        Spleef.init();
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> register(d));

        // Immortality. Fabric runs ALLOW_DEATH *before* vanilla checks for a totem, so if we always
        // cancelled the death the totem would never pop. Fix: if the player is holding a totem (and
        // the damage is something a totem can stop) we step aside and let vanilla pop it. Immortality
        // only takes over when there is no totem, or for damage totems can't stop (/kill, void).
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p && IMMORTAL.contains(p.getUuid())) {
                if (hasTotem(p) && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
                p.setHealth(1.0f);
                return false;
            }
            return true;
        });

        ServerLifecycleEvents.SERVER_STARTED.register(ScriptedSmp::releaseOldStasis);

        // Keep inventory (per player). Runs in a late phase = after totems and after other mods
        // had their chance to cancel the death. Items + XP are held, then given back on respawn.
        Identifier late = Identifier.of("scriptedsmp", "late");
        ServerLivingEntityEvents.ALLOW_DEATH.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        ServerLivingEntityEvents.ALLOW_DEATH.register(late, (entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p && KEEPINV.contains(p.getUuid())) {
                // This runs before vanilla looks for a totem. Emptying the inventory now would
                // take the totem away, so leave everything alone when a totem is about to pop.
                if (hasTotem(p) && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
                Stash st = new Stash();
                PlayerInventory inv = p.getInventory();
                for (int i = 0; i < inv.size(); i++) st.items.add(inv.getStack(i).copy());
                inv.clear(); // nothing left to drop
                st.level = p.experienceLevel; st.progress = p.experienceProgress; st.total = p.totalExperience;
                p.experienceLevel = 0; p.experienceProgress = 0; p.totalExperience = 0; // no XP orbs
                STASH.put(p.getUuid(), st);
            }
            return true;
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            Stash st = STASH.remove(newPlayer.getUuid());
            if (st == null) return;
            PlayerInventory inv = newPlayer.getInventory();
            for (int i = 0; i < st.items.size() && i < inv.size(); i++) inv.setStack(i, st.items.get(i));
            newPlayer.experienceLevel = st.level;
            newPlayer.experienceProgress = st.progress;
            newPlayer.totalExperience = st.total;
        });

        // Proximity chat: chat only reaches players within RANGE blocks (same dimension).
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (!SETTINGS.proximity) return true;
            SentMessage sent = SentMessage.of(message);
            MinecraftServer srv = sender.getEntityWorld().getServer();
            for (ServerPlayerEntity r : srv.getPlayerManager().getPlayerList()) {
                if (near(sender, r)) r.sendChatMessage(sent, false, params);
            }
            srv.sendMessage(Text.translatable("chat.type.text", sender.getDisplayName(), message.getContent()));
            return false; // cancel the global broadcast
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!SETTINGS.proximity) return;
            ServerPlayerEntity p = handler.getPlayer();
            sendNearby(p, Text.translatable("multiplayer.player.joined", p.getDisplayName()).formatted(Formatting.YELLOW));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (!SETTINGS.proximity) return;
            ServerPlayerEntity p = handler.getPlayer();
            sendNearby(p, Text.translatable("multiplayer.player.left", p.getDisplayName()).formatted(Formatting.YELLOW));
        });

        // Death sound: Unstable SMP's \"Wither Released\" (entity.wither.spawn). With proximity chat on it only carries RANGE blocks
        // (sound range = volume * 16, so 31.25 = 500 blocks).
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity p) {
                float vol = SETTINGS.proximity ? (float) (RANGE / 16.0) : 64.0f;
                p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                        SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, vol, 1.0f);
                if (SETTINGS.proximity) sendNearby(p, p.getDamageTracker().getDeathMessage());
            }
        });

    }

    /**
     * Makes a new name/skin show up straight away, for everyone, including the player themself.
     * Other players: tab-list entry is replaced and the entity is re-tracked so it is re-created.
     * The player: the client caches its own tab-list entry inside its player object, so we send a
     * respawn packet (same world, everything kept) which makes the client build a fresh player object.
     */
    static void refresh(ServerPlayerEntity p) {
        MinecraftServer s = p.getEntityWorld().getServer();
        ServerWorld w = p.getEntityWorld();
        p.stopRiding();
        s.getPlayerManager().sendToAll(new PlayerRemoveS2CPacket(List.of(p.getUuid())));
        s.getPlayerManager().sendToAll(PlayerListS2CPacket.entryFromPlayer(List.of(p)));
        try {
            if (p.networkHandler != null) {
                p.networkHandler.sendPacket(new PlayerRespawnS2CPacket(p.createCommonPlayerSpawnInfo(w), PlayerRespawnS2CPacket.KEEP_ALL));
                p.networkHandler.requestTeleport(p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch());
                // After a respawn the client waits on "Loading terrain" until it gets this.
                s.getPlayerManager().sendWorldInfo(p, w);
                s.getPlayerManager().sendCommandTree(p);
                p.sendAbilitiesUpdate();
                s.getPlayerManager().sendPlayerStatus(p);
                p.networkHandler.sendPacket(new ExperienceBarUpdateS2CPacket(p.experienceProgress, p.totalExperience, p.experienceLevel));
                for (StatusEffectInstance e : p.getStatusEffects())
                    p.networkHandler.sendPacket(new EntityStatusEffectS2CPacket(p.getId(), e, false));
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
        // Re-track last, so chunks and entities are sent again after the respawn, not before it.
        w.getChunkManager().unloadEntity(p);
        w.getChunkManager().loadEntity(p);
    }

    static String realName(ServerPlayerEntity p) {
        return p.getUuidAsString();
    }

    void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("smp")
            .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))

            // ---------- immortality ----------
            .then(CommandManager.literal("immortality")
                .then(CommandManager.literal("set").then(CommandManager.argument("player", EntityArgumentType.player())
                    .executes(ctx -> {
                        ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                        IMMORTAL.add(p.getUuid()); save();
                        ctx.getSource().sendFeedback(() -> Text.literal(p.getName().getString() + " is now immortal"), true);
                        return 1;
                    })))
                .then(CommandManager.literal("unset").then(CommandManager.argument("player", EntityArgumentType.player())
                    .executes(ctx -> {
                        ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                        IMMORTAL.remove(p.getUuid()); save();
                        ctx.getSource().sendFeedback(() -> Text.literal(p.getName().getString() + " is no longer immortal"), true);
                        return 1;
                    })))
                .then(CommandManager.literal("list").executes(ctx -> {
                    MinecraftServer s = ctx.getSource().getServer();
                    String names = IMMORTAL.stream().map(u -> {
                        ServerPlayerEntity o = s.getPlayerManager().getPlayer(u);
                        return o != null ? o.getName().getString() : u.toString();
                    }).collect(Collectors.joining(", "));
                    ctx.getSource().sendFeedback(() -> Text.literal("Immortal: " + (names.isEmpty() ? "nobody" : names)), false);
                    return 1;
                })))

            // ---------- nick ----------
            .then(CommandManager.literal("nick").then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    String name = StringArgumentType.getString(ctx, "name");
                    if (name.equalsIgnoreCase("reset")) {
                        Override o = OVERRIDES.get(p.getUuid());
                        if (o != null) { o.nick = null; o.built = null; cleanup(p.getUuid()); }
                    } else {
                        if (!name.matches("[A-Za-z0-9_]{1,16}")) {
                            ctx.getSource().sendError(Text.literal("Nick must be 1-16 letters, numbers or _ (Minecraft limit)"));
                            return 0;
                        }
                        Override o = OVERRIDES.computeIfAbsent(p.getUuid(), k -> new Override());
                        o.nick = name; o.built = null;
                    }
                    save();
                    refresh(p);
                    ctx.getSource().sendFeedback(() -> Text.literal("Nick updated"), true);
                    return 1;
                }))))

            // ---------- skin ----------
            .then(CommandManager.literal("skin").then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.argument("username", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    String user = StringArgumentType.getString(ctx, "username");
                    ServerCommandSource src = ctx.getSource();
                    MinecraftServer server = src.getServer();
                    if (user.equalsIgnoreCase("reset")) {
                        Override o = OVERRIDES.get(p.getUuid());
                        if (o != null) { o.skinValue = null; o.skinSig = null; o.skinFrom = null; o.built = null; cleanup(p.getUuid()); }
                        save(); refresh(p);
                        src.sendFeedback(() -> Text.literal("Skin reset"), true);
                        return 1;
                    }
                    src.sendFeedback(() -> Text.literal("Fetching skin of " + user + "..."), false);
                    SkinFetcher.fetch(user).whenComplete((res, err) -> server.execute(() -> {
                        if (err != null) {
                            Throwable t = err.getCause() != null ? err.getCause() : err;
                            src.sendError(Text.literal(t.getMessage()));
                            return;
                        }
                        Override o = OVERRIDES.computeIfAbsent(p.getUuid(), k -> new Override());
                        o.skinValue = res[0]; o.skinSig = res[1]; o.skinFrom = user; o.built = null;
                        save();
                        refresh(p);
                        src.sendFeedback(() -> Text.literal("Skin set to " + user + "'s"), true);
                    }));
                    return 1;
                }))))

            // ---------- keepinv ----------
            .then(CommandManager.literal("keepinv").then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.literal("on").executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    KEEPINV.add(p.getUuid()); save();
                    ctx.getSource().sendFeedback(() -> Text.literal("Keep inventory ON for " + p.getName().getString()), true);
                    return 1;
                }))
                .then(CommandManager.literal("off").executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    KEEPINV.remove(p.getUuid()); save();
                    ctx.getSource().sendFeedback(() -> Text.literal("Keep inventory OFF for " + p.getName().getString()), true);
                    return 1;
                }))))

            // ---------- durability ----------
            .then(CommandManager.literal("durability").then(CommandManager.literal("set")
                .then(CommandManager.argument("value", IntegerArgumentType.integer(1, 2000)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    ItemStack held = p.getMainHandStack();
                    if (held.isEmpty() || !held.isDamageable()) {
                        ctx.getSource().sendError(Text.literal("Hold an item that has durability"));
                        return 0;
                    }
                    int max = held.getMaxDamage();
                    int want = Math.min(IntegerArgumentType.getInteger(ctx, "value"), max); // over max = fully repaired
                    held.setDamage(max - want);
                    ctx.getSource().sendFeedback(() -> Text.literal("Durability set to " + want + "/" + max), true);
                    return 1;
                }))))

            // ---------- null ----------
            .then(CommandManager.literal("null").then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 500))
                .executes(ctx -> {
                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                    ServerCommandSource src = ctx.getSource();
                    // ~ ~ ~ = where the person running the command is standing
                    return runFirst(src.getServer(), src,
                            "vexbot null portalspawn ~ ~ ~ " + amount,
                            "vexbot nullportalspawn ~ ~ ~ " + amount) ? 1 : 0;
                })))

            // ---------- proximity chat / totem effect toggles ----------
            .then(toggle("proximitychat", v -> SETTINGS.proximity = v, "Proximity chat (500 blocks)"))
            .then(toggle("totemeffectclear", v -> SETTINGS.totemClear = v, "Totem effect clearing (vanilla)"))

            // ---------- pot ----------
            .then(CommandManager.literal("pot").then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.argument("minutes", DoubleArgumentType.doubleArg(0.05, 10000))
                    .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 2)).executes(ctx -> {
                        ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                        double minutes = DoubleArgumentType.getDouble(ctx, "minutes");
                        int level = IntegerArgumentType.getInteger(ctx, "level");
                        int ticks = (int) Math.round(minutes * 60 * 20);
                        int amp = level - 1;
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, ticks, amp));
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, ticks, amp));
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, ticks, 0));
                        ctx.getSource().sendFeedback(() -> Text.literal("Gave " + p.getName().getString()
                                + " Strength " + level + ", Speed " + level + " and Fire Resistance (normal) for " + minutes + " min"), true);
                        return 1;
                    })))))

            .then(Manhunt.command())
            .then(Spleef.command()));
    }

    static void cleanup(UUID id) {
        Override o = OVERRIDES.get(id);
        if (o != null && o.nick == null && o.skinValue == null) OVERRIDES.remove(id);
    }

    static void load() {
        try {
            if (Files.exists(immortalFile())) {
                for (String s : GSON.fromJson(Files.readString(immortalFile()), String[].class)) IMMORTAL.add(UUID.fromString(s));
            }
            if (Files.exists(settingsFile())) {
                Settings in = GSON.fromJson(Files.readString(settingsFile()), Settings.class);
                if (in != null) { SETTINGS.proximity = in.proximity; SETTINGS.totemClear = in.totemClear; }
            }
            if (Files.exists(keepinvFile())) {
                for (String s : GSON.fromJson(Files.readString(keepinvFile()), String[].class)) KEEPINV.add(UUID.fromString(s));
            }
            if (Files.exists(overrideFile())) {
                Type t = new TypeToken<Map<String, Override>>() {}.getType();
                Map<String, Override> m = GSON.fromJson(Files.readString(overrideFile()), t);
                if (m != null) m.forEach((k, v) -> OVERRIDES.put(UUID.fromString(k), v));
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    static void save() {
        try {
            Files.writeString(immortalFile(), GSON.toJson(IMMORTAL.stream().map(UUID::toString).toArray(String[]::new)));
            Files.writeString(keepinvFile(), GSON.toJson(KEEPINV.stream().map(UUID::toString).toArray(String[]::new)));
            Files.writeString(settingsFile(), GSON.toJson(SETTINGS));
            Map<String, Override> m = new HashMap<>();
            OVERRIDES.forEach((k, v) -> m.put(k.toString(), v));
            Files.writeString(overrideFile(), GSON.toJson(m));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
