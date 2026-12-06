package com.beyondtheoverworld.flower;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The shape of the Flower Dimension: which zone a column is in, how high the ground is, where the
 * ponds / lava pools are and where trees go. Pure Java (no Bukkit types) so it is cheap, thread
 * safe and can be tested on its own. Everything is a pure function of (seed, x, z), which is what
 * keeps chunk borders seamless.
 */
public final class Terrain {
    public enum Zone { FLOWER, CHERRY, WITHERED }

    public static final int NONE = Integer.MIN_VALUE;
    /** zone value (0..1) where flower turns into cherry, and cherry into withered */
    public static final double T_CHERRY = 0.515;
    public static final double T_WITHERED = 0.590;
    private static final double BLEND = 0.035;

    static final int POND_CELL = 48;
    public static final int CHERRY_CELL = 8;
    public static final int DEAD_CELL = 14;
    private static final int FLOWER_CLUMP_CELL = 13;

    private static final ConcurrentHashMap<Long, Terrain> CACHE = new ConcurrentHashMap<>();

    public static Terrain of(long seed) {
        return CACHE.computeIfAbsent(seed, Terrain::new);
    }

    /** One column of the world. */
    public static final class Column {
        public final Zone zone;
        public final double zoneValue;
        /** top solid block (the pond / pool bed when there is liquid on top) */
        public int ground;
        /** top liquid block, or NONE */
        public int liquidTop = NONE;
        public boolean lava;
        /** distance to the nearest pond centre in pond-radius units (<1 inside, 99 = no pond near) */
        public double pondD = 99;

        Column(Zone zone, double zoneValue) {
            this.zone = zone;
            this.zoneValue = zoneValue;
        }
    }

    private record Pond(int x, int z, double radius, int level, boolean lava, double phase) {}

    private static final Pond NO_POND = new Pond(0, 0, 0, 0, false, 0);

    public final long seed;
    private final Noise zoneN, warpA, warpB, hillA, hillB, fineN, ridgeN, patchN, grassN, surfN, forestN, tulipN;
    private final ConcurrentHashMap<Long, Pond> ponds = new ConcurrentHashMap<>();

    private Terrain(long seed) {
        this.seed = seed;
        zoneN = new Noise(seed ^ 0x5DEECE66DL);
        warpA = new Noise(seed + 101);
        warpB = new Noise(seed + 202);
        hillA = new Noise(seed + 303);
        hillB = new Noise(seed + 404);
        fineN = new Noise(seed + 505);
        ridgeN = new Noise(seed + 606);
        patchN = new Noise(seed + 707);
        grassN = new Noise(seed + 808);
        surfN = new Noise(seed + 909);
        forestN = new Noise(seed + 1010);
        tulipN = new Noise(seed + 1111);
    }

