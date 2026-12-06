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
 * Things that are bigger than one column: cherry trees, dead trees and ores. Every tree position
 * comes from a jittered grid in {@link Terrain}, so groves have glades and nothing overlaps.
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
                if (c.zone != Terrain.Zone.WITHERED || c.liquidTop != Terrain.NONE || c.pondD < 2.0) continue;
                deadTree(region, random, p[0], c.ground, p[1]);
            }
        }
    }

    private void deadTree(LimitedRegion region, Random random, int x, int ground, int z) {
        BlockData axisX = axis("x");
        BlockData axisZ = axis("z");
        boolean tall = random.nextDouble() < 0.4;
        int h = tall ? 6 + random.nextInt(5) : 2 + random.nextInt(3);
        for (int i = 1; i <= h; i++) put(region, x, ground + i, z, Material.PALE_OAK_LOG, null);
        if (!tall) return;
        int branches = 2 + random.nextInt(2);
        for (int b = 0; b < branches; b++) {
            int by = ground + 3 + random.nextInt(Math.max(1, h - 3));
            int dir = random.nextInt(4);
            int len = 1 + random.nextInt(3);
            for (int k = 1; k <= len; k++) {
                int bx = x + DX[dir] * k;
                int bz = z + DZ[dir] * k;
                put(region, bx, by + (k == len && len > 1 ? 1 : 0), bz, Material.PALE_OAK_LOG, DX[dir] != 0 ? axisX : axisZ);
            }
        }
    }

    private static BlockData axis(String a) {
        try {
            return Bukkit.createBlockData("minecraft:pale_oak_log[axis=" + a + "]");
        } catch (IllegalArgumentException ex) {
            return Material.PALE_OAK_LOG.createBlockData();
        }
    }

    private static void put(LimitedRegion region, int x, int y, int z, Material m, BlockData data) {
        if (!region.isInRegion(x, y, z)) return;
        if (!region.getType(x, y, z).isAir()) return;
        if (data != null) region.setBlockData(x, y, z, data);
        else region.setType(x, y, z, m);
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
