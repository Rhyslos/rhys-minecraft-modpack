package com.rhyslos.atlas.client;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The edge between the land someone has seen and the rest. Chunks are squares, but the edge is a soft curve, so it's
 * worked out in points that are only a few pixels apart. They always lie on the same places in the world, and the
 * result is kept until something changes, so nothing flickers while the map is moved.
 */
final class Frontier {
    /** At most this many pixels between two points. */
    private static final float CLOSE = 4;
    /** How soft the curve is, in chunks, and at least in pixels. */
    private static final float SOFT = 1.15F;
    private static final float SOFT_PIXELS = 4.5F;
    private static final int SHORTEST = 6;
    private static final float FAR_AWAY = 1_000_000;

    /**
     * A stretch of the edge, in pixels from the middle of the world.
     *
     * @param along  how far each point is from the first one
     * @param anchor where a dash begins. It's the same spot in the world even if other parts of the line come and go.
     */
    record Line(double[] x, double[] y, double[] along, double anchor) {
        double length() {
            return along[along.length - 1];
        }

        double[] at(double distance) {
            int i = Arrays.binarySearch(along, distance);
            i = Mth.clamp(i < 0 ? -i - 2 : i, 0, along.length - 2);
            double part = Mth.clamp((distance - along[i]) / Math.max(along[i + 1] - along[i], 0.0001), 0, 1);
            return new double[]{x[i] + (x[i + 1] - x[i]) * part, y[i] + (y[i + 1] - y[i]) * part};
        }
    }

    private record View(AtlasPages.Page page, int changes, int size, int minX, int maxX, int minZ, int maxZ, float scale) {
    }

    private static View last;
    private static Frontier kept;

    /** The chunk the first point is in the corner of. */
    final int startX;
    final int startZ;
    final int columns;
    final int rows;
    /** Pixels between two points. */
    final float step;
    /** 1 in the middle of known land and 0 in the unknown. The edge is where it's a half. */
    final float[] known;
    /** What to multiply that with, so the land ends within a few pixels. */
    final float sharp;
    /** How many pixels into the unknown a point is. */
    final float[] away;
    final List<Line> lines = new ArrayList<>();

    static Frontier of(AtlasPages.Page page, int minX, int maxX, int minZ, int maxZ, float scale) {
        View view = new View(page, page.changes, page.tiles.size(), minX, maxX, minZ, maxZ, scale);
        if (last == null || last.page != page || !last.equals(view)) {
            kept = new Frontier(page, minX, maxX, minZ, maxZ, scale);
            last = view;
        }
        return kept;
    }

    static void forget() {
        last = null;
        kept = null;
    }

    private Frontier(AtlasPages.Page page, int minX, int maxX, int minZ, int maxZ, float scale) {
        // An edge that's just outside the screen makes the paper lighter on the inside too.
        int extra = Mth.ceil(MapPainter.DARK_AFTER / scale) + 1;
        int fine = Mth.ceil(scale / CLOSE);
        startX = minX - extra;
        startZ = minZ - extra;
        columns = (maxX - minX + 1 + extra * 2) * fine + 1;
        rows = (maxZ - minZ + 1 + extra * 2) * fine + 1;
        step = scale / fine;
        float soft = Math.max(SOFT, SOFT_PIXELS / scale);
        sharp = soft * scale * 0.63F;
        known = soften(page, fine, soft);
        away = distances();
        findLines(fine);
    }

