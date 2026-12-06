package com.beyondtheoverworld.flower;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/**
 * Builds the ground of the Flower Dimension. Everything that decides what goes where lives in
 * {@link Terrain}; this class only turns those answers into blocks, one column at a time, using
 * region fills for the bulk so chunks generate fast.
 */
public final class FlowerGenerator extends ChunkGenerator {
    private static final Material[] FLOWERS = {
        Material.OXEYE_DAISY, Material.OXEYE_DAISY, Material.DANDELION, Material.DANDELION, Material.ALLIUM
    };

    // block states that need properties are built once, on the main thread
    private final BlockData[] petals = new BlockData[16];
    private final BlockData tallLower;
    private final BlockData tallUpper;

    public FlowerGenerator() {
        String[] faces = {"north", "east", "south", "west"};
        for (int amount = 1; amount <= 4; amount++) {
            for (int f = 0; f < 4; f++) {
                BlockData d;
                try {
                    d = Bukkit.createBlockData("minecraft:pink_petals[flower_amount=" + amount + ",facing=" + faces[f] + "]");
                } catch (IllegalArgumentException ex) {
                    d = Material.PINK_PETALS.createBlockData();
                }
                petals[(amount - 1) * 4 + f] = d;
            }
        }
        BlockData lo, up;
        try {
            lo = Bukkit.createBlockData("minecraft:tall_grass[half=lower]");
            up = Bukkit.createBlockData("minecraft:tall_grass[half=upper]");
        } catch (IllegalArgumentException ex) {
            lo = Material.SHORT_GRASS.createBlockData();
            up = null;
        }
        tallLower = lo;
        tallUpper = up;
    }

