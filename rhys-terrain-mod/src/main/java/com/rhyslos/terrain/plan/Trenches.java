package com.rhyslos.terrain.plan;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.rhyslos.terrain.plan.Noise.clamp;
import static com.rhyslos.terrain.plan.Noise.ease;
import static com.rhyslos.terrain.plan.Noise.lerp;

/** The reef trenches. Each one is a thing in one place, so none of them is too small, and all of them lie where the sea is the right depth. */
final class Trenches {
    /** The sea around one has to have its floor between these. */
    static final double SHALLOWEST = 22;
    static final double DEEPEST = 7;
    /** 160 blocks under the surface. */
    private static final double BOTTOM = Shape.SEA - 160;
    /** At most one in every square this wide, and never close to its edge. */
    private static final int APART = 1450;
    private static final int MARGIN = 540;
    /** Blocks between two points on the line along the middle. */
    private static final int STEP = 10;
    /** Out to here the sea floor around it has corals. */
    static final double GARDEN = 42;

    /** A wide step in one of the walls. */
    private record Plateau(double x, double z, double turnX, double turnZ, double longest, double wide, double level) {
    }

    private record Trench(double[] x, double[] z, double half, Plateau[] plateaus, double minX, double minZ, double maxX, double maxZ) {
    }

    private static final Trench NONE = new Trench(new double[0], new double[0], 0, new Plateau[0], 1, 1, 0, 0);

    /** What one place is like: blocks outside the edge, or below zero inside it, and the height of the ground there. */
    record Spot(double out, double height) {
    }

    interface Sea {
        /** How high up the sea floor is without hills, or anything above the surface where there's no deep enough sea. */
        double floor(double x, double z);
    }

    private final Noise noise;
    private final Sea sea;
    private final Map<Long, Trench> known = new ConcurrentHashMap<>();

    Trenches(long seed, Sea sea) {
        noise = new Noise(seed, 46);
        this.sea = sea;
    }

    private Trench trench(double x, double z) {
        int cellX = (int) Math.floor(x / APART);
        int cellZ = (int) Math.floor(z / APART);
        long key = (long) cellX << 32 | cellZ & 0xffffffffL;
        Trench trench = known.get(key);
        if (trench == null) {
            trench = make(cellX, cellZ);
            known.put(key, trench);
        }
        return trench;
    }

    /** The middle of the trench in the same large square as this, as x and z, or null if it has none. */
    int[] in(double x, double z) {
        Trench trench = trench(x, z);
        return trench == NONE ? null : new int[]{(int) trench.x[trench.x.length / 2], (int) trench.z[trench.z.length / 2]};
    }

    private Trench make(int cellX, int cellZ) {
        for (int i = 0; i < 150; i++) {
            int row = cellX * 101 + i;
            double x = cellX * (double) APART + MARGIN + noise.random(row, cellZ * 7) * (APART - 2 * MARGIN);
            double z = cellZ * (double) APART + MARGIN + noise.random(row, cellZ * 7 + 1) * (APART - 2 * MARGIN);
            if (!isRight(x, z)) {
                continue;
            }
            // Long ones are tried first, and a short one has to do where there's less room.
            double longest = (i < 50 ? 620 : 420) + 380 * (i < 50 ? noise.random(row, cellZ * 7 + 2) : 0.3 * noise.random(row, cellZ * 7 + 2));
            double turn = noise.random(row, cellZ * 7 + 3) * Math.PI * 2;
            int points = (int) (longest / STEP);
            double[] lineX = new double[points];
            double[] lineZ = new double[points];
            int middle = points / 2;
            lineX[middle] = x;
            lineZ[middle] = z;
            boolean right = true;
            // It bends slowly to both sides, from the middle and out.
            for (int p = 1; p <= middle && right; p++) {
                for (int side = -1; side <= 1; side += 2) {
                    int at = middle + side * p;
                    if (at < 0 || at >= points) {
                        continue;
                    }
                    double bend = turn + 0.85 * noise.at(at * STEP / 190.0, row * 3.7 + cellZ) + 0.35 * noise.at(at * STEP / 60.0, row * 3.7 + cellZ + 50);
                    lineX[at] = lineX[at - side] + side * Math.cos(bend) * STEP;
                    lineZ[at] = lineZ[at - side] + side * Math.sin(bend) * STEP;
                    right &= p % 3 != 0 || isRight(lineX[at], lineZ[at]);
                }
            }
            if (right) {
                return finish(lineX, lineZ, row, cellZ);
            }
        }
        return NONE;
    }

    private boolean isRight(double x, double z) {
        double floor = sea.floor(x, z);
        return floor > DEEPEST && floor < SHALLOWEST;
    }

