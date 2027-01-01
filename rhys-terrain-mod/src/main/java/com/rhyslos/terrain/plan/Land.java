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
    }

    Place place(double x, double z) {
        Place place = new Place();
        double sea = 2500 * shape.size();
        double wide = 1500 * shape.size();
        double wx = x + bend.layers(x / 640, z / 640, 3) * 150;
        double wz = z + bendZ.layers(x / 640, z / 640, 3) * 150;
        place.inland = continents.layers(wx / sea, wz / sea, 5) * 1.5 + 0.11;
        double in = place.inland;
        // The lowlands only follow the big shapes of the land. That way there are few dips where rivers would get stuck.
        double big = continents.layers(wx / sea, wz / sea, 2) * 1.5 + 0.11;
        place.cliff = ease(0.05, 0.3, coasts.at(x / 380, z / 380));
        if (in < 0) {
            // A shallow edge, a slope, and then the deep.
            double out = -in;
            place.floor = 61.3 - 9 * ease(0, 0.035, out) - 17 * ease(0.025, 0.14, out) - 21 * ease(0.13, 0.42, out);
        } else {
            // Either a beach that rises slowly, or a cliff.
            place.floor = 62.7 + lerp(place.cliff, 3.2 * ease(0, 0.05, in), 13 * ease(0, 0.022, in)) + 46 * ease(-0.1, 1.05, big) * ease(0.02, 0.24, in);
        }

        // A range follows a winding line, and gets higher the closer you come to it.
        double line = Math.abs(ranges.layers(wx / wide + 7, wz / wide, 2));
        double near = clamp(1 - line / 0.54, 0, 1);
        double here = ease(-0.4, 0.14, strength.at(x / (wide * 1.35), z / (wide * 1.35))) * ease(0.02, 0.36, in);
        place.range = near * here;
        double giant = ease(0, 0.16, epic.at(x / (wide * 2.7), z / (wide * 2.7)) - epicLimit()) * ease(0.5, 0.9, here);
        place.tallest = lerp(giant, shape.peak() * 1.05, shape.epicPeak());
        double slope = place.range;
        double foot = slope * slope * (3 - 2 * slope);
        place.rise = place.tallest * (0.22 * foot + 0.78 * Math.pow(slope, 3)) * (0.86 + 0.34 * saddles.at(x / 340, z / 340));
        place.swamp = ease(0.3, 0.42, wet.at(x / 620, z / 620)) * (1 - ease(69, 73, place.floor)) * ease(0.06, 0.1, in) * (1 - ease(0.02, 0.12, place.range));
        return place;
    }

    private double epicLimit() {
        return 0.42 - shape.epicShare();
    }

    /** The broad height that rivers run down. */
    double broad(Place place) {
        return place.floor + place.rise;
    }

    /** The finished dry land, with hills, crests and shelves. */
    double height(Place place, double x, double z) {
        double lowland = 1 - ease(0.15, 0.6, place.range);
        if (place.inland < 0) {
            // Ridges and hollows on the sea floor, and none of them close to the shore.
            double deep = ease(0.03, 0.2, -place.inland);
            return place.floor + (hills.layers(x / 150, z / 150, 3) * 20 + swells.at(x / 420, z / 420) * 12) * deep;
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
        height = Math.max(height, 62.7 + 1.5 * ease(0, 0.06, place.inland));
        // Swamps lie just at the height of the sea, with pools in them.
        height = lerp(place.swamp, height, 62.4 + rough.layers(x / 14, z / 14, 2) * 1.8);
        // The last part up to the sky limit is pressed together, so no peak is cut flat.
        return height < 440 ? height : 440 + (Shape.TOP - 440) * (1 - Math.exp(-(height - 440) / (Shape.TOP - 440)));
    }
}
