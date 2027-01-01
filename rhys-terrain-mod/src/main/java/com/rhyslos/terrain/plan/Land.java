package com.rhyslos.terrain.plan;

import static com.rhyslos.terrain.plan.Noise.clamp;
import static com.rhyslos.terrain.plan.Noise.ease;
import static com.rhyslos.terrain.plan.Noise.lerp;

/** The land before any water has shaped it: seas, lowlands, hills and mountain ranges. */
final class Land {
    /** What the land is like in one place. */
    static final class Place {
        /** Below 0 is sea, and the higher the further inland. */
        double inland;
        /** The height of the lowlands here, as if there were no mountains. */
        double floor;
        /** How high the mountains rise above that, without the details. */
        double rise;
        /** From 0 outside the mountains to 1 in the middle of a range. */
        double range;
        /** How tall the tallest mountains around here are. */
        double tallest;
        /** From 0 where the coast is a beach to 1 where it's a cliff. */
        double cliff;
        /** How much of the height is hills, which is known once the height is. */
        double hills;
        /** How much of a swamp this is, from 0 to 1. */
        double swamp;
        /** Blocks to the edge of the nearest large river, and below zero in it. */
        double river;
        /** Half of how wide that river is here. */
        double half;
    }

    private final Shape shape;
    private final Noise bend;
    private final Noise bendZ;
    private final Noise continents;
    private final Noise ranges;
    private final Noise strength;
    private final Noise epic;
    private final Noise saddles;
    private final Noise ridges;
    private final Noise hills;
    private final Noise hilly;
    private final Noise rough;
    private final Noise shelves;
    private final Noise gullies;
    private final Noise wet;
    private final Noise swells;
    private final Noise coasts;
    private final Noise rivers;
    private final Noise snakes;
    private final Noise widths;
    private final Noise valleys;

    Land(long seed, Shape shape) {
        this.shape = shape;
        bend = new Noise(seed, 1);
        bendZ = new Noise(seed, 2);
        continents = new Noise(seed, 3);
        ranges = new Noise(seed, 4);
        strength = new Noise(seed, 5);
        epic = new Noise(seed, 6);
        saddles = new Noise(seed, 7);
        ridges = new Noise(seed, 8);
        hills = new Noise(seed, 9);
        hilly = new Noise(seed, 10);
        rough = new Noise(seed, 11);
        shelves = new Noise(seed, 12);
        gullies = new Noise(seed, 13);
        wet = new Noise(seed, 14);
        swells = new Noise(seed, 15);
        coasts = new Noise(seed, 16);
        rivers = new Noise(seed, 17);
        snakes = new Noise(seed, 18);
        widths = new Noise(seed, 19);
        valleys = new Noise(seed, 31);
    }

    /** What the coast is like here: grass down to the water when it's low, then sand, then rocks, and cliffs when it's high. */
    double coast(double x, double z) {
        return coasts.at(x / 460, z / 460);
    }

    static final double GRASS = -0.2;
    static final double ROCKS = 0.12;
    static final double CLIFFS = 0.24;

