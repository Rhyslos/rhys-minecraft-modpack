package com.rhyslos.terrain.plan;

/** Smooth random numbers that are always the same for the same place and seed. */
public final class Noise {
    private final long seed;

    Noise(long seed, int salt) {
        this.seed = mix(seed + salt * 0x9E3779B97F4A7C15L);
    }

    static long mix(long value) {
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        return value ^ value >>> 31;
    }

    /** From 0 to 1, with nothing in common between neighbours. */
    double random(int x, int z) {
        return (mix(seed ^ x * 0x632BE59BD9B4E019L ^ z * 0xE220A8397B1DCDAFL) >>> 11) * 0x1.0p-53;
    }

    private static double corner(long hash, double dx, double dz) {
        int turn = (int) (mix(hash) >>> 58);
        return dx * COS[turn] + dz * SIN[turn];
    }

    private static final long ACROSS = 0x632BE59BD9B4E019L;
    private static final long DOWN = 0xE220A8397B1DCDAFL;

    private static final double[] COS = new double[64];
    private static final double[] SIN = new double[64];

    static {
        for (int i = 0; i < 64; i++) {
            COS[i] = Math.cos(i * Math.PI / 32);
            SIN[i] = Math.sin(i * Math.PI / 32);
        }
    }

    /** Hills and dips from about -1 to 1, with about one unit between them. */
    double at(double x, double z) {
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);
        double dx = x - cellX;
        double dz = z - cellZ;
        double u = dx * dx * dx * (dx * (dx * 6 - 15) + 10);
        double v = dz * dz * dz * (dz * (dz * 6 - 15) + 10);
        long west = seed ^ cellX * ACROSS;
        long east = seed ^ (cellX + 1) * ACROSS;
        long north = cellZ * DOWN;
        long south = (cellZ + 1) * DOWN;
        double top = lerp(u, corner(west ^ north, dx, dz), corner(east ^ north, dx - 1, dz));
        double bottom = lerp(u, corner(west ^ south, dx, dz - 1), corner(east ^ south, dx - 1, dz - 1));
        return lerp(v, top, bottom) * 1.45;
    }

    /** The same with smaller and smaller details on top. */
    double layers(double x, double z, int layers) {
        double sum = 0;
        double size = 1;
        double total = 0;
        for (int i = 0; i < layers; i++) {
            sum += at(x + i * 37.3, z - i * 51.7) * size;
            total += size;
            size *= 0.5;
            x *= 2.03;
            z *= 2.03;
        }
        return sum / total;
    }

    /** Sharp crests with valleys between, from 0 to 1. */
    double crests(double x, double z, int layers) {
        double sum = 0;
        double size = 1;
        double total = 0;
        double above = 1;
        for (int i = 0; i < layers; i++) {
            double crest = 1 - Math.min(1, Math.abs(at(x + i * 17.9, z + i * 29.3)) * 1.25);
            crest *= crest;
            sum += crest * size * above;
            total += size;
            above = Math.min(1, crest * 1.6);
            size *= 0.5;
            x *= 2.07;
            z *= 2.07;
        }
        return sum / total;
    }

    static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    /** Goes softly from 0 to 1 while the value goes from one number to another. */
    public static double ease(double from, double to, double value) {
        double t = clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
