package com.rhyslos.terrain.plan;

/**
 * Tells Minecraft what kind of land the plan has made, in the three numbers it picks biomes by.
 * Warmth and rain are still Minecraft's own, so biomes stay as big as they've always been.
 */
public final class Climate {
    private final Plan plan;
    private final Noise variant;
    private final Noise edge;

    public Climate(Plan plan, long seed) {
        this.plan = plan;
        variant = new Noise(seed, 40);
        edge = new Noise(seed, 41);
    }

    /** From deep sea to far inland. */
    public double continents(int x, int z) {
        double inland = plan.inland(x, z);
        boolean river = plan.water(x, z) != Tile.DRY;
        if (inland < -0.33) {
            return -0.6;
        }
        if (inland < 0 && !river) {
            return -0.32;
        }
        if (inland < 0.03) {
            return -0.15;
        }
        return inland < 0.16 ? -0.04 : inland < 0.75 ? 0.15 : 0.5;
    }

    /** Low in the mountains, and high where it's flat. */
    public double erosion(int x, int z) {
        if (plan.water(x, z) != Tile.DRY) {
            return 0.2;
        }
        if (plan.swamp(x, z) > 0.5) {
            return 0.75;
        }
        double above = height(x, z);
        return above > 84 ? -0.9 : above > 66 ? -0.55 : above > 20 ? -0.3 : 0.15;
    }

    /** Close to zero in rivers, and far from it on peaks. Which side of zero it's on picks between two versions of a biome. */
    public double ridges(int x, int z) {
        if (plan.water(x, z) != Tile.DRY) {
            return 0;
        }
        double above = height(x, z);
        double far = plan.inland(x, z) < 0.03 ? 0.15 : above > 104 ? 0.66 : above > 20 && above <= 66 ? 0.48 : 0.33;
        return variant.layers(x / 560.0, z / 560.0, 2) < 0 ? -far : far;
    }

    /** Uneven, so the borders don't follow the height in a perfect line. */
    private double height(int x, int z) {
        return plan.above(x, z) + edge.layers(x / 48.0, z / 48.0, 2) * 9;
    }
}
