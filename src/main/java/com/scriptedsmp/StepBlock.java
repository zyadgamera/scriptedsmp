package com.scriptedsmp;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.NbtReadView;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Step Block: you're dropped in wild terrain and free to roam. A letter (or colour) is rolled, and then
 * everything around every player that doesn't match vanishes for five seconds. Plants stay where they
 * are, so they can be clutched on. Last one standing wins.
 *
 * The removed blocks are written to disk before they are touched, so a crash cannot leave holes.
 */
public final class StepBlock {
    static final int SIZE = 30;
    static final int CALL_TICKS = 8 * 20;
    static final int GONE_TICKS = 5 * 20;
    static final int RANGE = 100_000;
    static final int REACH = 22;          // how far around each player the ground vanishes
    static final int ROLL_TICKS = 70;
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
    private static final Random RNG = new Random();

    enum Phase { FINDING, PREP, ROLL, CALL, GONE, OVER }

    private record Removed(BlockState state, NbtCompound data) {}

    private static final class Game {
        final Set<UUID> players = new LinkedHashSet<>();
        final Set<UUID> alive = new LinkedHashSet<>();
        final Map<BlockPos, Removed> removed = new LinkedHashMap<>();
        Phase phase = Phase.FINDING;
        boolean color;
        int cooldown = 60;
        int ticks;
        int round;
        int tries;
        int x0, z0, low;
        final Map<Long, Integer> tops = new HashMap<>(); // column -> surface height before it vanished
        Box area;
        String pick = "";
        ServerBossBar bar;
    }

    private static final Set<UUID> LOBBY = new LinkedHashSet<>();
    private static Game game;

    /** colour -> words in a block id that count, besides the colour's own name */
    private static final Map<String, String[]> COLORS = new LinkedHashMap<>();
    static {
        COLORS.put("black", new String[]{"black", "blackstone", "obsidian", "coal", "basalt"});
        COLORS.put("white", new String[]{"white", "snow", "calcite", "quartz", "bone", "birch"});
        COLORS.put("brown", new String[]{"brown", "dirt", "mud", "podzol", "farmland", "oak", "spruce"});
        COLORS.put("green", new String[]{"green", "grass", "moss", "leaves", "cactus", "vine"});
        COLORS.put("gray", new String[]{"gray", "stone", "cobblestone", "andesite", "gravel", "deepslate"});
        COLORS.put("red", new String[]{"red", "netherrack", "nether", "redstone", "crimson", "mangrove"});
        COLORS.put("yellow", new String[]{"yellow", "sand", "sandstone", "hay", "bamboo", "gold"});
        COLORS.put("blue", new String[]{"blue", "water", "lapis", "warped", "prismarine"});
    }

    static void toggle(UUID id) { if (!LOBBY.remove(id)) LOBBY.add(id); }

    static boolean inLobby(UUID id) { return LOBBY.contains(id); }

    public static boolean playing(UUID id) { return game != null && game.players.contains(id); }

