package com.scriptedsmp;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the practice maps. Every block placed is remembered in the session, so the map can be
 * repaired between rounds and removed completely afterwards.
 */
final class Arenas {

    /** floor, second floor colour, trim, light, pillar */
    record Theme(Block floor, Block alt, Block trim, Block light, Block pillar) {}

    static Theme theme(Practice.Mode m) {
        return switch (m) {
            case STUNSLAM -> new Theme(Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.GOLD_BLOCK, Blocks.SEA_LANTERN, Blocks.QUARTZ_PILLAR);
            case SWORD -> new Theme(Blocks.CHERRY_PLANKS, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.OCHRE_FROGLIGHT, Blocks.STRIPPED_DARK_OAK_LOG);
            case STUNWEB -> new Theme(Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.CRYING_OBSIDIAN, Blocks.PEARLESCENT_FROGLIGHT, Blocks.POLISHED_BASALT);
            case DIVEBOMB -> new Theme(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.WAXED_COPPER_BLOCK, Blocks.SEA_LANTERN, Blocks.DARK_PRISMARINE);
            case LUNGERACE -> new Theme(Blocks.SMOOTH_QUARTZ, Blocks.WHITE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.SEA_LANTERN, Blocks.QUARTZ_PILLAR);
            case LUNGEMACE -> new Theme(Blocks.SMOOTH_QUARTZ, Blocks.WHITE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.PEARLESCENT_FROGLIGHT, Blocks.PURPUR_PILLAR);
            case SMP -> new Theme(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.DARK_OAK_PLANKS, Blocks.OCHRE_FROGLIGHT, Blocks.STRIPPED_DARK_OAK_LOG);
            case AXE -> new Theme(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.DEEPSLATE_BRICKS, Blocks.SHROOMLIGHT, Blocks.SPRUCE_LOG);
            case SWORDPVP, NETHPOT, POTPVP, SPEARPVP, MACEPVP, ELYPVP, CRYSTALPVP, CREEPER, TRIDENT, MOLE, KIT -> new Theme(Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS, Blocks.SEA_LANTERN, Blocks.STONE_BRICKS);
            case UHC -> new Theme(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.OCHRE_FROGLIGHT, Blocks.OAK_LOG);
            case CARTPVP, CART -> new Theme(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.IRON_BLOCK, Blocks.SHROOMLIGHT, Blocks.CHISELED_STONE_BRICKS);
            case CRYSTAL -> new Theme(Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.PURPUR_BLOCK, Blocks.PEARLESCENT_FROGLIGHT, Blocks.PURPUR_PILLAR);
            case ANCHOR -> new Theme(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.SHROOMLIGHT, Blocks.POLISHED_BASALT);
            case BOW -> new Theme(Blocks.MOSS_BLOCK, Blocks.GREEN_TERRACOTTA, Blocks.STRIPPED_OAK_LOG, Blocks.OCHRE_FROGLIGHT, Blocks.OAK_LOG);
            case SUMO, BOXING -> new Theme(Blocks.SMOOTH_QUARTZ, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.SEA_LANTERN, Blocks.QUARTZ_PILLAR);
            case DEFUSE -> new Theme(Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS, Blocks.SEA_LANTERN, Blocks.STONE_BRICKS);
            case RUSH -> new Theme(Blocks.CHERRY_PLANKS, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.OCHRE_FROGLIGHT, Blocks.STRIPPED_DARK_OAK_LOG);
            case MLG -> new Theme(Blocks.SMOOTH_STONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.SEA_LANTERN, Blocks.STONE_BRICKS);
        };
    }

    static int platformRadius(Practice.Mode m) {
        return m.flat() ? 20 : m == Practice.Mode.BOW ? 15 : 13;
    }