    // ------------------------------------------------------------------ helpers
    /** deterministic 0..1 value for a position, no Random objects needed */
    public static double rnd(long seed, int x, int z, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    public double rnd(int x, int z, int salt) {
        return rnd(seed, x, z, salt);
    }

    static double smooth(double e0, double e1, double x) {
        double t = (x - e0) / (e1 - e0);
        t = t < 0 ? 0 : Math.min(t, 1);
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ zones
    /** 0..1, low = flower, middle = cherry, high = withered. Domain warped so borders are not straight. */
    public double zoneValue(int x, int z) {
        double wx = x + warpA.fbm(x * 0.0006, z * 0.0006, 2) * 220;
        double wz = z + warpB.fbm(x * 0.0006 + 40.0, z * 0.0006 - 17.0, 2) * 220;
        return 0.5 + 0.5 * zoneN.fbm(wx * 0.0004, wz * 0.0004, 3);
    }

    public static Zone zoneOf(double v) {
        return v < T_CHERRY ? Zone.FLOWER : v < T_WITHERED ? Zone.CHERRY : Zone.WITHERED;
    }

    public Zone zone(int x, int z) {
        return zoneOf(zoneValue(x, z));
    }

    // ------------------------------------------------------------------ height
    private double baseHeight(int x, int z, double v) {
        double wW = smooth(T_WITHERED - BLEND, T_WITHERED + BLEND, v);
        double wC = smooth(T_CHERRY - BLEND, T_CHERRY + BLEND, v) - wW;
        double wF = 1.0 - wC - wW;
        double broad = hillA.fbm(x * 0.0052, z * 0.0052, 3);
        double mid = hillB.fbm(x * 0.0165, z * 0.0165, 2);
        double fine = fineN.noise(x * 0.06, z * 0.06);
        double base = wF * 70 + wC * 71 + wW * 67;
        double a = wF * 34 + wC * 30 + wW * 38;
        double b = wF * 11 + wC * 12 + wW * 14;
        double c = wF * 1.6 + wC * 1.9 + wW * 2.8;
        double h = base + a * broad + b * mid + c * fine;
        if (wW > 0.001) {
            double r = ridgeN.fbm(x * 0.007, z * 0.007, 2);
            h += wW * Math.max(0, r - 0.25) * 50;
        }
        return h;
    }

    private static int clampH(int h) {
        return Math.max(40, Math.min(300, h));
    }

    // ------------------------------------------------------------------ ponds / lava pools
    private Pond pond(int cx, int cz) {
        long key = ((long) cx << 32) ^ (cz & 0xffffffffL);
        Pond p = ponds.get(key);
        if (p != null) return p;
        p = makePond(cx, cz);
        if (ponds.size() > 50_000) ponds.clear();
        ponds.put(key, p);
        return p;
    }

    private Pond makePond(int cx, int cz) {
        int px = cx * POND_CELL + 10 + (int) (rnd(cx, cz, 2) * 28);
        int pz = cz * POND_CELL + 10 + (int) (rnd(cx, cz, 3) * 28);
        double v = zoneValue(px, pz);
        // stay well inside one zone so a lake never straddles two looks
        if (Math.abs(v - T_CHERRY) < 0.012 || Math.abs(v - T_WITHERED) < 0.012) return NO_POND;
        Zone zn = zoneOf(v);
        // flower fields keep their original look: lakes there are very rare
        double chance = zn == Zone.FLOWER ? 0.05 : zn == Zone.CHERRY ? 0.55 : 0.80;
        if (rnd(cx, cz, 1) > chance) return NO_POND;
        double radius = zn == Zone.FLOWER ? 6 + rnd(cx, cz, 4) * 7
            : zn == Zone.CHERRY ? 3 + rnd(cx, cz, 4) * 3.5
            : 4 + rnd(cx, cz, 4) * 4.5;
        int hc = (int) Math.floor(baseHeight(px, pz, v));
        int lo = hc, hi = hc;
        int sum = hc;
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4;
            int sx = px + (int) Math.round(Math.cos(ang) * radius * 1.4);
            int sz = pz + (int) Math.round(Math.sin(ang) * radius * 1.4);
            int h = (int) Math.floor(baseHeight(sx, sz, zoneValue(sx, sz)));
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
            sum += h;
        }
        if (hi - lo > (zn == Zone.FLOWER ? 6 : 9)) return NO_POND; // too steep to flatten nicely
        // the liquid surface sits level with the ground around it (like a vanilla lake),
        // the land around the pond is levelled to match
        return new Pond(px, pz, radius, (int) Math.round(sum / 9.0), zn == Zone.WITHERED, rnd(cx, cz, 5) * 6.2832);
    }

    // ------------------------------------------------------------------ column
    public Column column(int x, int z) {
        double v = zoneValue(x, z);
        Column c = new Column(zoneOf(v), v);
        int g = clampH((int) Math.floor(baseHeight(x, z, v)));

        int cx0 = Math.floorDiv(x, POND_CELL);
        int cz0 = Math.floorDiv(z, POND_CELL);
        Pond best = null;
        double bd = 99;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Pond p = pond(cx0 + dx, cz0 + dz);
                if (p == NO_POND) continue;
                double ddx = x - p.x, ddz = z - p.z;
                double d2 = ddx * ddx + ddz * ddz;
                double maxR = p.radius * 3.0;
                if (d2 > maxR * maxR) continue;
                double a = Math.atan2(ddz, ddx);
                double rEff = p.radius * (1 + 0.28 * Math.sin(3 * a + p.phase) + 0.16 * Math.sin(5 * a + 2 * p.phase));
                double d = Math.sqrt(d2) / rEff;
                if (d < bd) {
                    bd = d;
                    best = p;
                }
            }
        }
        if (best != null && bd < 2.0) {
            if (bd < 1.0) {
                // shallow bowl: 1 block deep at the edge, 3 in the middle, liquid top level with the shore
                int depth = 1 + (int) Math.round(2.0 * (1 - bd * bd));
                g = best.level - depth;
                c.liquidTop = best.level;
                c.lava = best.lava;
            } else {
                // flat shore at exactly the liquid level, easing back into the natural hills
                double f = 1 - smooth(1.2, 2.2, bd);
                g = (int) Math.round(g + f * (best.level - g));
            }
            c.pondD = bd;
        }
        c.ground = clampH(g);
        return c;
    }

    // ------------------------------------------------------------------ decoration masks
    /** flower zone: patches that are pink tulips instead of the usual mix */
    public boolean isTulipPatch(int x, int z) {
        // rare, like the original (a fraction of a percent of the flower fields)
        return tulipN.fbm(x * 0.022 + 310, z * 0.022 + 290, 3) > 0.46;
    }

    /** -1..1, positive = petal drift area */
    public double petalNoise(int x, int z) {
        return patchN.noise(x * 0.075, z * 0.075);
    }

    /** 0..1 grass patchiness for the cherry forest floor */
    public double grassNoise(int x, int z) {
        double n = grassN.noise(x * 0.06 + 100, z * 0.06 - 70);
        return n < 0 ? 0 : n;
    }

    /** withered ground variation, -1..1 */
    public double surfaceNoise(int x, int z) {
        return surfN.fbm(x * 0.045, z * 0.045, 2);
    }

    /** 0..1 how forested this spot is (glades vs groves) */
    public double forestDensity(int x, int z) {
        return smooth(-0.30, 0.35, forestN.fbm(x * 0.010, z * 0.010, 2));
    }

    /**
     * 0 = no flower here; 1 or 2 = one of the two cherry flowers. Flowers come in small clumps
     * (one clump per few hundred blocks) instead of being sprinkled everywhere.
     */
    public int flowerClump(int x, int z) {
        int cx = Math.floorDiv(x, FLOWER_CLUMP_CELL);
        int cz = Math.floorDiv(z, FLOWER_CLUMP_CELL);
        if (rnd(cx, cz, 31) >= 0.28) return 0;
        int px = cx * FLOWER_CLUMP_CELL + 3 + (int) (rnd(cx, cz, 32) * 7);
        int pz = cz * FLOWER_CLUMP_CELL + 3 + (int) (rnd(cx, cz, 33) * 7);
        double dx = x - px, dz = z - pz;
        if (dx * dx + dz * dz > 2.6) return 0;
        return rnd(cx, cz, 34) < 0.5 ? 1 : 2;
    }

    // ------------------------------------------------------------------ trees
    /** cherry tree trunk position for grid cell (cx, cz), or null */
    public int[] cherryTree(int cx, int cz) {
        double d = forestDensity(cx * CHERRY_CELL + CHERRY_CELL / 2, cz * CHERRY_CELL + CHERRY_CELL / 2);
        if (rnd(cx, cz, 11) > 0.10 + 0.65 * d) return null;
        int px = cx * CHERRY_CELL + 1 + (int) (rnd(cx, cz, 12) * (CHERRY_CELL - 2));
        int pz = cz * CHERRY_CELL + 1 + (int) (rnd(cx, cz, 13) * (CHERRY_CELL - 2));
        return new int[]{px, pz};
    }

    /** dead tree trunk position for grid cell (cx, cz), or null (very sparse) */
    public int[] deadTree(int cx, int cz) {
        double d = forestDensity(cx * DEAD_CELL + DEAD_CELL / 2, cz * DEAD_CELL + DEAD_CELL / 2);
        if (rnd(cx, cz, 21) > 0.14 + 0.20 * d) return null;
        int px = cx * DEAD_CELL + 2 + (int) (rnd(cx, cz, 22) * (DEAD_CELL - 4));
        int pz = cz * DEAD_CELL + 2 + (int) (rnd(cx, cz, 23) * (DEAD_CELL - 4));
        return new int[]{px, pz};
    }

    public static final int RELIC_CELL = 24;

    /**
     * Creepy leftovers for the withered lands, one per grid cell at most: {x, z, kind} with kind
     * 0 = skull on a stake, 1 = pile of bones, 2 = fallen log. Or null.
     */
    public int[] relic(int cx, int cz) {
        if (rnd(cx, cz, 51) > 0.5) return null;
        int px = cx * RELIC_CELL + 3 + (int) (rnd(cx, cz, 52) * (RELIC_CELL - 6));
        int pz = cz * RELIC_CELL + 3 + (int) (rnd(cx, cz, 53) * (RELIC_CELL - 6));
        double k = rnd(cx, cz, 54);
        return new int[]{px, pz, k < 0.4 ? 0 : k < 0.75 ? 1 : 2};
    }

    /** squared distance to the nearest cherry trunk, or Integer.MAX_VALUE if none within reach */
    public int nearCherryTreeDist2(int x, int z) {
        int cx0 = Math.floorDiv(x, CHERRY_CELL);
        int cz0 = Math.floorDiv(z, CHERRY_CELL);
        int best = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int[] t = cherryTree(cx0 + dx, cz0 + dz);
                if (t == null) continue;
                int ddx = x - t[0], ddz = z - t[1];
                best = Math.min(best, ddx * ddx + ddz * ddz);
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ searching
    /**
     * Finds the nearest column of the given zone by walking square rings around (cx, cz).
     * Pure maths, so it can run off the main thread. Returns {x, z} or null.
     */
    public int[] find(int cx, int cz, Zone target, int maxRadius) {
        if (matches(cx, cz, target)) return new int[]{cx, cz};
        int step = 64;
        for (int r = step; r <= maxRadius; r += step) {
            for (int i = -r; i <= r; i += step) {
                if (matches(cx + i, cz - r, target)) return new int[]{cx + i, cz - r};
                if (matches(cx + i, cz + r, target)) return new int[]{cx + i, cz + r};
                if (matches(cx - r, cz + i, target)) return new int[]{cx - r, cz + i};
                if (matches(cx + r, cz + i, target)) return new int[]{cx + r, cz + i};
            }
        }
        return null;
    }

    private boolean matches(int x, int z, Zone target) {
        double v = zoneValue(x, z);
        if (zoneOf(v) != target) return false;
        // land a little inside the zone, not on the very border
        return Math.abs(v - T_CHERRY) > 0.012 && Math.abs(v - T_WITHERED) > 0.012;
    }
}
