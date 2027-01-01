package com.rhyslos.terrain.plan;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.rhyslos.terrain.plan.Noise.clamp;
import static com.rhyslos.terrain.plan.Noise.ease;
import static com.rhyslos.terrain.plan.Noise.lerp;

/**
 * The small streams that come down from the hills and run into the large rivers, which {@link Land} makes. Every square of land has one point, and its water goes to the lowest point around it.
 * That only needs the nearest squares, so every piece of the world agrees, whichever was made first.
 */
final class Rivers {
    static final int CELL = 140;
    private static final int UPSTREAM = 9;
    private static final int FIRST = 2;

    /** One point that water passes. */
    static final class Node {
        int cellX;
        int cellZ;
        double x;
        double z;
        double broad;
        /** The highest block of water here. */
        int level;
        boolean sea;
        int downX;
        int downZ;
        boolean pit;
    }

    /** The stretch of river from one point to the next. */
    static final class Stretch {
        double[] x;
        double[] z;
        int[] level;
        /** The level without the small steps, for shaping the valley. */
        double[] smooth;
        /** The level if waterfalls were steep slopes. */
        double[] sloping;
        double[] half;
        /** How far to the sides the valley reaches. */
        double valley;
        double minX = 1e9;
        double minZ = 1e9;
        double maxX = -1e9;
        double maxZ = -1e9;

        /** Blocks to the straight line from this point to the next. */
        double toLine(int point, double fromX, double fromZ) {
            if (point < 0 || point >= x.length - 1) {
                return 1e9;
            }
            double wideX = x[point + 1] - x[point];
            double wideZ = z[point + 1] - z[point];
            double along = clamp(((fromX - x[point]) * wideX + (fromZ - z[point]) * wideZ) / Math.max(1e-6, wideX * wideX + wideZ * wideZ), 0, 1);
            return Math.hypot(x[point] + wideX * along - fromX, z[point] + wideZ * along - fromZ);
        }
    }

    private final Shape shape;
    private final Land land;
    private final Noise random;
    private final Noise bends;
    private final Map<Long, Node> nodes = new ConcurrentHashMap<>();
    private final Map<Long, Integer> sizes = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> shown = new ConcurrentHashMap<>();
    private final Map<Long, Stretch> stretches = new ConcurrentHashMap<>();
    private static final Stretch NONE = new Stretch();

    Rivers(long seed, Shape shape, Land land) {
        this.shape = shape;
        this.land = land;
        random = new Noise(seed, 20);
        bends = new Noise(seed, 21);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }

    /** Keeps memory small on long journeys. Everything can be worked out again. */
    void forget() {
        if (nodes.size() > 60000) {
            nodes.clear();
            sizes.clear();
            shown.clear();
            stretches.clear();
        }
    }

    private Node plain(int cellX, int cellZ) {
        Node node = new Node();
        node.cellX = cellX;
        node.cellZ = cellZ;
        node.x = (cellX + 0.5 + (random.random(cellX * 2, cellZ) - 0.5) * 0.62) * CELL;
        node.z = (cellZ + 0.5 + (random.random(cellX * 2 + 1, cellZ) - 0.5) * 0.62) * CELL;
        Land.Place place = land.place(node.x, node.z);
        // Close to a large river it's moved all the way into it, so streams always have somewhere to run.
        for (int i = 0; i < 4 && place.inland > 0 && place.river > 0 && place.river < CELL * 0.8; i++) {
            double east = land.place(node.x + 8, node.z).river - land.place(node.x - 8, node.z).river;
            double south = land.place(node.x, node.z + 8).river - land.place(node.x, node.z - 8).river;
            double steep = Math.max(Math.hypot(east, south), 1);
            node.x -= east / steep * (place.river + place.half * 0.6);
            node.z -= south / steep * (place.river + place.half * 0.6);
            place = land.place(node.x, node.z);
        }
        node.sea = place.inland < 0 || Land.wide(place) <= 0;
        land.height(place, node.x, node.z);
        node.broad = node.sea ? Shape.SEA : land.broad(place, node.x, node.z);
        node.level = node.sea ? Shape.SEA : (int) Math.round(Math.max(Shape.SEA, node.broad - 3 - 0.1 * (node.broad - Shape.SEA)));
        return node;
    }

