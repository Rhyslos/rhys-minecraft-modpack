package com.rhyslos.villagers.roads;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Where everything in one harbour is. The quay follows the shore, and what's along it comes in a different order in every village.
 * Places are given as blocks along the shore and blocks out from it, whichever way the water is. Knows nothing about Minecraft.
 *
 * @param from the first step along the shore that has a quay
 * @param to   the last one
 * @param edge how far out the edge of the water is for each step along the shore, starting at -REACH
 */
public record HarbourPlan(Shore shore, int from, int to, int[] edge, List<Part> parts) {
    /** The farthest a quay goes along the shore to each side. */
    public static final int REACH = 46;
    /** The quay is this wide. */
    public static final int QUAY = 5;
    /** The street comes down here, so nothing is built in it. */
    private static final int STREET = 2;

    public enum Type {
        /** Long, with a wide end, and the sailing boat beside it. */
        PIER(15, Shore.PIER - QUAY, true),
        /** Short and narrow, for the rowing boats. */
        JETTY(5, 12, true),
        STILT_HOUSE(7, 8, true), BOATYARD(14, 10, true), SEA_TAVERN(11, 13, true),
        TAVERN(11, 13, false), FISH_MARKET(9, 6, false), RACKS(9, 6, false), HOUSE(7, 7, false), LIGHTHOUSE(5, 5, false);

        /** Blocks along the shore. */
        public final int wide;
        /** Blocks away from the quay. */
        public final int deep;
        public final boolean overWater;

        Type(int wide, int deep, boolean overWater) {
            this.wide = wide;
            this.deep = deep;
            this.overWater = overWater;
        }
    }

    /**
     * @param along the first block along the shore
     * @param out   the block closest to the land
     * @param y     the height of the floor
     */
    public record Part(Type type, int along, int out, int y) {
        public boolean covers(int a, int o) {
            return a >= along && a < along + type.wide && o >= out && o < out + type.deep;
        }
    }

    public int edgeAt(int along) {
        return edge[Math.clamp(along, -REACH, REACH) + REACH];
    }

    public boolean isQuay(int along, int out) {
        return along >= from && along <= to && out > edgeAt(along) && out <= edgeAt(along) + QUAY;
    }

    public Part find(Type type) {
        return parts.stream().filter(part -> part.type == type).findFirst().orElse(null);
    }

    /** The tavern, whether there was room for it on land or not. */
    public Part tavern() {
        Part part = find(Type.TAVERN);
        return part != null ? part : find(Type.SEA_TAVERN);
    }

    public int homes() {
        return (int) parts.stream().filter(part -> part.type == Type.STILT_HOUSE || part.type == Type.HOUSE).count();
    }

    /** @param sea whether it's by the sea and not by a lake, which has no lighthouse */
    public static HarbourPlan make(Route.Land land, Shore shore, boolean sea) {
        Random random = new Random(shore.x() * 341873128712L + shore.z() * 132897987541L);
        int[] real = new int[REACH * 2 + 1];
        for (int a = -REACH; a <= REACH; a++) {
            int out = 0;
            while (out > -20 && isWet(land, shore, a, out)) {
                out--;
            }
            while (out < 20 && !isWet(land, shore, a, out)) {
                out++;
            }
            // The last dry block.
            real[a + REACH] = out - 1;
        }
        int from = 0;
        while (from > -REACH + 1 && isRight(land, shore, real, from - 1, -1)) {
            from--;
        }
        int to = 0;
        while (to < REACH - 1 && isRight(land, shore, real, to + 1, 1)) {
            to++;
        }
        // Never shorter than the part that was looked at closely.
        from = Math.min(from, -20);
        to = Math.max(to, 20);
        int[] edge = smooth(real, from, to);
        HarbourPlan empty = new HarbourPlan(shore, from, to, edge, List.of());
        List<Part> parts = new ArrayList<>();
        onLand(land, empty, parts, random, sea);
        inWater(empty, parts, random);
        return new HarbourPlan(shore, from, to, edge, List.copyOf(parts));
    }

    private static boolean isWet(Route.Land land, Shore shore, int along, int out) {
        return land.water(shore.worldX(along, out), shore.worldZ(along, out)) == Shore.WATER;
    }

    private static int ground(Route.Land land, Shore shore, int along, int out) {
        return land.ground(shore.worldX(along, out), shore.worldZ(along, out));
    }

    /** Whether the shore goes on here without jumping, and isn't too high to walk on. */
    private static boolean isRight(Route.Land land, Shore shore, int[] real, int along, int side) {
        int here = real[along + REACH];
        return Math.abs(here) <= 15 && Math.abs(here - real[along - side + REACH]) <= 5 && ground(land, shore, along, here - 2) <= Shore.WATER + 4
                && isWet(land, shore, along, here + 9) && isWet(land, shore, along, here + 16);
    }

    /** At most one block further in or out for each step, so the quay never breaks. */
    private static int[] smooth(int[] real, int from, int to) {
        int[] smooth = new int[real.length];
        for (int a = -REACH; a <= REACH; a++) {
            int sum = 0;
            int count = 0;
            for (int b = Math.max(from, a - 4); b <= Math.min(to, a + 4); b++) {
                sum += Math.clamp(real[b + REACH], -15, 15);
                count++;
            }
            smooth[a + REACH] = count == 0 ? 0 : Math.round(sum / (float) count);
        }
        for (int a = 1; a <= REACH; a++) {
            smooth[REACH + a] = Math.clamp(smooth[REACH + a], smooth[REACH + a - 1] - 1, smooth[REACH + a - 1] + 1);
            smooth[REACH - a] = Math.clamp(smooth[REACH - a], smooth[REACH - a + 1] - 1, smooth[REACH - a + 1] + 1);
        }
        return smooth;
    }