    static void set(ServerWorld w, BlockPos pos, BlockState state) {
        w.setBlockState(pos, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    private static void put(ServerWorld w, Practice.Session s, BlockPos pos, Block block) {
        BlockState state = block.getDefaultState();
        s.built.put(pos.toImmutable(), state);
        set(w, pos, state);
    }

    /** shape: 0 square, 1 long, 2 cut corners, 3 notched; style picks the scenery */
    record Flat(Block floor, Block alt, Block under, Block wall, int hx, int hz, int shape, String style) {}

    static Flat flat(String map) {
        return switch (map) {
            case "meadow" -> new Flat(Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.OAK_LOG, 20, 20, 3, "trees");
            case "desert" -> new Flat(Blocks.SAND, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, 18, 24, 1, "ruins");
            case "quarry" -> new Flat(Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.COBBLESTONE, 20, 20, 0, "tiers");
            case "village" -> new Flat(Blocks.GRASS_BLOCK, Blocks.DIRT_PATH, Blocks.DIRT, Blocks.SPRUCE_LOG, 24, 24, 0, "huts");
            case "river" -> new Flat(Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.MOSSY_STONE_BRICKS, 18, 26, 1, "river");
            case "colosseum" -> new Flat(Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE, Blocks.STONE, Blocks.STONE_BRICKS, 22, 22, 2, "pillars");
            case "temple" -> new Flat(Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_BRICKS, Blocks.QUARTZ_BLOCK, Blocks.CHISELED_QUARTZ_BLOCK, 20, 20, 2, "temple");
            case "nether" -> new Flat(Blocks.NETHERRACK, Blocks.BLACKSTONE, Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS, 22, 22, 3, "nether");
            case "end" -> new Flat(Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.PURPUR_PILLAR, 22, 22, 2, "spikes");
            case "cherry" -> new Flat(Blocks.GRASS_BLOCK, Blocks.PINK_TERRACOTTA, Blocks.DIRT, Blocks.CHERRY_LOG, 20, 20, 0, "cherry");
            case "snowfield" -> new Flat(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.DIRT, Blocks.BLUE_ICE, 22, 22, 3, "igloos");
            case "mushroom" -> new Flat(Blocks.MYCELIUM, Blocks.PODZOL, Blocks.DIRT, Blocks.MUSHROOM_STEM, 20, 20, 3, "mushrooms");
            case "mesa" -> new Flat(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.RED_SANDSTONE, Blocks.ORANGE_TERRACOTTA, 24, 18, 1, "tiers");
            case "harbor" -> new Flat(Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.DARK_OAK_LOG, 18, 24, 1, "crates");
            case "skyfield" -> new Flat(Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.STONE_BRICKS, 56, 56, 2, "towers");
            default -> null;
        };
    }

    /** thick ground that breaks: top block, filling, half width, depth */
    record Field(Block top, Block fill, int half, int depth) {}

    static Field field(String map) {
        return switch (map) {
            case "cartfield" -> new Field(Blocks.SAND, Blocks.SAND, 32, 8);
            case "molefield" -> new Field(Blocks.STONE, Blocks.STONE, 24, 3);
            case "crystalfield" -> new Field(Blocks.GRASS_BLOCK, Blocks.DIRT, 24, 16);
            default -> null;
        };
    }

    static String pick(Practice.Mode m, String wanted, boolean random, String last) {
        List<String> options = new ArrayList<>(List.of(Catalog.maps(m.id)));
        if (options.contains(wanted)) return wanted;
        if (!random) return options.contains("classic") ? "classic" : options.get(0);
        if (options.size() > 1) options.remove(last);
        return options.get(Practice.RNG.nextInt(options.size()));
    }

    static int halfSize(Practice.Mode m, String map) {
        if (map.equals("sumo")) return 7;
        Field d = field(map);
        if (d != null) return d.half;
        Flat f = flat(map);
        return f == null ? platformRadius(m) : Math.max(f.hx, f.hz);
    }

    /** the barrier ring and lid: high enough that nothing in a fight reaches it by accident */
    static int ceiling(String map) { return map.equals("skyfield") ? 80 : 46; }

    /** how far either side of the middle the two cave pockets sit */
    static final int CAVE_SPAWN = 8;

    private static void field(ServerWorld w, Practice.Session s, Field f) {
        int h = f.half, roof = ceiling(s.map);
        boolean cave = s.map.equals("molefield"), sand = s.map.equals("cartfield");
        for (int dx = -h - 1; dx <= h + 1; dx++) {
            for (int dz = -h - 1; dz <= h + 1; dz++) {
                BlockPos pos = s.center.add(dx, 0, dz);
                int x = pos.getX(), y0 = pos.getY(), z = pos.getZ();
                boolean wall = Math.abs(dx) > h || Math.abs(dz) > h;
                shell(w, s, x, y0 - f.depth - 1, z, Blocks.BEDROCK);
                if (wall) {
                    int along = Math.abs(dx) > h ? dz : dx;
                    boolean post = Math.floorMod(along, 8) == 0;
                    for (int y = -f.depth; y <= roof; y++) {
                        Block block = y <= 0 ? Blocks.BEDROCK : Blocks.BARRIER;
                        if (!cave && y > 0 && y <= (post ? 6 : 3)) {
                            block = post ? (y == 6 ? Blocks.SEA_LANTERN : sand ? Blocks.CHISELED_SANDSTONE : Blocks.CHISELED_STONE_BRICKS)
                                : y == 3 ? (sand ? Blocks.SMOOTH_SANDSTONE : Blocks.MOSSY_STONE_BRICKS)
                                : sand ? (noise(along, y, 4) == 0 ? Blocks.SANDSTONE : Blocks.CUT_SANDSTONE)
                                : noise(along, y, 4) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
                        }
                        shell(w, s, x, y0 + y, z, block);
                    }
                    continue;
                }
                put(w, s, pos, f.top);
                s.floor.add(pos.toImmutable());
                for (int y = 1; y <= f.depth; y++) {
                    Block fill = f.fill;
                    if (cave) fill = rock(x, y0 - y, z);
                    // the top layers are repaired between rounds; the deep ones only go in once
                    if (y <= 6) put(w, s, pos.down(y), fill);
                    else shell(w, s, x, y0 - y, z, fill);
                }
                if (cave) {
                    int spawn = Math.min(Math.abs(dz - CAVE_SPAWN), Math.abs(dz + CAVE_SPAWN));
                    for (int y = 1; y <= 7; y++) {
                        if (Math.abs(dx) <= 1 && spawn <= 1 && y <= 3) continue; // the 3x3 rooms you start in
                        put(w, s, pos.up(y), rock(x, y0 + y, z));
                    }
                    shell(w, s, x, y0 + 8, z, Blocks.BEDROCK);
                } else shell(w, s, x, y0 + roof, z, Blocks.BARRIER);
            }
        }
    }

    private static Block rock(int x, int y, int z) {
        int blob = noise(Math.floorDiv(x + noise(y, z, 3), 4) * 7 + Math.floorDiv(y, 3), Math.floorDiv(z + noise(x, y, 3), 4), 14);
        if (noise(x * 13 + y, z, 60) == 0) return noise(x, z + y, 2) == 0 ? Blocks.COAL_ORE : Blocks.IRON_ORE;
        return blob < 2 ? Blocks.ANDESITE : blob == 2 ? Blocks.TUFF : blob == 3 ? Blocks.GRANITE : Blocks.STONE;
    }

    /** a rounded, wobbly outline, the same from both ends */
    private static boolean inside(Flat f, int dx, int dz) {
        double x = dx / (f.hx + 0.5), z = dz / (f.hz + 0.5);
        double power = f.shape == 2 ? 2.6 : f.shape == 1 ? 5 : 3.6;
        double r = Math.pow(Math.pow(Math.abs(x), power) + Math.pow(Math.abs(z), power), 1 / power);
        double a = Math.atan2(dz, dx), seed = f.style.hashCode() % 7;
        return r <= 0.98 + 0.05 * Math.sin(2 * a + seed) + 0.035 * Math.sin(4 * a + seed * 2) + 0.025 * Math.sin(8 * a);
    }

    /** what the cliffs round a map are made of */
    private static Block cliff(String style, int n) {
        Block[] b = switch (style) {
            case "ruins" -> new Block[]{Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE};
            case "nether" -> new Block[]{Blocks.BLACKSTONE, Blocks.BASALT, Blocks.NETHERRACK, Blocks.BLACKSTONE};
            case "spikes" -> new Block[]{Blocks.END_STONE, Blocks.END_STONE, Blocks.OBSIDIAN, Blocks.END_STONE_BRICKS};
            case "igloos" -> new Block[]{Blocks.STONE, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.STONE};
            case "temple" -> new Block[]{Blocks.QUARTZ_BRICKS, Blocks.CALCITE, Blocks.QUARTZ_BLOCK, Blocks.DIORITE};
            case "tiers" -> new Block[]{Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.TUFF};
            case "crates" -> new Block[]{Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.ANDESITE};
            default -> new Block[]{Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE, Blocks.STONE};
        };
        return b[n];
    }

    private static Block plant(String style, int n) {
        Block[] b = switch (style) {
            case "trees", "huts", "river" -> new Block[]{Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.FERN};
            case "cherry" -> new Block[]{Blocks.SHORT_GRASS, Blocks.PINK_PETALS, Blocks.PINK_PETALS, Blocks.PINK_TULIP};
            case "ruins" -> new Block[]{Blocks.DEAD_BUSH, Blocks.SHORT_DRY_GRASS};
            case "nether" -> new Block[]{Blocks.CRIMSON_ROOTS, Blocks.NETHER_SPROUTS};
            case "mushrooms" -> new Block[]{Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM, Blocks.FERN};
            case "igloos" -> new Block[]{Blocks.SNOW};
            default -> new Block[0];
        };
        return b.length == 0 ? null : b[n % b.length];
    }

    /** the land rising round the arena: stepped rock with a green top, trees and lamps here and there */
    private static void hills(ServerWorld w, Practice.Session s, Flat f) {
        int roof = ceiling(s.map), reach = 9;
        for (int dx = -f.hx - reach - 3; dx <= f.hx + reach + 3; dx++) {
            for (int dz = -f.hz - reach - 3; dz <= f.hz + reach + 3; dz++) {
                if (inside(f, dx, dz)) continue;
                int out = 0; // how far past the edge
                for (int d = 1; d <= reach && out == 0; d++) {
                    double shrink = 1.0 * d / Math.max(1, Math.hypot(dx, dz));
                    if (inside(f, (int) Math.round(dx * (1 - shrink)), (int) Math.round(dz * (1 - shrink)))) out = d;
                }
                if (out == 0) continue;
                BlockPos pos = s.center.add(dx, 0, dz);
                int x = pos.getX(), y0 = pos.getY(), z = pos.getZ();
                double bump = smooth(dx / 7.0, dz / 7.0) * 5; // rolling hills, not spikes
                int height = out == 1 ? 4 + (int) (bump / 3) : (int) Math.min(14, 3 + out * 0.9 + bump);
                if (out >= reach - 1) height -= (out - reach + 2) * 3; // falls away at the back
                for (int y = -2; y <= height; y++) {
                    // rock in layers, with the odd stray block
                    int band = noise((y + (int) (smooth(dx / 5.0, dz / 5.0) * 3)) / 2, 7, 4);
                    if (noise(dx + y * 5, dz - y * 3, 9) == 0) band = noise(dx, dz + y, 4);
                    shell(w, s, x, y0 + y, z, y == height && out > 1 ? f.floor : cliff(f.style, band));
                }
                if (out == 1) for (int y = height + 1; y <= roof; y++) shell(w, s, x, y0 + y, z, Blocks.BARRIER);
                else if (out >= 3 && out <= 6 && noise(dx * 3, dz * 7, 37) == 0) {
                    if (noise(dz, dx, 4) == 0) {
                        shell(w, s, x, y0 + height + 1, z, Blocks.COBBLESTONE_WALL);
                        shell(w, s, x, y0 + height + 2, z, Blocks.LANTERN);
                    } else peak(w, s, pos.up(height), f.style, 3 + noise(dx, dz, 4));
                }
            }
        }
    }

    /** noise that changes gently from one block to the next, 0 to 1 */
    private static double smooth(double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = noise(x0, z0, 1000), b = noise(x0 + 1, z0, 1000), c = noise(x0, z0 + 1, 1000), d = noise(x0 + 1, z0 + 1, 1000);
        return ((a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz) / 1000;
    }

    /** whatever stands on the hills: trees, or spikes of the local rock */
    private static void peak(ServerWorld w, Practice.Session s, BlockPos top, String style, int tall) {
        Block log = switch (style) {
            case "trees", "huts", "river" -> Blocks.OAK_LOG;
            case "cherry" -> Blocks.CHERRY_LOG;
            case "igloos" -> Blocks.SPRUCE_LOG;
            case "mushrooms" -> Blocks.MUSHROOM_STEM;
            default -> cliff(style, 1);
        };
        Block leaves = switch (style) {
            case "trees", "huts", "river" -> Blocks.OAK_LEAVES;
            case "cherry" -> Blocks.CHERRY_LEAVES;
            case "igloos" -> Blocks.SPRUCE_LEAVES;
            case "mushrooms" -> Blocks.RED_MUSHROOM_BLOCK;
            default -> null;
        };
        for (int y = 1; y <= tall; y++) shell(w, s, top.getX(), top.getY() + y, top.getZ(), log);
        if (leaves == null) return;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -1; y <= 1; y++) {
            if (Math.abs(x) + Math.abs(z) + Math.abs(y) > 3 || x == 0 && z == 0 && y < 1) continue;
            BlockPos p = top.add(x, tall + y, z);
            BlockState state = leaves.getDefaultState();
            if (state.contains(Properties.PERSISTENT)) state = state.with(Properties.PERSISTENT, true);
            BlockState leaf = state;
            s.shell.add(p);
            Work.add(() -> set(w, p, leaf));
        }
    }

    /** A fight floor with its own scenery, both halves equal, hills all round and an invisible cage with a lid. */
    private static void plain(ServerWorld w, Practice.Session s, Flat f) {
        int roof = ceiling(s.map);
        for (int dx = -f.hx - 2; dx <= f.hx + 2; dx++) {
            for (int dz = -f.hz - 2; dz <= f.hz + 2; dz++) {
                if (!inside(f, dx, dz)) continue;
                BlockPos pos = s.center.add(dx, 0, dz);
                int mx = dz < 0 || dz == 0 && dx < 0 ? -dx : dx, mz = Math.abs(dz);
                int patch = noise(Math.floorDiv(mx + noise(mz, mx, 3), 4), Math.floorDiv(mz + noise(mx, mz, 3), 4), 7);
                Block floor = patch == 0 ? f.alt : f.floor;
                // a worn ring in the middle and a ragged mix where the patches meet
                double middle = Math.hypot(dx, dz);
                if (middle > 3.4 && middle < 4.6 || patch == 1 && noise(mx, mz, 3) == 0) floor = f.alt;
                put(w, s, pos, floor);
                s.floor.add(pos.toImmutable());
                shell(w, s, pos.getX(), pos.getY() - 1, pos.getZ(), f.under);
                shell(w, s, pos.getX(), pos.getY() - 2, pos.getZ(), f.under);
                shell(w, s, pos.getX(), pos.getY() + roof, pos.getZ(), Blocks.BARRIER);
            }
        }
        hills(w, s, f);
        for (int side = -1; side <= 1; side += 2) scenery(w, s, f, side);
        for (BlockPos ground : new ArrayList<>(s.floor)) {
            int dx = ground.getX() - s.center.getX(), dz = ground.getZ() - s.center.getZ();
            if (Math.hypot(dx, dz) < 6 || ground.getY() != s.center.getY() || noise(dx * 11, dz * 5, 13) != 0) continue;
            Block here = s.built.get(ground).getBlock(), flower = plant(f.style, noise(dz, dx, 6));
            BlockPos up = ground.up();
            if (flower == null || s.built.containsKey(up)) continue;
            BlockState state = flower.getDefaultState();
            if ((here == f.floor || here == f.alt) && here != Blocks.WATER && state.canPlaceAt(w, up)) {
                s.built.put(up, state);
                set(w, up, state);
            }
        }
    }

    private static void box(ServerWorld w, Practice.Session s, int side, int x, int y, int z, Block block) {
        BlockPos pos = s.center.add(x * side, y, z * side);
        put(w, s, pos, block);
        s.floor.add(pos.toImmutable());
    }

    /** one half of the scenery; side -1 is the same thing turned around. The middle lane stays clear. */
    private static void scenery(ServerWorld w, Practice.Session s, Flat f, int side) {
        int hx = f.hx, hz = f.hz;
        switch (f.style) {
            case "trees", "cherry" -> {
                Block log = f.style.equals("cherry") ? Blocks.CHERRY_LOG : Blocks.OAK_LOG;
                Block leaves = f.style.equals("cherry") ? Blocks.CHERRY_LEAVES : Blocks.OAK_LEAVES;
                int[][] at = {{hx - 9, 3}, {7, hz - 6}, {-(hx - 8), 9}, {-4, hz - 3}};
                for (int i = 0; i < at.length; i++) tree(w, s, s.center.add(at[i][0] * side, 0, at[i][1] * side), log, leaves, 4 + i % 2);
                for (int x = -9; x <= -6; x++) box(w, s, side, x, 1, 4, log);
                boulder(w, s, s.center.add(10 * side, 0, 11 * side), Blocks.MOSSY_COBBLESTONE);
            }
            case "ruins" -> {
                for (int x = 6; x <= 13; x++) for (int y = 1; y <= 1 + noise(x, side + 3, 3); y++) box(w, s, side, x, y, 6, Blocks.CUT_SANDSTONE);
                for (int z = 10; z <= 16; z++) for (int y = 1; y <= 1 + noise(z, side + 9, 3); y++) box(w, s, side, -9, y, z, Blocks.SANDSTONE);
                for (int[] p : new int[][]{{12, 16}, {-12, 4}, {5, 19}, {-4, 13}}) {
                    for (int y = 1; y <= 3 + noise(p[0], p[1], 4); y++) box(w, s, side, p[0], y, p[1], Blocks.CHISELED_SANDSTONE);
                }
            }
            case "tiers" -> { // a stepped hill in two corners and crates of stone
                for (int layer = 1; layer <= 4; layer++) {
                    for (int x = hx - 10 + layer; x <= hx; x++) for (int z = hz - 10 + layer; z <= hz; z++) box(w, s, side, x, layer, z, f.alt);
                    for (int x = -hx; x <= -hx + 6 - layer; x++) for (int z = 0; z <= 6 - layer; z++) box(w, s, side, x, layer, z, f.under);
                }
                boulder(w, s, s.center.add(-8 * side, 0, 10 * side), Blocks.COBBLESTONE);
                boulder(w, s, s.center.add(9 * side, 0, 3 * side), f.alt);
            }
            case "huts" -> {
                hut(w, s, side, 8, 9, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS);
                hut(w, s, side, -16, 5, Blocks.COBBLESTONE, Blocks.DARK_OAK_PLANKS);
                for (int z = -hz + 1; z < hz; z++) if (side == 1) box(w, s, 1, 0, 0, z, Blocks.DIRT_PATH);
                for (int x = 6; x <= 14; x += 2) box(w, s, side, x, 1, 3, Blocks.OAK_FENCE);
                box(w, s, side, -6, 1, 16, Blocks.HAY_BLOCK); box(w, s, side, -7, 1, 16, Blocks.HAY_BLOCK); box(w, s, side, -6, 2, 16, Blocks.HAY_BLOCK);
                tree(w, s, s.center.add(17 * side, 0, 17 * side), Blocks.OAK_LOG, Blocks.OAK_LEAVES, 5);
            }
            case "river" -> {
                for (int x = -hx; x <= hx; x++) {
                    for (int z = 8; z <= 11; z++) {
                        boolean bridge = Math.abs(x) <= 2 || Math.abs(Math.abs(x) - 12) <= 1;
                        BlockPos pos = s.center.add(x * side, 0, z * side);
                        put(w, s, pos, bridge ? Blocks.SPRUCE_PLANKS : Blocks.WATER);
                        if (!bridge) s.floor.remove(pos);
                    }
                }
                for (int x : new int[]{-3, 3}) for (int z = 8; z <= 11; z++) box(w, s, side, x, 1, z, Blocks.SPRUCE_FENCE);
                tree(w, s, s.center.add(11 * side, 0, 18 * side), Blocks.OAK_LOG, Blocks.OAK_LEAVES, 5);
                tree(w, s, s.center.add(-9 * side, 0, 3 * side), Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 4);
                boulder(w, s, s.center.add(-8 * side, 0, 19 * side), Blocks.MOSSY_COBBLESTONE);
            }
            case "pillars" -> {
                for (int[] p : new int[][]{{9, 4}, {4, 13}, {-13, 9}, {15, 12}}) {
                    for (int y = 1; y <= 5; y++) box(w, s, side, p[0], y, p[1], Blocks.CHISELED_STONE_BRICKS);
                    for (int ax = -1; ax <= 1; ax++) for (int az = -1; az <= 1; az++) box(w, s, side, p[0] + ax, 6, p[1] + az, Blocks.STONE_BRICK_SLAB);
                }
                for (int x = -hx + 8; x <= hx - 8; x++) box(w, s, side, x, 1, hz - 3, Blocks.STONE_BRICKS);
            }
            case "temple" -> { // a raised walkway round a sunken-looking court
                for (int x = -hx + 6; x <= hx - 6; x++) {
                    box(w, s, side, x, 1, hz - 5, Blocks.QUARTZ_SLAB);
                    for (int z = hz - 4; z <= hz; z++) box(w, s, side, x, 1, z, Blocks.QUARTZ_BRICKS);
                    for (int z = hz - 2; z <= hz; z++) box(w, s, side, x, 2, z, Blocks.QUARTZ_BRICKS);
                }
                for (int x : new int[]{-12, -6, 6, 12}) {
                    for (int y = 3; y <= 7; y++) box(w, s, side, x, y, hz - 1, Blocks.QUARTZ_PILLAR);
                    box(w, s, side, x, 8, hz - 1, Blocks.GOLD_BLOCK);
                }
                for (int[] p : new int[][]{{10, 2}, {-10, 7}}) {
                    for (int y = 1; y <= 2; y++) box(w, s, side, p[0], y, p[1], Blocks.QUARTZ_PILLAR);
                    box(w, s, side, p[0], 3, p[1], Blocks.SEA_LANTERN);
                }
            }
            case "nether" -> {
                for (int[] pool : new int[][]{{10, 7}, {-13, 12}}) {
                    for (int ax = -2; ax <= 2; ax++) for (int az = -2; az <= 2; az++) {
                        if (ax * ax + az * az > 5) continue;
                        BlockPos pos = s.center.add((pool[0] + ax) * side, 0, (pool[1] + az) * side);
                        put(w, s, pos, ax * ax + az * az < 3 ? Blocks.LAVA : Blocks.MAGMA_BLOCK);
                        s.floor.remove(pos);
                    }
                }
                for (int[] p : new int[][]{{14, 14}, {5, 17}, {-8, 4}}) {
                    for (int y = 1; y <= 4 + noise(p[0], p[1], 3); y++) box(w, s, side, p[0], y, p[1], Blocks.BASALT);
                    box(w, s, side, p[0] + 1, 1, p[1], Blocks.BLACKSTONE);
                    box(w, s, side, p[0], 1, p[1] + 1, Blocks.SHROOMLIGHT);
                }
                for (int x = -6; x <= -3; x++) for (int y = 1; y <= 2; y++) box(w, s, side, x, y, 13, Blocks.NETHER_BRICKS);
            }
            case "spikes" -> {
                for (int[] p : new int[][]{{13, 5}, {6, 15}, {-12, 12}, {-9, 2}}) {
                    int height = 4 + noise(p[0] + 7, p[1], 6);
                    for (int y = 1; y <= height; y++) for (int ax = 0; ax <= (y <= 2 ? 1 : 0); ax++) for (int az = 0; az <= (y <= 2 ? 1 : 0); az++) {
                        box(w, s, side, p[0] + ax, y, p[1] + az, Blocks.OBSIDIAN);
                    }
                    box(w, s, side, p[0], height + 1, p[1], Blocks.GLOWSTONE);
                }
                for (int x = 7; x <= 12; x++) box(w, s, side, x, 1, 11, Blocks.PURPUR_BLOCK);
            }
            case "igloos" -> {
                hut(w, s, side, 9, 8, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE);
                for (int[] p : new int[][]{{-12, 4}, {-6, 14}, {14, 2}}) {
                    boulder(w, s, s.center.add(p[0] * side, 0, p[1] * side), Blocks.PACKED_ICE);
                }
                tree(w, s, s.center.add(-16 * side, 0, 12 * side), Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 5);
                tree(w, s, s.center.add(3 * side, 0, 19 * side), Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 4);
            }
            case "mushrooms" -> {
                for (int[] p : new int[][]{{10, 6}, {-11, 11}, {4, 15}}) {
                    int height = 4 + noise(p[0], p[1], 3);
                    for (int y = 1; y <= height; y++) box(w, s, side, p[0], y, p[1], Blocks.MUSHROOM_STEM);
                    for (int ax = -3; ax <= 3; ax++) for (int az = -3; az <= 3; az++) {
                        if (ax * ax + az * az <= 10) box(w, s, side, p[0] + ax, height + 1, p[1] + az, p[0] > 0 ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK);
                    }
                }
                boulder(w, s, s.center.add(-7 * side, 0, 4 * side), Blocks.MOSSY_COBBLESTONE);
            }
            case "crates" -> {
                for (int[] p : new int[][]{{7, 4}, {12, 12}, {-9, 9}, {-13, 18}, {5, 17}}) {
                    for (int ax = 0; ax < 3; ax++) for (int az = 0; az < 2; az++) box(w, s, side, p[0] + ax, 1, p[1] + az, Blocks.BARREL);
                    box(w, s, side, p[0], 2, p[1], Blocks.STRIPPED_SPRUCE_WOOD);
                    box(w, s, side, p[0] + 1, 2, p[1] + 1, Blocks.BARREL);
                }
                for (int y = 1; y <= 7; y++) box(w, s, side, -5, y, 14, Blocks.DARK_OAK_LOG);
                for (int x = -9; x <= -2; x++) box(w, s, side, x, 7, 14, Blocks.DARK_OAK_PLANKS);
            }
            default -> { // tall towers for elytra fights
                int[][] at = {{20, 18, 22}, {-34, 30, 30}, {34, 36, 16}, {-14, 46, 24}, {44, 6, 34}};
                for (int[] p : at) {
                    for (int y = 1; y <= p[2]; y++) for (int ax = 0; ax < 3; ax++) for (int az = 0; az < 3; az++) {
                        if (ax != 1 || az != 1) box(w, s, side, p[0] + ax, y, p[1] + az, y % 6 == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
                    }
                    for (int ax = -2; ax <= 4; ax++) for (int az = -2; az <= 4; az++) box(w, s, side, p[0] + ax, p[2] + 1, p[1] + az, Blocks.SMOOTH_STONE);
                }
                for (int deg = 0; deg < 360; deg += 8) { // a hoop to fly through
                    double a = Math.toRadians(deg);
                    box(w, s, side, (int) Math.round(Math.cos(a) * 9), 30 + (int) Math.round(Math.sin(a) * 9), 34, deg % 40 == 0 ? Blocks.SEA_LANTERN : Blocks.GOLD_BLOCK);
                }
                for (int[] p : new int[][]{{8, 8}, {-12, 14}, {24, -2}}) tree(w, s, s.center.add(p[0] * side, 0, p[1] * side), Blocks.OAK_LOG, Blocks.OAK_LEAVES, 6);
            }
        }
    }

    private static void hut(ServerWorld w, Practice.Session s, int side, int x0, int z0, Block wall, Block roof) {
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 5; z++) {
            boolean edge = x == 0 || x == 6 || z == 0 || z == 5;
            for (int y = 1; y <= 3; y++) {
                boolean door = z == 0 && x == 3 && y <= 2, window = y == 2 && (x == 0 || x == 6) && z >= 2 && z <= 3;
                if (edge && !door && !window) box(w, s, side, x0 + x, y, z0 + z, wall);
            }
            box(w, s, side, x0 + x, 4, z0 + z, roof);
        }
    }

    private static void boulder(ServerWorld w, Practice.Session s, BlockPos base, Block block) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 1; y <= 2; y++) {
            if (x * x + z * z + (y - 1) * (y - 1) * 3 <= 3 + noise(base.getX() + x, base.getZ() + z, 2)) put(w, s, base.add(x, y, z), block);
        }
    }

