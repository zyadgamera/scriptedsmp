package com.beyondtheoverworld.flower;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Things that are bigger than one column: cherry trees, the dead trees and creepy leftovers of the
 * withered lands, and ores. Every position comes from a jittered grid in {@link Terrain}, so groves
 * have glades and nothing overlaps or piles up.
 */
public final class FlowerPopulator extends BlockPopulator {
    private static final int[] DX = {1, 0, -1, 0};
    private static final int[] DZ = {0, 1, 0, -1};

    @Override
    public void populate(WorldInfo info, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        Terrain t = Terrain.of(info.getSeed());
        int x0 = chunkX << 4;
        int z0 = chunkZ << 4;
        cherryTrees(t, random, region, x0, z0);
        deadTrees(t, random, region, x0, z0);
        relics(t, random, region, x0, z0);
        ores(random, region, x0, z0, info.getMinHeight());
    }

    // ------------------------------------------------------------------ cherry trees
    private void cherryTrees(Terrain t, Random random, LimitedRegion region, int x0, int z0) {
        int cs = Terrain.CHERRY_CELL;
        for (int cx = Math.floorDiv(x0, cs); cx <= Math.floorDiv(x0 + 15, cs); cx++) {
            for (int cz = Math.floorDiv(z0, cs); cz <= Math.floorDiv(z0 + 15, cs); cz++) {
                int[] p = t.cherryTree(cx, cz);
                if (p == null || p[0] < x0 || p[0] > x0 + 15 || p[1] < z0 || p[1] > z0 + 15) continue;
                Terrain.Column c = t.column(p[0], p[1]);
                if (c.zone != Terrain.Zone.CHERRY || c.liquidTop != Terrain.NONE || c.pondD < 1.7) continue;
                int y = c.ground + 1;
                if (!region.isInRegion(p[0], y, p[1])) continue;
                if (region.getType(p[0], c.ground, p[1]) != Material.GRASS_BLOCK) continue;
                region.generateTree(new Location(null, p[0], y, p[1]), random, TreeType.CHERRY);
            }
        }
    }

    // ------------------------------------------------------------------ dead trees
    private void deadTrees(Terrain t, Random random, LimitedRegion region, int x0, int z0) {
        int cs = Terrain.DEAD_CELL;
        for (int cx = Math.floorDiv(x0, cs); cx <= Math.floorDiv(x0 + 15, cs); cx++) {
            for (int cz = Math.floorDiv(z0, cs); cz <= Math.floorDiv(z0 + 15, cs); cz++) {
                int[] p = t.deadTree(cx, cz);
                if (p == null || p[0] < x0 || p[0] > x0 + 15 || p[1] < z0 || p[1] > z0 + 15) continue;
                Terrain.Column c = t.column(p[0], p[1]);
                if (c.zone != Terrain.Zone.WITHERED || c.liquidTop != Terrain.NONE || c.pondD < 2.2) continue;
                deadTree(region, random, p[0], c.ground, p[1]);
            }
        }
    }

    /** a tall, twisted, bare pale oak with gnarled branches, exposed roots and cobwebs caught in it */
    private void deadTree(LimitedRegion region, Random random, int x, int ground, int z) {
        int h = 7 + random.nextInt(8);
        int tx = x, tz = z;
        // roots
        int roots = 2 + random.nextInt(2);
        for (int r = 0; r < roots; r++) {
            int d = random.nextInt(4);
            int len = 1 + random.nextInt(2);
            for (int k = 1; k <= len; k++) put(region, x + DX[d] * k, ground + 1, z + DZ[d] * k, axisLog(DX[d] != 0 ? "x" : "z"));
        }
        // trunk that wanders a little as it climbs
        for (int i = 1; i <= h; i++) {
            if (i > 3 && i < h - 1 && random.nextInt(4) == 0) {
                int d = random.nextInt(4);
                tx += DX[d];
                tz += DZ[d];
            }
            put(region, tx, ground + i, tz, Material.PALE_OAK_LOG.createBlockData());
        }
        // gnarled branches that kink upwards, with cobwebs at the tips
        int branches = 3 + random.nextInt(3);
        for (int b = 0; b < branches; b++) {
            int by = ground + 3 + random.nextInt(Math.max(1, h - 3));
            int d = random.nextInt(4);
            int bx = tx, bz = tz, y = by;
            int len = 2 + random.nextInt(3);
            for (int k = 1; k <= len; k++) {
                bx += DX[d];
                bz += DZ[d];
                put(region, bx, y, bz, axisLog(DX[d] != 0 ? "x" : "z"));
                if (random.nextInt(3) == 0) {
                    y++;
                    put(region, bx, y, bz, Material.PALE_OAK_LOG.createBlockData());
                }
            }
            if (random.nextInt(2) == 0) put(region, bx + DX[d], y, bz + DZ[d], Material.COBWEB.createBlockData());
            if (random.nextInt(3) == 0) put(region, bx, y + 1, bz, Material.COBWEB.createBlockData());
        }
    }

