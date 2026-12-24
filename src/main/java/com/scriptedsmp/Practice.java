package com.scriptedsmp;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.MannequinEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.LightUpdateS2CPacket;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.NbtReadView;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PvP practice against a mannequin bot, in a private arena high in the sky.
 *
 * Safety: everything the player owns is written to disk before anything is taken, and is only
 * deleted once it has been given back. Leaving, disconnecting, a server stop and a crash all
 * end up in restore().
 */
public final class Practice {

    enum Mode {
        STUNSLAM("stunslam", "Axe the shield, then mace it. Hit from the ground to get launched."),
        STUNWEB("stunweb", "Axe the shield, then web the bot before it recovers."),
        SWORD("sword", "Keep the combo going."),
        DIVEBOMB("divebomb", "You glide automatically. Swap to the chestplate, then mace the bot."),
        LUNGEMACE("lungemace", "Hit the bot to start, then jump-lunge after it and mace it."),
        LUNGERACE("lungerace", "Hit it 10 times fast. Jump then lunge to go far; sword if you land close."),
        CART("cart", "Rail, TNT cart, flame bow."),
        XBOWCART("xbowcart", "Rail, TNT cart, fire, crossbow through it."),
        CRYSTAL("crystal", "Obsidian, crystal, hit it."),
        ANCHOR("anchor", "Anchor, glowstone, set it off."),
        BOW("bow", "Land 10 arrows as fast as you can. The bot moves after each hit."),
        MLG("mlg", "Catch your fall with water.");

        final String id, help;
        Mode(String id, String help) { this.id = id; this.help = help; }
        boolean lunge() { return this == LUNGEMACE || this == LUNGERACE; }
        /** modes where you set up an explosion against the clock */
        boolean boom() { return this == CART || this == XBOWCART || this == CRYSTAL || this == ANCHOR; }
        boolean hasHard() { return this != LUNGERACE; }
        /** best = lowest number */
        boolean timed() { return boom() || this == LUNGERACE || this == BOW; }
    }

    static final int FLOOR = 230;          // the block players stand on
    static final int LAVA = FLOOR - 26;
    static final int SPACING = 500;        // distance between two arenas
    static final int BASE = 3_000_000;
    static final int TRIES = 10;
    static final double LAUNCH = 1.19;      // about 8 blocks up
    static final int LAYOUT_TICKS = 200;   // 10 seconds to arrange your items
    static final Random RNG = new Random();
    static final String TAG = "scriptedsmp_practice_bot";

    static final class Session {
        UUID player;
        Mode mode;
        boolean hard;
        int slot;
        BlockPos center;                   // floor block in the middle of the arena
        MannequinEntity bot;
        Vec3d anchor;                      // where the bot belongs
        final Map<BlockPos, BlockState> built = new HashMap<>();   // every block of the map
        final Set<BlockPos> floor = new HashSet<>();                // the parts you stand and place on
        final List<BlockPos> shell = new ArrayList<>();             // lava lake and border wall
        int lived;                         // ticks since the map was built
        int waterless;                     // mlg: ticks on the ground without water
        final List<long[]> forced = new ArrayList<>();  // chunks we force-loaded

        int tries, hits, streak, best;
        int age;
        int shieldDownFor;                 // ticks left with the shield broken
        boolean shieldOn;
        int resetIn;                       // ticks until the next round, 0 = playing
        boolean done;                      // out of tries, waiting for the player to choose

        boolean running;                   // lunge: started, divebomb: in the air
        int groundTicks;
        double heading;                    // lunge: direction of travel between platforms
        final List<BlockPos> pads = new ArrayList<>();
        long raceStart;

        Vec3d wander;                      // where the bot is walking to
        int wanderIn;
        int startTick = -1;                // explosion modes: tick the first block went down
        int layout;                        // ticks left to arrange items
        int launchIn;                      // ticks until the pending launch
    }