    private Trench finish(double[] x, double[] z, int row, int cellZ) {
        double half = 18 + 7 * noise.random(row, cellZ * 7 + 4);
        int count = (int) (x.length * STEP / 125.0);
        Plateau[] plateaus = new Plateau[count];
        boolean side = noise.random(row, cellZ * 7 + 5) < 0.5;
        for (int i = 0; i < count; i++) {
            int at = (int) clamp((i + 0.35 + 0.3 * noise.random(row * 31 + i, cellZ * 7)) * x.length / count, 2, x.length - 3);
            double dx = x[at + 1] - x[at - 1];
            double dz = z[at + 1] - z[at - 1];
            double far = Math.hypot(dx, dz);
            // One in three is large. They take turns, so the middle stays open all the way down.
            boolean large = noise.random(row * 31 + i, cellZ * 7 + 1) < 0.34;
            double longest = large ? 40 : 15 + 15 * noise.random(row * 31 + i, cellZ * 7 + 2);
            double wide = large ? 18 : 10 + 5 * noise.random(row * 31 + i, cellZ * 7 + 3);
            double level = lerp(0.18 + 0.6 * noise.random(row * 31 + i, cellZ * 7 + 4), 12, BOTTOM);
            double to = half * width(at * STEP, x.length * STEP) * (side ? 1 : -1);
            plateaus[i] = new Plateau(x[at] - dz / far * to, z[at] + dx / far * to, dx / far, dz / far, longest / 2 + 3, wide + 5, level);
            side = !side;
        }
        double minX = 1e9;
        double minZ = 1e9;
        double maxX = -1e9;
        double maxZ = -1e9;
        for (int i = 0; i < x.length; i++) {
            minX = Math.min(minX, x[i]);
            maxX = Math.max(maxX, x[i]);
            minZ = Math.min(minZ, z[i]);
            maxZ = Math.max(maxZ, z[i]);
        }
        double reach = 90;
        return new Trench(x, z, half, plateaus, minX - reach, minZ - reach, maxX + reach, maxZ + reach);
    }

    /** It gets wider and narrower, and ends softly. */
    private static double width(double along, double longest) {
        return ease(-20, 90, Math.min(along, longest - along));
    }

    /** Null where no trench is close by. */
    Spot at(double x, double z, double floor) {
        Trench trench = trench(x, z);
        if (x < trench.minX || x > trench.maxX || z < trench.minZ || z > trench.maxZ) {
            return null;
        }
        double best = 1e18;
        int nearest = 0;
        for (int i = 0; i < trench.x.length; i++) {
            double dx = trench.x[i] - x;
            double dz = trench.z[i] - z;
            double far = dx * dx + dz * dz;
            if (far < best) {
                best = far;
                nearest = i;
            }
        }
        double away = Math.sqrt(best);
        // The points are some blocks apart, and it's the line between them that counts.
        for (int i = Math.max(0, nearest - 1); i < Math.min(trench.x.length - 1, nearest + 1); i++) {
            double lineX = trench.x[i + 1] - trench.x[i];
            double lineZ = trench.z[i + 1] - trench.z[i];
            double t = clamp(((x - trench.x[i]) * lineX + (z - trench.z[i]) * lineZ) / (lineX * lineX + lineZ * lineZ), 0, 1);
            away = Math.min(away, Math.hypot(x - trench.x[i] - lineX * t, z - trench.z[i] - lineZ * t));
        }
        double along = nearest * STEP;
        double half = trench.half * width(along, trench.x.length * STEP) + 5 * noise.at(x / 62, z / 62);
        half = clamp(half, 4, 29);
        double rough = 2.6 * noise.at(x / 17, z / 17) + 1.3 * noise.at(x / 6, z / 6);
        double out = away - half + rough;
        if (out >= 0) {
            return new Spot(out, floor);
        }
        // The walls take about half of the width, so there's a floor to walk on.
        double wall = Math.max(6, half * 0.52);
        double down = clamp(-out / wall, 0, 1);
        double height = lerp(0.3 * ease(0, 1, down) + 0.7 * down, floor, BOTTOM);
        // Ledges that stick out 2 to 5 blocks.
        double step = 27;
        double shifted = (height + 7 * noise.at(x / 36, z / 36)) / step;
        double whole = Math.floor(shifted);
        height += ((whole + ease(0.66, 0.97, shifted - whole)) - shifted) * step * 0.95 * ease(0.03, 0.12, down) * (1 - ease(0.86, 0.98, down));
        for (Plateau plateau : trench.plateaus) {
            double dx = x - plateau.x;
            double dz = z - plateau.z;
            double past = Math.abs(dx * plateau.turnX + dz * plateau.turnZ) / plateau.longest;
            double over = Math.abs(dz * plateau.turnX - dx * plateau.turnZ) / plateau.wide;
            double inside = Math.pow(past, 3) + Math.pow(over, 3) + 0.25 * noise.at(x / 9, z / 9 + 60);
            if (inside < 1.1) {
                height = Math.max(height, lerp(ease(1.1, 0.97, inside), BOTTOM, plateau.level + 1.1 * noise.at(x / 11, z / 11)));
            }
        }
        height = Math.max(height, BOTTOM + 2.4 * noise.at(x / 22, z / 22 + 30));
        return new Spot(out, Math.min(height, floor));
    }
}