    /** Blurs the squares a few times, and then draws smooth curves between them. */
    private float[] soften(AtlasPages.Page page, int fine, float soft) {
        // Each time adds a half to the square of how soft it is, and the curves add a third.
        int times = Math.max(Math.round((soft * soft - 1 / 3F) * 2), 1);
        int around = times + 2;
        int across = (columns - 1) / fine + around * 2;
        int down = (rows - 1) / fine + around * 2;
        float[] chunks = new float[across * down];
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = page.isSeen(startX - around + i % across, startZ - around + i / across) ? 1 : 0;
        }
        for (int time = 0; time < times; time++) {
            chunks = blur(blur(chunks, across, 1), across, across);
        }
        float[][] weights = new float[fine][];
        for (int i = 0; i < fine; i++) {
            // A chunk's own value is in the middle of it, half a chunk from the corner.
            float t = (i / (float) fine + 0.5F) % 1;
            weights[i] = new float[]{(1 - t) * (1 - t) * (1 - t) / 6, (3 * t * t * t - 6 * t * t + 4) / 6, (-3 * t * t * t + 3 * t * t + 3 * t + 1) / 6, t * t * t / 6};
        }
        float[] sideways = new float[columns * down];
        for (int row = 0; row < down; row++) {
            for (int column = 0; column < columns; column++) {
                int first = Math.floorDiv(column * 2 - fine, fine * 2) + around - 1;
                float[] weight = weights[column % fine];
                float sum = 0;
                for (int i = 0; i < 4; i++) {
                    sum += chunks[row * across + first + i] * weight[i];
                }
                sideways[row * columns + column] = sum;
            }
        }
        float[] result = new float[columns * rows];
        for (int row = 0; row < rows; row++) {
            int first = Math.floorDiv(row * 2 - fine, fine * 2) + around - 1;
            float[] weight = weights[row % fine];
            for (int column = 0; column < columns; column++) {
                float sum = 0;
                for (int i = 0; i < 4; i++) {
                    sum += sideways[(first + i) * columns + column] * weight[i];
                }
                result[row * columns + column] = sum;
            }
        }
        return result;
    }

    /** @param next how far it is to the neighbour in the list */
    private static float[] blur(float[] from, int across, int next) {
        float[] to = new float[from.length];
        for (int i = 0; i < from.length; i++) {
            boolean first = next == 1 ? i % across == 0 : i < next;
            boolean end = next == 1 ? i % across == across - 1 : i >= from.length - next;
            to[i] = (from[first ? i : i - next] + from[i] * 2 + from[end ? i : i + next]) / 4;
        }
        return to;
    }

    private boolean isKnown(int i) {
        return known[i] >= 0.5F;
    }

    /** Where the edge crosses between two points, from 0 to 1. */
    private float crossing(int a, int b) {
        return Mth.clamp((0.5F - known[a]) / (known[b] - known[a]), 0, 1);
    }

    private float[] distances() {
        float[] result = new float[known.length];
        Arrays.fill(result, FAR_AWAY);
        for (int i = 0; i < known.length; i++) {
            if (i % columns < columns - 1 && isKnown(i) != isKnown(i + 1)) {
                near(result, i, i + 1);
            }
            if (i < known.length - columns && isKnown(i) != isKnown(i + columns)) {
                near(result, i, i + columns);
            }
        }
        float diagonal = step * Mth.SQRT_OF_TWO;
        for (int i = 0; i < known.length; i++) {
            int column = i % columns;
            if (i >= columns) {
                closer(result, i, i - columns, step);
                if (column > 0) {
                    closer(result, i, i - columns - 1, diagonal);
                }
                if (column < columns - 1) {
                    closer(result, i, i - columns + 1, diagonal);
                }
            }
            if (column > 0) {
                closer(result, i, i - 1, step);
            }
        }
        for (int i = known.length - 1; i >= 0; i--) {
            int column = i % columns;
            if (i < known.length - columns) {
                closer(result, i, i + columns, step);
                if (column > 0) {
                    closer(result, i, i + columns - 1, diagonal);
                }
                if (column < columns - 1) {
                    closer(result, i, i + columns + 1, diagonal);
                }
            }
            if (column < columns - 1) {
                closer(result, i, i + 1, step);
            }
        }
        for (int i = 0; i < known.length; i++) {
            if (isKnown(i)) {
                result[i] = 0;
            }
        }
        return result;
    }

    private void near(float[] result, int a, int b) {
        float part = crossing(a, b) * step;
        result[a] = Math.min(result[a], part);
        result[b] = Math.min(result[b], step - part);
    }

    private static void closer(float[] result, int i, int from, float distance) {
        result[i] = Math.min(result[i], result[from] + distance);
    }

    // The line along the edge

    /** Each crossing has a number: two for every point, one to the right of it and one below it. */
    private void findLines(int fine) {
        int[] one = new int[known.length * 2];
        int[] two = new int[known.length * 2];
        Arrays.fill(one, -1);
        Arrays.fill(two, -1);
        for (int row = 0; row < rows - 1; row++) {
            for (int column = 0; column < columns - 1; column++) {
                int i = row * columns + column;
                boolean a = isKnown(i);
                boolean b = isKnown(i + 1);
                boolean c = isKnown(i + columns + 1);
                boolean d = isKnown(i + columns);
                int top = i * 2;
                int right = (i + 1) * 2 + 1;
                int bottom = (i + columns) * 2;
                int left = i * 2 + 1;
                if (a != b && b != c && c != d) {
                    // Two corners across from each other. The middle decides which of them belong together.
                    boolean middle = known[i] + known[i + 1] + known[i + columns] + known[i + columns + 1] >= 2;
                    connect(one, two, top, middle == a ? right : left);
                    connect(one, two, bottom, middle == a ? left : right);
                    continue;
                }
                int first = a != b ? top : b != c ? right : bottom;
                int second = a != d ? left : c != d ? bottom : right;
                if (first != second && (a != b || b != c || c != d)) {
                    connect(one, two, first, second);
                }
            }
        }
        boolean[] used = new boolean[one.length];
        // Lines that end at the edge of the screen first, and then the ones that go in a circle.
        for (int circle = 0; circle < 2; circle++) {
            for (int i = 0; i < one.length; i++) {
                if (!used[i] && one[i] >= 0 && (circle == 1 || two[i] < 0)) {
                    follow(one, two, used, i, fine);
                }
            }
        }
    }

    private static void connect(int[] one, int[] two, int a, int b) {
        if (one[a] < 0) {
            one[a] = b;
        } else {
            two[a] = b;
        }
        if (one[b] < 0) {
            one[b] = a;
        } else {
            two[b] = a;
        }
    }

    private void follow(int[] one, int[] two, boolean[] used, int start, int fine) {
        List<double[]> points = new ArrayList<>();
        double length = 0;
        double anchor = 0;
        int lowest = Integer.MAX_VALUE;
        int at = start;
        while (at >= 0 && !used[at]) {
            used[at] = true;
            int i = at / 2;
            boolean below = at % 2 == 1;
            float part = crossing(i, below ? i + columns : i + 1) * step;
            int column = i % columns;
            int row = i / columns;
            double x = startX * (double) (step * fine) + column * step + (below ? 0 : part);
            double y = startZ * (double) (step * fine) + row * step + (below ? part : 0);
            if (!points.isEmpty()) {
                length += Math.hypot(x - points.getLast()[0], y - points.getLast()[1]);
            }
            points.add(new double[]{x, y, length});
            int chance = Mth.murmurHash3Mixer((startX * fine + column) * 73856093 ^ (startZ * fine + row) * 19349663 ^ (below ? 77 : 0));
            if (chance < lowest) {
                lowest = chance;
                anchor = length;
            }
            at = one[at] >= 0 && !used[one[at]] ? one[at] : two[at];
        }
        if (at == start && points.size() > 2) {
            double[] first = points.getFirst();
            points.add(new double[]{first[0], first[1], length + Math.hypot(first[0] - points.getLast()[0], first[1] - points.getLast()[1])});
        }
        if (points.size() > 1 && points.getLast()[2] >= SHORTEST) {
            lines.add(new Line(points.stream().mapToDouble(point -> point[0]).toArray(), points.stream().mapToDouble(point -> point[1]).toArray(), points.stream().mapToDouble(point -> point[2]).toArray(), anchor));
        }
    }
}
