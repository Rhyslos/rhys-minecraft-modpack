package com.rhyslos.terrain.plan;

/** A finished square of the plan. */
public final class Tile {
    public static final int SIZE = 64;
    /** Used where there's no river or lake. */
    public static final short DRY = Short.MIN_VALUE;

    final int startX;
    final int startZ;

    /** The highest solid block, with decimals. */
    final float[] height = new float[SIZE * SIZE];
    /** The highest block of water in rivers and lakes. */
    final short[] water = new short[SIZE * SIZE];
    /** How high this is above the lowlands. */
    final float[] above = new float[SIZE * SIZE];
    final float[] inland = new float[SIZE * SIZE];
    /** Blocks to the nearest water in a river or lake, up to 99. */
    final float[] shore = new float[SIZE * SIZE];

    /** Blocks to the middle of the nearest road, up to 99. Only in finished tiles. */
    float[] road;
    final float[] swamp = new float[SIZE * SIZE];
    /** Where there are houses. Null when there's no village near. */
    boolean[] village;
    /** The lowest land around each 4 by 4 blocks. Only worked out when someone asks. */
    final float[] lowest = new float[SIZE / 4 * (SIZE / 4)];

    /** How much of the ground is kept whole in each column, plus one. Zero is for the ones nobody has asked about. */
    final byte[] whole = new byte[SIZE * SIZE];
    /** The ways down into caves that come near here. Only worked out when someone asks. */
    volatile Plan.Entrance[] entrances;
    /** The same for the great halls. */
    volatile Halls.Hall[] halls;

    Tile(int startX, int startZ) {
        this.startX = startX;
        this.startZ = startZ;
    }

    public boolean has(int x, int z) {
        return (x & -SIZE) == startX && (z & -SIZE) == startZ;
    }

    public double height(int x, int z) {
        return height[index(x, z)];
    }

    /** Blocks to the middle of the nearest road, up to 99. */
    public double road(int x, int z) {
        return road == null ? 99 : road[index(x, z)];
    }

    /** The same land, ready to have roads cut into it. */
    Tile copy() {
        Tile copy = new Tile(startX, startZ);
        System.arraycopy(height, 0, copy.height, 0, height.length);
        System.arraycopy(water, 0, copy.water, 0, water.length);
        System.arraycopy(shore, 0, copy.shore, 0, shore.length);
        copy.road = new float[SIZE * SIZE];
        java.util.Arrays.fill(copy.road, 99);
        return copy;
    }

    static int index(int x, int z) {
        return (z & SIZE - 1) * SIZE + (x & SIZE - 1);
    }
}
