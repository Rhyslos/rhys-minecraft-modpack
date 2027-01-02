package com.rhyslos.rhylib.shared;

import java.util.List;
import java.util.function.Supplier;

/**
 * Lets the terrain mod and the mods that build roads plan together, before any land is made.
 * The terrain mod tells how the land is going to be, and then shapes it to fit the roads.
 */
public final class Landscape {
    /** Returned when there's no river or lake. */
    public static final int DRY = Integer.MIN_VALUE;

    /** A mod that decides how the land looks. Everything here is before roads are cut into it. */
    public interface Land {
        /** The highest solid block. */
        int ground(int x, int z);

        /** The highest block of water in a river, a lake or the sea, or {@link #DRY}. */
        int water(int x, int z);

        /** The same, but it's fine to be a few blocks off and to miss small streams. For searching through a lot of land. */
        default int roughGround(int x, int z) {
            return ground(x, z);
        }

        default int roughWater(int x, int z) {
            return water(x, z);
        }

        /** Whether the land around here is gentle enough for a village. */
        boolean allowsVillage(int x, int z);
    }

    /**
     * A road through the land.
     *
     * @param x     one point for about every block
     * @param y     how high up the road is at each point, which can be half a block
     * @param open  whether the road is built at each point
     * @param shape how much the land should follow the road at each point, from 0 to 1. Less inside villages.
     */
    public record Way(int[] x, int[] z, float[] y, boolean[] open, float[] shape, int minX, int minZ, int maxX, int maxZ) {
    }

    /** A mod that makes roads. Has to give the same answer every time, and only from the seed. */
    public interface Roads {
        List<Way> near(int minX, int minZ, int maxX, int maxZ);

        /** The harbour of the village closest to here, if it has one: where its shore is, and which way the water is as 1, 0 or -1. Otherwise null. */
        default int[] harbour(int x, int z) {
            return null;
        }

        /** False until the world has started. Land asked about before that isn't kept. */
        boolean isReady();
    }

    private static volatile Land land;
    private static volatile Roads roads;

    private static final ThreadLocal<Boolean> BEFORE_ROADS = ThreadLocal.withInitial(() -> false);

    private Landscape() {
    }

    /** Asks about the land without any roads in it. Roads have to do this while they're being planned, or they'd wait for themselves. */
    public static <T> T beforeRoads(Supplier<T> question) {
        boolean already = BEFORE_ROADS.get();
        BEFORE_ROADS.set(true);
        try {
            return question.get();
        } finally {
            BEFORE_ROADS.set(already);
        }
    }

    public static boolean isBeforeRoads() {
        return BEFORE_ROADS.get();
    }

    /** Null is for a world that isn't planned. */
    public static void setLand(Land current) {
        land = current;
    }

    /** Null when the terrain mod isn't there, or this world doesn't use it. */
    public static Land land() {
        return land;
    }

    public static void setRoads(Roads maker) {
        roads = maker;
    }

    public static Roads roads() {
        return roads;
    }
}
