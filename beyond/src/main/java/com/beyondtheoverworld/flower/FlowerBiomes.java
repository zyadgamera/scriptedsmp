package com.beyondtheoverworld.flower;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.List;

/**
 * Gives each zone a real vanilla biome, so grass / leaf colours, sky and fog actually match
 * (the old version left everything as one default biome, which is why the withered land never
 * looked dead and the cherry grass looked wrong).
 */
public final class FlowerBiomes extends BiomeProvider {
    private static final class Last {
        long seed;
        int x = Integer.MIN_VALUE;
        int z = Integer.MIN_VALUE;
        Terrain.Zone zone = Terrain.Zone.FLOWER;
    }

    private final ThreadLocal<Last> last = ThreadLocal.withInitial(Last::new);

    @Override
    public Biome getBiome(WorldInfo info, int x, int y, int z) {
        Last l = last.get();
        if (l.x != x || l.z != z || l.seed != info.getSeed()) {
            l.zone = Terrain.of(info.getSeed()).zone(x, z);
            l.x = x;
            l.z = z;
            l.seed = info.getSeed();
        }
        return biomeFor(l.zone);
    }

    public static Biome biomeFor(Terrain.Zone zone) {
        return switch (zone) {
            case FLOWER -> Biome.PLAINS; // neutral, keeps the flower fields looking like they always did
            case CHERRY -> Biome.CHERRY_GROVE;
            case WITHERED -> Biome.PALE_GARDEN;
        };
    }

    @Override
    public List<Biome> getBiomes(WorldInfo info) {
        return List.of(Biome.PLAINS, Biome.CHERRY_GROVE, Biome.PALE_GARDEN);
    }
}
