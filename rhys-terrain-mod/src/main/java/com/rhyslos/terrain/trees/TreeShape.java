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
        OAK, BIRCH, SPRUCE, JUNGLE, ACACIA, DARK_OAK, CHERRY, YEW, OLD_YEW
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
        }
        tree.measure();
        return tree;
    }

    // The kinds

    /** Broad, with heavy branches and a round, uneven crown. */
    private void oak() {
        int tall = between(14, 20);
        boolean thick = tall > 16;
        trunk(tall - 3, thick, true);
        int branches = between(6, 9);
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < branches; i++) {
            double up = 0.42 + 0.46 * i / branches;
            double length = (1.15 - up) * between(7, 10);
            Spot end = branch(0, (int) (tall * up), 0, turn, length, length * 0.5 + 1);
            crown(end, 2.9 + random.nextDouble() * 0.9, 2.1);
            turn += 2.4 + random.nextDouble() * 0.5;
        }
        crown(new Spot(0, tall - 1, 0), 3.6, 2.9);
    }

    /** Tall and slim, with the leaves in a long oval near the top. */
    private void birch() {
        int tall = between(15, 22);
        trunk(tall - 1, false, false);
        int low = (int) (tall * (0.38 + random.nextDouble() * 0.1));
        for (int y = low; y <= tall + 1; y++) {
            double t = (y - low) / (double) (tall + 1 - low);
            double wide = 0.9 + 2.1 * Math.sin(Math.PI * Math.pow(t, 0.75)) + (random.nextDouble() - 0.5) * 0.7;
            disc(0, y, 0, wide, 0.25);
        }
        for (int i = 0; i < 3; i++) {
            crown(branch(0, low + 1 + i * 3, 0, random.nextDouble() * 6.28, 2, 1.5), 1.7, 1.4);
        }
    }

    /** A tall cone in layers. */
    private void spruce() {
        int tall = between(17, 28);
        trunk(tall, false, false);
        if (tall > 24) {
            trunk(tall / 2, true, true);
        }
        int low = between(2, 5);
        double widest = Math.min(5.2, 2.2 + tall * 0.11);
        for (int y = low; y <= tall + 1; y++) {
            double t = (tall + 1 - y) / (double) (tall + 1 - low);
            boolean skirt = (tall - y) % 3 == 0;
            disc(0, y, 0, (skirt ? 1 : 0.58) * widest * Math.pow(t, 0.8) + (y > tall - 3 ? 1.1 : 0.3), skirt ? 0.2 : 0.05);
        }
        leaves.put(new Spot(0, tall + 2, 0), 0);
    }

    /** A bare trunk with a wide umbrella on top, and a few tufts on the way up. */
    private void jungle() {
        int tall = between(18, 27);
        trunk(tall - 1, tall > 22, true);
        for (int i = 0; i < between(1, 3); i++) {
            crown(branch(0, between(tall / 3, tall * 2 / 3), 0, random.nextDouble() * 6.28, 3, 1), 2.1, 1.2);
        }
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < 5; i++) {
            crown(branch(0, tall - 4, 0, turn + i * 1.257, 5 + random.nextDouble() * 1.5, 3), 3.1, 1.4);
        }
        crown(new Spot(0, tall, 0), 4.2, 1.8);
    }

    /** Leaning, split in two or three, and flat on top. */
    private void acacia() {
        int fork = between(5, 8);
        double lean = random.nextDouble() * 6.28;
        Spot split = branch(0, 0, 0, lean, 2 + random.nextDouble() * 2, fork);
        int arms = between(2, 3);
        for (int i = 0; i < arms; i++) {
            double length = between(4, 6);
            Spot end = branch(split.x, split.y, split.z, lean + i * 6.28 / arms + random.nextDouble() * 0.7, length, between(5, 8));
            double wide = 4.1 + random.nextDouble() * 1.1;
            disc(end.x, end.y, end.z, wide, 0.3);
            disc(end.x, end.y + 1, end.z, wide * 0.62, 0.2);
        }
    }

    /** Short for its width, with a thick trunk and a dark roof of leaves. */
    private void darkOak() {
        int tall = between(12, 17);
        trunk(tall - 2, true, true);
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < 7; i++) {
            crown(branch(i % 2, tall - 6 + i % 3, i / 2 % 2, turn + i * 0.9, 5 + random.nextDouble() * 2, 3), 3.3, 1.9);
        }
        crown(new Spot(0, tall, 0), 5, 2.3);
    }

    /** Wide arms that reach out and hang a little. */
    private void cherry() {
        int fork = between(4, 6);
        trunk(fork, false, true);
        int arms = between(3, 5);
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < arms; i++) {
            Spot end = branch(0, fork - 1, 0, turn + i * 6.28 / arms + random.nextDouble() * 0.5, between(5, 7), between(5, 8));
            crown(end, 3.9, 2.4);
            // Petals hanging down along the edge.
            for (int k = 0; k < 14; k++) {
                double a = random.nextDouble() * 6.28;
                int x = end.x + (int) Math.round(Math.cos(a) * 3);
                int z = end.z + (int) Math.round(Math.sin(a) * 3);
                for (int down = 0; down < between(1, 3); down++) {
                    leaves.put(new Spot(x, end.y - 2 - down, z), 0);
                }
            }
        }
        crown(new Spot(0, fork + 7, 0), 4, 2.5);
    }

    /** Low, wide and dark, almost down to the ground. An old one has a huge trunk. */
    private void yew(boolean old) {
        int tall = old ? between(12, 15) : between(8, 11);
        trunk(tall - 3, true, true);
        if (old) {
            for (int[] side : new int[][]{{-1, 0}, {-1, 1}, {2, 0}, {2, 1}, {0, -1}, {1, -1}, {0, 2}, {1, 2}}) {
                for (int y = 0; y < between(3, 6); y++) {
                    logs.put(new Spot(side[0], y, side[1]), 1);
                }
            }
        }
        int arms = old ? 11 : 7;
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < arms; i++) {
            double t = i / (double) arms;
            double length = (old ? 7.5 : 5) * (1 - t * 0.6) + random.nextDouble();
            crown(branch(i % 2, 3 + (int) (t * (tall - 5)), i / 2 % 2, turn, length, 1 + t * 2), old ? 3.1 : 2.6, 1.7);
            turn += 2.4;
        }
        crown(new Spot(0, tall - 1, 0), old ? 3.6 : 2.8, 2.4);
    }

    // Parts of a tree

    private int between(int least, int most) {
        return least + random.nextInt(most - least + 1);
    }

    private void trunk(int tall, boolean thick, boolean roots) {
        for (int y = 0; y < tall; y++) {
            logs.put(new Spot(0, y, 0), 1);
            if (thick) {
                logs.put(new Spot(1, y, 0), 1);
                logs.put(new Spot(0, y, 1), 1);
                logs.put(new Spot(1, y, 1), 1);
            }
        }
        if (roots) {
            int far = thick ? 2 : 1;
            int[][] sides = {{-1, 0}, {far, thick ? 1 : 0}, {thick ? 1 : 0, -1}, {0, far}};
            for (int[] side : sides) {
                for (int y = 0; y < random.nextInt(3); y++) {
                    logs.put(new Spot(side[0], y, side[1]), 1);
                }
            }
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
