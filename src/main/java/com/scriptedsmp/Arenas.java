package com.scriptedsmp;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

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
            case CART, XBOWCART -> new Theme(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.IRON_BLOCK, Blocks.SHROOMLIGHT, Blocks.CHISELED_STONE_BRICKS);
            case CRYSTAL -> new Theme(Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.PURPUR_BLOCK, Blocks.PEARLESCENT_FROGLIGHT, Blocks.PURPUR_PILLAR);
            case ANCHOR -> new Theme(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.SHROOMLIGHT, Blocks.POLISHED_BASALT);
            case BOW -> new Theme(Blocks.MOSS_BLOCK, Blocks.GREEN_TERRACOTTA, Blocks.STRIPPED_OAK_LOG, Blocks.OCHRE_FROGLIGHT, Blocks.OAK_LOG);
            case MLG -> new Theme(Blocks.SMOOTH_STONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.SEA_LANTERN, Blocks.STONE_BRICKS);
        };
    }

    static int platformRadius(Practice.Mode m) {
        return m == Practice.Mode.SWORD || m == Practice.Mode.BOW ? 15 : 13;
    }

    static void set(ServerWorld w, BlockPos pos, BlockState state) {
        w.setBlockState(pos, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    private static void put(ServerWorld w, Practice.Session s, BlockPos pos, Block block) {
        BlockState state = block.getDefaultState();
        s.built.put(pos.toImmutable(), state);
        set(w, pos, state);
    }

    static void build(ServerWorld w, Practice.Session s) {
        Theme t = theme(s.mode);
        lava(w, s.center, Practice.radius(s.mode), true);
        lavaPillars(w, s, t);
        if (s.mode.lunge()) return; // the lunge platforms are built as you go
        platform(w, s, t);
        rim(w, s, t);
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
                else if (Math.abs(d - 7) < 0.55) block = t.alt();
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

    /** Lamp pillars and low walls just outside the fighting floor. */
    private static void rim(ServerWorld w, Practice.Session s, Theme t) {
        int r = platformRadius(s.mode) + 2;
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i + Math.PI / 8;
            BlockPos base = s.center.add((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
            int height = s.mode == Practice.Mode.DIVEBOMB ? 3 : 6;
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
        int r = Practice.radius(s.mode) - 4;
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

    static void remove(ServerWorld w, Practice.Session s) {
        List<BlockPos> all = new ArrayList<>(s.built.keySet());
        for (BlockPos pos : all) set(w, pos, Blocks.AIR.getDefaultState());
        s.built.clear();
        s.floor.clear();
        s.pads.clear();
        lava(w, s.center, Practice.radius(s.mode), false);
    }

    /** A sheet of lava on barriers, with a barrier rim so it can't run off. */
    static void lava(ServerWorld w, BlockPos center, int r, boolean build) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                boolean rim = Math.abs(dx) > r || Math.abs(dz) > r;
                pos.set(center.getX() + dx, Practice.LAVA - 1, center.getZ() + dz);
                set(w, pos, build ? Blocks.BARRIER.getDefaultState() : Blocks.AIR.getDefaultState());
                pos.setY(Practice.LAVA);
                set(w, pos, !build ? Blocks.AIR.getDefaultState()
                    : rim ? Blocks.BARRIER.getDefaultState() : Blocks.LAVA.getDefaultState());
            }
        }
    }
}