    private static void tree(ServerWorld w, Practice.Session s, BlockPos base, Block log, Block leaves, int height) {
        BlockState leaf = leaves.getDefaultState().with(Properties.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = height - 1; y <= height + 2; y++) {
            int spread = y >= height + 1 ? 1 : 2;
            if (Math.abs(x) > spread || Math.abs(z) > spread || Math.abs(x) + Math.abs(z) > spread + 1) continue;
            BlockPos pos = base.add(x, y, z);
            s.built.put(pos.toImmutable(), leaf);
            set(w, pos, leaf);
        }
        for (int y = 1; y <= height; y++) put(w, s, base.up(y), log);
    }

    static void build(ServerWorld w, Practice.Session s) {
        if (s.map.equals("sumo")) { // a small round ring, nothing around it
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > 7.4) continue;
                BlockPos pos = s.center.add(dx, 0, dz);
                put(w, s, pos, r > 6.3 ? Blocks.RED_CONCRETE : r < 1.5 ? Blocks.BLUE_CONCRETE : Blocks.SMOOTH_QUARTZ);
                s.floor.add(pos.toImmutable());
                if (r < 6) put(w, s, pos.down(), Blocks.QUARTZ_PILLAR);
                if (r < 3) put(w, s, pos.down(2), Blocks.SEA_LANTERN);
            }
            return;
        }
        Field d = field(s.map);
        if (d != null) {
            field(w, s, d);
            return;
        }
        Flat f = flat(s.map);
        if (f != null) {
            plain(w, s, f);
            return;
        }
        Theme t = theme(s.mode);
        lava(w, s, Practice.radius(s.mode));
        border(w, s, t, Practice.radius(s.mode));
        lavaPillars(w, s, t);
        if (s.mode == Practice.Mode.LUNGERACE) {
            track(w, s, t);
            return;
        }
        if (s.mode.lunge()) return; // the lunge platforms are built as you go
        platform(w, s, t);
        rim(w, s, t);
        if (s.mode.flat()) fightWall(w, s, t);
        else spire(w, s, t);
        islets(w, s, t);
        if (s.mode == Practice.Mode.DIVEBOMB) {
            ring(w, s, t, s.center.add(-27, 18, 0));
            ring(w, s, t, s.center.add(27, 18, 0));
        }
    }

    /** A round duelling floor with a medallion, rings, lamps and a stepped underside. */
    private static void platform(ServerWorld w, Practice.Session s, Theme t) {
        int r = platformRadius(s.mode);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + 0.4) continue;
                BlockPos pos = s.center.add(dx, 0, dz);
                Block block;
                if (d > r - 1) block = t.trim();
                else if (d < 2.5) block = (dx + dz & 1) == 0 ? t.trim() : t.alt();
                else if (Math.abs(d - 7) < 0.55 || (s.mode.flat() && Math.abs(d - 14) < 0.55)) block = t.alt();
                else if (dx == 0 || dz == 0) block = t.alt();
                else block = t.floor();
                if ((Math.abs(dx) == 6 && Math.abs(dz) == 6) || (Math.abs(dx) == 10 && dz == 0) || (dx == 0 && Math.abs(dz) == 10)) block = t.light();
                put(w, s, pos, block);
                s.floor.add(pos.toImmutable());

                if (d <= r - 1) put(w, s, pos.down(), d > r - 3 ? t.pillar() : t.alt());
                if (d <= r - 4) put(w, s, pos.down(2), t.floor());
                if (d <= r - 7) put(w, s, pos.down(3), t.alt());
                if (d <= 2.5) put(w, s, pos.down(4), t.trim());
                if (dx == 0 && dz == 0) {
                    put(w, s, pos.down(5), t.pillar());
                    put(w, s, pos.down(6), t.light());
                }
            }
        }
    }

    /** A low wall with lamp posts so fights and combos stay on the floor. */
    private static void fightWall(ServerWorld w, Practice.Session s, Theme t) {
        int r = platformRadius(s.mode);
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= r - 0.6 || d > r + 0.8) continue;
                BlockPos base = s.center.add(dx, 0, dz);
                if (d <= r + 0.4) s.floor.remove(base);
                put(w, s, base, t.trim());
                put(w, s, base.up(1), t.alt());
                put(w, s, base.up(2), t.trim());
                double a = Math.atan2(dz, dx);
                if (Math.abs(Math.IEEEremainder(a, Math.PI / 8)) * r < 0.6) {
                    put(w, s, base.up(3), t.pillar());
                    put(w, s, base.up(4), t.light());
                }
                put(w, s, base.down(1), t.pillar());
            }
        }
    }

    /** A tapering spike under the platform. */
    private static void spire(ServerWorld w, Practice.Session s, Theme t) {
        for (int y = 5; y <= 14; y++) {
            int r = (14 - y) / 3;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > r) continue;
                    put(w, s, s.center.add(dx, -y, dz), y % 4 == 0 ? t.trim() : t.pillar());
                }
            }
        }
        put(w, s, s.center.down(15), t.light());
    }

    /** Small floating rocks around the arena, each with its own lamp. */
    private static void islets(ServerWorld w, Practice.Session s, Theme t) {
        int far = platformRadius(s.mode) + 16;
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + 0.3;
            BlockPos mid = s.center.add((int) Math.round(Math.cos(a) * far), -6 + (i * 5) % 11, (int) Math.round(Math.sin(a) * far));
            int size = 2 + i % 3;
            for (int y = 0; y <= size + 1; y++) {
                double r = size + 0.3 - y * 0.9;
                for (int dx = -size; dx <= size; dx++) {
                    for (int dz = -size; dz <= size; dz++) {
                        if (dx * dx + dz * dz > r * r) continue;
                        put(w, s, mid.add(dx, -y, dz), y == 0 ? t.floor() : y == 1 ? t.alt() : t.pillar());
                    }
                }
            }
            put(w, s, mid.up(1), t.trim());
            put(w, s, mid.up(2), t.light());
        }
    }

    /** Lamp pillars and low walls just outside the fighting floor. */
    private static void rim(ServerWorld w, Practice.Session s, Theme t) {
        int r = platformRadius(s.mode) + 2;
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i + Math.PI / 8;
            BlockPos base = s.center.add((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
            int height = s.mode == Practice.Mode.DIVEBOMB || s.mode.flat() ? 3 : 6;
            for (int y = -4; y <= height; y++) put(w, s, base.up(y), y == -4 || y == 0 || y == height ? t.trim() : t.pillar());
            put(w, s, base.up(height + 1), t.light());
            put(w, s, base.down(5), t.light());
        }
        // a floating trim ring between the pillars
        for (int deg = 0; deg < 360; deg += 2) {
            double a = Math.toRadians(deg);
            BlockPos p = s.center.add((int) Math.round(Math.cos(a) * r), -2, (int) Math.round(Math.sin(a) * r));
            if (!s.built.containsKey(p)) put(w, s, p, deg % 30 == 0 ? t.light() : t.trim());
        }
    }

    /** Columns of different heights standing in the lava, well below and away from the fight. */
    private static void lavaPillars(ServerWorld w, Practice.Session s, Theme t) {
        int r = Practice.radius(s.mode) - 10;
        for (int i = 0; i < 20; i++) {
            double a = Math.PI * 2 / 20 * i;
            int height = 3 + (i * 7) % 11;
            BlockPos base = s.center.add((int) Math.round(Math.cos(a) * r), Practice.LAVA - Practice.FLOOR, (int) Math.round(Math.sin(a) * r));
            for (int y = 0; y <= height; y++) {
                put(w, s, base.up(y), y % 4 == 3 ? t.trim() : t.pillar());
                if (y < height / 2) {
                    put(w, s, base.add(1, y, 0), t.alt());
                    put(w, s, base.add(0, y, 1), t.alt());
                }
            }
            put(w, s, base.up(height + 1), t.light());
        }
    }

    /** A decorative hoop hanging in the sky, off to the side of the flight path. */
    private static void ring(ServerWorld w, Practice.Session s, Theme t, BlockPos mid) {
        for (int deg = 0; deg < 360; deg += 6) {
            double a = Math.toRadians(deg);
            BlockPos p = mid.add(0, (int) Math.round(Math.sin(a) * 7), (int) Math.round(Math.cos(a) * 7));
            put(w, s, p, deg % 45 < 6 ? t.light() : t.trim());
        }
    }

    /** the middle of the race track, one point per block, relative to the arena */
    private static List<double[]> route(String variant) {
        List<double[]> out = new ArrayList<>();
        switch (variant) {
            case "straight", "hurdles" -> { for (int z = -55; z <= 55; z++) out.add(new double[]{0, z}); }
            case "zigzag" -> {
                double[][] corner = {{-14, -48}, {14, -28}, {-14, -6}, {14, 16}, {-14, 36}, {4, 52}};
                for (int i = 0; i + 1 < corner.length; i++) {
                    double dx = corner[i + 1][0] - corner[i][0], dz = corner[i + 1][1] - corner[i][1];
                    int steps = (int) Math.round(Math.hypot(dx, dz));
                    for (int k = 0; k < steps; k++) out.add(new double[]{corner[i][0] + dx * k / steps, corner[i][1] + dz * k / steps});
                }
            }
            case "snake" -> {
                double[] last = null;
                for (double z = -50; z <= 50; z += 0.25) {
                    double[] at = {16 * Math.sin((z + 50) / 100 * Math.PI * 2), z};
                    if (last == null || Math.hypot(at[0] - last[0], at[1] - last[1]) >= 1) out.add(last = at);
                }
            }
            default -> { // out, around a U-turn, and back
                for (int z = -40; z < 20; z++) out.add(new double[]{-14, z});
                for (int i = 0; i < 44; i++) {
                    double a = Math.PI * i / 44;
                    out.add(new double[]{-14 * Math.cos(a), 20 + 14 * Math.sin(a)});
                }
                for (int z = 20; z >= -40; z--) out.add(new double[]{14, z});
            }
        }
        return out;
    }

    private static void track(ServerWorld w, Practice.Session s, Theme t) {
        List<double[]> route = route(s.variant);
        java.util.Map<BlockPos, double[]> cells = new java.util.HashMap<>(); // -> distance from the middle, place along it
        List<Vec3d> points = new ArrayList<>();
        for (int i = 0; i < route.size(); i++) {
            double[] at = route.get(i);
            double x = s.center.getX() + 0.5 + at[0], z = s.center.getZ() + 0.5 + at[1];
            points.add(new Vec3d(x, Practice.FLOOR + 1, z));
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    BlockPos pos = BlockPos.ofFloored(x + dx, Practice.FLOOR, z + dz);
                    double d = Math.hypot(pos.getX() + 0.5 - x, pos.getZ() + 0.5 - z);
                    double[] old = cells.get(pos);
                    if (d <= 4.5 && (old == null || d < old[0])) cells.put(pos, new double[]{d, i});
                }
            }
        }
        s.route = points;
        cells.forEach((pos, info) -> {
            double d = info[0];
            int i = (int) info[1];
            boolean odd = (pos.getX() + pos.getZ() & 1) == 0;
            Block block = d > 3.5 ? t.trim() : i % 12 == 0 && d < 1.2 ? t.light() : odd ? t.floor() : t.alt();
            if (i >= 2 && i < 4) block = Blocks.LIME_CONCRETE;
            if (i >= route.size() - 4) block = ((pos.getX() + pos.getZ()) & 1) == 0 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE;
            put(w, s, pos, block);
            put(w, s, pos.down(), t.alt());
            s.floor.add(pos);
            if (d > 3.4) { // the side walls: nobody falls off
                for (int y = 1; y <= 4; y++) put(w, s, pos.up(y), y == 4 ? t.trim() : y == 2 && i % 8 == 0 ? t.light() : t.pillar());
                for (int y = 5; y <= 12; y++) shell(w, s, pos.getX(), pos.getY() + y, pos.getZ(), Blocks.BARRIER);
            }
        });
        if (s.variant.equals("hurdles")) {
            for (int i = 14; i < route.size() - 8; i += 14) {
                Vec3d at = points.get(i), back = points.get(i - 1);
                double sx = -(at.z - back.z), sz = at.x - back.x, len = Math.max(0.01, Math.hypot(sx, sz));
                for (int off = -3; off <= 3; off++) {
                    BlockPos base = BlockPos.ofFloored(at.x + sx / len * off, Practice.FLOOR, at.z + sz / len * off);
                    put(w, s, base.up(), (off & 1) == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                }
            }
        }
        // arches over the start and the finish, and legs down to the lava
        for (int i : new int[]{2, route.size() - 3}) {
            Vec3d at = points.get(i), next = points.get(i - 1);
            double sx = -(at.z - next.z), sz = at.x - next.x, len = Math.max(0.01, Math.hypot(sx, sz));
            for (int off = -5; off <= 5; off++) {
                BlockPos base = BlockPos.ofFloored(at.x + sx / len * off, Practice.FLOOR, at.z + sz / len * off);
                if (Math.abs(off) == 5) for (int y = 0; y <= 6; y++) put(w, s, base.up(y), t.pillar());
                put(w, s, base.up(7), i == 2 ? Blocks.LIME_CONCRETE : (off & 1) == 0 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE);
            }
        }
        for (int i = 6; i < route.size(); i += 16) {
            BlockPos top = BlockPos.ofFloored(points.get(i).x, Practice.FLOOR - 2, points.get(i).z);
            for (int y = top.getY(); y > Practice.LAVA; y--) put(w, s, top.withY(y), t.pillar());
        }
    }

    /** An 8x8 lunge platform. */
    static void pad(ServerWorld w, Practice.Session s, BlockPos mid) {
        Theme t = theme(s.mode);
        for (int dx = -4; dx < 4; dx++) {
            for (int dz = -4; dz < 4; dz++) {
                BlockPos pos = mid.add(dx, 0, dz);
                boolean edge = dx == -4 || dx == 3 || dz == -4 || dz == 3;
                boolean middle = (dx == -1 || dx == 0) && (dz == -1 || dz == 0);
                put(w, s, pos, middle ? t.light() : edge ? t.trim() : (dx + dz & 1) == 0 ? t.floor() : t.alt());
                s.floor.add(pos.toImmutable());
                if (!edge) put(w, s, pos.down(), t.alt());
                if (dx >= -2 && dx < 2 && dz >= -2 && dz < 2) put(w, s, pos.down(2), t.pillar());
                if (middle) put(w, s, pos.down(3), t.light());
            }
        }
        s.pads.add(mid);
    }

    /** Keeps only the two newest lunge platforms. */
    static void trimPads(ServerWorld w, Practice.Session s) {
        while (s.pads.size() > 2) {
            BlockPos gone = s.pads.remove(0);
            for (int dx = -4; dx < 4; dx++) {
                for (int dz = -4; dz < 4; dz++) {
                    BlockPos top = gone.add(dx, 0, dz);
                    if (covered(s, top)) continue;
                    s.floor.remove(top);
                    for (int dy = 0; dy >= -3; dy--) {
                        BlockPos p = top.up(dy);
                        if (s.built.remove(p) != null) set(w, p, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }
    }

    private static boolean covered(Practice.Session s, BlockPos pos) {
        for (BlockPos mid : s.pads) {
            int x = pos.getX() - mid.getX(), z = pos.getZ() - mid.getZ();
            if (x >= -4 && x < 4 && z >= -4 && z < 4) return true;
        }
        return false;
    }

    /** Fixes anything an explosion or a player broke. */
    static void repair(ServerWorld w, Practice.Session s) {
        s.built.forEach((pos, state) -> {
            if (w.getBlockState(pos) != state) set(w, pos, state);
        });
    }

    /** Takes the platform away at once. */
    static void remove(ServerWorld w, Practice.Session s) {
        List<BlockPos> all = new ArrayList<>(s.built.keySet());
        for (BlockPos pos : all) set(w, pos, Blocks.AIR.getDefaultState());
        s.built.clear();
        s.floor.clear();
        s.pads.clear();
    }

    /** The lava and the wall are big, so they go over a few ticks. */
    static void removeShell(ServerWorld w, Practice.Session s) {
        for (BlockPos pos : s.shell) Work.add(() -> set(w, pos, Blocks.AIR.getDefaultState()));
        s.shell.clear();
    }

    private static void shell(ServerWorld w, Practice.Session s, int x, int y, int z, Block block) {
        BlockPos pos = new BlockPos(x, y, z);
        s.shell.add(pos);
        BlockState state = block.getDefaultState();
        Work.add(() -> set(w, pos, state));
    }

    /** the same spot always gives the same number, so textures don't need to be stored */
    private static int noise(int a, int b, int mod) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return Math.floorMod(h ^ (h >>> 16), mod);
    }

    /** A round lake of lava with magma patches, on a hidden barrier floor. */
    static void lava(ServerWorld w, Practice.Session s, int r) {
        int cx = s.center.getX(), cz = s.center.getZ();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > (r + 0.5) * (r + 0.5)) continue;
                // patches: a coarse grid decides where the crust gathers, fine noise makes the edges ragged
                int gx = Math.floorDiv(dx, 7), gz = Math.floorDiv(dz, 7);
                double px = gx * 7 + 1 + noise(gx, gz, 5), pz = gz * 7 + 1 + noise(gz + 91, gx, 5);
                boolean magma = noise(gx + 17, gz - 3, 3) == 0
                    && Math.hypot(dx - px, dz - pz) < 1.4 + noise(dx, dz, 3) * 0.6;
                shell(w, s, cx + dx, Practice.LAVA - 1, cz + dz, Blocks.BARRIER);
                shell(w, s, cx + dx, Practice.LAVA, cz + dz, magma ? Blocks.MAGMA_BLOCK : Blocks.LAVA);
            }
        }
    }

    private static Block stone(int x, int y, int z) {
        int n = noise(x * 31 + y, z, 20);
        return n < 8 ? Blocks.DEEPSLATE_BRICKS : n < 11 ? Blocks.CRACKED_DEEPSLATE_BRICKS : n < 15 ? Blocks.DEEPSLATE_TILES
            : n < 17 ? Blocks.CRACKED_DEEPSLATE_TILES : n < 19 ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE;
    }

    /**
     * The round deepslate wall: textured face, plinth, two bands, lit niches in the arena's own colour,
     * battlements, and 24 buttresses with hanging soul lanterns.
     */
    private static void border(ServerWorld w, Practice.Session s, Theme t, int r) {
        int cx = s.center.getX(), cz = s.center.getZ();
        int bottom = Practice.LAVA - 2, top = Practice.FLOOR + 3, mid = (Practice.LAVA + top) / 2;
        for (int dx = -r - 3; dx <= r + 3; dx++) {
            for (int dz = -r - 3; dz <= r + 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= r - 1.5 || d > r + 2.5) continue;
                double angle = Math.atan2(dz, dx);
                // distance along the wall to the nearest buttress (every 15 degrees) and niche (halfway between)
                double step = Math.PI / 12;
                double rib = Math.abs(Math.IEEEremainder(angle, step)) * r;
                double niche = Math.abs(Math.IEEEremainder(angle - step / 2, step)) * r;
                int x = cx + dx, z = cz + dz;
                boolean face = d > r + 0.5;
                if (face) {
                    for (int y = bottom; y <= top; y++) {
                        Block block = stone(x, y, z);
                        if (y == mid || y == top - 2) block = Blocks.CHISELED_DEEPSLATE;
                        else if (y == top - 1) block = t.trim();
                        if (niche < 1.6 && y >= mid + 3 && y <= mid + 7) block = niche < 0.6 && y < mid + 7 ? t.light() : Blocks.POLISHED_DEEPSLATE;
                        shell(w, s, x, y, z, block);
                    }
                    if (noise(1, (int) Math.floor(angle * r / 2), 2) == 0) shell(w, s, x, top + 1, z, Blocks.DEEPSLATE_TILES);
                }
                // inner ledges: plinth in the lava, a walkway band and the cornice
                if (d > r - 0.5 && d <= r + 0.5) {
                    for (int y = bottom; y <= Practice.LAVA + 1; y++) shell(w, s, x, y, z, Blocks.POLISHED_DEEPSLATE);
                    shell(w, s, x, mid, z, Blocks.POLISHED_DEEPSLATE);
                    shell(w, s, x, top, z, Blocks.DEEPSLATE_TILES);
                }
                if (rib < 1.4 && d <= r + 0.5) {
                    for (int y = bottom; y <= top + 3; y++) {
                        shell(w, s, x, y, z, rib < 0.6 ? Blocks.POLISHED_BASALT : stone(x, y, z));
                    }
                    shell(w, s, x, top + 4, z, Blocks.CHISELED_DEEPSLATE);
                    if (rib < 0.6 && d > r - 0.5) shell(w, s, x, top + 5, z, Blocks.SOUL_LANTERN);
                }
            }
        }
        // chains and lanterns hanging from each buttress
        for (int i = 0; i < 24; i++) {
            double a = Math.PI / 12 * i;
            int x = cx + (int) Math.round(Math.cos(a) * (r - 2)), z = cz + (int) Math.round(Math.sin(a) * (r - 2));
            int length = 3 + noise(i, 5, 6);
            shell(w, s, x, top, z, Blocks.DEEPSLATE_TILES);
            for (int y = 1; y <= length; y++) {
                shell(w, s, x, top - y, z, Registries.BLOCK.get(Identifier.ofVanilla("iron_chain")));
            }
            BlockPos lamp = new BlockPos(x, top - length - 1, z);
            s.shell.add(lamp);
            Work.add(() -> set(w, lamp, Blocks.SOUL_LANTERN.getDefaultState().with(Properties.HANGING, true)));
        }
    }
}
