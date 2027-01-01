package com.rhyslos.terrain.plan;

import java.util.List;

import static com.rhyslos.terrain.plan.Noise.clamp;
import static com.rhyslos.terrain.plan.Noise.ease;
import static com.rhyslos.terrain.plan.Noise.lerp;

/**
 * Shapes the land to fit the roads. On gentle ground that's only soft banks. On a mountainside the road
 * gets a flat shelf, with a wall of rock above it and a drop below it.
 */
final class Cutter {
    /** How far from a road the land can change. */
    static final int REACH = 30;

    private Cutter() {
    }

    static Tile cut(Plan plan, List<Way> ways, int startX, int startZ) {
        Tile base = plan.tile(startX, startZ);
        Tile tile = base.copy();
        int size = Tile.SIZE;
        Way[] nearest = new Way[size * size];
        int[] point = new int[size * size];
        for (Way way : ways) {
            for (int p = 0; p < way.x().length; p++) {
                int px = way.x()[p] - startX;
                int pz = way.z()[p] - startZ;
                if (!way.open()[p] || px < -REACH || pz < -REACH || px >= size + REACH || pz >= size + REACH) {
                    continue;
                }
                for (int z = Math.max(0, pz - REACH); z < Math.min(size, pz + REACH); z++) {
                    for (int x = Math.max(0, px - REACH); x < Math.min(size, px + REACH); x++) {
                        int i = Tile.index(x, z);
                        float distance = (x - px) * (x - px) + (z - pz) * (z - pz);
                        if (nearest[i] == null || distance < tile.road[i]) {
                            tile.road[i] = distance;
                            nearest[i] = way;
                            point[i] = p;
                        }
                    }
                }
            }
        }
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int i = Tile.index(x, z);
                Way way = nearest[i];
                if (way == null) {
                    continue;
                }
                double distance = Math.sqrt(tile.road[i]);
                tile.road[i] = (float) Math.min(99, distance);
                int p = point[i];
                double follow = way.shape()[p];
                if (tile.water[i] != Tile.DRY || follow <= 0 || distance >= REACH) {
                    continue;
                }
                double height = tile.height[i];
                // The floor of a half step, so the slab on top makes up the rest.
                double road = Math.floor(way.y()[p]);
                double ledge = ease(0.3, 0.75, across(plan, way, p)) * ease(0, 1, follow);
                double half = lerp(ledge, 2.4, plan.shape().ledge() / 2.0);
                double out = distance - half;
                double shaped;
                if (out <= 0) {
                    shaped = road;
                } else {
                    double steep = lerp(ledge, 0.55, 3.6);
                    // Makes the cliff a bit taller than the mountainside was, above and below.
                    double more = ledge * 7 * (1 - ease(5, REACH - half - 2, out)) * clamp((height - road) / 3, -1, 1);
                    shaped = clamp(height + more, road - out * steep, road + out * steep);
                }
                shaped = lerp(ease(REACH - 16, REACH - 1, distance), shaped, height);
                if (tile.shore[i] < 7 || height < Shape.SEA + 1) {
                    // Never opens the side of a river.
                    shaped = Math.max(shaped, height);
                }
                tile.height[i] = (float) lerp(follow, height, shaped);
            }
        }
        return tile;
    }

    /** How steep the land is from one side of the road to the other. */
    private static double across(Plan plan, Way way, int p) {
        int last = way.x().length - 1;
        int a = Math.max(0, p - 5);
        int b = Math.min(last, p + 5);
        double dx = way.x()[b] - way.x()[a];
        double dz = way.z()[b] - way.z()[a];
        double length = Math.max(1, Math.hypot(dx, dz));
        int sideX = (int) Math.round(-dz / length * 7);
        int sideZ = (int) Math.round(dx / length * 7);
        return Math.abs(plan.height(way.x()[p] + sideX, way.z()[p] + sideZ) - plan.height(way.x()[p] - sideX, way.z()[p] - sideZ)) / 14;
    }
}
