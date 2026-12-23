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
        STUNSLAM("stunslam"), DIVEBOMB("divebomb"), LUNGERACE("lungerace"), LUNGEMACE("lungemace"),
        SWORD("sword"), STUNWEB("stunweb"), XBOWCART("xbowcart"), CART("cart");

        final String id;
        Mode(String id) { this.id = id; }
        boolean lunge() { return this == LUNGEMACE || this == LUNGERACE; }
        boolean cart() { return this == CART || this == XBOWCART; }
        boolean hasHard() { return this == DIVEBOMB || this == LUNGEMACE; }
    }

    static final int FLOOR = 230;          // the block players stand on
    static final int LAVA = FLOOR - 20;
    static final int SPACING = 500;        // distance between two arenas
    static final int BASE = 3_000_000;
    static final int TRIES = 10;
    static final int SHIELD_DOWN = 20;     // 1 second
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
        final Set<BlockPos> placed = new HashSet<>();   // floor blocks we built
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

        Vec3d wander;                      // divebomb: where the bot is walking to
        int wanderIn;
        int railTick = -1;                 // cart: tick the rail went down
    }

    static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------ setup
    static LiteralArgumentBuilder<ServerCommandSource> command() {
        LiteralArgumentBuilder<ServerCommandSource> bot = CommandManager.literal("bot");
        for (Mode m : Mode.values()) {
            LiteralArgumentBuilder<ServerCommandSource> node = CommandManager.literal(m.id)
                .executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, false));
            if (m.hasHard()) {
                node.then(CommandManager.literal("easy").executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, false)));
                node.then(CommandManager.literal("hard").executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, true)));
            }
            bot.then(node);
        }
        return CommandManager.literal("practice")
            .then(bot)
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
            resetRound(p, w, s);
        } catch (Throwable t) {
            t.printStackTrace();
            end(p);
            p.sendMessage(Text.literal("Practice failed to start: " + t).formatted(Formatting.RED), false);
            return 0;
        }
        p.sendMessage(Text.literal("Practice: " + mode.id + (hard ? " (hard)" : "") + ". " + help(mode, hard)
            + " Stop with /smp practice stop").formatted(Formatting.AQUA), false);
        return 1;
    }

    static String help(Mode m, boolean hard) {
        return switch (m) {
            case STUNSLAM -> "Axe the shield, then mace it from the air.";
            case DIVEBOMB -> "Swap to the chestplate to stop gliding, then mace the bot." + (hard ? " Axe its shield first." : "");
            case LUNGERACE -> "Hit the bot 10 times as fast as you can. Lunge with the spear.";
            case LUNGEMACE -> "Hit the bot to start, then lunge after it and mace it." + (hard ? " Axe its shield first." : "");
            case SWORD -> "Keep the combo going.";
            case STUNWEB -> "Axe the shield, then put a cobweb on the bot.";
            case XBOWCART -> "Rail, TNT cart, light a fire, shoot through it. Under 60 ticks.";
            case CART -> "Rail, TNT cart, shoot it with the flame bow. Under 60 ticks.";
        };
    }

    /** Ends the session and puts the player back exactly as they were. */
    static void end(ServerPlayerEntity p) {
        Session s = SESSIONS.remove(p.getUuid());
        if (s != null) clearArena(p.getEntityWorld().getServer(), s);
        restore(p);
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
            for (int dx = -r - 1; dx <= r + 1; dx++) {
                for (int dz = -r - 1; dz <= r + 1; dz++) {
                    for (int y = FLOOR; y <= FLOOR + 4; y++) {
                        BlockPos pos = center.add(dx, y - FLOOR, dz);
                        if (!w.getBlockState(pos).isAir()) set(w, pos, Blocks.AIR.getDefaultState());
                    }
                }
            }
            lava(w, center, r, false);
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
    static int radius(Mode m) { return m.lunge() ? 60 : 40; }

    /** A slot far away from spawn where no mountain reaches into the arena. */
    static BlockPos findSpot(ServerWorld w, int slot) {
        for (int row = 0; row < 8; row++) {
            int x = BASE + slot * SPACING;
            int z = BASE + row * SPACING;
            boolean clear = true;
            for (int dx = -40; dx <= 40 && clear; dx += 40) {
                for (int dz = -40; dz <= 40 && clear; dz += 40) {
                    w.getChunk((x + dx) >> 4, (z + dz) >> 4);
                    clear = w.getTopY(Heightmap.Type.WORLD_SURFACE, x + dx, z + dz) < LAVA - 5;
                }
            }
            if (clear) return new BlockPos(x, FLOOR, z);
        }
        return new BlockPos(BASE + slot * SPACING, FLOOR, BASE);
    }

    static void set(ServerWorld w, BlockPos pos, BlockState state) {
        w.setBlockState(pos, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    static void buildArena(ServerWorld w, Session s) {
        int r = radius(s.mode);
        int cx = s.center.getX(), cz = s.center.getZ();
        for (int x = (cx - 16) >> 4; x <= (cx + 16) >> 4; x++) {
            for (int z = (cz - 16) >> 4; z <= (cz + 16) >> 4; z++) {
                w.setChunkForced(x, z, true);
                s.forced.add(new long[]{x, z});
            }
        }
        lava(w, s.center, r, true);
        if (!s.mode.lunge()) {
            int half = s.mode == Mode.SWORD ? 14 : 12;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) s.placed.add(s.center.add(dx, 0, dz));
            }
            rebuildFloor(w, s);
        }
    }

    /** A sheet of lava on barriers, with a barrier rim so it can't run off. */
    static void lava(ServerWorld w, BlockPos center, int r, boolean build) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                boolean rim = Math.abs(dx) > r || Math.abs(dz) > r;
                pos.set(center.getX() + dx, LAVA - 1, center.getZ() + dz);
                set(w, pos, build ? Blocks.BARRIER.getDefaultState() : Blocks.AIR.getDefaultState());
                pos.setY(LAVA);
                set(w, pos, !build ? Blocks.AIR.getDefaultState()
                    : rim ? Blocks.BARRIER.getDefaultState() : Blocks.LAVA.getDefaultState());
            }
        }
    }

    static void rebuildFloor(ServerWorld w, Session s) {
        for (BlockPos pos : s.placed) {
            if (!w.getBlockState(pos).isOf(Blocks.QUARTZ_BLOCK)) set(w, pos, Blocks.QUARTZ_BLOCK.getDefaultState());
        }
    }

    /** Removes rails, fire, webs and anything else that appeared above the floor. */
    static void sweep(ServerWorld w, Session s) {
        for (BlockPos pos : s.placed) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockPos up = pos.up(dy);
                if (!w.getBlockState(up).isAir()) set(w, up, Blocks.AIR.getDefaultState());
            }
        }
        for (Entity e : w.getEntitiesByClass(Entity.class, box(s), e -> !(e instanceof PlayerEntity) && e != s.bot)) {
            e.discard();
        }
    }

    static Box box(Session s) {
        int r = radius(s.mode) + 8;
        return new Box(s.center.getX() - r, LAVA - 4, s.center.getZ() - r,
            s.center.getX() + r, FLOOR + 80, s.center.getZ() + r);
    }

    static void clearArena(MinecraftServer server, Session s) {
        ServerWorld w = server.getOverworld();
        try {
            sweep(w, s);
            for (BlockPos pos : s.placed) set(w, pos, Blocks.AIR.getDefaultState());
            s.placed.clear();
            lava(w, s.center, radius(s.mode), false);
        } catch (Throwable t) {
            t.printStackTrace();
        }
        if (s.bot != null) s.bot.discard();
        for (long[] c : s.forced) w.setChunkForced((int) c[0], (int) c[1], false);
    }

    /** An 8x8 lunge platform. */
    static void pad(ServerWorld w, Session s, BlockPos mid) {
        for (int dx = -4; dx < 4; dx++) {
            for (int dz = -4; dz < 4; dz++) {
                BlockPos pos = mid.add(dx, 0, dz);
                s.placed.add(pos);
                set(w, pos, Blocks.QUARTZ_BLOCK.getDefaultState());
            }
        }
        s.pads.add(mid);
    }

    /** Keeps only the two newest platforms. */
    static void trimPads(ServerWorld w, Session s) {
        while (s.pads.size() > 2) {
            BlockPos gone = s.pads.remove(0);
            for (int dx = -4; dx < 4; dx++) {
                for (int dz = -4; dz < 4; dz++) {
                    BlockPos pos = gone.add(dx, 0, dz);
                    boolean shared = false;
                    for (BlockPos other : s.pads) {
                        int ox = pos.getX() - other.getX(), oz = pos.getZ() - other.getZ();
                        if (ox >= -4 && ox < 4 && oz >= -4 && oz < 4) shared = true;
                    }
                    if (!shared) {
                        s.placed.remove(pos);
                        set(w, pos, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }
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
        pad(w, s, next);
        trimPads(w, s);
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
        return s.mode == Mode.STUNSLAM || s.mode == Mode.STUNWEB || (s.hard && s.mode.hasHard());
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
            if (s.mode.cart() && s.resetIn == 0) carted(p, s);
            return false;
        }
        if (source.getAttacker() != p || source.getSource() != p) return false; // only direct hits from the owner
        ItemStack weapon = p.getMainHandStack();
        boolean axe = weapon.isIn(ItemTags.AXES);
        boolean smash = weapon.isOf(Items.MACE) && p.fallDistance > 1.5 && !p.isGliding();

        if (s.mode.lunge() && !s.running) {
            startLunge(p, w, s);
            return false;
        }
        if (s.done || s.resetIn > 0) return false;

        if (s.shieldOn) {
            if (axe) {
                raiseShield(s, false);
                s.shieldDownFor = SHIELD_DOWN;
                sound(p, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
            } else {
                sound(p, SoundEvents.ITEM_SHIELD_BLOCK.value(), 1.0f);
                if (s.mode == Mode.STUNSLAM && weapon.isOf(Items.MACE)) miss(p, s, "Blocked! Axe the shield first.");
            }
            return false;
        }

        switch (s.mode) {
            case SWORD -> {
                // hits closer together than the bot's hurt time don't count, so spam clicking gains nothing
                // (the attack cooldown is already reset by the time we get here, so it can't be used)
                if (s.groundTicks > 0 && s.age - s.groundTicks < 10) return true;
                s.streak = s.age - s.groundTicks <= 30 ? s.streak + 1 : 1; // groundTicks = last good hit
                s.groundTicks = s.age;
                s.best = Math.max(s.best, s.streak);
                bar(p, "Combo " + s.streak + "   Best " + s.best, Formatting.GOLD);
            }
            case STUNSLAM, DIVEBOMB -> {
                if (smash) score(p, s);
            }
            case LUNGEMACE -> {
                if (smash) {
                    score(p, s);
                    if (!s.done) {
                        s.resetIn = 0; // keep going from the air, no reset between hits
                        hop(w, s);
                        if (s.hard) raiseShield(s, true);
                    }
                }
            }
            case LUNGERACE -> {
                s.hits++;
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
                if (s.hits >= TRIES) {
                    finish(p, s, "10 hits in " + String.format("%.1f", (s.age - s.raceStart) / 20.0) + "s");
                } else {
                    bar(p, "Hit " + s.hits + "/" + TRIES, Formatting.GREEN);
                    hop(w, s);
                }
            }
            default -> { }
        }
        return true;
    }

    static void startLunge(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.running = true;
        s.groundTicks = 0;
        s.raceStart = s.age;
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f);
        hop(w, s);
        if (s.hard) raiseShield(s, true);
        if (s.mode == Mode.LUNGEMACE) launch(p, 0, 1.25, 0); // about 8 blocks up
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
        bar(p, "Streak " + s.streak + "   Try " + s.tries + "/" + TRIES, Formatting.GREEN);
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
        String cmd = "/smp practice bot " + s.mode.id + (s.hard ? " hard" : "");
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
        s.railTick = -1;
        s.running = false;
        s.groundTicks = 0;

        // stun slam and sword leave you where you are unless you fell
        boolean fell = p.getY() < FLOOR - 3;
        if (s.mode.cart() || s.mode.lunge() || s.mode == Mode.STUNWEB) sweep(w, s);
        rebuildFloor(w, s);

        double px = s.center.getX() + 0.5, py = FLOOR + 1, pz = s.center.getZ() - 5.5;
        if (s.mode.lunge()) {
            for (BlockPos pos : new ArrayList<>(s.placed)) set(w, pos, Blocks.AIR.getDefaultState());
            s.placed.clear();
            s.pads.clear();
            s.heading = Math.PI / 2; // +z, the way the player faces
            pad(w, s, s.center);
            pz = s.center.getZ() - 2.5;
            s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
        } else {
            s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
        }
        placeBot(s);
        raiseShield(s, shields(s) && !s.mode.lunge()); // lunge: not until you start

        boolean move = s.age == 0 || fell || s.mode.lunge() || s.mode.cart() || s.mode == Mode.DIVEBOMB;
        if (s.mode == Mode.DIVEBOMB) {
            py = FLOOR + 36;
            pz = s.center.getZ() - 30.5;
        }
        if (move) {
            p.setVelocity(Vec3d.ZERO);
            p.teleport(w, px, py, pz, Set.of(), 0, s.mode == Mode.DIVEBOMB ? 25 : 5, true);
            p.fallDistance = 0;
            kit(p, w, s);
        }
        if (s.mode == Mode.DIVEBOMB) {
            p.startGliding();
            launch(p, 0, -0.1, 0.7);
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
        if (s.mode == Mode.DIVEBOMB) {
            p.equipStack(EquipmentSlot.CHEST, gear(w, "elytra", 1, "unbreaking", 3, "mending", 1));
        } else {
            p.equipStack(EquipmentSlot.CHEST, chest.copy());
        }
        switch (s.mode) {
            case STUNSLAM -> {
                inv.setStack(0, axe);
                inv.setStack(1, mace);
                inv.setStack(2, gear(w, "wind_charge", 64));
            }
            case STUNWEB -> {
                inv.setStack(0, axe);
                inv.setStack(1, gear(w, "cobweb", 64));
                inv.setStack(2, mace);
                inv.setStack(3, gear(w, "wind_charge", 64));
            }
            case DIVEBOMB -> {
                inv.setStack(0, mace);
                inv.setStack(1, chest);
                if (s.hard) inv.setStack(2, axe);
            }
            case LUNGEMACE -> {
                inv.setStack(0, spear);
                inv.setStack(1, mace);
                if (s.hard) inv.setStack(2, axe);
            }
            case LUNGERACE -> inv.setStack(0, spear);
            case SWORD -> inv.setStack(0, gear(w, "netherite_sword", 1, "sharpness", 5, "unbreaking", 3, "mending", 1));
            case CART -> {
                inv.setStack(0, gear(w, "rail", 64));
                inv.setStack(1, gear(w, "tnt_minecart", 1));
                inv.setStack(2, gear(w, "bow", 1, "power", 5, "flame", 1, "infinity", 1, "unbreaking", 3));
                inv.setStack(9, gear(w, "arrow", 64));
            }
            case XBOWCART -> {
                inv.setStack(0, gear(w, "rail", 64));
                inv.setStack(1, gear(w, "tnt_minecart", 1));
                inv.setStack(2, gear(w, "flint_and_steel", 1, "unbreaking", 3, "mending", 1));
                inv.setStack(3, gear(w, "crossbow", 1, "quick_charge", 3, "piercing", 4, "unbreaking", 3, "mending", 1));
                inv.setStack(9, gear(w, "arrow", 64));
            }
        }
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
            if (stack.isOf(Items.WIND_CHARGE) || stack.isOf(Items.RAIL) || stack.isOf(Items.COBWEB) || stack.isOf(Items.ARROW)) {
                if (stack.getCount() < 64) stack.setCount(64);
            }
            if (stack.isOf(Items.TNT_MINECART)) haveCart = true;
        }
        if (s.mode.cart() && !haveCart) {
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
        if (p.getY() < LAVA + 1.5 || dx * dx + dz * dz > 90 * 90) {
            // lunge platforms move, so go back to one that still exists
            BlockPos home = s.mode.lunge() && !s.pads.isEmpty() ? s.pads.get(0) : s.center;
            p.teleport(w, home.getX() + 0.5, FLOOR + 1, home.getZ() - 2.5, Set.of(), p.getYaw(), 5, true);
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0;
            if (s.mode == Mode.LUNGERACE && s.running) return; // the race carries on
            if (!s.done && s.resetIn == 0 && (s.mode == Mode.DIVEBOMB || s.mode == Mode.LUNGEMACE && s.running)) miss(p, s, "Fell");
            else { s.streak = 0; if (!s.done) resetRound(p, w, s); }
            return;
        }

        if (s.resetIn > 0) {
            if (--s.resetIn == 0) resetRound(p, w, s);
        } else if (!s.done) {
            play(p, w, s);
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
            s.groundTicks = p.isOnGround() ? s.groundTicks + 1 : 0;
            if (s.groundTicks > 4) miss(p, s, "Missed");
        }
        if (s.mode == Mode.LUNGEMACE && s.running) {
            s.groundTicks = p.isOnGround() ? s.groundTicks + 1 : 0;
            if (s.groundTicks > 30) miss(p, s, "Too slow");
        }

        if (s.mode.cart()) {
            if (s.railTick < 0) {
                for (BlockPos pos : s.placed) {
                    if (w.getBlockState(pos.up()).isOf(Blocks.RAIL)) { s.railTick = s.age; break; }
                }
            } else {
                int ticks = s.age - s.railTick;
                if (ticks > 60) {
                    s.streak = 0;
                    bar(p, "Miss, over 60 ticks", Formatting.RED);
                    s.resetIn = 20;
                } else {
                    bar(p, ticks + " ticks", Formatting.YELLOW);
                }
            }
        }
    }

    static void carted(ServerPlayerEntity p, Session s) {
        if (s.railTick < 0) return;
        int ticks = s.age - s.railTick;
        s.streak++;
        s.best = s.best == 0 ? ticks : Math.min(s.best, ticks); // best = fastest
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
        bar(p, "Carted in " + ticks + " ticks   Fastest " + s.best + "   Streak " + s.streak, Formatting.GREEN);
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
            if (s.mode == Mode.DIVEBOMB && !s.hard) {
                if (--s.wanderIn <= 0) {
                    s.wanderIn = 15 + RNG.nextInt(20);
                    double range = 2 + RNG.nextDouble();
                    double angle = RNG.nextInt(4) * Math.PI / 2;
                    s.wander = new Vec3d(s.center.getX() + 0.5 + Math.cos(angle) * range, FLOOR + 1,
                        s.center.getZ() + 0.5 + Math.sin(angle) * range);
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
