package com.rhyslos.villagers.roads;

/**
 * A stretch of calm shore where a village can have its harbour. The land is never changed to make room for one,
 * so it has to be level, and the water has to be wide and deep enough for boats.
 *
 * @param x    the edge of the water in the middle of the harbour
 * @param outX the way out on the water. One of these two is 0, and the other is 1 or -1.
 */
public record Shore(int x, int z, int outX, int outZ) {
    /** The highest block of water in the sea, rivers and lakes. */
    public static final int WATER = 62;
    private static final int NEAREST = 44;
    private static final int FARTHEST = 92;
    /** Blocks along the shore to each side that the harbour takes. */
    public static final int HALF = 26;
    /** How far out the pier goes. */
    public static final int PIER = 25;

    /** A spot in the harbour: this many blocks along the shore, and this many out from the edge of the water. */
    public int worldX(int along, int out) {
        return x + outX * out - outZ * along;
    }

    public int worldZ(int along, int out) {
        return z + outZ * out + outX * along;
    }

    /** The best place for a harbour near the middle of a village, or null. */
    public static Shore find(Route.Land land, int x, int z) {
        Shore best = null;
        double least = 22;
        for (int side = 0; side < 4; side++) {
            int outX = side == 0 ? 1 : side == 1 ? -1 : 0;
            int outZ = side == 2 ? 1 : side == 3 ? -1 : 0;
            for (int along = -32; along <= 32; along += 8) {
                int startX = x - outZ * along;
                int startZ = z + outX * along;
                int edge = edge(land, startX, startZ, outX, outZ);
                if (edge < 0) {
                    continue;
                }
                Shore shore = new Shore(startX + outX * edge, startZ + outZ * edge, outX, outZ);
                double rough = shore.rough(land) + Math.abs(along) * 0.15 + Math.abs(edge - 60) * 0.1;
                if (rough < least) {
                    least = rough;
                    best = shore;
                }
            }
        }
        return best;
    }

    private static boolean isWet(Route.Land land, int x, int z) {
        return land.roughWater(x, z) == WATER;
    }

    /** Blocks to the edge of the water, or -1 if it's too close or too far away. */
    private static int edge(Route.Land land, int x, int z, int outX, int outZ) {
        if (isWet(land, x + outX * (NEAREST - 1), z + outZ * (NEAREST - 1))) {
            return -1;
        }
        for (int out = NEAREST; out <= FARTHEST; out += 6) {
            if (isWet(land, x + outX * out, z + outZ * out)) {
                while (isWet(land, x + outX * (out - 1), z + outZ * (out - 1))) {
                    out--;
                }
                return out;
            }
        }
        return -1;
    }

    /** How far this is from being a perfect harbour. 99 is no harbour at all. */
    private double rough(Route.Land land) {
        double rough = 0;
        // Open water all the way out past the pier.
        for (int out = 10; out <= PIER + 17; out += 8) {
            for (int along = -HALF; along <= HALF; along += 13) {
                if (!isWet(land, worldX(along, out), worldZ(along, out))) {
                    if (Math.abs(along) < HALF && out < PIER + 8) {
                        return 99;
                    }
                    rough += 4;
                }
            }
        }
        // A shore that's fairly straight, with low ground behind it.
        for (int along = -21; along <= 21; along += 7) {
            int edge = 0;
            while (edge > -12 && isWet(land, worldX(along, edge), worldZ(along, edge))) {
                edge--;
            }
            while (edge < 12 && !isWet(land, worldX(along, edge), worldZ(along, edge))) {
                edge++;
            }
            if (Math.abs(edge) >= 9) {
                return 99;
            }
            rough += Math.abs(edge) * 0.5;
            int ground = land.roughGround(worldX(along, edge - 5), worldZ(along, edge - 5));
            if (ground > WATER + 3) {
                return 99;
            }
            rough += Math.max(0, ground - WATER - 2);
        }
        // Last, because the real bottom takes longer to work out.
        for (int along = -7; along <= 7; along += 7) {
            if (land.ground(worldX(along, PIER - 4), worldZ(along, PIER - 4)) > WATER - 3) {
                return 99;
            }
        }
        return rough;
    }
}
