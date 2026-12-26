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
            case SWORDPVP, NETHPOT, POTPVP, SPEARPVP, MACEPVP, ELYPVP -> new Theme(Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS, Blocks.SEA_LANTERN, Blocks.STONE_BRICKS);
            case UHC -> new Theme(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.OCHRE_FROGLIGHT, Blocks.OAK_LOG);
            case CARTPVP, CART -> new Theme(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.IRON_BLOCK, Blocks.SHROOMLIGHT, Blocks.CHISELED_STONE_BRICKS);
            case CRYSTAL -> new Theme(Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.PURPUR_BLOCK, Blocks.PEARLESCENT_FROGLIGHT, Blocks.PURPUR_PILLAR);
            case ANCHOR -> new Theme(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.SHROOMLIGHT, Blocks.POLISHED_BASALT);
            case BOW -> new Theme(Blocks.MOSS_BLOCK, Blocks.GREEN_TERRACOTTA, Blocks.STRIPPED_OAK_LOG, Blocks.OCHRE_FROGLIGHT, Blocks.OAK_LOG);
            case TOTEM, PEARL -> new Theme(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.SHROOMLIGHT, Blocks.POLISHED_BASALT);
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

    /** name, floor, under, deep, wall */
    record Flat(Block floor, Block under, Block deep, Block wall, int half) {}

    static Flat flat(String map) {
        return switch (map) {
            case "meadow" -> new Flat(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.OAK_LOG, 18);
            case "desert" -> new Flat(Blocks.SAND, Blocks.SANDSTONE, Blocks.STONE, Blocks.CUT_SANDSTONE, 20);
            case "quarry" -> new Flat(Blocks.STONE, Blocks.STONE, Blocks.DEEPSLATE, Blocks.COBBLESTONE, 16);
            case "forest" -> new Flat(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SPRUCE_LOG, 24);
            case "snowfield" -> new Flat(Blocks.SNOW_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.PACKED_ICE, 20);
            case "bigfield" -> new Flat(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.STONE_BRICKS, 34);
            case "mesa" -> new Flat(Blocks.RED_SAND, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, 24);
            case "dirtflat" -> new Flat(Blocks.DIRT, Blocks.DIRT, Blocks.DEEPSLATE, Blocks.DEEPSLATE_BRICKS, 16);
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
        Flat f = flat(map);
        return f == null ? platformRadius(m) : f.half;
    }

    /**
     * A round natural arena: patchy ground, gentle rises, scenery mirrored so both sides are equal,
     * a ledged rim, and an invisible wall far too high to be knocked over.
     */
    private static void plain(ServerWorld w, Practice.Session s, Flat f) {
        int h = f.half;
        boolean crystal = s.mode == Practice.Mode.CRYSTAL || s.mode == Practice.Mode.ANCHOR;
        for (int dx = -h - 2; dx <= h + 2; dx++) {
            for (int dz = -h - 2; dz <= h + 2; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > h + 1.6) continue;
                BlockPos pos = s.center.add(dx, 0, dz);
                if (d > h) { // the rim
                    for (int y = -2; y <= 4; y++) shell(w, s, pos.getX(), pos.getY() + y, pos.getZ(),
                        y == 4 && noise(dx, dz, 3) == 0 ? f.under : y == 2 && noise(dx * 3, dz, 9) == 0 ? Blocks.SEA_LANTERN : f.wall);
                    for (int y = 5; y <= 42; y++) shell(w, s, pos.getX(), pos.getY() + y, pos.getZ(), Blocks.BARRIER);
                    continue;
                }
                // patches of a second and third ground block; symmetric so it looks designed
                int mx = dz < 0 || dz == 0 && dx < 0 ? -dx : dx, mz = Math.abs(dz);
                int patch = noise(Math.floorDiv(mx + noise(mx, mz, 3), 4), Math.floorDiv(mz + noise(mz, mx, 3), 4), 7);
                Block ground = patch == 0 && !crystal ? second(f.floor) : patch == 1 && noise(mx, mz, 3) == 0 && !crystal ? third(f.floor) : f.floor;
                put(w, s, pos, ground);
                s.floor.add(pos.toImmutable());
                for (int y = 1; y <= (crystal ? 8 : 3); y++) {
                    shell(w, s, pos.getX(), pos.getY() - y, pos.getZ(), y <= (crystal ? 3 : 2) ? f.under : f.deep);
                }
                if (crystal) continue;
                // a ledge around the edge and a few low rises
                boolean ledge = d > h - 2.5;
                boolean rise = d > h * 0.45 && d < h - 4 && Math.abs(dx) > 3
                    && noise(Math.floorDiv(mx, 6) + 31, Math.floorDiv(mz, 6), 6) == 0;
                if (ledge || rise) {
                    put(w, s, pos.up(), ledge ? f.under : ground);
                    s.floor.add(pos.up().toImmutable());
                }
            }
        }
        if (crystal) return;
        for (int side = -1; side <= 1; side += 2) scenery(w, s, side);
    }

    private static Block second(Block floor) {
        return floor == Blocks.GRASS_BLOCK ? Blocks.MOSS_BLOCK : floor == Blocks.SAND ? Blocks.SMOOTH_SANDSTONE
            : floor == Blocks.STONE ? Blocks.ANDESITE : floor == Blocks.SNOW_BLOCK ? Blocks.PACKED_ICE
            : floor == Blocks.RED_SAND ? Blocks.TERRACOTTA : floor;
    }

    private static Block third(Block floor) {
        return floor == Blocks.GRASS_BLOCK ? Blocks.COARSE_DIRT : floor == Blocks.SAND ? Blocks.GRAVEL
            : floor == Blocks.STONE ? Blocks.COBBLESTONE : floor == Blocks.SNOW_BLOCK ? Blocks.CALCITE
            : floor == Blocks.RED_SAND ? Blocks.COARSE_DIRT : floor;
    }

    /** one half of the scenery; side -1 is the same thing turned around */
    private static void scenery(ServerWorld w, Practice.Session s, int side) {
        int h = s.arena;
        double[][] spots = {{25, 0.72}, {80, 0.55}, {135, 0.78}, {170, 0.42}};
        for (int i = 0; i < spots.length; i++) {
            double a = Math.toRadians(spots[i][0]), r = h * spots[i][1];
            BlockPos base = s.center.add((int) Math.round(Math.cos(a) * r) * side, 0, (int) Math.round(Math.sin(a) * r) * side);
            switch (s.map) {
                case "meadow", "forest", "bigfield", "snowfield" -> {
                    if (i == 3) boulder(w, s, base, Blocks.MOSSY_COBBLESTONE);
                    else tree(w, s, base, s.map.equals("snowfield") ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG,
                        s.map.equals("snowfield") ? Blocks.SPRUCE_LEAVES : Blocks.OAK_LEAVES, 4 + i % 2 + (s.map.equals("forest") ? 2 : 0));
                }
                case "desert", "mesa" -> {
                    Block stone = s.map.equals("desert") ? Blocks.CUT_SANDSTONE : Blocks.RED_TERRACOTTA;
                    if (i % 2 == 1) boulder(w, s, base, s.map.equals("desert") ? Blocks.SANDSTONE : Blocks.ORANGE_TERRACOTTA);
                    else for (int y = 1; y <= 5 - i; y++) { // broken pillars
                        put(w, s, base.up(y), stone);
                        if (y < 3) put(w, s, base.add(side, y, 0), stone);
                    }
                }
                default -> {
                    boulder(w, s, base, i % 2 == 0 ? Blocks.COBBLESTONE : Blocks.ANDESITE);
                    if (i % 2 == 0) boulder(w, s, base.up(2), Blocks.STONE);
                }
            }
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
            case "straight" -> { for (int z = -55; z <= 55; z++) out.add(new double[]{0, z}); }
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
        });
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