    private int most(int along, int wide) {
        int most = -99;
        for (int a = along; a < along + wide; a++) {
            most = Math.max(most, edgeAt(a));
        }
        return most;
    }

    private int least(int along, int wide) {
        int least = 99;
        for (int a = along; a < along + wide; a++) {
            least = Math.min(least, edgeAt(a));
        }
        return least;
    }

    // What goes where

    private static void onLand(Route.Land land, HarbourPlan plan, List<Part> parts, Random random, boolean sea) {
        // The lighthouse stands at one of the ends, where it's seen the best.
        if (sea) {
            boolean first = random.nextBoolean();
            for (int i = 0; i < 2 && plan.with(parts, Type.LIGHTHOUSE) == null; i++) {
                boolean left = first == (i == 0);
                for (int in = 0; in < 9 && plan.with(parts, Type.LIGHTHOUSE) == null; in += 2) {
                    place(land, plan, parts, Type.LIGHTHOUSE, left ? plan.from + in : plan.to - Type.LIGHTHOUSE.wide + 1 - in, 9);
                }
            }
        }
        List<Type> wanted = new ArrayList<>(List.of(Type.FISH_MARKET, Type.RACKS, Type.HOUSE));
        for (int i = 0; i < 3; i++) {
            if (random.nextInt(3) > 0) {
                wanted.add(Type.HOUSE);
            }
        }
        Collections.shuffle(wanted, random);
        // These two come first, since every harbour has them.
        wanted.remove(Type.FISH_MARKET);
        wanted.addFirst(Type.FISH_MARKET);
        wanted.addFirst(Type.TAVERN);
        for (Type type : wanted) {
            for (int tries = 0; tries < 60; tries++) {
                int along = plan.from + random.nextInt(Math.max(1, plan.to - plan.from - type.wide + 2));
                // Rather close to the street than far out, for the tavern.
                if (type == Type.TAVERN && tries < 20 && Math.abs(along + type.wide / 2) > 24) {
                    continue;
                }
                if (place(land, plan, parts, type, along, type == Type.FISH_MARKET || type == Type.RACKS ? 4 : 5)) {
                    break;
                }
            }
        }
    }

    private Part with(List<Part> parts, Type type) {
        return parts.stream().filter(part -> part.type == type).findFirst().orElse(null);
    }

    private static boolean place(Route.Land land, HarbourPlan plan, List<Part> parts, Type type, int along, int uneven) {
        if (along <= STREET && along + type.wide > -STREET || along < plan.from || along + type.wide - 1 > plan.to) {
            return false;
        }
        int out = plan.least(along, type.wide) - type.deep + 1;
        for (Part other : parts) {
            if (along < other.along + other.type.wide + 2 && along + type.wide + 2 > other.along) {
                return false;
            }
        }
        int low = 999;
        int high = -999;
        int sum = 0;
        int count = 0;
        for (int a = along; a < along + type.wide; a += 2) {
            for (int o = out; o < out + type.deep; o += 2) {
                int ground = ground(land, plan.shore, a, o);
                low = Math.min(low, ground);
                high = Math.max(high, ground);
                sum += ground;
                count++;
            }
        }
        if (high - low > uneven || low < Shore.WATER - 2) {
            return false;
        }
        boolean open = type == Type.FISH_MARKET || type == Type.RACKS;
        parts.add(new Part(type, along, out, open ? Shore.WATER + 1 : Math.clamp(Math.round(sum / (float) count), Shore.WATER + 1, Shore.WATER + 4)));
        return true;
    }

    private static void inWater(HarbourPlan plan, List<Part> parts, Random random) {
        int room = plan.to - plan.from + 1;
        List<Type> chosen = new ArrayList<>(List.of(Type.PIER, Type.BOATYARD));
        if (plan.with(parts, Type.TAVERN) == null) {
            chosen.add(Type.SEA_TAVERN);
        }
        List<Type> more = new ArrayList<>(List.of(Type.STILT_HOUSE, Type.JETTY, Type.STILT_HOUSE, Type.STILT_HOUSE));
        if (random.nextBoolean()) {
            more.add(Type.JETTY);
        }
        Collections.shuffle(more, random);
        more.addFirst(Type.STILT_HOUSE);
        int used = chosen.stream().mapToInt(type -> type.wide + 3).sum();
        for (Type type : more) {
            if (used + type.wide + 3 <= room + 3) {
                used += type.wide + 3;
                chosen.add(type);
            }
        }
        Collections.shuffle(chosen, random);
        // What's left over becomes longer gaps here and there.
        int spare = Math.max(0, room + 3 - used);
        int along = plan.from;
        for (int i = 0; i < chosen.size(); i++) {
            Type type = chosen.get(i);
            int gap = spare <= 0 ? 0 : random.nextInt(Math.min(spare, 2 * spare / (chosen.size() - i + 1) + 1) + 1);
            spare -= gap;
            along += gap;
            if (along + type.wide - 1 > plan.to + 2) {
                break;
            }
            // Right outside the quay, also where that bends.
            parts.add(new Part(type, along, plan.most(along, type.wide) + QUAY + 1, Shore.WATER + 1));
            along += type.wide + 3;
        }
    }
}