    Place place(double x, double z) {
        Place place = new Place();
        double sea = 2500 * shape.size();
        double wide = 1250 * shape.size();
        double wx = x + bend.layers(x / 640, z / 640, 3) * 150;
        double wz = z + bendZ.layers(x / 640, z / 640, 3) * 150;
        place.inland = continents.layers(wx / sea, wz / sea, 5) * 1.5 + 0.11;
        double in = place.inland;
        // The lowlands only follow the big shapes of the land. That way there are few dips where rivers would get stuck.
        double big = continents.layers(wx / sea, wz / sea, 2) * 1.5 + 0.11;
        double coast = coast(x, z);
        place.cliff = ease(CLIFFS - 0.05, CLIFFS + 0.05, coast);
        double rocky = ease(ROCKS, ROCKS + 0.04, coast);
        if (in < 0) {
            double out = -in;
            // A shallow edge by the beaches, and straight down under the cliffs.
            place.floor = 61.3 - lerp(place.cliff, 8 * ease(0, 0.03, out) + 16 * ease(0.02, 0.1, out), 15 * ease(0, 0.007, out) + 9 * ease(0.01, 0.08, out)) - 22 * ease(0.11, 0.4, out);
            // Pillars of rock that the sea has left standing.
            double stack = ease(0.46, 0.6, hills.at(x / 21 + 200, z / 21)) * place.cliff * ease(0.003, 0.007, out) * (1 - ease(0.022, 0.034, out));
            place.floor = lerp(stack, place.floor, 68 + 12 * hilly.at(x / 40, z / 40 + 90));
        } else {
            // The edge of a cliff is never straight.
            double edge = in + rough.at(x / 23, z / 23) * 0.0035 * place.cliff;
            double high = 11 + 24 * ease(-0.35, 0.45, swells.at(x / 260, z / 260 + 30));
            place.floor = 62.1 + lerp(place.cliff, 3.2 * ease(0, 0.05, in), high * ease(0.0005, 0.008, edge)) + rough.at(x / 9, z / 9) * 1.6 * rocky * ease(0.002, 0.01, in)
                    + 32 * ease(-0.1, 1.05, big) * ease(0.02, 0.24, in);
        }

        // A range follows a winding line, and gets higher the closer you come to it.
        double line = Math.abs(ranges.layers(wx / wide + 7, wz / wide, 2));
        double near = clamp(1 - line / 0.72, 0, 1);
        double here = ease(-0.55, -0.1, strength.at(x / (wide * 1.35), z / (wide * 1.35))) * ease(0.02, 0.28, in);
        place.range = near * here;
        double giant = ease(0, 0.16, epic.at(x / (wide * 2.7), z / (wide * 2.7)) - epicLimit()) * ease(0.5, 0.9, here);
        place.tallest = lerp(giant, shape.peak() * 1.05, shape.epicPeak());
        double slope = place.range;
        double foot = slope * slope * (3 - 2 * slope);
        place.rise = place.tallest * (0.22 * foot + 0.78 * Math.pow(slope, 3)) * (0.86 + 0.34 * saddles.at(x / 340, z / 340));
        place.swamp = ease(0.3, 0.42, wet.at(x / 620, z / 620)) * (1 - ease(69, 73, place.floor)) * ease(0.06, 0.1, in) * (1 - ease(0.02, 0.12, place.range));
        river(place, x, z);
        return place;
    }

    /** Blocks between the large rivers, roughly. */
    private static final double BETWEEN = 860;
    private static final double STEP = 6;

    /**
     * Large rivers run where a slow noise is exactly zero, like in Minecraft's own worlds. Such a line never ends and never
     * starts out of nowhere. They're always at the height of the sea, so they run into it everywhere.
     */
    private void river(Place place, double x, double z) {
        double here = winding(x, z);
        double dx = (winding(x + STEP, z) - here) / STEP;
        double dz = (winding(x, z + STEP) - here) / STEP;
        // Where the noise is nearly flat two rivers meet, and then there's a wide pool instead of a tangle.
        double distance = Math.abs(here) / Math.max(Math.hypot(dx, dz), 0.55 / BETWEEN);
        double wide = widths.layers(x / 800, z / 800, 2);
        place.half = 2.2 + 15 * ease(-0.35, 0.55, wide) + 7 * (1 - ease(0.0, 0.16, place.inland));
        // Now and then it spreads out into a long lake.
        place.half += 34 * ease(0.3, 0.55, widths.at(x / 420 + 60, z / 420)) * ease(0.1, 0.2, place.inland);
        place.river = distance - place.half;
    }

    private double winding(double x, double z) {
        double bentX = x + snakes.at(x / 360 + 9, z / 360) * 85 + snakes.at(x / 170, z / 170) * 62 + snakes.at(x / 72 + 30, z / 72) * 22;
        double bentZ = z + snakes.at(x / 360, z / 360 + 9) * 85 + snakes.at(x / 170 + 70, z / 170) * 62 + snakes.at(x / 72, z / 72 + 30) * 22;
        return rivers.layers(bentX / BETWEEN, bentZ / BETWEEN, 2);
    }

    /** The bottom of a large river, this far outside its edge. Less than zero is in it. */
    static double riverBed(Place place, double out) {
        return Shape.SEA - 1 - Math.min(Math.min(1.2 + place.half * 0.33, 10), -out * 0.5);
    }