    @Override
    public void generateSurface(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        Terrain t = Terrain.of(info.getSeed());
        int minY = info.getMinHeight();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = baseX + lx;
                int z = baseZ + lz;
                Terrain.Column c = t.column(x, z);
                int g = c.ground;

                data.setBlock(lx, minY, lz, Material.BEDROCK);
                if (g - 4 >= minY + 1) data.setRegion(lx, minY + 1, lz, lx + 1, g - 3, lz + 1, Material.STONE);
                if (c.zone == Terrain.Zone.WITHERED) {
                    // the original withered underground: a few netherrack flecks in the deep stone
                    int top50 = Math.min(minY + 50, g - 4);
                    for (int y = minY + 1; y <= top50; y++) {
                        if (Terrain.rnd(t.seed, x, z + y * 16411, 41) < 0.125) data.setBlock(lx, y, lz, Material.NETHERRACK);
                    }
                }
                data.setRegion(lx, Math.max(minY + 1, g - 3), lz, lx + 1, g, lz + 1, subsoil(c));

                boolean wet = c.liquidTop != Terrain.NONE;
                Material top = surface(t, c, x, z, wet);
                data.setBlock(lx, g, lz, top);

                if (wet) {
                    data.setRegion(lx, g + 1, lz, lx + 1, c.liquidTop + 1, lz + 1, c.lava ? Material.LAVA : Material.WATER);
                    if (c.zone == Terrain.Zone.CHERRY && !c.lava && c.pondD < 0.8 && t.rnd(x, z, 24) < 0.07) {
                        data.setBlock(lx, c.liquidTop + 1, lz, Material.LILY_PAD);
                    }
                } else {
                    decorate(t, c, data, lx, lz, x, z, top);
                }
            }
        }
    }

    private static Material subsoil(Terrain.Column c) {
        return c.lava ? Material.STONE : Material.DIRT;
    }

    private static Material surface(Terrain t, Terrain.Column c, int x, int z, boolean wet) {
        switch (c.zone) {
            case FLOWER:
                return Material.MOSS_BLOCK;
            case CHERRY:
                if (wet) return t.rnd(x, z, 23) < 0.35 ? Material.CLAY : Material.DIRT;
                return Material.GRASS_BLOCK;
            default: { // WITHERED: the original blocks (mycelium, tuff, pale moss, andesite, dead corals), no black ones
                if (c.lava) return Material.STONE;
                if (c.pondD < 1.45) return t.rnd(x, z, 25) < 0.5 ? Material.ANDESITE : Material.TUFF; // scorched rim around the lava
                double s = t.surfaceNoise(x, z);
                if (s < 0.00) return Material.MYCELIUM;
                if (s < 0.09) return Material.TUFF;
                if (s < 0.20) return Material.PALE_MOSS_BLOCK;
                if (s < 0.30) return Material.ANDESITE;
                if (s < 0.38) return Material.DEAD_BRAIN_CORAL_BLOCK;
                return Material.DEAD_BUBBLE_CORAL_BLOCK;
            }
        }
    }

    // ------------------------------------------------------------------ ground cover
    private void decorate(Terrain t, Terrain.Column c, ChunkData data, int lx, int lz, int x, int z, Material top) {
        int y = c.ground + 1;
        double r = t.rnd(x, z, 21);
        switch (c.zone) {
            case FLOWER -> {
                // the original flower fields: a light 2% sprinkle, plus patches of pink tulips
                if (r >= 0.02) return;
                data.setBlock(lx, y, lz, t.isTulipPatch(x, z) ? Material.PINK_TULIP : FLOWERS[(int) (t.rnd(x, z, 26) * FLOWERS.length)]);
            }
            case CHERRY -> cherryFloor(t, c, data, lx, lz, x, z, y, r);
            default -> {
                // dead land: almost nothing grows, and nothing at all near the lava
                if (c.pondD < 1.8) return;
                if (top == Material.PALE_MOSS_BLOCK && r < 0.40) {
                    data.setBlock(lx, y, lz, Material.PALE_MOSS_CARPET); // original pale moss carpet
                    return;
                }
                if (top != Material.MYCELIUM && top != Material.PALE_MOSS_BLOCK) return;
                // far fewer than before: a lone wither rose, an eyeblossom or a dead bush now and then
                double q = t.rnd(x, z, 30);
                if (q < 0.0015) data.setBlock(lx, y, lz, Material.WITHER_ROSE);
                else if (q < 0.0025) data.setBlock(lx, y, lz, Material.CLOSED_EYEBLOSSOM);
                else if (q < 0.0065) data.setBlock(lx, y, lz, Material.DEAD_BUSH);
            }
        }
    }

    /**
     * Forest floor: fallen petals gather in drifts and around trunks, grass comes in patches and
     * the two flowers only show up in small clumps.
     */
    private void cherryFloor(Terrain t, Terrain.Column c, ChunkData data, int lx, int lz, int x, int z, int y, double r) {
        if (c.pondD < 1.25) return; // keep the shoreline clean

        int clump = t.flowerClump(x, z);
        if (clump != 0 && t.rnd(x, z, 27) < 0.55) {
            data.setBlock(lx, y, lz, clump == 1 ? Material.PINK_TULIP : Material.ALLIUM);
            return;
        }

        double prob = 0;
        double pm = t.petalNoise(x, z);
        if (pm > 0.22) prob = (pm - 0.22) * 0.95;
        int d2 = t.nearCherryTreeDist2(x, z);
        if (d2 > 2 && d2 <= 30) prob += 0.38 * (1 - Math.sqrt(d2) / 5.5);
        prob = Math.min(prob, 0.55);
        if (r < prob) {
            double strength = prob / 0.55;
            int amount = 1 + (int) (t.rnd(x, z, 22) * (1.0 + 3.0 * strength));
            if (amount > 4) amount = 4;
            int face = (int) (t.rnd(x, z, 28) * 4) & 3;
            data.setBlock(lx, y, lz, petals[(amount - 1) * 4 + face]);
            return;
        }

        double grassP = 0.03 + 0.17 * t.grassNoise(x, z);
        if (r < prob + grassP) {
            if (tallUpper != null && t.rnd(x, z, 29) < 0.14) {
                data.setBlock(lx, y, lz, tallLower);
                data.setBlock(lx, y + 1, lz, tallUpper);
            } else {
                data.setBlock(lx, y, lz, Material.SHORT_GRASS);
            }
        }
    }

    // ------------------------------------------------------------------ world hooks
    @Override
    public List<BlockPopulator> getDefaultPopulators(World world) {
        return List.of(new FlowerPopulator());
    }
}