    // ------------------------------------------------------------------ creepy leftovers
    private void relics(Terrain t, Random random, LimitedRegion region, int x0, int z0) {
        int cs = Terrain.RELIC_CELL;
        for (int cx = Math.floorDiv(x0, cs); cx <= Math.floorDiv(x0 + 15, cs); cx++) {
            for (int cz = Math.floorDiv(z0, cs); cz <= Math.floorDiv(z0 + 15, cs); cz++) {
                int[] p = t.relic(cx, cz);
                if (p == null || p[0] < x0 || p[0] > x0 + 15 || p[1] < z0 || p[1] > z0 + 15) continue;
                Terrain.Column c = t.column(p[0], p[1]);
                if (c.zone != Terrain.Zone.WITHERED || c.liquidTop != Terrain.NONE || c.pondD < 2.2) continue;
                switch (p[2]) {
                    case 0 -> skullStake(region, random, p[0], c.ground, p[1]);
                    case 1 -> boneHeap(region, random, p[0], c.ground, p[1]);
                    default -> fallenLog(t, region, random, p[0], p[1]);
                }
            }
        }
    }

    private void skullStake(LimitedRegion region, Random random, int x, int ground, int z) {
        int h = 2 + random.nextInt(2);
        for (int i = 1; i <= h; i++) put(region, x, ground + i, z, Material.DARK_OAK_FENCE.createBlockData());
        Material skull = random.nextInt(4) == 0 ? Material.WITHER_SKELETON_SKULL : Material.SKELETON_SKULL;
        put(region, x, ground + h + 1, z, skullData(skull, random.nextInt(16)));
        if (random.nextBoolean()) put(region, x + DX[random.nextInt(4)], ground + 1, z, Material.COBWEB.createBlockData());
    }

    private void boneHeap(LimitedRegion region, Random random, int x, int ground, int z) {
        int n = 3 + random.nextInt(4);
        for (int i = 0; i < n; i++) {
            int bx = x + random.nextInt(3) - 1;
            int bz = z + random.nextInt(3) - 1;
            put(region, bx, ground + 1, bz, Material.BONE_BLOCK.createBlockData());
            if (i > 1 && random.nextInt(3) == 0) put(region, bx, ground + 2, bz, Material.BONE_BLOCK.createBlockData());
        }
        put(region, x, ground + 3, z, skullData(Material.SKELETON_SKULL, random.nextInt(16)));
    }

    private void fallenLog(Terrain t, LimitedRegion region, Random random, int x, int z) {
        boolean alongX = random.nextBoolean();
        int len = 3 + random.nextInt(4);
        BlockData log = axisLog(alongX ? "x" : "z");
        for (int k = 0; k < len; k++) {
            int bx = x + (alongX ? k : 0);
            int bz = z + (alongX ? 0 : k);
            Terrain.Column c = t.column(bx, bz);
            if (c.liquidTop != Terrain.NONE || c.pondD < 2.2) break;
            put(region, bx, c.ground + 1, bz, log);
        }
    }

    // ------------------------------------------------------------------ block data helpers
    private static BlockData axisLog(String axis) {
        try {
            return Bukkit.createBlockData("minecraft:pale_oak_log[axis=" + axis + "]");
        } catch (IllegalArgumentException ex) {
            return Material.PALE_OAK_LOG.createBlockData();
        }
    }

    private static BlockData skullData(Material skull, int rotation) {
        try {
            return Bukkit.createBlockData("minecraft:" + skull.getKey().getKey() + "[rotation=" + rotation + "]");
        } catch (IllegalArgumentException ex) {
            return skull.createBlockData();
        }
    }

    private static void put(LimitedRegion region, int x, int y, int z, BlockData data) {
        if (!region.isInRegion(x, y, z)) return;
        if (!region.getType(x, y, z).isAir()) return;
        region.setBlockData(x, y, z, data);
    }

    // ------------------------------------------------------------------ ores
    private void ores(Random random, LimitedRegion region, int x0, int z0, int minY) {
        vein(random, region, x0, z0, Material.COAL_ORE, 16, 8, 0, 96);
        vein(random, region, x0, z0, Material.IRON_ORE, 10, 6, minY + 8, 72);
        vein(random, region, x0, z0, Material.COPPER_ORE, 6, 8, 0, 56);
        vein(random, region, x0, z0, Material.GOLD_ORE, 3, 5, minY + 4, 24);
        vein(random, region, x0, z0, Material.REDSTONE_ORE, 4, 6, minY + 4, 16);
        vein(random, region, x0, z0, Material.LAPIS_ORE, 2, 5, minY + 4, 28);
        vein(random, region, x0, z0, Material.DIAMOND_ORE, 2, 4, minY + 4, 12);
    }

    private void vein(Random random, LimitedRegion region, int x0, int z0, Material ore, int tries, int size, int minY, int maxY) {
        for (int i = 0; i < tries; i++) {
            int x = x0 + random.nextInt(16);
            int z = z0 + random.nextInt(16);
            int y = minY + random.nextInt(Math.max(1, maxY - minY));
            for (int k = 0; k < size; k++) {
                if (region.isInRegion(x, y, z) && region.getType(x, y, z) == Material.STONE) region.setType(x, y, z, ore);
                x += random.nextInt(3) - 1;
                y += random.nextInt(3) - 1;
                z += random.nextInt(3) - 1;
            }
        }
    }
}
