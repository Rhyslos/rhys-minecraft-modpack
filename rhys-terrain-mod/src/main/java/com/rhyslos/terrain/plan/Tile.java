package com.rhyslos.terrain.plan;

/** A finished square of the plan. */
public final class Tile {
    public static final int SIZE = 64;
    /** Used where there's no river or lake. */
    public static final short DRY = Short.MIN_VALUE;

    /** The highest solid block, with decimals. */
    final float[] height = new float[SIZE * SIZE];
    /** The highest block of water in rivers and lakes. */
    final short[] water = new short[SIZE * SIZE];
    /** How high this is above the lowlands. */
    final float[] above = new float[SIZE * SIZE];
    final float[] inland = new float[SIZE * SIZE];
    /** Blocks to the nearest water in a river or lake, up to 99. */
    final float[] shore = new float[SIZE * SIZE];

    final float[] swamp = new float[SIZE * SIZE];
    /** The lowest land around each 4 by 4 blocks. Only worked out when someone asks. */
    volatile float[] lowest;

    static int index(int x, int z) {
        return (z & SIZE - 1) * SIZE + (x & SIZE - 1);
    }
}
