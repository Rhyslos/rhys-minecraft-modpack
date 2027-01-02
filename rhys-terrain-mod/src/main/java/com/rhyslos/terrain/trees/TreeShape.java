package com.rhyslos.terrain.trees;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Grows a tree as a list of logs and leaves, measured from the lowest block of the trunk.
 * Knows nothing about Minecraft, so the trees can be looked at without the game.
 */
public final class TreeShape {
    /** Leaves further from a log than this would fall off. */
    private static final int FARTHEST = 6;
    /** No part of a tree may be further out than this, or it ends up in land that can't be changed yet. */
    private static final int WIDEST = 15;

    public enum Kind {
        OAK, BIRCH, SPRUCE, JUNGLE, ACACIA, DARK_OAK, CHERRY, YEW, OLD_YEW, MAPLE, YOUNG_MAPLE, WILLOW, YOUNG_WILLOW
    }

    public record Spot(int x, int y, int z) {
        Spot to(int dx, int dy, int dz) {
            return new Spot(x + dx, y + dy, z + dz);
        }
    }

    /** Which way a log lies: 0 is east to west, 1 is standing, and 2 is north to south. */
    private final Map<Spot, Integer> logs = new LinkedHashMap<>();
    /** Every leaf, and how far it is from the nearest log. */
    private final Map<Spot, Integer> leaves = new LinkedHashMap<>();
    private final Random random;

    private TreeShape(long seed) {
        random = new Random(seed);
    }

    public Map<Spot, Integer> logs() {
        return logs;
    }

    public Map<Spot, Integer> leaves() {
        return leaves;
    }

    public static TreeShape grow(Kind kind, long seed) {
        TreeShape tree = new TreeShape(seed);
        switch (kind) {
            case OAK -> tree.oak();
            case BIRCH -> tree.birch();
            case SPRUCE -> tree.spruce();
            case JUNGLE -> tree.jungle();
            case ACACIA -> tree.acacia();
            case DARK_OAK -> tree.darkOak();
            case CHERRY -> tree.cherry();
            case YEW -> tree.yew(false);
            case OLD_YEW -> tree.yew(true);
            case MAPLE -> tree.maple(between(tree.random, 10, 14));
            case YOUNG_MAPLE -> tree.maple(7);
            case WILLOW -> tree.willow(between(tree.random, 9, 12));
            case YOUNG_WILLOW -> tree.willow(7);
        }
        tree.measure();
        return tree;
    }

    // The kinds. All about as tall as the spruces in a taiga, on a trunk that's one log thick.