    private double broad(int cellX, int cellZ) {
        long key = key(cellX, cellZ);
        Node node = nodes.get(key);
        return (node != null ? node : raw(cellX, cellZ)).broad;
    }

    private final Map<Long, Node> raws = new ConcurrentHashMap<>();

    private Node raw(int cellX, int cellZ) {
        if (raws.size() > 90000) {
            raws.clear();
        }
        return raws.computeIfAbsent(key(cellX, cellZ), k -> plain(cellX, cellZ));
    }

    Node node(int cellX, int cellZ) {
        return nodes.computeIfAbsent(key(cellX, cellZ), k -> {
            Node node = plain(cellX, cellZ);
            double lowest = node.broad;
            node.pit = true;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    double other = broad(cellX + dx, cellZ + dz);
                    if (other < lowest) {
                        lowest = other;
                        node.downX = cellX + dx;
                        node.downZ = cellZ + dz;
                        node.pit = false;
                    }
                }
            }
            return node;
        });
    }

    private boolean runsTo(Node from, int cellX, int cellZ) {
        return !from.sea && !from.pit && from.downX == cellX && from.downZ == cellZ;
    }

    private int count(int cellX, int cellZ, int left) {
        int sum = 1;
        for (int dx = -1; dx <= 1 && left > 0; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && runsTo(node(cellX + dx, cellZ + dz), cellX, cellZ)) {
                    sum += count(cellX + dx, cellZ + dz, left - 1);
                }
            }
        }
        return sum;
    }

    /** How many points send their water here. */
    int size(int cellX, int cellZ) {
        long key = key(cellX, cellZ);
        Integer size = sizes.get(key);
        if (size == null) {
            size = count(cellX, cellZ, UPSTREAM);
            sizes.put(key, size);
        }
        return size;
    }

    /** Whether there's a stream here that you can see. It has to start up in the hills, and get all the way to a large river or the sea. */
    private boolean shows(Node node) {
        return shown.computeIfAbsent(key(node.cellX, node.cellZ), k -> {
            if (node.sea) {
                return true;
            }
            Node down = node;
            for (int i = 0; !down.sea; i++) {
                if (down.pit || i > UPSTREAM) {
                    return false;
                }
                down = node(down.downX, down.downZ);
            }
            return size(node.cellX, node.cellZ) >= FIRST && head(node, UPSTREAM) > Shape.SEA + 22;
        });
    }

    /** The highest land that sends its water here. */
    private double head(Node node, int left) {
        double highest = node.broad;
        for (int dx = -1; dx <= 1 && left > 0; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Node other = node(node.cellX + dx, node.cellZ + dz);
                if ((dx != 0 || dz != 0) && runsTo(other, node.cellX, node.cellZ)) {
                    highest = Math.max(highest, head(other, left - 1));
                }
            }
        }
        return highest;
    }

    private Node biggestAbove(Node node) {
        Node best = null;
        int most = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Node other = node(node.cellX + dx, node.cellZ + dz);
                if ((dx != 0 || dz != 0) && runsTo(other, node.cellX, node.cellZ) && shows(other) && size(other.cellX, other.cellZ) > most) {
                    most = size(other.cellX, other.cellZ);
                    best = other;
                }
            }
        }
        return best;
    }

    private static double half(int size) {
        return Math.min(6, 1.3 + 0.75 * Math.sqrt(size));
    }

    private Stretch stretch(int cellX, int cellZ) {
        Stretch known = stretches.get(key(cellX, cellZ));
        if (known == null) {
            known = draw(node(cellX, cellZ));
            stretches.put(key(cellX, cellZ), known);
        }
        return known;
    }

    private Stretch draw(Node from) {
        if (from.sea || from.pit || !shows(from)) {
            return NONE;
        }
        int size = size(from.cellX, from.cellZ);
        Node to = node(from.downX, from.downZ);
        Node above = biggestAbove(from);
        Node comesFrom = above == null ? from : above;
        double length = Math.hypot(to.x - from.x, to.z - from.z);
        // The river turns softly where it passes a point, instead of making a corner.
        double[] start = direction(comesFrom, to, length);
        boolean main = biggestAbove(to) == from && !to.pit && !to.sea;
        double[] end = main ? direction(from, node(to.downX, to.downZ), length) : direction(from, to, length);

        int points = (int) (length / 4) + 2;
        Stretch river = new Stretch();
        river.x = new double[points];
        river.z = new double[points];
        river.smooth = new double[points];
        river.level = levels(from, to, points, river.smooth);
        river.sloping = new double[points];
        for (int i = 0; i < points; i++) {
            // As far to both sides, so the ends still meet the next stretch.
            int reach = Math.min(8, Math.min(i, points - 1 - i));
            for (int p = i - reach; p <= i + reach; p++) {
                river.sloping[i] += river.smooth[p] / (reach * 2 + 1);
            }
        }
        river.half = new double[points];
        double wide = half(size);
        double next = Math.max(wide, half(size(to.cellX, to.cellZ)));
        double slope = (from.level - to.level) / length;
        double wander = 24 - 14 * ease(0.05, 0.35, slope);
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            double t2 = t * t;
            double t3 = t2 * t;
            double x = (2 * t3 - 3 * t2 + 1) * from.x + (t3 - 2 * t2 + t) * start[0] + (3 * t2 - 2 * t3) * to.x + (t3 - t2) * end[0];
            double z = (2 * t3 - 3 * t2 + 1) * from.z + (t3 - 2 * t2 + t) * start[1] + (3 * t2 - 2 * t3) * to.z + (t3 - t2) * end[1];
            double off = Math.sin(Math.PI * t) * wander * bends.at(x / 75, z / 75);
            river.x[i] = x - (to.z - from.z) / length * off;
            river.z[i] = z + (to.x - from.x) / length * off;
            river.half[i] = lerp(t, above == null ? lerp(Math.min(1, t * 3), 1.5, wide) : wide, main ? next : wide);
            river.minX = Math.min(river.minX, river.x[i]);
            river.maxX = Math.max(river.maxX, river.x[i]);
            river.minZ = Math.min(river.minZ, river.z[i]);
            river.maxZ = Math.max(river.maxZ, river.z[i]);
        }
        river.valley = lerp(ease(0.05, 0.4, slope), 62, 38) + wide * 2;
        return river;
    }

    private static double[] direction(Node from, Node to, double length) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double scale = length / Math.max(1, Math.hypot(dx, dz)) * 0.9;
        return new double[]{dx * scale, dz * scale};
    }

    /** Never goes up. Big drops are gathered in waterfalls, and the rest is small steps. */
    private int[] levels(Node from, Node to, int points, double[] smooth) {
        int[] level = new int[points];
        int drop = from.level - to.level;
        int falls = drop < shape.waterfall() ? 0 : (int) Math.ceil(drop * 0.72 / 46);
        int each = falls == 0 ? 0 : (int) (drop * 0.72 / falls);
        double slow = drop - each * falls;
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            double y = from.level - slow * t;
            for (int k = 0; k < falls; k++) {
                double where = (k + 0.35 + 0.3 * random.random(from.cellX * 31 + k, from.cellZ * 17 - 5)) / falls;
                y -= t >= where ? each : 0;
            }
            smooth[i] = Math.max(Shape.SEA, y);
            level[i] = (int) Math.round(smooth[i]);
        }
        return level;
    }

    /** All the water that can change the land in this area. */
    record Near(Collection<Stretch> rivers) {
    }

    Near near(int minX, int minZ, int maxX, int maxZ) {
        Map<Long, Stretch> rivers = new LinkedHashMap<>();
        int reach = 110;
        for (int x = Math.floorDiv(minX - reach, CELL) - 2; x <= Math.floorDiv(maxX + reach, CELL) + 2; x++) {
            for (int z = Math.floorDiv(minZ - reach, CELL) - 2; z <= Math.floorDiv(maxZ + reach, CELL) + 2; z++) {
                Stretch river = stretch(x, z);
                if (river != NONE && river.maxX > minX - reach && river.minX < maxX + reach && river.maxZ > minZ - reach && river.minZ < maxZ + reach) {
                    rivers.put(key(x, z), river);
                }
            }
        }
        return new Near(rivers.values());
    }
}
