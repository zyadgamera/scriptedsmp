package com.beyondtheoverworld.flower;

import java.util.Random;

/**
 * Small improved-Perlin 2D noise. Immutable after construction, so it is safe to call from any
 * chunk-generation thread (the old plugin rebuilt a shared table on every call, which was both slow
 * and not thread safe).
 */
final class Noise {
    private final int[] p = new int[512];

    Noise(long seed) {
        Random r = new Random(seed);
        int[] a = new int[256];
        for (int i = 0; i < 256; i++) a[i] = i;
        for (int i = 255; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        for (int i = 0; i < 512; i++) p[i] = a[i & 255];
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static double grad(int h, double x, double z) {
        switch (h & 7) {
            case 0: return x + z;
            case 1: return x - z;
            case 2: return -x + z;
            case 3: return -x - z;
            case 4: return x;
            case 5: return -x;
            case 6: return z;
            default: return -z;
        }
    }

    /** Single octave, roughly -1..1. */
    double noise(double x, double z) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double xf = x - xi;
        double zf = z - zi;
        int xx = xi & 255;
        int zz = zi & 255;
        double u = fade(xf);
        double v = fade(zf);
        int aa = p[p[xx] + zz];
        int ab = p[p[xx] + zz + 1];
        int ba = p[p[xx + 1] + zz];
        int bb = p[p[xx + 1] + zz + 1];
        double r = lerp(v,
            lerp(u, grad(aa, xf, zf), grad(ba, xf - 1, zf)),
            lerp(u, grad(ab, xf, zf - 1), grad(bb, xf - 1, zf - 1)));
        r *= 0.9;
        return r < -1 ? -1 : Math.min(r, 1);
    }

    /** Fractal sum, normalised so the result stays inside -1..1. */
    double fbm(double x, double z, int octaves) {
        double sum = 0, amp = 1, norm = 0, f = 1;
        for (int i = 0; i < octaves; i++) {
            sum += noise(x * f + i * 37.1, z * f - i * 19.3) * amp;
            norm += amp;
            amp *= 0.5;
            f *= 2.0;
        }
        return sum / norm;
    }
}