    /** Broad, with a few heavy branches and a round, uneven crown. */
    private void oak() {
        int tall = between(9, 13);
        trunk(tall - 2);
        int branches = between(4, 6);
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < branches; i++) {
            double up = 0.48 + 0.36 * i / branches;
            double length = (1.2 - up) * between(4, 6);
            Spot end = branch(0, (int) (tall * up), 0, turn, length, length * 0.5 + 0.5);
            crown(end, 2 + random.nextDouble() * 0.7, 1.6);
            turn += 2.4 + random.nextDouble() * 0.5;
        }
        crown(new Spot(0, tall - 1, 0), 2.6, 2.1);
    }

    /** Tall and slim, with the leaves in a long oval near the top. */
    private void birch() {
        int tall = between(10, 14);
        trunk(tall - 1);
        int low = (int) (tall * (0.38 + random.nextDouble() * 0.1));
        for (int y = low; y <= tall + 1; y++) {
            double t = (y - low) / (double) (tall + 1 - low);
            disc(0, y, 0, 0.8 + 1.6 * Math.sin(Math.PI * Math.pow(t, 0.75)) + (random.nextDouble() - 0.5) * 0.6, 0.25);
        }
    }

    /** A tall cone in layers. */
    private void spruce() {
        int tall = between(10, 16);
        trunk(tall);
        int low = between(2, 4);
        double widest = Math.min(3.6, 1.8 + tall * 0.11);
        for (int y = low; y <= tall + 1; y++) {
            double t = (tall + 1 - y) / (double) (tall + 1 - low);
            boolean skirt = (tall - y) % 2 == 0;
            disc(0, y, 0, (skirt ? 1 : 0.55) * widest * Math.pow(t, 0.8) + (y > tall - 2 ? 1.1 : 0.3), skirt ? 0.2 : 0.05);
        }
        leaves.put(new Spot(0, tall + 2, 0), 0);
    }

    /** A bare trunk with a wide umbrella on top, and a tuft or two on the way up. */
    private void jungle() {
        int tall = between(11, 16);
        trunk(tall - 1);
        for (int i = 0; i < between(0, 2); i++) {
            crown(branch(0, between(tall / 3, tall * 2 / 3), 0, random.nextDouble() * 6.28, 2, 1), 1.7, 1);
        }
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < 4; i++) {
            crown(branch(0, tall - 3, 0, turn + i * 1.571, 3 + random.nextDouble(), 2), 2.3, 1.2);
        }
        crown(new Spot(0, tall, 0), 3, 1.4);
    }

    /** Leaning, split in two or three, and flat on top. */
    private void acacia() {
        int fork = between(4, 6);
        double lean = random.nextDouble() * 6.28;
        trunk(3);
        Spot split = branch(0, 2, 0, lean, 1 + random.nextDouble() * 1.5, fork - 2);
        int arms = between(2, 3);
        for (int i = 0; i < arms; i++) {
            Spot end = branch(split.x, split.y, split.z, lean + i * 6.28 / arms + random.nextDouble() * 0.7, between(3, 4), between(3, 6));
            double wide = 3.1 + random.nextDouble() * 0.8;
            disc(end.x, end.y, end.z, wide, 0.3);
            disc(end.x, end.y + 1, end.z, wide * 0.6, 0.2);
        }
    }

    /** Wide for its height, with a dark roof of leaves. */
    private void darkOak() {
        int tall = between(9, 12);
        trunk(tall - 1);
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < 5; i++) {
            crown(branch(0, tall - 5 + i % 3, 0, turn + i * 1.257, 3 + random.nextDouble() * 1.5, 2), 2.5, 1.5);
        }
        crown(new Spot(0, tall, 0), 3.4, 1.7);
    }

    /** Wide arms that reach out and hang a little. */
    private void cherry() {
        int fork = between(3, 5);
        trunk(fork);
        int arms = between(3, 4);
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < arms; i++) {
            Spot end = branch(0, fork - 1, 0, turn + i * 6.28 / arms + random.nextDouble() * 0.5, between(3, 5), between(4, 6));
            crown(end, 2.9, 1.9);
            // Petals hanging down along the edge.
            for (int k = 0; k < 9; k++) {
                double a = random.nextDouble() * 6.28;
                int x = end.x + (int) Math.round(Math.cos(a) * 2.3);
                int z = end.z + (int) Math.round(Math.sin(a) * 2.3);
                for (int down = 0; down < between(1, 2); down++) {
                    leaves.put(new Spot(x, end.y - 1 - down, z), 0);
                }
            }
        }
        crown(new Spot(0, fork + 5, 0), 2.9, 1.9);
    }

    /** Low, wide and dark, almost down to the ground. Only the really old ones have a thick trunk. */
    private void yew(boolean old) {
        int tall = old ? between(10, 13) : between(8, 10);
        trunk(tall - 2);
        if (old) {
            for (int y = 0; y < tall - 5; y++) {
                logs.put(new Spot(1, y, 0), 1);
                logs.put(new Spot(0, y, 1), 1);
                logs.put(new Spot(1, y, 1), 1);
            }
        }
        int arms = old ? 9 : 6;
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < arms; i++) {
            double t = i / (double) arms;
            double length = (old ? 5.5 : 3.6) * (1 - t * 0.6) + random.nextDouble() * 0.8;
            crown(branch(0, 2 + (int) (t * (tall - 4)), 0, turn, length, 1 + t * 1.5), old ? 2.7 : 2.1, 1.5);
            turn += 2.4;
        }
        crown(new Spot(0, tall - 1, 0), old ? 2.9 : 2.2, 2);
    }

    /** One wide, round crown that starts a third of the way up, on arms that reach upwards. */
    private void maple(int tall) {
        trunk(tall - 1);
        double size = tall / 12.0;
        double turn = random.nextDouble() * 6.28;
        int arms = tall < 9 ? 3 : 6;
        for (int i = 0; i < arms; i++) {
            double t = i / (double) arms;
            // Widest in the middle.
            double length = (2.2 + 2.1 * Math.sin(Math.PI * (0.25 + 0.6 * t))) * size;
            crown(branch(0, (int) (tall * (0.34 + 0.4 * t)), 0, turn, length, length * 0.8), 2.5 * Math.max(0.75, size), 1.9 * Math.max(0.8, size));
            turn += 2.4 + random.nextDouble() * 0.3;
        }
        crown(new Spot(0, (int) (tall * 0.68), 0), 3.1 * Math.max(0.75, size), 2.6 * size);
        crown(new Spot(0, tall - 1, 0), 2.2 * Math.max(0.8, size), 2);
    }

    /** A short trunk that leans a little, wide arms, and long curtains of leaves that hang almost to the ground. */
    private void willow(int tall) {
        double size = tall / 10.0;
        int fork = (int) Math.round(tall * 0.45);
        trunk(fork + 1);
        int arms = tall < 9 ? 3 : 5;
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i <= arms; i++) {
            boolean middle = i == arms;
            Spot end = branch(0, fork, 0, turn, middle ? 0.6 : (2.9 + random.nextDouble() * 1.1) * size, tall - fork - (middle ? 1 : 2.4));
            double wide = (middle ? 2.7 : 2.4) * Math.max(0.8, size);
            crown(end, wide, 1.5);
            for (int k = 0; k < 15; k++) {
                double a = random.nextDouble() * 6.28;
                int x = end.x + (int) Math.round(Math.cos(a) * wide * 0.9);
                int z = end.z + (int) Math.round(Math.sin(a) * wide * 0.9);
                // None of them reach the ground, so you can walk in under it.
                int down = between(2, 4);
                for (int y = end.y; y >= Math.max(2, end.y - down); y--) {
                    leaves.put(new Spot(x, y, z), 0);
                }
            }
            turn += 6.28 / arms + random.nextDouble() * 0.4;
        }
    }

    // Parts of a tree

    private int between(int least, int most) {
        return between(random, least, most);
    }

    private static int between(Random random, int least, int most) {
        return least + random.nextInt(most - least + 1);
    }

    private void trunk(int tall) {
        for (int y = 0; y < tall; y++) {
            logs.put(new Spot(0, y, 0), 1);
        }
    }

    /** Goes outwards and upwards, and returns where it ends. */
    private Spot branch(int x, int y, int z, double turn, double length, double rise) {
        double dx = Math.cos(turn) * length;
        double dz = Math.sin(turn) * length;
        int steps = (int) Math.ceil(Math.max(Math.max(Math.abs(dx), Math.abs(dz)), rise));
        int lies = rise > length ? 1 : Math.abs(dx) > Math.abs(dz) ? 0 : 2;
        Spot last = new Spot(x, y, z);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) Math.max(1, steps);
            // Out first, and then up.
            Spot next = new Spot(x + (int) Math.round(dx * t), y + (int) Math.round(rise * t * (0.55 + 0.45 * t)), z + (int) Math.round(dz * t));
            for (int between = last.y + 1; between < next.y; between++) {
                logs.putIfAbsent(new Spot(last.x, between, last.z), 1);
            }
            last = next;
            logs.putIfAbsent(last, lies);
        }
        return last;
    }

    /** A round bunch of leaves with an uneven edge. */
    private void crown(Spot middle, double wide, double high) {
        int reach = (int) Math.ceil(wide);
        int up = (int) Math.ceil(high);
        for (int dy = -up; dy <= up; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    // Flatter below than above.
                    double tall = dy < 0 ? high * 0.6 : high;
                    double far = (dx * dx + dz * dz) / (wide * wide) + dy * dy / (tall * tall);
                    if (far < 0.78 || far < 1.12 && random.nextInt(5) < 3) {
                        leaves.put(middle.to(dx, dy, dz), 0);
                    }
                }
            }
        }
    }

    private void disc(int x, int y, int z, double wide, double holes) {
        int reach = (int) Math.ceil(wide);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.sqrt(dx * dx + dz * dz);
                if (far <= wide && (far < wide - 1 || random.nextDouble() >= holes)) {
                    leaves.put(new Spot(x + dx, y, z + dz), 0);
                }
            }
        }
    }

    /** Finds how far each leaf is from a log, and takes away the ones that would fall off. */
    private void measure() {
        logs.keySet().removeIf(spot -> Math.abs(spot.x) > WIDEST || Math.abs(spot.z) > WIDEST);
        leaves.keySet().removeAll(logs.keySet());
        Map<Spot, Integer> found = new HashMap<>();
        ArrayDeque<Spot> queue = new ArrayDeque<>();
        for (Spot log : logs.keySet()) {
            found.put(log, 0);
            queue.add(log);
        }
        while (!queue.isEmpty()) {
            Spot here = queue.remove();
            int far = found.get(here) + 1;
            for (int side = 0; far <= FARTHEST && side < 6; side++) {
                Spot next = here.to(side == 0 ? 1 : side == 1 ? -1 : 0, side == 2 ? 1 : side == 3 ? -1 : 0, side == 4 ? 1 : side == 5 ? -1 : 0);
                if (leaves.containsKey(next) && !found.containsKey(next)) {
                    found.put(next, far);
                    queue.add(next);
                }
            }
        }
        leaves.entrySet().removeIf(leaf -> !found.containsKey(leaf.getKey()) || Math.abs(leaf.getKey().x) > WIDEST || Math.abs(leaf.getKey().z) > WIDEST);
        leaves.replaceAll((leaf, far) -> found.get(leaf));
    }
}