    static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------ setup
    static LiteralArgumentBuilder<ServerCommandSource> command() {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("practice")
            .executes(ctx -> menu(ctx.getSource().getPlayerOrThrow()));
        for (Mode m : Mode.values()) {
            LiteralArgumentBuilder<ServerCommandSource> node = CommandManager.literal(m.id)
                .executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, false));
            if (m.hasHard()) {
                node.then(CommandManager.literal("easy").executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, false)));
                node.then(CommandManager.literal("hard").executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, true)));
            }
            root.then(node);
        }
        return root
            .then(CommandManager.literal("stats").executes(ctx -> stats(ctx.getSource().getPlayerOrThrow())))
            .then(CommandManager.literal("layout").executes(ctx -> redoLayout(ctx.getSource().getPlayerOrThrow()))
                .then(CommandManager.literal("reset").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    try { Files.deleteIfExists(dataFile("layouts", p.getUuid())); } catch (Exception e) { e.printStackTrace(); }
                    p.sendMessage(Text.literal("Saved layouts cleared.").formatted(Formatting.GREEN), false);
                    return 1;
                })))
            .then(CommandManager.literal("stop").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                if (!SESSIONS.containsKey(p.getUuid())) {
                    ctx.getSource().sendError(Text.literal("You're not practising."));
                    return 0;
                }
                end(p);
                return 1;
            }));
    }

    static Text button(String label, String cmd, Formatting color) {
        return Text.literal("[" + label + "]").styled(st -> st.withColor(color).withClickEvent(new ClickEvent.RunCommand(cmd)));
    }

    static int menu(ServerPlayerEntity p) {
        p.sendMessage(Text.literal("Practice - click a mode").formatted(Formatting.GOLD, Formatting.BOLD), false);
        for (Mode m : Mode.values()) {
            var line = Text.empty().append(button(m.id, "/smp practice " + m.id, Formatting.AQUA));
            if (m.hasHard()) line.append(Text.literal(" ")).append(button("hard", "/smp practice " + m.id + " hard", Formatting.RED));
            line.append(Text.literal("  " + m.help).formatted(Formatting.GRAY));
            p.sendMessage(line, false);
        }
        return 1;
    }

    static final List<Entity> STRAYS = new ArrayList<>();

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Practice::tick);
        // a bot left behind by a crash is removed as soon as its chunk loads
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!entity.getCommandTags().contains(TAG)) return;
            for (Session s : SESSIONS.values()) if (s.bot == entity) return;
            STRAYS.add(entity);
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            for (Session s : SESSIONS.values()) {
                if (s.bot == entity) return botDamaged(s, source);
            }
            if (entity instanceof ServerPlayerEntity p && SESSIONS.containsKey(p.getUuid())) {
                // no fall or wall damage; other damage is soaked by Resistance V
                return !source.isIn(DamageTypeTags.IS_FALL) && !source.getName().equals("flyIntoWall");
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p && SESSIONS.containsKey(p.getUuid())) {
                p.setHealth(p.getMaxHealth());
                end(p);
                return false;
            }
            for (Session s : SESSIONS.values()) {
                if (s.bot == entity) { s.bot.setHealth(s.bot.getMaxHealth()); return false; }
            }
            return true;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            Session s = SESSIONS.remove(p.getUuid());
            if (s == null) return;
            clearArena(server, s);
            giveBack(p); // the file stays, so joining again restores a second time to be sure
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            if (!SESSIONS.containsKey(p.getUuid()) && Files.exists(saveFile(p.getUuid()))) {
                clearLeftover(server, p.getUuid());
                restore(p);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Session s : new ArrayList<>(SESSIONS.values())) {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.player);
                if (p != null) end(p); else { SESSIONS.remove(s.player); clearArena(server, s); }
            }
        });
    }

    // ------------------------------------------------------------------ start / stop
    static int start(ServerPlayerEntity p, Mode mode, boolean hard) {
        MinecraftServer server = p.getEntityWorld().getServer();
        ServerWorld w = server.getOverworld();
        Session old = SESSIONS.remove(p.getUuid());
        boolean newMode = old == null || old.mode != mode;
        if (old != null) {
            clearArena(server, old);
        } else if (Files.exists(saveFile(p.getUuid()))) {
            restore(p);
            // still there = it couldn't be given back; never overwrite it
            if (Files.exists(saveFile(p.getUuid()))) return 0;
        }
        // Only a normal (not already practising) player gets saved, or we would save practice gear.
        if (old == null && !save(p)) {
            p.sendMessage(Text.literal("Couldn't save your inventory, so practice did not start.").formatted(Formatting.RED), false);
            return 0;
        }

        Session s = new Session();
        s.player = p.getUuid();
        s.mode = mode;
        s.hard = hard;
        Set<Integer> used = new HashSet<>();
        for (Session other : SESSIONS.values()) used.add(other.slot);
        while (used.contains(s.slot)) s.slot++;
        s.center = findSpot(w, s.slot);
        recordArena(p.getUuid(), s); // so it can be removed even after a crash

        p.closeHandledScreen();
        p.stopRiding();
        p.teleport(w, s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() - 5.5, Set.of(), 0, 0, true);
        p.changeGameMode(GameMode.SURVIVAL);
        SESSIONS.put(p.getUuid(), s);
        try {
            buildArena(w, s);
            spawnBot(w, s);
            s.layout = newMode ? LAYOUT_TICKS : 0;
            resetRound(p, w, s);
        } catch (Throwable t) {
            t.printStackTrace();
            end(p);
            p.sendMessage(Text.literal("Practice failed to start: " + t).formatted(Formatting.RED), false);
            return 0;
        }
        p.sendMessage(Text.literal("Practice: " + mode.id + (hard ? " (hard)" : "") + ". " + mode.help + "  ")
            .formatted(Formatting.AQUA).append(button("Stop", "/smp practice stop", Formatting.RED)), false);
        return 1;
    }

    /** Ends the session and puts the player back exactly as they were. */
    static void end(ServerPlayerEntity p) {
        Session s = SESSIONS.remove(p.getUuid());
        if (s != null) clearArena(p.getEntityWorld().getServer(), s);
        restore(p);
    }

    // ------------------------------------------------------------------ layouts and records
    static Path dataFile(String kind, UUID id) { return saveDir().resolve(kind).resolve(id + ".dat"); }

    static NbtCompound readData(String kind, UUID id) {
        try {
            Path f = dataFile(kind, id);
            if (Files.exists(f)) return NbtIo.readCompressed(f, NbtSizeTracker.ofUnlimitedBytes());
        } catch (Exception e) { e.printStackTrace(); }
        return new NbtCompound();
    }

    static void writeData(String kind, UUID id, NbtCompound data) {
        try {
            Files.createDirectories(dataFile(kind, id).getParent());
            NbtIo.writeCompressed(data, dataFile(kind, id));
        } catch (Exception e) { e.printStackTrace(); }
    }

    static String itemId(ItemStack stack) { return Registries.ITEM.getId(stack.getItem()).toString(); }

    /** Remembers which slot each item is in (hotbar, inventory and offhand). */
    static void saveLayout(ServerPlayerEntity p, Session s) {
        NbtCompound all = readData("layouts", p.getUuid());
        NbtCompound mode = all.getCompoundOrEmpty(s.mode.id).copy();
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (i >= 36 && i < 40) continue; // armour is fixed
            ItemStack stack = p.getInventory().getStack(i);
            if (!stack.isEmpty()) mode.putInt(itemId(stack), i);
        }
        all.put(s.mode.id, mode);
        writeData("layouts", p.getUuid(), all);
    }

    /** Moves whatever is on the cursor or in the crafting grid back, so it isn't lost. */
    static void collectLoose(ServerPlayerEntity p) {
        List<ItemStack> loose = new ArrayList<>();
        loose.add(p.playerScreenHandler.getCursorStack().copy());
        for (int i = 0; i < p.playerScreenHandler.getCraftingInput().size(); i++) {
            loose.add(p.playerScreenHandler.getCraftingInput().getStack(i).copy());
        }
        p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);
        p.playerScreenHandler.getCraftingInput().clear();
        for (ItemStack stack : loose) if (!stack.isEmpty()) p.getInventory().insertStack(stack);
    }

    /** Puts the kit where this player likes it. defaults: slot -> item. */
    static void place(ServerPlayerEntity p, Session s, Map<Integer, ItemStack> defaults) {
        NbtCompound saved = readData("layouts", p.getUuid()).getCompoundOrEmpty(s.mode.id);
        var inv = p.getInventory();
        List<Map.Entry<Integer, ItemStack>> left = new ArrayList<>();
        for (var e : defaults.entrySet()) {
            int slot = saved.getInt(itemId(e.getValue()), -1);
            if (slot >= 0 && slot < inv.size() && inv.getStack(slot).isEmpty()) inv.setStack(slot, e.getValue());
            else left.add(e);
        }
        for (var e : left) {
            if (inv.getStack(e.getKey()).isEmpty()) inv.setStack(e.getKey(), e.getValue());
            else inv.insertStack(e.getValue());
        }
    }

    static int redoLayout(ServerPlayerEntity p) {
        Session s = SESSIONS.get(p.getUuid());
        if (s == null) {
            p.sendMessage(Text.literal("Start a mode first.").formatted(Formatting.RED), false);
            return 0;
        }
        s.layout = LAYOUT_TICKS;
        s.resetIn = 0;
        return 1;
    }

    /** lower = better for timed modes, higher = better for the rest */
    static void record(ServerPlayerEntity p, Session s, int value) {
        String key = s.mode.id + (s.hard ? "_hard" : "");
        NbtCompound all = readData("records", p.getUuid());
        int old = all.getInt(key, -1);
        if (old >= 0 && (s.mode.timed() ? value >= old : value <= old)) return;
        all.putInt(key, value);
        writeData("records", p.getUuid(), all);
        if (old >= 0) {
            p.sendMessage(Text.literal("New record! " + describe(s.mode, value)).formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), false);
            sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f);
        }
    }

    static String describe(Mode m, int v) {
        if (m.boom()) return v + " ticks";
        if (m == Mode.LUNGERACE || m == Mode.BOW) return String.format("%.1fs", v / 20.0);
        if (m == Mode.SWORD) return v + " hit combo";
        return "streak of " + v;
    }

    static int stats(ServerPlayerEntity p) {
        NbtCompound all = readData("records", p.getUuid());
        p.sendMessage(Text.literal("Your practice records").formatted(Formatting.GOLD, Formatting.BOLD), false);
        boolean any = false;
        for (Mode m : Mode.values()) {
            for (String key : new String[]{m.id, m.id + "_hard"}) {
                int v = all.getInt(key, -1);
                if (v < 0) continue;
                any = true;
                p.sendMessage(Text.literal(key.replace("_", " ") + ": " + describe(m, v)).formatted(Formatting.AQUA), false);
            }
        }
        if (!any) p.sendMessage(Text.literal("Nothing yet.").formatted(Formatting.GRAY), false);
        return 1;
    }

    // ------------------------------------------------------------------ saving the player
    static Path saveDir() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-practice"); }
    static Path saveFile(UUID id) { return saveDir().resolve(id + ".dat"); }

    static boolean save(ServerPlayerEntity p) {
        try {
            p.closeHandledScreen();
            RegistryOps<net.minecraft.nbt.NbtElement> ops = p.getEntityWorld().getRegistryManager().getOps(NbtOps.INSTANCE);
            NbtCompound root = new NbtCompound();
            NbtList items = new NbtList();
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack stack = p.getInventory().getStack(i);
                if (stack.isEmpty()) continue;
                NbtCompound entry = new NbtCompound();
                entry.putInt("slot", i);
                entry.put("item", ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
                items.add(entry);
            }
            root.put("items", items);
            root.putString("dim", p.getEntityWorld().getRegistryKey().getValue().toString());
            root.putDouble("x", p.getX());
            root.putDouble("y", p.getY());
            root.putDouble("z", p.getZ());
            root.putFloat("yaw", p.getYaw());
            root.putFloat("pitch", p.getPitch());
            root.putString("gamemode", p.interactionManager.getGameMode().name());
            root.putFloat("health", p.getHealth());
            root.putInt("food", p.getHungerManager().getFoodLevel());
            root.putInt("level", p.experienceLevel);
            root.putFloat("progress", p.experienceProgress);
            root.putInt("total", p.totalExperience);
            NbtList effects = new NbtList();
            for (StatusEffectInstance e : p.getStatusEffects()) {
                effects.add(StatusEffectInstance.CODEC.encodeStart(ops, e).getOrThrow());
            }
            root.put("effects", effects);
            Files.createDirectories(saveDir());
            NbtIo.writeCompressed(root, saveFile(p.getUuid()));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    static void recordArena(UUID id, Session s) {
        try {
            NbtCompound root = NbtIo.readCompressed(saveFile(id), NbtSizeTracker.ofUnlimitedBytes());
            root.putInt("arenaX", s.center.getX());
            root.putInt("arenaZ", s.center.getZ());
            root.putInt("arenaR", radius(s.mode));
            NbtIo.writeCompressed(root, saveFile(id));
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** After a crash the arena is still in the world: remove it, unless someone is using that spot now. */
    static void clearLeftover(MinecraftServer server, UUID id) {
        try {
            NbtCompound root = NbtIo.readCompressed(saveFile(id), NbtSizeTracker.ofUnlimitedBytes());
            int r = root.getInt("arenaR", 0);
            if (r == 0) return;
            BlockPos center = new BlockPos(root.getInt("arenaX", 0), FLOOR, root.getInt("arenaZ", 0));
            for (Session s : SESSIONS.values()) if (s.center.equals(center)) return;
            ServerWorld w = server.getOverworld();
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int dx = -r - 4; dx <= r + 4; dx++) {
                for (int dz = -r - 4; dz <= r + 4; dz++) {
                    for (int y = LAVA - 3; y <= FLOOR + 40; y++) {
                        pos.set(center.getX() + dx, y, center.getZ() + dz);
                        if (!w.getBlockState(pos).isAir()) set(w, pos, Blocks.AIR.getDefaultState());
                    }
                }
            }
            for (int x = (center.getX() - 16) >> 4; x <= (center.getX() + 16) >> 4; x++) {
                for (int z = (center.getZ() - 16) >> 4; z <= (center.getZ() + 16) >> 4; z++) w.setChunkForced(x, z, false);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Gives everything back and, if that worked, deletes the save. */
    static void restore(ServerPlayerEntity p) {
        if (giveBack(p)) {
            try { Files.deleteIfExists(saveFile(p.getUuid())); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    static boolean giveBack(ServerPlayerEntity p) {
        Path file = saveFile(p.getUuid());
        if (!Files.exists(file)) return false;
        try {
            MinecraftServer server = p.getEntityWorld().getServer();
            RegistryOps<net.minecraft.nbt.NbtElement> ops = p.getEntityWorld().getRegistryManager().getOps(NbtOps.INSTANCE);
            NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());

            p.closeHandledScreen();
            p.playerScreenHandler.getCraftingInput().clear();
            p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);
            p.getInventory().clear();
            for (net.minecraft.nbt.NbtElement el : root.getListOrEmpty("items")) {
                NbtCompound entry = (NbtCompound) el;
                int slot = entry.getInt("slot", 0);
                ItemStack.CODEC.parse(ops, entry.get("item")).resultOrPartial(System.err::println)
                    .ifPresent(stack -> p.getInventory().setStack(slot, stack));
            }
            p.clearStatusEffects();
            for (net.minecraft.nbt.NbtElement el : root.getListOrEmpty("effects")) {
                StatusEffectInstance.CODEC.parse(ops, el).resultOrPartial(System.err::println).ifPresent(p::addStatusEffect);
            }
            p.extinguish();
            p.fallDistance = 0;
            p.setVelocity(Vec3d.ZERO);
            ServerWorld w = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(root.getString("dim", "minecraft:overworld"))));
            if (w == null) w = server.getOverworld();
            p.teleport(w, root.getDouble("x", 0), root.getDouble("y", 100), root.getDouble("z", 0), Set.of(),
                root.getFloat("yaw", 0), root.getFloat("pitch", 0), true);
            p.changeGameMode(GameMode.valueOf(root.getString("gamemode", "SURVIVAL")));
            p.setHealth(root.getFloat("health", 20));
            p.getHungerManager().setFoodLevel(root.getInt("food", 20));
            p.setExperienceLevel(root.getInt("level", 0));
            p.experienceProgress = root.getFloat("progress", 0);
            p.totalExperience = root.getInt("total", 0);
            p.playerScreenHandler.sendContentUpdates();
            return true;
        } catch (Exception e) {
            e.printStackTrace(); // the file is kept, so nothing is lost
            p.sendMessage(Text.literal("Couldn't restore your inventory. It is still saved in config/scriptedsmp-practice.").formatted(Formatting.RED), false);
            return false;
        }
    }

    // ------------------------------------------------------------------ arena
    static int radius(Mode m) { return m.lunge() ? 76 : 56; }

    /** A slot far away from spawn where no mountain reaches into the arena. */
    static BlockPos findSpot(ServerWorld w, int slot) {
        for (int row = 0; row < 8; row++) {
            int x = BASE + slot * SPACING;
            int z = BASE + row * SPACING;
            boolean clear = true;
            for (int dx = -64; dx <= 64 && clear; dx += 32) {
                for (int dz = -64; dz <= 64 && clear; dz += 32) {
                    w.getChunk((x + dx) >> 4, (z + dz) >> 4);
                    clear = w.getTopY(Heightmap.Type.WORLD_SURFACE, x + dx, z + dz) < LAVA - 5;
                }
            }
            if (clear) return new BlockPos(x, FLOOR, z);
        }
        return new BlockPos(BASE + slot * SPACING, FLOOR, BASE);
    }

    static void set(ServerWorld w, BlockPos pos, BlockState state) {
        Arenas.set(w, pos, state);
    }

    static void buildArena(ServerWorld w, Session s) {
        int cx = s.center.getX(), cz = s.center.getZ();
        for (int x = (cx - 16) >> 4; x <= (cx + 16) >> 4; x++) {
            for (int z = (cz - 16) >> 4; z <= (cz + 16) >> 4; z++) {
                w.setChunkForced(x, z, true);
                s.forced.add(new long[]{x, z});
            }
        }
        Arenas.build(w, s);
    }

    /** Removes rails, fire, webs and anything else that appeared above the floor. */
    static void sweep(ServerWorld w, Session s) {
        for (BlockPos pos : s.floor) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockPos up = pos.up(dy);
                if (!s.built.containsKey(up) && !w.getBlockState(up).isAir()) set(w, up, Blocks.AIR.getDefaultState());
            }
        }
        for (Entity e : w.getEntitiesByClass(Entity.class, box(s), e -> !(e instanceof PlayerEntity) && e != s.bot)) {
            e.discard();
        }
    }

    static void relight(ServerWorld w, ServerPlayerEntity p, Session s) {
        int r = radius(s.mode) + 4;
        for (int x = (s.center.getX() - r) >> 4; x <= (s.center.getX() + r) >> 4; x++) {
            for (int z = (s.center.getZ() - r) >> 4; z <= (s.center.getZ() + r) >> 4; z++) {
                p.networkHandler.sendPacket(new LightUpdateS2CPacket(new ChunkPos(x, z), w.getLightingProvider(), null, null));
            }
        }
    }

    static Box box(Session s) {
        int r = radius(s.mode) + 8;
        return new Box(s.center.getX() - r, LAVA - 4, s.center.getZ() - r,
            s.center.getX() + r, FLOOR + 80, s.center.getZ() + r);
    }

    /** Anything left around the platform (spilled water, stray fire, blocks placed off the floor). */
    static void wipe(ServerWorld w, Session s) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = -28; dx <= 28; dx++) {
            for (int dz = -28; dz <= 28; dz++) {
                for (int y = LAVA + 1; y <= FLOOR + 14; y++) {
                    pos.set(s.center.getX() + dx, y, s.center.getZ() + dz);
                    if (!w.getBlockState(pos).isAir()) set(w, pos, Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    static void clearArena(MinecraftServer server, Session s) {
        ServerWorld w = server.getOverworld();
        try {
            sweep(w, s);
            Arenas.remove(w, s);
            wipe(w, s);
        } catch (Throwable t) {
            t.printStackTrace();
        }
        if (s.bot != null) s.bot.discard();
        for (long[] c : s.forced) w.setChunkForced((int) c[0], (int) c[1], false);
    }

    /**
     * Moves the bot one lunge further on. The direction changes by at most 35 degrees each time,
     * so you never have to spin around, and it curves back before reaching the edge of the lava.
     */
    static void hop(ServerWorld w, Session s) {
        BlockPos from = s.pads.get(s.pads.size() - 1);
        double offX = s.center.getX() - from.getX(), offZ = s.center.getZ() - from.getZ();
        double turn = Math.toRadians(RNG.nextDouble() * 70 - 35);
        if (offX * offX + offZ * offZ > 30 * 30) {
            double home = Math.atan2(offZ, offX) - s.heading;
            home = Math.atan2(Math.sin(home), Math.cos(home));
            turn = Math.max(-Math.toRadians(35), Math.min(Math.toRadians(35), home));
        }
        s.heading += turn;
        int dist = 12 + RNG.nextInt(3);
        BlockPos next = from.add((int) Math.round(Math.cos(s.heading) * dist), 0, (int) Math.round(Math.sin(s.heading) * dist));
        Arenas.pad(w, s, next);
        Arenas.trimPads(w, s);
        s.anchor = new Vec3d(next.getX(), FLOOR + 1, next.getZ());
        placeBot(s);
    }

    // ------------------------------------------------------------------ bot
    static void spawnBot(ServerWorld w, Session s) {
        MannequinEntity bot = EntityType.MANNEQUIN.create(w, SpawnReason.COMMAND);
        if (bot == null) throw new IllegalStateException("couldn't create the bot");
        NbtCompound nbt = new NbtCompound();
        nbt.putBoolean("hide_description", true);
        bot.readData(NbtReadView.create(ErrorReporter.EMPTY, w.getRegistryManager(), nbt));
        bot.setCustomName(Text.literal("Practice bot"));
        bot.setCustomNameVisible(true);
        bot.addCommandTag(TAG);
        bot.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(1024);
        bot.setHealth(1024);

        boolean diamond = s.mode == Mode.SWORD;
        bot.equipStack(EquipmentSlot.HEAD, gear(w, diamond ? "diamond_helmet" : "netherite_helmet", 1, "protection", 4));
        bot.equipStack(EquipmentSlot.CHEST, gear(w, diamond ? "diamond_chestplate" : "netherite_chestplate", 1, "protection", 4));
        bot.equipStack(EquipmentSlot.LEGS, gear(w, diamond ? "diamond_leggings" : "netherite_leggings", 1, "protection", 4));
        bot.equipStack(EquipmentSlot.FEET, gear(w, diamond ? "diamond_boots" : "netherite_boots", 1, "protection", 4));
        if (shields(s)) bot.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
        bot.refreshPositionAndAngles(s.anchor.x, s.anchor.y, s.anchor.z, 180, 0);
        s.bot = bot;
        w.spawnEntity(bot);
    }

    static boolean shields(Session s) {
        return s.mode == Mode.STUNSLAM || s.mode == Mode.STUNWEB || (s.hard && (s.mode == Mode.DIVEBOMB || s.mode == Mode.LUNGEMACE));
    }

    static void placeBot(Session s) {
        s.bot.refreshPositionAndAngles(s.anchor.x, s.anchor.y, s.anchor.z, s.bot.getYaw(), s.bot.getPitch());
        s.bot.setVelocity(Vec3d.ZERO);
    }

    static void raiseShield(Session s, boolean up) {
        s.shieldOn = up;
        if (up) s.bot.setCurrentHand(Hand.OFF_HAND);
        else s.bot.clearActiveItem();
    }

    /** Returns whether the hit should really land on the bot. It can never die. */
    static boolean botDamaged(Session s, DamageSource source) {
        ServerWorld w = (ServerWorld) s.bot.getEntityWorld();
        ServerPlayerEntity p = w.getServer().getPlayerManager().getPlayer(s.player);
        if (p == null) return false;

        if (source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            if (s.mode.boom() && s.resetIn == 0 && s.layout == 0) exploded(p, s);
            return false;
        }
        if (source.getAttacker() != p || s.layout > 0) return false;
        if (s.mode == Mode.BOW) {
            if (source.getSource() != p && !s.done && s.resetIn == 0) {
                source.getSource().discard();
                arrowHit(p, w, s);
            }
            return false;
        }
        if (source.getSource() != p) return false; // only direct hits from here on
        ItemStack weapon = p.getMainHandStack();
        boolean axe = weapon.isIn(ItemTags.AXES);
        boolean mace = weapon.isOf(Items.MACE);
        boolean smash = mace && p.fallDistance > 1.5 && !p.isGliding();
        sparks(w, s, ParticleTypes.CRIT, 12);

        if (s.mode.lunge() && !s.running) {
            startLunge(p, w, s);
            return false;
        }
        if (s.done || s.resetIn > 0) return false;

        // stun slam: a hit from the floor throws you up, so the slam itself happens in the air
        if (s.mode == Mode.STUNSLAM && p.isOnGround() && p.fallDistance <= 1.5) {
            s.launchIn = 1;
            sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f);
            bar(p, "Up you go - axe, then mace", Formatting.AQUA);
            return false;
        }

        if (s.shieldOn) {
            if (axe) {
                raiseShield(s, false);
                s.shieldDownFor = shieldDownTicks(s);
                sound(p, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
                bar(p, s.mode == Mode.STUNWEB ? "Shield down - web it!" : "Shield down - mace it!", Formatting.YELLOW);
            } else {
                sound(p, SoundEvents.ITEM_SHIELD_BLOCK.value(), 1.0f);
                if (s.mode == Mode.STUNSLAM && mace) miss(p, s, "Blocked! Axe the shield first");
                else bar(p, "Blocked - use the axe on the shield", Formatting.RED);
            }
            return false;
        }

        if ((s.mode == Mode.DIVEBOMB || s.mode == Mode.LUNGEMACE) && !smash) {
            bar(p, !mace ? "Use the mace" : p.isGliding() ? "Hit while gliding - swap to the chestplate first"
                : "No smash - you need to be falling", Formatting.RED);
            return true;
        }

        switch (s.mode) {
            case SWORD -> {
                // hits closer together than the bot's hurt time don't count, so spam clicking gains nothing
                // (the attack cooldown is already reset by the time we get here, so it can't be used)
                if (s.groundTicks > 0 && s.age - s.groundTicks < 10) return true;
                s.streak = s.age - s.groundTicks <= 30 ? s.streak + 1 : 1; // groundTicks = last good hit
                s.groundTicks = s.age;
                if (s.streak > s.best) s.best = s.streak;
                if (s.streak >= 3) record(p, s, s.streak);
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, Math.min(2.0f, 0.6f + s.streak * 0.1f));
                bar(p, "Combo " + s.streak + "   Best " + s.best, Formatting.GOLD);
            }
            case STUNSLAM, DIVEBOMB -> {
                if (smash) {
                    score(p, s);
                    if (s.mode == Mode.STUNSLAM && !s.done) s.launchIn = 2;
                } else if (s.mode == Mode.STUNSLAM) {
                    bar(p, "No smash - fall onto it with the mace", Formatting.RED);
                }
            }
            case LUNGEMACE -> {
                score(p, s);
                if (!s.done) {
                    s.resetIn = 0; // keep going from the air, no reset between hits
                    hop(w, s);
                    if (s.hard) raiseShield(s, true);
                }
            }
            case LUNGERACE -> {
                s.hits++;
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f + s.hits * 0.1f);
                if (s.hits >= TRIES) {
                    int time = (int) (s.age - s.raceStart);
                    record(p, s, time);
                    finish(p, s, "10 hits in " + describe(s.mode, time));
                } else {
                    bar(p, "Hit " + s.hits + "/" + TRIES, Formatting.GREEN);
                    hop(w, s);
                }
            }
            default -> { }
        }
        return true;
    }

    static int shieldDownTicks(Session s) {
        if (s.mode == Mode.STUNSLAM || s.mode == Mode.STUNWEB) return s.hard ? 12 : 20; // hard: 0.6s, easy: 1s
        return 20;
    }

    static void arrowHit(ServerPlayerEntity p, ServerWorld w, Session s) {
        if (s.hits == 0) s.raceStart = s.age;
        s.hits++;
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f + s.hits * 0.1f);
        sparks(w, s, ParticleTypes.HAPPY_VILLAGER, 20);
        if (s.hits >= TRIES) {
            int time = (int) (s.age - s.raceStart);
            record(p, s, time);
            finish(p, s, "10 arrows in " + describe(s.mode, time));
            return;
        }
        bar(p, "Hit " + s.hits + "/" + TRIES, Formatting.GREEN);
        double a = RNG.nextDouble() * Math.PI * 2, d = 3 + RNG.nextDouble() * 9;
        s.anchor = new Vec3d(s.center.getX() + 0.5 + Math.cos(a) * d, FLOOR + 1, s.center.getZ() + 0.5 + Math.sin(a) * d);
        placeBot(s);
    }

    static void sparks(ServerWorld w, Session s, ParticleEffect type, int count) {
        w.spawnParticles(type, s.bot.getX(), s.bot.getY() + 1.1, s.bot.getZ(), count, 0.35, 0.6, 0.35, 0.1);
    }

    static void startLunge(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.running = true;
        s.groundTicks = 0;
        s.raceStart = s.age;
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f);
        hop(w, s);
        if (s.hard) raiseShield(s, true);
        if (s.mode == Mode.LUNGEMACE) launch(p, 0, LAUNCH, 0);
    }

    static void launch(ServerPlayerEntity p, double x, double y, double z) {
        p.setVelocity(x, y, z);
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
    }

    // ------------------------------------------------------------------ rounds
    static void score(ServerPlayerEntity p, Session s) {
        s.streak++;
        s.hits++;
        s.tries++;
        s.best = Math.max(s.best, s.streak);
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
        sparks((ServerWorld) s.bot.getEntityWorld(), s, ParticleTypes.TOTEM_OF_UNDYING, 30);
        bar(p, "Streak " + s.streak + "   Try " + s.tries + "/" + TRIES, Formatting.GREEN);
        record(p, s, s.streak);
        if (s.tries >= TRIES) finish(p, s, s.hits + "/" + TRIES + " hits, best streak " + s.best);
        else s.resetIn = s.mode == Mode.STUNSLAM ? 2 : 30; // stun slam shields again at once
    }

    static void miss(ServerPlayerEntity p, Session s, String why) {
        s.streak = 0;
        s.tries++;
        bar(p, why + "   Try " + s.tries + "/" + TRIES, Formatting.RED);
        if (s.tries >= TRIES) finish(p, s, s.hits + "/" + TRIES + " hits, best streak " + s.best);
        else s.resetIn = s.mode == Mode.STUNSLAM ? 2 : 20;
    }

    static void finish(ServerPlayerEntity p, Session s, String result) {
        s.done = true;
        s.resetIn = 0;
        raiseShield(s, false);
        String cmd = "/smp practice " + s.mode.id + (s.hard ? " hard" : "");
        p.sendMessage(Text.literal("Done! " + result + ".  ").formatted(Formatting.GOLD)
            .append(Text.literal("[Do it again]").styled(st -> st.withColor(Formatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent.RunCommand(cmd))))
            .append(Text.literal("  "))
            .append(Text.literal("[Stop]").styled(st -> st.withColor(Formatting.RED)
                .withClickEvent(new ClickEvent.RunCommand("/smp practice stop")))), false);
    }

    /** Puts the player, bot and arena back to the start of a round. */
    static void resetRound(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.resetIn = 0;
        s.shieldDownFor = 0;
        s.startTick = -1;
        s.running = false;
        s.groundTicks = 0;
        s.launchIn = 0;
        s.waterless = 0;
        boolean arranging = s.layout > 0;

        // stun slam and sword leave you where you are unless you fell
        boolean fell = p.getY() < FLOOR - 3;
        if (s.mode.boom() || s.mode.lunge() || s.mode == Mode.STUNWEB || s.mode == Mode.MLG) sweep(w, s);

        double px = s.center.getX() + 0.5, py = FLOOR + 1, pz = s.center.getZ() - 5.5;
        if (s.mode.lunge()) {
            for (BlockPos pos : new ArrayList<>(s.built.keySet())) {
                if (pos.getY() < FLOOR - 4) continue; // keep the pillars down in the lava
                set(w, pos, Blocks.AIR.getDefaultState());
                s.built.remove(pos);
            }
            s.floor.clear();
            s.pads.clear();
            s.heading = Math.PI / 2; // +z, the way the player faces
            Arenas.pad(w, s, s.center);
            pz = s.center.getZ() - 2.5;
        }
        Arenas.repair(w, s);
        s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
        if (s.mode == Mode.MLG) s.anchor = s.anchor.add(0, 0, 9); // out of the landing spot
        placeBot(s);
        raiseShield(s, shields(s) && !s.mode.lunge()); // lunge: not until you start

        boolean move = s.age == 0 || fell || arranging || s.mode.lunge() || s.mode.boom()
            || s.mode == Mode.DIVEBOMB || s.mode == Mode.MLG;
        float pitch = 5;
        if (!arranging && s.mode == Mode.DIVEBOMB) {
            py = FLOOR + 36;
            pz = s.center.getZ() - 26.5;
            pitch = 45;
        }
        if (!arranging && s.mode == Mode.MLG) {
            py = FLOOR + (s.hard ? 36 : 24) + RNG.nextInt(8);
            px += RNG.nextInt(9) - 4;
            pz = s.center.getZ() + 0.5 + RNG.nextInt(7) - 4;
            pitch = 70;
        }
        if (move) {
            p.setVelocity(Vec3d.ZERO);
            p.teleport(w, px, py, pz, Set.of(), 0, pitch, true);
            p.fallDistance = 0;
            kit(p, w, s);
        }
        if (arranging) return;
        if (s.mode == Mode.DIVEBOMB) {
            launch(p, 0, -0.2, 0.45);
            s.running = true;
        }
        if (s.mode == Mode.MLG) {
            launch(p, s.hard ? (RNG.nextDouble() - 0.5) * 0.3 : 0, 0, 0);
            s.running = true;
        }
    }

    // ------------------------------------------------------------------ kits
    static ItemStack gear(ServerWorld w, String item, int count, Object... enchants) {
        Item it = Registries.ITEM.get(Identifier.ofVanilla(item));
        ItemStack stack = new ItemStack(it, count);
        for (int i = 0; i + 1 < enchants.length; i += 2) {
            RegistryKey<Enchantment> key = RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.ofVanilla((String) enchants[i]));
            stack.addEnchantment(w.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key), (Integer) enchants[i + 1]);
        }
        return stack;
    }

    static void kit(ServerPlayerEntity p, ServerWorld w, Session s) {
        p.playerScreenHandler.getCraftingInput().clear();
        p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);
        var inv = p.getInventory();
        inv.clear();
        p.equipStack(EquipmentSlot.HEAD, gear(w, "netherite_helmet", 1, "protection", 4, "unbreaking", 3, "mending", 1));
        p.equipStack(EquipmentSlot.LEGS, gear(w, "netherite_leggings", 1, "protection", 4, "unbreaking", 3, "mending", 1));
        p.equipStack(EquipmentSlot.FEET, gear(w, "netherite_boots", 1, "protection", 4, "feather_falling", 4, "unbreaking", 3, "mending", 1));
        ItemStack chest = gear(w, "netherite_chestplate", 1, "protection", 4, "unbreaking", 3, "mending", 1);
        ItemStack mace = gear(w, "mace", 1, "density", 5, "wind_burst", 1, "unbreaking", 3, "mending", 1);
        ItemStack axe = gear(w, "netherite_axe", 1, "sharpness", 5, "unbreaking", 3, "mending", 1);
        ItemStack spear = gear(w, "netherite_spear", 1, "lunge", 3, "sharpness", 5, "unbreaking", 3, "mending", 1);
        p.equipStack(EquipmentSlot.CHEST, s.mode == Mode.DIVEBOMB && s.layout == 0
            ? gear(w, "elytra", 1, "unbreaking", 3, "mending", 1) : chest.copy());
        ItemStack sword = gear(w, "netherite_sword", 1, "sharpness", 5, "unbreaking", 3, "mending", 1);
        ItemStack charges = gear(w, "wind_charge", 64);
        Map<Integer, ItemStack> k = new LinkedHashMap<>();
        switch (s.mode) {
            case STUNSLAM -> { k.put(0, axe); k.put(1, mace); k.put(2, charges); }
            case STUNWEB -> { k.put(0, axe); k.put(1, gear(w, "cobweb", 64)); k.put(2, mace); k.put(3, charges); }
            case DIVEBOMB -> {
                k.put(0, mace);
                k.put(1, chest);
                k.put(2, gear(w, "firework_rocket", 64));
                if (s.hard) k.put(3, axe);
            }
            case LUNGEMACE -> { k.put(0, spear); k.put(1, mace); if (s.hard) k.put(2, axe); }
            case LUNGERACE -> { k.put(0, spear); k.put(1, sword.copy()); }
            case SWORD -> k.put(0, sword);
            case CART -> {
                k.put(0, gear(w, "rail", 64));
                k.put(1, gear(w, "tnt_minecart", 1));
                k.put(2, gear(w, "bow", 1, "power", 5, "flame", 1, "infinity", 1, "unbreaking", 3));
                k.put(9, gear(w, "arrow", 64));
            }
            case XBOWCART -> {
                k.put(0, gear(w, "rail", 64));
                k.put(1, gear(w, "tnt_minecart", 1));
                k.put(2, gear(w, "flint_and_steel", 1, "unbreaking", 3, "mending", 1));
                k.put(3, gear(w, "crossbow", 1, "quick_charge", 3, "piercing", 4, "unbreaking", 3, "mending", 1));
                k.put(9, gear(w, "arrow", 64));
            }
            case CRYSTAL -> { k.put(0, sword); k.put(1, gear(w, "obsidian", 64)); k.put(2, gear(w, "end_crystal", 64)); }
            case ANCHOR -> { k.put(0, sword); k.put(1, gear(w, "respawn_anchor", 64)); k.put(2, gear(w, "glowstone", 64)); }
            case BOW -> {
                k.put(0, gear(w, "bow", 1, "power", 5, "infinity", 1, "unbreaking", 3));
                k.put(9, gear(w, "arrow", 64));
            }
            case MLG -> k.put(0, gear(w, "water_bucket", 1));
        }
        place(p, s, k);
        p.playerScreenHandler.sendContentUpdates();
    }

    /** Wind charges, rails, carts, webs and arrows never run out; gear never wears down. */
    static void refill(ServerPlayerEntity p, Session s) {
        var inv = p.getInventory();
        boolean haveCart = false;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) continue;
            if (stack.isDamageable() && stack.getDamage() > 0) stack.setDamage(0);
            if (stack.isOf(Items.WIND_CHARGE) || stack.isOf(Items.RAIL) || stack.isOf(Items.COBWEB) || stack.isOf(Items.ARROW)
                || stack.isOf(Items.OBSIDIAN) || stack.isOf(Items.END_CRYSTAL) || stack.isOf(Items.RESPAWN_ANCHOR)
                || stack.isOf(Items.GLOWSTONE) || stack.isOf(Items.FIREWORK_ROCKET)) {
                if (stack.getCount() < 64) stack.setCount(64);
            }
            if (stack.isOf(Items.TNT_MINECART)) haveCart = true;
        }
        if (s.mode == Mode.MLG && s.layout == 0) {
            for (int i = 0; i < inv.size(); i++) {
                if (inv.getStack(i).isOf(Items.BUCKET)) inv.setStack(i, new ItemStack(Items.WATER_BUCKET));
            }
        }
        if ((s.mode == Mode.CART || s.mode == Mode.XBOWCART) && !haveCart && p.playerScreenHandler.getCursorStack().isEmpty()) {
            if (inv.getStack(1).isEmpty()) inv.setStack(1, new ItemStack(Items.TNT_MINECART));
            else inv.insertStack(new ItemStack(Items.TNT_MINECART));
        }
    }

    // ------------------------------------------------------------------ tick
    static void tick(MinecraftServer server) {
        STRAYS.forEach(Entity::discard);
        STRAYS.clear();
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.player);
            if (p == null) continue;
            try {
                tickOne(server, p, s);
            } catch (Throwable t) {
                t.printStackTrace();
                end(p);
                p.sendMessage(Text.literal("Practice stopped because of an error. Your stuff is back.").formatted(Formatting.RED), false);
            }
        }
    }

    static void tickOne(MinecraftServer server, ServerPlayerEntity p, Session s) {
        ServerWorld w = server.getOverworld();
        double dx = p.getX() - s.center.getX(), dz = p.getZ() - s.center.getZ();
        if (p.getEntityWorld() != w || dx * dx + dz * dz > 200 * 200) { end(p); return; } // teleported away
        s.age++;
        s.lived++;
        if (s.lived == 10 || s.lived == 40 || s.lived == 120) relight(w, p, s);

        if (p.age % 10 == 0) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 4, false, false, false));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 60, 0, false, false, false));
        }
        p.setHealth(p.getMaxHealth());
        p.getHungerManager().setFoodLevel(20);
        p.extinguish();
        refill(p, s);
        for (ItemEntity item : w.getEntitiesByClass(ItemEntity.class, box(s), e -> true)) item.discard();

        if (s.bot == null || s.bot.isRemoved()) spawnBot(w, s);
        s.bot.setHealth(s.bot.getMaxHealth());
        s.bot.extinguish();

        // fell into the lava (or far out of the arena): back to the platform
        if (p.getY() < LAVA + 1.5 || dx * dx + dz * dz > (radius(s.mode) + 6) * (radius(s.mode) + 6)) {
            if (s.layout > 0) { s.age = 0; resetRound(p, w, s); s.age = 1; return; }
            // lunge platforms move, so go back to one that still exists
            BlockPos home = s.mode.lunge() && !s.pads.isEmpty() ? s.pads.get(0) : s.center;
            p.teleport(w, home.getX() + 0.5, FLOOR + 1, home.getZ() - 2.5, Set.of(), p.getYaw(), 5, true);
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0;
            if (s.mode == Mode.LUNGERACE && s.running) return; // the race carries on
            if (!s.done && s.resetIn == 0 && (s.mode == Mode.DIVEBOMB || s.mode == Mode.MLG || s.mode == Mode.LUNGEMACE && s.running)) miss(p, s, "Fell");
            else { s.streak = 0; if (!s.done) resetRound(p, w, s); }
            return;
        }

        if (s.layout > 0) {
            s.layout--;
            boolean skip = p.isSneaking() && s.layout < LAYOUT_TICKS - 20;
            if (skip || s.layout == 0) {
                s.layout = 0;
                collectLoose(p);
                saveLayout(p, s);
                p.closeHandledScreen();
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.5f);
                bar(p, "Layout saved - go!", Formatting.GREEN);
                s.age = 0;
                resetRound(p, w, s);
                s.age = 1;
            } else if (s.layout % 20 == 0) {
                bar(p, "Arrange your items: " + s.layout / 20 + "s  (sneak to skip)", Formatting.YELLOW);
                sound(p, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.0f);
            }
        } else if (s.resetIn > 0) {
            if (--s.resetIn == 0) {
                saveLayout(p, s);
                resetRound(p, w, s);
            }
        } else if (!s.done) {
            play(p, w, s);
        }
        if (s.launchIn > 0 && --s.launchIn == 0) {
            launch(p, 0, LAUNCH, 0);
            p.fallDistance = 0;
            sound(p, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1.0f);
        }
        moveBot(w, s);
    }

    static void play(ServerPlayerEntity p, ServerWorld w, Session s) {
        // broken shield comes back after a second
        if (s.shieldDownFor > 0) {
            if (s.mode == Mode.STUNWEB) {
                BlockPos at = s.bot.getBlockPos();
                for (BlockPos pos : new BlockPos[]{at, at.up()}) {
                    if (w.getBlockState(pos).isOf(Blocks.COBWEB)) {
                        set(w, pos, Blocks.AIR.getDefaultState());
                        s.shieldDownFor = 0;
                        score(p, s);
                        return;
                    }
                }
            }
            if (--s.shieldDownFor == 0) {
                raiseShield(s, true);
                if (s.mode == Mode.STUNSLAM || s.mode == Mode.STUNWEB) miss(p, s, "Too slow");
            }
        }

        if (s.mode == Mode.DIVEBOMB && s.running) {
            // auto glide: as long as the elytra is on and you're in the air, you're flying
            if (p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA) && !p.isOnGround() && !p.isGliding()) p.startGliding();
            s.groundTicks = p.isOnGround() ? s.groundTicks + 1 : 0;
            if (s.groundTicks > 4) miss(p, s, "Missed");
        }
        if (s.mode == Mode.LUNGEMACE && s.running) {
            s.groundTicks = p.isOnGround() ? s.groundTicks + 1 : 0;
            if (s.groundTicks > 30) miss(p, s, "Too slow");
        }

        if (s.mode == Mode.MLG && s.running) {
            BlockPos feet = p.getBlockPos();
            if (p.isTouchingWater() || w.getFluidState(feet).isIn(FluidTags.WATER)) {
                s.running = false;
                score(p, s);
                if (!s.done) s.resetIn = 30;
            } else {
                s.waterless = p.isOnGround() ? s.waterless + 1 : 0;
                if (s.waterless > 3) {
                    s.running = false;
                    miss(p, s, "Splat");
                    if (!s.done) s.resetIn = 30;
                }
            }
        }

        if (s.mode.boom()) {
            if (s.startTick < 0) {
                Block first = s.mode == Mode.CRYSTAL ? Blocks.OBSIDIAN : s.mode == Mode.ANCHOR ? Blocks.RESPAWN_ANCHOR : Blocks.RAIL;
                for (BlockPos pos : s.floor) {
                    if (w.getBlockState(pos.up()).isOf(first)) { s.startTick = s.age; break; }
                }
            } else {
                int ticks = s.age - s.startTick;
                int limit = s.hard ? 30 : 60;
                if (ticks > limit) {
                    s.streak = 0;
                    bar(p, "Miss, over " + limit + " ticks", Formatting.RED);
                    s.resetIn = 20;
                } else {
                    bar(p, ticks + " ticks", Formatting.YELLOW);
                }
            }
        }
    }

    static void exploded(ServerPlayerEntity p, Session s) {
        if (s.startTick < 0) return;
        int ticks = s.age - s.startTick;
        s.streak++;
        s.best = s.best == 0 ? ticks : Math.min(s.best, ticks); // best = fastest
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
        sparks((ServerWorld) s.bot.getEntityWorld(), s, ParticleTypes.TOTEM_OF_UNDYING, 30);
        bar(p, "Boom in " + ticks + " ticks   Fastest " + s.best + "   Streak " + s.streak, Formatting.GREEN);
        record(p, s, ticks);
        s.resetIn = 34; // 1.7 seconds
    }

    /** Looks at the closest player, stays where it belongs, and wanders a little in easy divebomb. */
    static void moveBot(ServerWorld w, Session s) {
        MannequinEntity bot = s.bot;
        if (s.mode == Mode.SWORD) {
            // real knockback; only brought back if it is knocked off or too far away
            Vec3d at = new Vec3d(bot.getX(), bot.getY(), bot.getZ());
            if (at.y < FLOOR - 2 || at.squaredDistanceTo(s.anchor) > 12 * 12) placeBot(s);
        } else {
            boolean wanders = (s.mode == Mode.DIVEBOMB && !s.hard) || (s.mode == Mode.BOW && s.hard);
            if (wanders && s.layout == 0) {
                if (s.wander == null || s.wander.squaredDistanceTo(s.anchor) > 100) s.wander = s.anchor;
                if (--s.wanderIn <= 0) {
                    s.wanderIn = 15 + RNG.nextInt(20);
                    double range = 2 + RNG.nextDouble();
                    double angle = RNG.nextInt(4) * Math.PI / 2;
                    Vec3d from = s.mode == Mode.BOW ? s.anchor : new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
                    s.wander = from.add(Math.cos(angle) * range, 0, Math.sin(angle) * range);
                }
                Vec3d step = s.wander.subtract(s.anchor);
                if (step.length() > 0.2) step = step.normalize().multiply(0.2);
                s.anchor = s.anchor.add(step);
            }
            placeBot(s);
        }

        PlayerEntity near = w.getClosestPlayer(bot, 128);
        if (near != null) {
            double x = near.getX() - bot.getX(), z = near.getZ() - bot.getZ();
            double y = near.getEyeY() - bot.getEyeY();
            float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90;
            float pitch = (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
            bot.setYaw(yaw);
            bot.setHeadYaw(yaw);
            bot.setBodyYaw(yaw);
            bot.setPitch(pitch);
        }
    }

    // ------------------------------------------------------------------ feedback
    static void bar(ServerPlayerEntity p, String text, Formatting color) {
        p.sendMessage(Text.literal(text).formatted(color), true); // above the hotbar, out of the way
    }

    static void sound(ServerPlayerEntity p, SoundEvent sound, float pitch) {
        p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundCategory.PLAYERS, 1.0f, pitch);
    }
}