    /** Opens a valley around the large rivers. The higher the land is, the wider the valley. */
    private double valley(Place place, double height, double x, double z) {
        // Level with the water, so you can walk right out of it. In some places the bank is one block high.
        double low = Shape.SEA + 0.1 + 0.9 * ease(0.25, 0.45, rough.at(x / 37, z / 37));
        if (height <= low || place.inland < 0) {
            return height;
        }
        double open = valleys.at(x / 310, z / 310);
        double reach = Math.min(250, 26 + (height - low) * (1.0 + 0.35 * open));
        double out = place.river - 2 - 12 * Math.max(0, open);
        // Gullies and ribs in the sides of deep valleys, so they aren't smooth walls.
        double deep = ease(45, 130, height - low) * ease(4, 40, place.river);
        out += ((gullies.crests(x / 95, z / 95, 3) - 0.38) * reach * 0.42 + rough.layers(x / 24, z / 24, 2) * 7) * deep;
        return low + Math.min(0.9, Math.max(0, place.river - 2) * 0.09) + (height - low) * ease(0, reach, out);
    }

    /** The height without crests, gullies and shelves, which streams run down. Comes after {@link #height}. */
    double broad(Place place, double x, double z) {
        return valley(place, place.floor + place.rise + place.hills, x, z);
    }

    private double epicLimit() {
        return 0.42 - shape.epicShare();
    }

    /** The finished dry land, with hills, crests and shelves. */
    double height(Place place, double x, double z) {
        double lowland = 1 - ease(0.15, 0.6, place.range);
        if (place.inland < 0) {
            // Ridges and hollows on the sea floor, and none of them close to the shore.
            double deep = ease(0.03, 0.2, -place.inland);
            double sea = place.floor + (hills.layers(x / 150, z / 150, 3) * 20 + swells.at(x / 420, z / 420) * 12) * deep;
            // A river goes on along the bottom until the sea is as deep as the river.
            return place.river < 0 ? Math.min(sea, riverBed(place, place.river)) : sea;
        }
        // Long swells, hills on top of them, and small knolls. Some areas have a lot, and some are plains.
        double coast = ease(0.015, 0.14, place.inland);
        double lively = ease(-0.5, 0.32, hilly.at(x / 760, z / 760));
        double up = (swells.layers(x / 430, z / 430, 2) + 0.38) * lerp(lively, 13, 46)
                + (hills.layers(x / 165, z / 165, 3) + 0.28) * lerp(lively, 7, 40)
                + hills.at(x / 62 + 40, z / 62) * lerp(lively, 1.2, 6);
        // Never far below the lowlands, since that's where the rivers are.
        up = up < 0 ? up * 0.2 : up;
        place.hills = up * coast * lerp(lowland, 0.75, 1);
        // Here and there the land drops straight down to a lower part, with a wall of rock between.
        double wall = ease(0.02, 0.3, hilly.at(x / 690 + 40, z / 690)) * ease(0.06, 0.16, place.inland) * lowland;
        place.hills += 19 * wall * ease(-0.014, 0.014, shelves.at(x / 540 + 20, z / 540) + rough.at(x / 31, z / 31) * 0.016);
        double height = place.floor + place.rise + place.hills;

        double steep = ease(0.2, 0.75, place.range);
        double crest = ridges.crests(x / 250, z / 250, 4);
        height += (crest - 0.36) * place.rise * 0.95 * steep;
        height += (gullies.crests(x / 115, z / 115, 3) - 0.38) * 46 * steep;
        height += rough.layers(x / 26, z / 26, 2) * 5 * steep;

        // Natural shelves in the middle of some mountainsides.
        double above = height - place.floor - place.hills;
        double middle = ease(18, 34, above) * (1 - ease(0.62, 0.85, above / place.tallest));
        double some = ease(0.0, 0.3, shelves.at(x / 330, z / 330)) * middle * 0.85;
        if (some > 0) {
            double step = 17;
            double shifted = (height + shelves.at(x / 90, z / 90 + 50) * 9) / step;
            double whole = Math.floor(shifted);
            height += ((whole + ease(0.42, 0.95, shifted - whole)) - shifted) * step * some;
        }
        // No puddles of sea in the lowlands.
        height = Math.max(height, 62.1 + 2.1 * ease(0, 0.06, place.inland));
        // Swamps lie just at the height of the sea, with pools in them.
        height = lerp(place.swamp, height, 62.4 + rough.layers(x / 14, z / 14, 2) * 1.8);
        // The last part up to the sky limit is pressed together, so no peak is cut flat.
        height = height < 440 ? height : 440 + (Shape.TOP - 440) * (1 - Math.exp(-(height - 440) / (Shape.TOP - 440)));
        return valley(place, height, x, z);
    }
}
