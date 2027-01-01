package com.rhyslos.villagers.roads;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Finds the best way for a road through the land, and how high up it should be along the way.
 * Knows nothing about Minecraft, so it can be tested without the game.
 */
public final class Route {
    /** How the land is before there are any roads. */
    public interface Land {
        int ground(int x, int z);

        /** The highest block of water, or {@link #DRY}. */
        int water(int x, int z);

        /** The same, but it's fine to be a few blocks off. Used for searching, which asks about a lot of land. */
        default int roughGround(int x, int z) {
            return ground(x, z);
        }

        default int roughWater(int x, int z) {
            return water(x, z);
        }
    }

    public static final int DRY = Integer.MIN_VALUE;
    /** Blocks between the points that are looked at while searching. */
    static final int GRID = 8;
    /** A road never goes up or down more than this for each block. */
    static final double STEEPEST = 0.25;
    private static final int LONGEST_BRIDGE = 90;
    private static final int[][] STEPS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1},
            {2, 1}, {2, -1}, {-2, 1}, {-2, -1}, {1, 2}, {1, -2}, {-1, 2}, {-1, -2}};

    /** The finished road, with one point for each block. */
    public record Line(int[] x, int[] z, float[] y, boolean[] open) {
    }

    private final Land land;

    public Route(Land land) {
        this.land = land;
    }

    private record Open(double guess, int index) {
    }

    /**
     * Searches for the way that costs the least. Steep land and water cost a lot, so the road goes around
     * mountains, climbs in bends, and crosses rivers where they're narrow.
     *
     * @param easy squares that already have a road, from {@link #square}. Following those is cheap.
     */
    public List<int[]> search(int fromX, int fromZ, int toX, int toZ, Set<Long> easy) {
        int room = 28;
        int startX = Math.floorDiv(Math.min(fromX, toX), GRID) - room;
        int startZ = Math.floorDiv(Math.min(fromZ, toZ), GRID) - room;
        int wide = Math.floorDiv(Math.max(fromX, toX), GRID) + room - startX + 1;
        int deep = Math.floorDiv(Math.max(fromZ, toZ), GRID) + room - startZ + 1;
        int[] ground = new int[wide * deep];
        int[] water = new int[wide * deep];
        Arrays.fill(ground, Integer.MIN_VALUE);
        double[] cost = new double[wide * deep];
        Arrays.fill(cost, Double.MAX_VALUE);
        int[] before = new int[wide * deep];
        boolean[] done = new boolean[wide * deep];
        int start = (Math.floorDiv(fromZ, GRID) - startZ) * wide + Math.floorDiv(fromX, GRID) - startX;
        int goalX = Math.floorDiv(toX, GRID) - startX;
        int goalZ = Math.floorDiv(toZ, GRID) - startZ;
        int goal = goalZ * wide + goalX;
        PriorityQueue<Open> queue = new PriorityQueue<>((a, b) -> a.guess != b.guess ? Double.compare(a.guess, b.guess) : Integer.compare(a.index, b.index));
        cost[start] = 0;
        before[start] = -1;
        queue.add(new Open(0, start));
        while (!queue.isEmpty()) {
            int here = queue.poll().index;
            if (done[here]) {
                continue;
            }
            done[here] = true;
            if (here == goal) {
                break;
            }
            int x = here % wide;
            int z = here / wide;
            look(ground, water, here, startX + x, startZ + z);
            for (int[] step : STEPS) {
                int nextX = x + step[0];
                int nextZ = z + step[1];
                if (nextX < 0 || nextZ < 0 || nextX >= wide || nextZ >= deep) {
                    continue;
                }
                int next = nextZ * wide + nextX;
                if (done[next]) {
                    continue;
                }
                look(ground, water, next, startX + nextX, startZ + nextZ);
                double length = Math.hypot(step[0], step[1]) * GRID;
                boolean wet = water[next] != DRY;
                int hereY = water[here] != DRY ? water[here] + 2 : ground[here];
                int nextY = wet ? water[next] + 2 : ground[next];
                double slope = Math.abs(nextY - hereY) / length;
                double over = Math.max(0, slope - STEEPEST * 0.85);
                double price = length * (1 + slope * 2 + over * 16 + over * over * 90);
                if (wet) {
                    price += length * 4;
                }
                // A little restless, so roads over flat land aren't straight as a ruler.
                price *= 1 + 0.3 * Math.sin((startX + nextX) * 0.21 + Math.sin((startZ + nextZ) * 0.13) * 2) * Math.sin((startZ + nextZ) * 0.17 + 1);
                if (easy.contains(square((startX + nextX) * GRID, (startZ + nextZ) * GRID))) {
                    price *= 0.3;
                }
                if (cost[here] + price < cost[next]) {
                    cost[next] = cost[here] + price;
                    before[next] = here;
                    queue.add(new Open(cost[next] + Math.hypot(goalX - nextX, goalZ - nextZ) * GRID * 0.3, next));
                }
            }
        }
        List<int[]> way = new ArrayList<>();
        for (int i = goal; i >= 0; i = before[i]) {
            way.add(new int[]{(startX + i % wide) * GRID + GRID / 2, (startZ + i / wide) * GRID + GRID / 2});
            if (i == start) {
                break;
            }
        }
        Collections.reverse(way);
        way.set(0, new int[]{fromX, fromZ});
        way.set(way.size() - 1, new int[]{toX, toZ});
        return way;
    }

    private void look(int[] ground, int[] water, int index, int squareX, int squareZ) {
        if (ground[index] == Integer.MIN_VALUE) {
            int x = squareX * GRID + GRID / 2;
            int z = squareZ * GRID + GRID / 2;
            ground[index] = land.roughGround(x, z);
            water[index] = land.roughWater(x, z);
        }
    }

    static long square(int x, int z) {
        return (long) Math.floorDiv(x, GRID) << 32 | Math.floorDiv(z, GRID) & 0xffffffffL;
    }

    /**
     * Turns the corners into soft bends and finds the height of the road.
     *
     * @param joins roads this one may follow. Where it does, it gets the same height as them.
     */
    public Line draw(List<int[]> way, List<Line> joins) {
        double[][] soft = way.stream().map(point -> new double[]{point[0], point[1]}).toArray(double[][]::new);
        for (int round = 0; round < 3; round++) {
            double[][] next = new double[soft.length * 2][];
            int n = 0;
            next[n++] = soft[0];
            for (int i = 0; i + 1 < soft.length; i++) {
                double[] a = soft[i];
                double[] b = soft[i + 1];
                if (i > 0) {
                    next[n++] = new double[]{a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25};
                }
                if (i + 2 < soft.length) {
                    next[n++] = new double[]{a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75};
                }
            }
            next[n++] = soft[soft.length - 1];
            soft = Arrays.copyOf(next, n);
        }
        List<int[]> points = new ArrayList<>();
        points.add(new int[]{(int) Math.round(soft[0][0]), (int) Math.round(soft[0][1])});
        for (int i = 0; i + 1 < soft.length; i++) {
            double length = Math.hypot(soft[i + 1][0] - soft[i][0], soft[i + 1][1] - soft[i][1]);
            int pieces = Math.max(1, (int) Math.ceil(length));
            for (int p = 1; p <= pieces; p++) {
                int x = (int) Math.round(soft[i][0] + (soft[i + 1][0] - soft[i][0]) * p / pieces);
                int z = (int) Math.round(soft[i][1] + (soft[i + 1][1] - soft[i][1]) * p / pieces);
                int[] last = points.getLast();
                if (last[0] != x || last[1] != z) {
                    points.add(new int[]{x, z});
                }
            }
        }
        int[] x = points.stream().mapToInt(point -> point[0]).toArray();
        int[] z = points.stream().mapToInt(point -> point[1]).toArray();
        return heights(x, z, joins);
    }

    private Line heights(int[] x, int[] z, List<Line> joins) {
        int length = x.length;
        double[] wanted = new double[length];
        double[] least = new double[length];
        double[] fixed = new double[length];
        boolean[] open = new boolean[length];
        Arrays.fill(open, true);
        Arrays.fill(least, -1e9);
        Arrays.fill(fixed, Double.NaN);
        boolean[] wet = new boolean[length];
        for (int i = 0; i < length; i++) {
            int water = land.water(x[i], z[i]);
            wet[i] = water != DRY;
            wanted[i] = wet[i] ? water + 1 : land.ground(x[i], z[i]);
        }
        // Bridges. Long ones are high enough for a boat, and really wide water is left alone.
        for (int i = 0; i < length; i++) {
            int end = i;
            while (end < length && wet[end]) {
                end++;
            }
            if (end > i) {
                int span = end - i;
                if (span > LONGEST_BRIDGE) {
                    Arrays.fill(open, i, end, false);
                }
                for (int p = Math.max(0, i - 1); p < Math.min(length, end + 1); p++) {
                    int over = Math.max(land.water(x[Math.clamp(p, i, end - 1)], z[Math.clamp(p, i, end - 1)]), DRY);
                    least[p] = over + (span > 12 ? 3 : 1);
                }
                i = end;
            }
        }
        for (Line join : joins) {
            for (int i = 0; i < length; i++) {
                for (int p = 0; p < join.x.length; p++) {
                    if (Math.abs(join.x[p] - x[i]) <= 2 && Math.abs(join.z[p] - z[i]) <= 2) {
                        fixed[i] = join.y[p];
                        break;
                    }
                }
            }
        }
        double[] y = gentle(wanted);
        for (int round = 0; round < 2; round++) {
            y = average(y, 9);
        }
        // Up where there's a bridge, and the same as the road it joins where there is one.
        double up = -1e9;
        for (int i = 0; i < length; i++) {
            up = Math.max(up - STEEPEST, least[i]);
            y[i] = Math.max(y[i], up);
        }
        up = -1e9;
        for (int i = length - 1; i >= 0; i--) {
            up = Math.max(up - STEEPEST, least[i]);
            y[i] = Math.max(y[i], up);
        }
        for (int way = 0; way < 2; way++) {
            double near = Double.NaN;
            int far = 0;
            for (int p = 0; p < length; p++) {
                int i = way == 0 ? p : length - 1 - p;
                if (!Double.isNaN(fixed[i])) {
                    near = fixed[i];
                    far = 0;
                    y[i] = near;
                } else if (!Double.isNaN(near)) {
                    far++;
                    y[i] = Math.clamp(y[i], near - far * STEEPEST, near + far * STEEPEST);
                }
            }
        }
        float[] half = new float[length];
        for (int i = 0; i < length; i++) {
            half[i] = (float) (Math.round(y[i] * 2) / 2.0);
        }
        return new Line(x, z, half, open);
    }

    /** The line in the middle between the highest and the lowest one that are never too steep. */
    private static double[] gentle(double[] wanted) {
        double[] over = wanted.clone();
        double[] under = wanted.clone();
        int length = wanted.length;
        for (int i = 1; i < length; i++) {
            over[i] = Math.max(over[i], over[i - 1] - STEEPEST);
            under[i] = Math.min(under[i], under[i - 1] + STEEPEST);
        }
        for (int i = length - 2; i >= 0; i--) {
            over[i] = Math.max(over[i], over[i + 1] - STEEPEST);
            under[i] = Math.min(under[i], under[i + 1] + STEEPEST);
        }
        double[] middle = new double[length];
        for (int i = 0; i < length; i++) {
            middle[i] = (over[i] + under[i]) / 2;
        }
        return middle;
    }

    private static double[] average(double[] values, int around) {
        double[] soft = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            int reach = Math.min(around, Math.min(i, values.length - 1 - i));
            double sum = 0;
            for (int p = i - reach; p <= i + reach; p++) {
                sum += values[p];
            }
            soft[i] = sum / (reach * 2 + 1);
        }
        return soft;
    }
}
