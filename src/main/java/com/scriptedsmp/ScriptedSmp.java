package com.scriptedsmp;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.permission.PermissionPredicate;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.InstrumentComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Instrument;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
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
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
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
    static final List<String> HORNS = List.of("ponder", "sing", "seek", "feel", "admire", "call", "yearn", "dream");
    static final String KIT_KEY = "scriptedsmp_kit";

    static final String HORN_TEAM = "antagonists";
    static final int HORN_AMOUNT = 25;

    // ---- delayed tasks ----
    static class Later { int ticks; Runnable run; }
    static final List<Later> LATER = new ArrayList<>();
    static void later(int ticks, Runnable r) { Later l = new Later(); l.ticks = ticks; l.run = r; LATER.add(l); }

    // ---- stasis ----
    public static class Stasis {
        public String dim; public int x, y, z;
        public String pearl;      // uuid of the pearl entity sitting in the chamber
        public boolean ready;     // pearl loaded?
    }
    static final Map<String, Stasis> STASIS = new ConcurrentHashMap<>();
    static final String STASIS_KEY = "scriptedsmp_stasis";
    static String stasisKey(String dim, int x, int y, int z) { return dim + "|" + x + "|" + y + "|" + z; }
    static Path stasisFile() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-stasis.json"); }

    /**
     * Builds the chamber with no surrounding blocks. (x,y,z) is where you arrive. One block beside it (x+1)
     * is the shaft: closed trapdoor on top with the pressure plate on it, an empty 6-block drop, and soul sand
     * at the bottom = 8 blocks deep. The pearl hangs inside.
     */
    static void buildChamber(ServerWorld w, BlockPos a) {
        int x = a.getX(), y = a.getY(), z = a.getZ();
        BlockState air = Blocks.AIR.getDefaultState();
        // head room where you arrive
        w.setBlockState(new BlockPos(x, y, z), air, Block.NOTIFY_ALL);
        w.setBlockState(new BlockPos(x, y + 1, z), air, Block.NOTIFY_ALL);
        w.setBlockState(new BlockPos(x + 1, y + 1, z), air, Block.NOTIFY_ALL);
        // the shaft
        for (int dy = -7; dy <= -2; dy++)
            w.setBlockState(new BlockPos(x + 1, y + dy, z), air, Block.NOTIFY_ALL);
        w.setBlockState(new BlockPos(x + 1, y - 8, z), Blocks.SOUL_SAND.getDefaultState(), Block.NOTIFY_ALL);
        // top-half trapdoor sits flush with the floor and carries the plate
        w.setBlockState(new BlockPos(x + 1, y - 1, z),
                Blocks.OAK_TRAPDOOR.getDefaultState().with(Properties.BLOCK_HALF, BlockHalf.TOP), Block.NOTIFY_ALL);
        w.setBlockState(new BlockPos(x + 1, y, z), Blocks.STONE_PRESSURE_PLATE.getDefaultState(), Block.NOTIFY_ALL);
    }

    /** Flips the trapdoor and presses/releases the plate (no block updates, so the plate doesn't pop off). */
    static void flipChamber(ServerWorld w, BlockPos a, boolean open) {
        BlockPos trap = a.add(1, -1, 0);
        BlockState ts = w.getBlockState(trap);
        if (ts.isOf(Blocks.OAK_TRAPDOOR)) {
            w.setBlockState(trap, ts.with(Properties.OPEN, open), Block.NOTIFY_LISTENERS);
            w.playSound(null, trap.getX() + 0.5, trap.getY() + 0.5, trap.getZ() + 0.5,
                    open ? SoundEvents.BLOCK_WOODEN_TRAPDOOR_OPEN : SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE,
                    SoundCategory.BLOCKS, 1.0f, 1.0f);
        }
        BlockPos plate = a.add(1, 0, 0);
        BlockState ps = w.getBlockState(plate);
        if (ps.isOf(Blocks.STONE_PRESSURE_PLATE)) {
            w.setBlockState(plate, ps.with(Properties.POWERED, open), Block.NOTIFY_LISTENERS);
        }
    }

    static void useStasisRod(ServerPlayerEntity sp, Hand hand, ItemStack stack, NbtCompound t) {
        MinecraftServer server = sp.getEntityWorld().getServer();
        String dim = t.getString("dim", "minecraft:overworld");
        int x = t.getInt("x", 0), y = t.getInt("y", 0), z = t.getInt("z", 0);
        boolean chamber = t.getBoolean("chamber", false);
        ServerWorld target = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(dim)));
        if (target == null) {
            sp.sendMessage(Text.literal("That stasis world doesn't exist any more.").formatted(Formatting.RED), true);
            return;
        }
        BlockPos a = new BlockPos(x, y, z);
        if (chamber) {
            Stasis st = STASIS.get(stasisKey(dim, x, y, z));
            if (st == null || !st.ready) {
                sp.sendMessage(Text.literal("Your pearl is gone. Set the stasis again: /smp stasis " + x + " " + y + " " + z + " true")
                        .formatted(Formatting.RED), false);
                return;
            }
            st.ready = false;
            save();
            try {
                Entity pe = target.getEntity(UUID.fromString(st.pearl));
                if (pe != null) pe.discard();
            } catch (Exception ignored) { }
            flipChamber(target, a, true);
            later(40, () -> flipChamber(target, a, false));
        }
        sp.getEntityWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        sp.teleport(target, x + 0.5, y, z + 0.5, Set.of(), sp.getYaw(), sp.getPitch(), true);
        target.playSound(null, x + 0.5, y, z + 0.5, SoundEvents.ENTITY_PLAYER_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        stack.damage(1, sp, hand); // rod has 1 durability left, so this breaks it
    }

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

    /** The exact kit list VexBot shows for /vexbot givekit (read from VexBot itself). */
    @SuppressWarnings("unchecked")
    static List<String> kitNames(MinecraftServer server) {
        try {
            Class<?> km = Class.forName("vexbot.kit.KitManager");
            Object r = km.getMethod("list", MinecraftServer.class).invoke(null, server);
            return new ArrayList<>((Collection<String>) r);
        } catch (Throwable t) {
            return List.of();
        }
    }

    /** Blowing a kit horn: mass-spawns bots with the kit straight into the "antagonists" team. */
    static void blowHorn(ServerPlayerEntity sp, String kit) {
        MinecraftServer server = sp.getEntityWorld().getServer();
        // run as the player (position/facing) but with full permission so non-op holders can blow it
        ServerCommandSource loud = sp.getCommandSource(sp.getEntityWorld()).withPermissions(PermissionPredicate.ALL);
        ServerCommandSource quiet = loud.withSilent();
        try {
            // VexBot's team mass-spawn is switched off by default; the horn needs it on
            server.getCommandManager().getDispatcher().execute("vexbot settings advancedspawn true", quiet);
        } catch (Exception ignored) { }
        try {
            // create the team if it somehow doesn't exist (does nothing if it does)
            Object exists = Class.forName("vexbot.team.TeamManager").getMethod("exists", String.class).invoke(null, HORN_TEAM);
            if (Boolean.FALSE.equals(exists)) server.getCommandManager().getDispatcher().execute("vexbot team create " + HORN_TEAM, quiet);
        } catch (Throwable ignored) { }
        // VexBot itself puts every spawned bot into the team
        runFirst(server, loud, "vexbot team " + HORN_TEAM + " massspawn " + HORN_AMOUNT + " " + kit);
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

        // Delayed tasks (used by the stasis chamber trapdoor).
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (int i = LATER.size() - 1; i >= 0; i--) {
                Later l = LATER.get(i);
                if (--l.ticks <= 0) {
                    LATER.remove(i);
                    try { l.run.run(); } catch (Throwable ignored) { }
                }
            }
        });

        // Keep inventory (per player). Runs in a late phase = after totems and after other mods
        // had their chance to cancel the death. Items + XP are held, then given back on respawn.
        Identifier late = Identifier.of("scriptedsmp", "late");
        ServerLivingEntityEvents.ALLOW_DEATH.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        ServerLivingEntityEvents.ALLOW_DEATH.register(late, (entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p && KEEPINV.contains(p.getUuid())) {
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

        // Kit horn: blowing it runs the vexbot command.
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.GOAT_HORN)) return ActionResult.PASS;
            NbtComponent c = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (c == null) return ActionResult.PASS;
            String kit = c.copyNbt().getString(KIT_KEY).orElse(null);
            if (kit == null || kit.isEmpty()) return ActionResult.PASS;
            if (sp.getItemCooldownManager().isCoolingDown(stack)) return ActionResult.PASS;
            blowHorn(sp, kit);
            return ActionResult.PASS; // horn still plays
        });

        // Stasis rod: using it teleports you to the stasis point (and breaks it).
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.FISHING_ROD)) return ActionResult.PASS;
            NbtComponent c = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (c == null) return ActionResult.PASS;
            NbtCompound t = c.copyNbt();
            if (!t.getBoolean(STASIS_KEY, false)) return ActionResult.PASS;
            if (world.isClient() || !(player instanceof ServerPlayerEntity sp)) return ActionResult.SUCCESS;
            useStasisRod(sp, hand, stack, t);
            return ActionResult.SUCCESS; // never casts the fishing line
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
        s.getPlayerManager().sendToAll(new PlayerRemoveS2CPacket(List.of(p.getUuid())));
        s.getPlayerManager().sendToAll(PlayerListS2CPacket.entryFromPlayer(List.of(p)));
        w.getChunkManager().unloadEntity(p);
        w.getChunkManager().loadEntity(p);
        if (p.networkHandler == null) return;
        try {
            p.networkHandler.sendPacket(new PlayerRespawnS2CPacket(p.createCommonPlayerSpawnInfo(w), PlayerRespawnS2CPacket.KEEP_ALL));
            s.getPlayerManager().sendCommandTree(p);
            p.networkHandler.requestTeleport(p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch());
            p.networkHandler.syncWithPlayerPosition();
            p.sendAbilitiesUpdate();
            s.getPlayerManager().sendPlayerStatus(p);
            p.networkHandler.sendPacket(new ExperienceBarUpdateS2CPacket(p.experienceProgress, p.totalExperience, p.experienceLevel));
            for (StatusEffectInstance e : p.getStatusEffects())
                p.networkHandler.sendPacket(new EntityStatusEffectS2CPacket(p.getId(), e, false));
        } catch (Throwable ignored) { }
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

            // ---------- horn ----------
            .then(CommandManager.literal("horn").then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.argument("horn", StringArgumentType.word())
                    .suggests((c, b) -> CommandSource.suggestMatching(HORNS, b))
                    .then(CommandManager.argument("kit", StringArgumentType.word())
                        // same kit list /vexbot givekit shows
                        .suggests((c, b) -> CommandSource.suggestMatching(kitNames(c.getSource().getServer()), b))
                        .executes(ctx -> {
                            ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                            String horn = StringArgumentType.getString(ctx, "horn").toLowerCase().replace("_goat_horn", "");
                            String kit = StringArgumentType.getString(ctx, "kit");
                            if (!HORNS.contains(horn)) {
                                ctx.getSource().sendError(Text.literal("Unknown horn. Use: " + String.join(", ", HORNS)));
                                return 0;
                            }
                            List<String> kits = kitNames(ctx.getSource().getServer());
                            if (!kits.isEmpty() && !kits.contains(kit)) {
                                ctx.getSource().sendError(Text.literal("Unknown kit '" + kit + "'. Kits: " + String.join(", ", kits)));
                                return 0;
                            }
                            ItemStack stack = new ItemStack(Items.GOAT_HORN);
                            RegistryKey<Instrument> key = RegistryKey.of(RegistryKeys.INSTRUMENT, Identifier.of("minecraft", horn + "_goat_horn"));
                            stack.set(DataComponentTypes.INSTRUMENT, new InstrumentComponent(key));
                            NbtCompound tag = new NbtCompound();
                            tag.putString(KIT_KEY, kit);
                            stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(tag));
                            stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Kit Horn: " + kit).formatted(Formatting.GOLD));
                            p.getInventory().offerOrDrop(stack);
                            ctx.getSource().sendFeedback(() -> Text.literal("Gave " + p.getName().getString() + " a " + horn + " horn for kit " + kit), true);
                            return 1;
                        })))))

            .then(Manhunt.command())
            .then(Spleef.command())

            // ---------- stasis ----------
            .then(CommandManager.literal("stasis").then(CommandManager.argument("pos", BlockPosArgumentType.blockPos())
                .then(CommandManager.argument("build", BoolArgumentType.bool()).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                    boolean build = BoolArgumentType.getBool(ctx, "build");
                    ServerWorld w = p.getEntityWorld();
                    String dim = w.getRegistryKey().getValue().toString();

                    if (build) {
                        buildChamber(w, pos);
                        w.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true); // keeps the pearl's chunk loaded
                        String key = stasisKey(dim, pos.getX(), pos.getY(), pos.getZ());
                        Stasis old = STASIS.get(key);
                        if (old != null && old.pearl != null) {
                            try {
                                Entity oe = w.getEntity(UUID.fromString(old.pearl));
                                if (oe != null) oe.discard();
                            } catch (Exception ignored) { }
                        }
                        EnderPearlEntity pearl = new EnderPearlEntity(w, p, new ItemStack(Items.ENDER_PEARL));
                        pearl.setPosition(pos.getX() + 1.5, pos.getY() - 4.0, pos.getZ() + 0.5);
                        pearl.setVelocity(Vec3d.ZERO);
                        pearl.setNoGravity(true);
                        w.spawnEntity(pearl);
                        Stasis st = new Stasis();
                        st.dim = dim; st.x = pos.getX(); st.y = pos.getY(); st.z = pos.getZ();
                        st.pearl = pearl.getUuid().toString(); st.ready = true;
                        STASIS.put(key, st);
                        save();
                    }

                    ItemStack rod = new ItemStack(Items.FISHING_ROD);
                    rod.setDamage(rod.getMaxDamage() - 1); // 1 use left: breaks as soon as it is used
                    rod.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Stasis").formatted(Formatting.LIGHT_PURPLE));
                    NbtCompound t = new NbtCompound();
                    t.putBoolean(STASIS_KEY, true);
                    t.putString("dim", dim);
                    t.putInt("x", pos.getX()); t.putInt("y", pos.getY()); t.putInt("z", pos.getZ());
                    t.putBoolean("chamber", build);
                    rod.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(t));
                    if (!build) {
                        // no chamber: mend it and it keeps working every time
                        rod.addEnchantment(w.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.MENDING), 1);
                    }
                    p.getInventory().offerOrDrop(rod);
                    ctx.getSource().sendFeedback(() -> Text.literal(build
                            ? "Stasis chamber built at " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " with your pearl loaded. Use the rod to trigger it."
                            : "Stasis rod set to " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " (no chamber). Mend it and it works every time."), true);
                    return 1;
                })))));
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
            if (Files.exists(stasisFile())) {
                Type st = new TypeToken<Map<String, Stasis>>() {}.getType();
                Map<String, Stasis> sm = GSON.fromJson(Files.readString(stasisFile()), st);
                if (sm != null) STASIS.putAll(sm);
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
            Files.writeString(stasisFile(), GSON.toJson(new HashMap<>(STASIS)));
            Map<String, Override> m = new HashMap<>();
            OVERRIDES.forEach((k, v) -> m.put(k.toString(), v));
            Files.writeString(overrideFile(), GSON.toJson(m));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