    static boolean matches(Game g, BlockState state) {
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        String[] words = id.split("_");
        if (!g.color) {
            for (String word : words) if (word.startsWith(g.pick)) return true;
            return false;
        }
        // "light_blue" and "light_gray" count as blue and gray
        for (String key : COLORS.get(g.pick)) {
            for (String word : words) if (word.equals(key)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ commands
    static LiteralArgumentBuilder<ServerCommandSource> command() {
        return CommandManager.literal("stepblock")
            .executes(ctx -> menu(ctx.getSource().getPlayerOrThrow()))
            .then(CommandManager.literal("add").then(CommandManager.argument("players", EntityArgumentType.players())
                .executes(ctx -> {
                    for (ServerPlayerEntity p : EntityArgumentType.getPlayers(ctx, "players")) LOBBY.add(p.getUuid());
                    ctx.getSource().sendFeedback(() -> Text.literal(LOBBY.size() + " player(s) added to Step Block"), true);
                    ServerPlayerEntity self = ctx.getSource().getPlayer();
                    if (self != null) menu(self);
                    return 1;
                })))
            .then(CommandManager.literal("remove").then(CommandManager.argument("players", EntityArgumentType.players())
                .executes(ctx -> {
                    for (ServerPlayerEntity p : EntityArgumentType.getPlayers(ctx, "players")) LOBBY.remove(p.getUuid());
                    ctx.getSource().sendFeedback(() -> Text.literal(LOBBY.size() + " player(s) in Step Block"), true);
                    return 1;
                })))
            .then(CommandManager.literal("start")
                .then(CommandManager.literal("letter").executes(ctx -> start(ctx.getSource(), false, 60))
                    .then(CommandManager.argument("cooldown", IntegerArgumentType.integer(5, 600))
                        .executes(ctx -> start(ctx.getSource(), false, IntegerArgumentType.getInteger(ctx, "cooldown")))))
                .then(CommandManager.literal("color").executes(ctx -> start(ctx.getSource(), true, 60))
                    .then(CommandManager.argument("cooldown", IntegerArgumentType.integer(5, 600))
                        .executes(ctx -> start(ctx.getSource(), true, IntegerArgumentType.getInteger(ctx, "cooldown"))))))
            .then(CommandManager.literal("stop").executes(ctx -> {
                if (game == null) {
                    ctx.getSource().sendError(Text.literal("No Step Block game is running."));
                    return 0;
                }
                finish(ctx.getSource().getServer());
                ctx.getSource().sendFeedback(() -> Text.literal("Step Block stopped"), true);
                return 1;
            }));
    }

    static int menu(ServerPlayerEntity p) {
        MinecraftServer server = p.getEntityWorld().getServer();
        StringBuilder data = new StringBuilder("step|");
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            data.append(other.getGameProfile().name()).append(':').append(LOBBY.contains(other.getUuid()) ? '1' : '0').append(',');
        }
        if (!Net.open(p, data.toString())) ChestMenu.step(p, false, 60);
        return 1;
    }

    static void pick(ServerPlayerEntity p, String mode, String cooldown, String names) {
        MinecraftServer server = p.getEntityWorld().getServer();
        LOBBY.clear();
        for (String name : names.split(",")) {
            ServerPlayerEntity other = server.getPlayerManager().getPlayer(name);
            if (other != null) LOBBY.add(other.getUuid());
        }
        int seconds = 60;
        try { seconds = Math.max(5, Math.min(600, Integer.parseInt(cooldown))); } catch (NumberFormatException ignored) {}
        start(p.getCommandSource(), mode.equals("color"), seconds);
    }

    private static int start(ServerCommandSource source, boolean color, int cooldown) {
        MinecraftServer server = source.getServer();
        if (game != null) {
            source.sendError(Text.literal("A game is already running. /smp stepblock stop"));
            return 0;
        }
        Game g = new Game();
        g.color = color;
        g.cooldown = cooldown;
        for (UUID id : LOBBY) {
            if (server.getPlayerManager().getPlayer(id) != null && !Duels.in(id)) g.players.add(id);
        }
        if (g.players.isEmpty()) {
            source.sendError(Text.literal("Add players first: /smp stepblock add @a"));
            return 0;
        }
        g.alive.addAll(g.players);
        g.bar = new ServerBossBar(Text.literal("Step Block: finding terrain..."), BossBar.Color.PURPLE, BossBar.Style.PROGRESS);
        for (UUID id : g.players) g.bar.addPlayer(server.getPlayerManager().getPlayer(id));
        game = g;
        source.sendFeedback(() -> Text.literal("Step Block is starting with " + g.players.size() + " player(s)"), true);
        return 1;
    }

    // ------------------------------------------------------------------ events
    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(StepBlock::tick);
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity p) || game == null || !game.alive.contains(p.getUuid())) return true;
            if (ScriptedSmp.hasTotem(p)) return true;
            p.setHealth(p.getMaxHealth());
            eliminate(p);
            return false;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            if (game == null || !game.players.contains(p.getUuid())) return;
            game.alive.remove(p.getUuid());
            game.bar.removePlayer(p);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            if ((game == null || !game.players.contains(p.getUuid()) || !game.alive.contains(p.getUuid()))) sendHome(p);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            game = null;
            restoreFromDisk(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (game != null) finish(server);
        });
    }

    // ------------------------------------------------------------------ game loop
    private static void tick(MinecraftServer server) {
        Game g = game;
        if (g == null) return;
        try {
            step(server, g);
        } catch (Throwable t) {
            t.printStackTrace();
            finish(server);
            server.getPlayerManager().broadcast(Text.literal("Step Block stopped because of an error. The terrain is back.")
                .formatted(Formatting.RED), false);
        }
    }

    private static void step(MinecraftServer server, Game g) {
        ServerWorld w = server.getOverworld();
        if (g.phase == Phase.FINDING) {
            find(server, w, g);
            return;
        }
        g.ticks--;
        if (g.phase != Phase.OVER) {
            for (ServerPlayerEntity p : online(server, g.alive)) {
                p.getHungerManager().setFoodLevel(20);
                if (p.getEntityWorld() != w) land(w, g, p); // no hiding in the nether
                else if (g.phase == Phase.GONE && p.getY() < w.getBottomY() - 6) eliminate(p); // into the void
            }
            if (g.alive.size() == 0 || g.players.size() > 1 && g.alive.size() == 1) {
                restore(w, g);
                win(server, g);
                return;
            }
        }
        switch (g.phase) {
            case PREP -> {
                int seconds = (g.ticks + 19) / 20;
                g.bar.setName(Text.literal("Round " + (g.round + 1) + " in " + seconds + "s  -  " + g.alive.size() + " left"));
                g.bar.setPercent(Math.max(0, Math.min(1, g.ticks / (g.cooldown * 20f))));
                if (g.ticks <= 0) roll(server, w, g);
            }
            case ROLL -> {
                g.bar.setPercent(Math.max(0, g.ticks / (float) ROLL_TICKS));
                int every = g.ticks > 40 ? 2 : g.ticks > 20 ? 4 : 7;
                if (g.ticks > 0 && g.ticks % every == 0) spin(server, g);
                if (g.ticks <= 0) call(server, w, g);
            }
            case CALL -> {
                g.bar.setPercent(Math.max(0, g.ticks / (float) CALL_TICKS));
                if (g.ticks > 0 && g.ticks % 20 == 0) {
                    int seconds = g.ticks / 20;
                    for (ServerPlayerEntity p : online(server, g.players)) {
                        sound(p, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 2.0f - seconds * 0.12f);
                        sound(p, SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 1.0f);
                        if (seconds <= 3) {
                            sound(p, SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.2f);
                            sound(p, SoundEvents.BLOCK_BELL_USE, 1.6f - seconds * 0.2f);
                            title(p, "" + seconds, rule(g), seconds == 1 ? Formatting.RED : Formatting.YELLOW);
                        }
                        bar(p, seconds + "...  " + rule(g), seconds <= 3 ? Formatting.RED : Formatting.YELLOW);
                    }
                }
                if (g.ticks <= 0) vanish(server, w, g);
            }
            case GONE -> {
                g.bar.setPercent(Math.max(0, g.ticks / (float) GONE_TICKS));
                if (g.ticks > 0 && g.ticks % 20 == 0) {
                    for (ServerPlayerEntity p : online(server, g.players)) {
                        sound(p, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.0f + (GONE_TICKS - g.ticks) / 200f);
                        bar(p, "Blocks return in " + g.ticks / 20, Formatting.AQUA);
                    }
                }
                if (g.ticks % 5 == 0) clearDrops(w, g);
                if (g.ticks <= 0) comeBack(server, w, g);
            }
            case OVER -> {
                if (g.ticks % 10 == 0 && g.ticks > 0) {
                    for (ServerPlayerEntity p : online(server, g.alive)) {
                        w.spawnParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 2.5, p.getZ(), 60, 1.2, 1.0, 1.2, 0.15);
                        w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 30, 0.6, 0.8, 0.6, 0.4);
                        sound(p, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 0.8f + RNG.nextFloat() * 0.4f);
                    }
                }
                if (g.ticks <= 0) finish(server);
            }
            default -> { }
        }
    }

    /** Tries one random place per tick until it finds dry land. */
    private static void find(MinecraftServer server, ServerWorld w, Game g) {
        int x = RNG.nextInt(RANGE * 2 - SIZE) - RANGE;
        int z = RNG.nextInt(RANGE * 2 - SIZE) - RANGE;
        g.tries++;
        // never near a place we've already played
        if (g.tries < 150 && used(x, z)) return;
        boolean dry = true;
        int[][] points = {{15, 15}, {0, 0}, {29, 0}, {0, 29}, {29, 29}};
        for (int[] point : points) {
            var biome = w.getBiome(new BlockPos(x + point[0], 70, z + point[1]));
            if (biome.isIn(BiomeTags.IS_OCEAN) || biome.isIn(BiomeTags.IS_DEEP_OCEAN) || biome.isIn(BiomeTags.IS_RIVER)) {
                dry = false;
                break;
            }
        }
        if (dry) {
            for (int cx = x >> 4; cx <= (x + SIZE - 1) >> 4; cx++) {
                for (int cz = z >> 4; cz <= (z + SIZE - 1) >> 4; cz++) w.getChunk(cx, cz);
            }
            int wet = 0;
            for (int[] point : points) {
                int y = w.getTopY(Heightmap.Type.WORLD_SURFACE, x + point[0], z + point[1]);
                if (!w.getFluidState(new BlockPos(x + point[0], y - 1, z + point[1])).isEmpty()) wet++;
            }
            dry = wet == 0 || g.tries > 40;
        }
        if (!dry && g.tries < 200) return;

        g.x0 = x;
        g.z0 = z;
        remember(x, z);
        g.low = Integer.MAX_VALUE;
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz = 0; dz < SIZE; dz++) {
                w.getChunk((x + dx) >> 4, (z + dz) >> 4);
                g.low = Math.min(g.low, w.getTopY(Heightmap.Type.OCEAN_FLOOR, x + dx, z + dz));
            }
        }
        Map<UUID, NbtCompound> homes = readHomes();
        for (ServerPlayerEntity p : online(server, g.players)) {
            if (Practice.SESSIONS.containsKey(p.getUuid())) Practice.end(p);
            if (!homes.containsKey(p.getUuid())) homes.put(p.getUuid(), home(p));
        }
        writeHomes(homes);
        for (ServerPlayerEntity p : online(server, g.players)) {
            p.stopRiding();
            p.changeGameMode(GameMode.SURVIVAL);
            p.setHealth(p.getMaxHealth());
            land(w, g, p);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 4, false, false, false));
            title(p, "Step Block", "Get your blocks ready!", Formatting.LIGHT_PURPLE);
            sound(p, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f);
        }
        g.phase = Phase.PREP;
        g.ticks = g.cooldown * 20;
    }

    private static final UUID PLACES = new UUID(0, 1);

    private static boolean used(int x, int z) {
        int[] old = Practice.readData("places", PLACES).getIntArray("list").orElse(new int[0]);
        for (int i = 0; i + 1 < old.length; i += 2) if (Math.hypot(x - old[i], z - old[i + 1]) < 8000) return true;
        return false;
    }

    private static void remember(int x, int z) {
        var data = Practice.readData("places", PLACES);
        int[] old = data.getIntArray("list").orElse(new int[0]);
        int keep = Math.min(old.length, 78);
        int[] now = new int[keep + 2];
        System.arraycopy(old, old.length - keep, now, 0, keep);
        now[keep] = x;
        now[keep + 1] = z;
        data.putIntArray("list", now);
        Practice.writeData("places", PLACES, data);
    }

    /** Puts a player on top of a random column inside the area. */
    private static void land(ServerWorld w, Game g, ServerPlayerEntity p) {
        int x = g.x0 + 3 + RNG.nextInt(SIZE - 6), z = g.z0 + 3 + RNG.nextInt(SIZE - 6);
        int y = w.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
        p.setVelocity(Vec3d.ZERO);
        p.teleport(w, x + 0.5, y, z + 0.5, Set.of(), p.getYaw(), 10, true);
        p.fallDistance = 0;
    }

    private static String rule(Game g) {
        return g.color ? "Stand on " + g.pick.toUpperCase() + "!" : "Stand on a block that starts with " + g.pick.toUpperCase() + "!";
    }

    /** Picks a letter or colour that somebody could actually stand on. */
    private static String choose(MinecraftServer server, ServerWorld w, Game g) {
        Set<String> options = new TreeSet<>();
        Set<Block> around = new java.util.HashSet<>();
        for (ServerPlayerEntity p : online(server, g.alive)) {
            for (int dx = -REACH; dx <= REACH; dx += 2) {
                for (int dz = -REACH; dz <= REACH; dz += 2) {
                    int x = p.getBlockX() + dx, z = p.getBlockZ() + dz;
                    int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
                    for (int y = top - 1; y > top - 8; y--) {
                        BlockState state = w.getBlockState(new BlockPos(x, y, z));
                        if (!state.isAir() && state.getFluidState().isEmpty()) around.add(state.getBlock());
                    }
                }
            }
        }
        for (Block block : around) {
            String id = Registries.BLOCK.getId(block).getPath();
            if (g.color) {
                for (var color : COLORS.entrySet()) {
                    for (String word : id.split("_")) if (List.of(color.getValue()).contains(word)) options.add(color.getKey());
                }
            } else {
                for (String word : id.split("_")) options.add(word.substring(0, 1));
            }
        }
        if (options.size() > 1) options.remove(g.pick); // not the same one twice in a row
        if (options.isEmpty()) return g.color ? "brown" : "d";
        return new ArrayList<>(options).get(RNG.nextInt(options.size()));
    }

    private static void roll(MinecraftServer server, ServerWorld w, Game g) {
        g.round++;
        g.pick = choose(server, w, g);
        g.phase = Phase.ROLL;
        for (ServerPlayerEntity p : online(server, g.alive)) p.changeGameMode(GameMode.ADVENTURE); // no last-second blocks
        g.ticks = ROLL_TICKS;
        g.bar.setName(Text.literal("Rolling..."));
        for (ServerPlayerEntity p : online(server, g.players)) sound(p, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.6f);
    }

    /** one frame of the slot machine */
    private static void spin(MinecraftServer server, Game g) {
        List<String> all = new ArrayList<>();
        if (g.color) all.addAll(COLORS.keySet());
        else for (char c = 'a'; c <= 'z'; c++) all.add("" + c);
        int i = RNG.nextInt(all.size());
        String before = all.get((i + all.size() - 1) % all.size()).toUpperCase(), now = all.get(i).toUpperCase(),
            after = all.get((i + 1) % all.size()).toUpperCase();
        Formatting shine = g.color ? tint(all.get(i))
            : new Formatting[]{Formatting.GOLD, Formatting.AQUA, Formatting.LIGHT_PURPLE, Formatting.GREEN}[g.ticks / 2 % 4];
        for (ServerPlayerEntity p : online(server, g.players)) {
            flash(p, ">  " + now + "  <", before + "   " + after, shine);
            sound(p, SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 0.7f + (ROLL_TICKS - g.ticks) / 60f);
        }
    }

    private static Formatting tint(String color) {
        return switch (color) {
            case "black" -> Formatting.DARK_GRAY;
            case "white" -> Formatting.WHITE;
            case "green" -> Formatting.GREEN;
            case "gray" -> Formatting.GRAY;
            case "red" -> Formatting.RED;
            case "yellow" -> Formatting.YELLOW;
            case "blue" -> Formatting.BLUE;
            default -> Formatting.GOLD;
        };
    }

    private static void call(MinecraftServer server, ServerWorld w, Game g) {
        g.phase = Phase.CALL;
        g.ticks = CALL_TICKS;
        g.bar.setName(Text.literal(rule(g)));
        String big = g.color ? g.pick.toUpperCase() + "!" : "Letter " + g.pick.toUpperCase();
        for (ServerPlayerEntity p : online(server, g.players)) {
            title(p, big, rule(g), g.color ? tint(g.pick) : Formatting.GOLD);
            sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4f);
            sound(p, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.0f);
            sound(p, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 2.0f);
        }
    }

    private static void vanish(MinecraftServer server, ServerWorld w, Game g) {
        g.phase = Phase.GONE;
        g.ticks = GONE_TICKS;
        g.removed.clear();
        g.tops.clear();
        g.area = null;
        Set<net.minecraft.world.chunk.WorldChunk> touched = new java.util.HashSet<>();
        for (ServerPlayerEntity p : online(server, g.alive)) {
            p.changeGameMode(GameMode.SURVIVAL); // clutching is allowed now
            int px = p.getBlockX(), pz = p.getBlockZ();
            Box around = new Box(px - REACH, w.getBottomY(), pz - REACH, px + REACH + 1, w.getTopYInclusive(), pz + REACH + 1);
            g.area = g.area == null ? around : g.area.union(around);
            for (int x = px - REACH; x <= px + REACH; x++) {
                for (int z = pz - REACH; z <= pz + REACH; z++) {
                    long column = BlockPos.asLong(x, 0, z);
                    if (g.tops.containsKey(column)) continue;
                    g.tops.put(column, Math.min(w.getTopY(Heightmap.Type.OCEAN_FLOOR, x, z), p.getBlockY()));
                    var chunk = w.getChunk(x >> 4, z >> 4);
                    touched.add(chunk);
                    var sections = chunk.getSectionArray();
                    for (int i = 0; i < sections.length; i++) {
                        if (sections[i].isEmpty()) continue;
                        int base = w.getBottomY() + i * 16;
                        for (int ly = 0; ly < 16; ly++) {
                            BlockState state = sections[i].getBlockState(x & 15, ly, z & 15);
                            // plants stay floating so people can clutch on them
                            if (state.isAir() || state.getBlock() instanceof PlantBlock || matches(g, state)) continue;
                            BlockPos at = new BlockPos(x, base + ly, z);
                            NbtCompound data = null;
                            if (state.hasBlockEntity()) {
                                BlockEntity entity = w.getBlockEntity(at);
                                if (entity != null) data = entity.createNbtWithIdentifyingData(w.getRegistryManager());
                            }
                            g.removed.put(at, new Removed(state, data));
                        }
                    }
                }
            }
        }
        writeSnapshot(server, g); // on disk first
        g.removed.forEach((at, old) -> {
            if (old.state().hasBlockEntity()) {
                // empty containers first so nothing spills out
                if (w.getBlockEntity(at) instanceof Inventory inventory) inventory.clear();
                w.setBlockState(at, Blocks.AIR.getDefaultState(), FLAGS);
            } else raw(w, at, Blocks.AIR.getDefaultState());
        });
        resend(w, touched);
        for (ServerPlayerEntity p : online(server, g.players)) {
            title(p, "GONE!", rule(g), Formatting.RED);
            sound(p, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.9f);
            sound(p, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.4f);
        }
    }

    private static void comeBack(MinecraftServer server, ServerWorld w, Game g) {
        // anyone who fell into the pit and isn't on a safe block is out
        for (ServerPlayerEntity p : online(server, g.alive)) {
            BlockPos below = BlockPos.ofFloored(p.getX(), p.getY() - 0.2, p.getZ());
            BlockState under = w.getBlockState(below);
            boolean safe = !under.isAir() && matches(g, under);
            Integer top = g.tops.get(BlockPos.asLong(p.getBlockX(), 0, p.getBlockZ()));
            if (top != null && p.getY() < top - 6 && !safe) eliminate(p);
        }
        restore(w, g);
        for (ServerPlayerEntity p : online(server, g.alive)) {
            // don't leave anyone stuck inside the returning ground
            double y = p.getY();
            while (!w.isSpaceEmpty(p, p.getBoundingBox().offset(0, y - p.getY(), 0)) && y < p.getY() + 80) y += 1;
            if (y != p.getY()) p.teleport(w, p.getX(), y, p.getZ(), Set.of(), p.getYaw(), p.getPitch(), true);
            p.fallDistance = 0;
            sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f);
            sound(p, SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.8f);
            title(p, "Safe!", "Next round soon", Formatting.GREEN);
        }
        g.phase = Phase.PREP;
        g.ticks = g.cooldown * 20;
    }

    /** straight into the chunk: hundreds of thousands of blocks would freeze the server any other way */
    private static void raw(ServerWorld w, BlockPos at, BlockState state) {
        var chunk = w.getChunk(at.getX() >> 4, at.getZ() >> 4);
        chunk.getSectionArray()[(at.getY() - w.getBottomY()) >> 4].setBlockState(at.getX() & 15, at.getY() & 15, at.getZ() & 15, state);
    }

    private static void resend(ServerWorld w, Set<net.minecraft.world.chunk.WorldChunk> chunks) {
        for (var chunk : chunks) {
            chunk.markNeedsSaving();
            var packet = new net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket(chunk, w.getLightingProvider(), null, null);
            for (ServerPlayerEntity p : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(w, chunk.getPos())) {
                p.networkHandler.sendPacket(packet);
            }
        }
    }

    private static void restore(ServerWorld w, Game g) {
        if (g.removed.isEmpty()) return;
        Set<net.minecraft.world.chunk.WorldChunk> touched = new java.util.HashSet<>();
        g.removed.forEach((pos, old) -> {
            touched.add(w.getChunk(pos.getX() >> 4, pos.getZ() >> 4));
            if (old.state().hasBlockEntity()) put(w, pos, old.state(), old.data());
            else raw(w, pos, old.state());
        });
        resend(w, touched);
        g.removed.clear();
        deleteSnapshot();
    }

    private static void put(ServerWorld w, BlockPos pos, BlockState state, NbtCompound data) {
        w.setBlockState(pos, state, FLAGS);
        if (data == null) return;
        BlockEntity entity = w.getBlockEntity(pos);
        if (entity == null) return;
        entity.read(NbtReadView.create(ErrorReporter.EMPTY, w.getRegistryManager(), data));
        entity.markDirty();
    }

    private static void clearDrops(ServerWorld w, Game g) {
        if (g.area == null) return;
        Box box = g.area;
        // only the loose bits left by plants and the like that lost their support
        for (ItemEntity item : w.getEntitiesByClass(ItemEntity.class, box, e -> e.getItemAge() < 100 && e.getOwner() == null)) item.discard();
    }

    // ------------------------------------------------------------------ endings
    private static void eliminate(ServerPlayerEntity p) {
        Game g = game;
        if (g == null || !g.alive.remove(p.getUuid())) return;
        MinecraftServer server = p.getEntityWorld().getServer();
        p.changeGameMode(GameMode.SPECTATOR);
        p.extinguish();
        p.fallDistance = 0;
        p.setVelocity(Vec3d.ZERO);
        ServerWorld w = server.getOverworld();
        p.teleport(w, p.getX(), Math.min(w.getTopYInclusive(), Math.max(p.getY(), 70) + 20), p.getZ(), Set.of(), p.getYaw(), 60, true);
        for (ServerPlayerEntity other : online(server, g.players)) {
            other.sendMessage(Text.literal(p.getGameProfile().name() + " is out! " + g.alive.size() + " left").formatted(Formatting.RED), false);
            sound(other, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.6f);
        }
    }

    private static void win(MinecraftServer server, Game g) {
        g.phase = Phase.OVER;
        g.ticks = 8 * 20;
        String winner = null;
        for (ServerPlayerEntity p : online(server, g.alive)) winner = p.getGameProfile().name();
        String big = winner == null ? "Nobody wins!" : winner + " wins!";
        String small = g.players.size() > 1 ? "Last one standing" : "You reached round " + g.round;
        if (g.players.size() == 1) big = "Game over";
        g.bar.setName(Text.literal(big));
        g.bar.setPercent(1);
        for (ServerPlayerEntity p : online(server, g.players)) {
            title(p, big, small, Formatting.GOLD);
            sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        }
    }

    /** Terrain back, borders back, everyone home. */
    private static void finish(MinecraftServer server) {
        Game g = game;
        if (g == null) return;
        game = null;
        ServerWorld w = server.getOverworld();
        restore(w, g);
        g.bar.clearPlayers();
        for (ServerPlayerEntity p : online(server, g.players)) {
            sendHome(p);
        }
    }

    // ------------------------------------------------------------------ where players came from
    private static NbtCompound home(ServerPlayerEntity p) {
        NbtCompound c = new NbtCompound();
        c.putDouble("x", p.getX());
        c.putDouble("y", p.getY());
        c.putDouble("z", p.getZ());
        c.putString("dim", p.getEntityWorld().getRegistryKey().getValue().toString());
        c.putString("gamemode", p.interactionManager.getGameMode().name());
        return c;
    }

    private static void sendHome(ServerPlayerEntity p) {
        Map<UUID, NbtCompound> homes = readHomes();
        NbtCompound c = homes.remove(p.getUuid());
        if (c == null) return;
        MinecraftServer server = p.getEntityWorld().getServer();
        ServerWorld w = server.getOverworld();
        for (ServerWorld other : server.getWorlds()) {
            if (other.getRegistryKey().getValue().toString().equals(c.getString("dim", ""))) w = other;
        }
        p.setVelocity(Vec3d.ZERO);
        p.fallDistance = 0;
        p.teleport(w, c.getDouble("x", 0), c.getDouble("y", 100), c.getDouble("z", 0), Set.of(), p.getYaw(), p.getPitch(), true);
        p.changeGameMode(GameMode.valueOf(c.getString("gamemode", "SURVIVAL")));
        p.setHealth(p.getMaxHealth());
        writeHomes(homes);
    }

    private static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-stepblock"); }

    private static Map<UUID, NbtCompound> readHomes() {
        Map<UUID, NbtCompound> out = new HashMap<>();
        try {
            Path file = dir().resolve("homes.dat");
            if (!Files.exists(file)) return out;
            NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
            for (String key : root.getKeys()) out.put(UUID.fromString(key), root.getCompoundOrEmpty(key));
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    private static void writeHomes(Map<UUID, NbtCompound> homes) {
        try {
            Files.createDirectories(dir());
            NbtCompound root = new NbtCompound();
            homes.forEach((id, c) -> root.put(id.toString(), c));
            NbtIo.writeCompressed(root, dir().resolve("homes.dat"));
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ------------------------------------------------------------------ crash safety
    private static void writeSnapshot(MinecraftServer server, Game g) {
        try {
            Files.createDirectories(dir());
            RegistryOps<NbtElement> ops = server.getRegistryManager().getOps(NbtOps.INSTANCE);
            Map<BlockState, Integer> palette = new HashMap<>();
            NbtList states = new NbtList();
            long[] positions = new long[g.removed.size()];
            int[] indexes = new int[g.removed.size()];
            NbtList entities = new NbtList();
            int i = 0;
            for (var e : g.removed.entrySet()) {
                BlockState state = e.getValue().state();
                Integer index = palette.get(state);
                if (index == null) {
                    index = states.size();
                    palette.put(state, index);
                    states.add(BlockState.CODEC.encodeStart(ops, state).getOrThrow());
                }
                positions[i] = e.getKey().asLong();
                indexes[i++] = index;
                if (e.getValue().data() != null) {
                    NbtCompound entry = new NbtCompound();
                    entry.putLong("pos", e.getKey().asLong());
                    entry.put("data", e.getValue().data());
                    entities.add(entry);
                }
            }
            NbtCompound root = new NbtCompound();
            root.put("palette", states);
            root.putLongArray("positions", positions);
            root.putIntArray("indexes", indexes);
            root.put("entities", entities);
            NbtIo.writeCompressed(root, dir().resolve("snapshot.dat"));
        } catch (Exception e) {
            // no backup, no deleting
            throw new IllegalStateException("couldn't back up the terrain", e);
        }
    }

    private static void deleteSnapshot() {
        try { Files.deleteIfExists(dir().resolve("snapshot.dat")); } catch (Exception e) { e.printStackTrace(); }
    }

    private static void restoreFromDisk(MinecraftServer server) {
        Path file = dir().resolve("snapshot.dat");
        if (!Files.exists(file)) return;
        try {
            ServerWorld w = server.getOverworld();
            RegistryOps<NbtElement> ops = server.getRegistryManager().getOps(NbtOps.INSTANCE);
            NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
            List<BlockState> palette = new ArrayList<>();
            for (NbtElement el : root.getListOrEmpty("palette")) palette.add(BlockState.CODEC.parse(ops, el).getOrThrow());
            long[] positions = root.getLongArray("positions").orElseThrow();
            int[] indexes = root.getIntArray("indexes").orElseThrow();
            Map<Long, NbtCompound> data = new HashMap<>();
            for (NbtElement el : root.getListOrEmpty("entities")) {
                NbtCompound entry = (NbtCompound) el;
                data.put(entry.getLong("pos", 0), entry.getCompoundOrEmpty("data"));
            }
            for (int i = 0; i < positions.length; i++) {
                put(w, BlockPos.fromLong(positions[i]), palette.get(indexes[i]), data.get(positions[i]));
            }
            deleteSnapshot();
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ------------------------------------------------------------------ feedback
    private static List<ServerPlayerEntity> online(MinecraftServer server, Set<UUID> ids) {
        List<ServerPlayerEntity> out = new ArrayList<>();
        for (UUID id : ids) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    private static void title(ServerPlayerEntity p, String big, String small, Formatting color) {
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 60, 10));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(small).formatted(Formatting.WHITE)));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(big).formatted(color, Formatting.BOLD)));
    }

    private static void flash(ServerPlayerEntity p, String big, String small, Formatting color) {
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(0, 15, 0));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(small).formatted(Formatting.DARK_GRAY)));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(big).formatted(color, Formatting.BOLD)));
    }

    private static void bar(ServerPlayerEntity p, String text, Formatting color) {
        p.sendMessage(Text.literal(text).formatted(color), true);
    }

    private static void sound(ServerPlayerEntity p, SoundEvent sound, float pitch) {
        p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundCategory.PLAYERS, 1.0f, pitch);
    }
}
