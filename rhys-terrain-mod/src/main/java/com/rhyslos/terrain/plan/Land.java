package com.rhyslos.terrain.plan;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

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
        /** About how many blocks it is to the nearest lake, and below zero in it. */
        double lake;
        /** How much this is the Lowlands, from 0 to 1: golden open land with mounds, and no mountains or lakes. */
        double lowlands;
        /** How much this is the Riverlands, from 0 to 1: low green land with many shallow streams. */
        double riverlands;
        /** How much this is wide open plains, from 0 to 1. */
        double plains;
        /** Whether the nearest river is one of the small streams in the Riverlands. */
        boolean brook;
        /** Blocks to the edge of the nearest large river, when a small stream is closer. */
        double largeRiver;
        /** How much of a deep trench in the sea this is, from 0 to 1. */
        double trench;
        /** The reef trench close to here, or null. */
        Trenches.Spot reef;
        /** How much this is the deepest part of the sea, from 0 to 1. */
        double abyss;
        /** What kind of sea floor there is here. Null on land. */
        Seas.Patch sea;
        /** From 0 for a pointed mountain to 1 for one with a broad top. */
        double broad;
        /** How much this is a part of a mega mountain, from 0 outside it to 1. */
        double mega;
        /** How high the mega mountain rises here. */
        double massif;
        /** How much this is one of the tallest ordinary ranges, from 0 to 1. */
        double giant;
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
    private final Noise lakes;
    private final Noise kinds;
    private final Noise flats;
    private final Noise golden;
    private final Noise trenches;
    private final Noise megas;
    private final Noise meadows;
    private final Noise brooks;
    private final Trenches reefs;
    private final Seas seas;
    /** How far out the sea floor falls away into the deep. */
    private static final double ABYSS = 0.44;
    private final Map<Long, Mega> knownMegas = new ConcurrentHashMap<>();
    private final Map<Long, Flat> known = new ConcurrentHashMap<>();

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
        lakes = new Noise(seed, 32);
        kinds = new Noise(seed, 33);
        flats = new Noise(seed, 34);
        golden = new Noise(seed, 37);
        trenches = new Noise(seed, 36);
        megas = new Noise(seed, 38);
        meadows = new Noise(seed, 44);
        brooks = new Noise(seed, 45);
        reefs = new Trenches(seed, this::seaFloor);
        seas = new Seas(seed, this);
    }

    /** What the coast is like here: grass down to the water when it's low, then sand, then rocks, and cliffs when it's high. */
    double coast(double x, double z) {
        return coasts.at(x / 460, z / 460);
    }

    static final double GRASS = -0.2;
    static final double ROCKS = 0.12;
    static final double CLIFFS = 0.24;

    /** The line that large rivers follow, for a whole tile. Every column needs it in three places, and its neighbours need the same ones. */
    static final class Windings {
        private static final int WIDE = Tile.SIZE + (int) STEP;
        private final int startX;
        private final int startZ;
        private final double[] known = new double[WIDE * WIDE];

        Windings(int startX, int startZ) {
            this.startX = startX;
            this.startZ = startZ;
            Arrays.fill(known, Double.NaN);
        }
    }

    Place place(double x, double z) {
        return place(x, z, null);
    }

    /** @param windings for the tile this is in, or null when it's only about one place */
    Place place(double x, double z, Windings windings) {
        Place place = new Place();
        double wide = 1250 * shape.size();
        double wx = x + bend.layers(x / 640, z / 640, 3) * 150;
        double wz = z + bendZ.layers(x / 640, z / 640, 3) * 150;
        place.inland = inland(wx, wz, 5);
        double in = place.inland;
        // The lowlands only follow the big shapes of the land. That way there are few dips where rivers would get stuck.
        double big = in < 0 ? 0 : inland(wx, wz, 2);
        double coast = coast(x, z);
        place.cliff = ease(CLIFFS - 0.05, CLIFFS + 0.05, coast);
        double rocky = ease(ROCKS, ROCKS + 0.04, coast);
        if (in < 0) {
            double out = -in;
            // A shallow edge by the beaches, and straight down under the cliffs.
            place.floor = 61.3 - lerp(place.cliff, 8 * ease(0, 0.016, out) + 16 * ease(0.02, 0.1, out), 15 * ease(0, 0.007, out) + 9 * ease(0.01, 0.08, out)) - 22 * ease(0.1, 0.3, out);
            // Pillars of rock that the sea has left standing.
            double stack = ease(0.46, 0.6, hills.at(x / 21 + 200, z / 21)) * place.cliff * ease(0.003, 0.007, out) * (1 - ease(0.022, 0.034, out));
            place.floor = lerp(stack, place.floor, 68 + 12 * hilly.at(x / 40, z / 40 + 90));
        } else {
            // The edge of a cliff is never straight.
            double edge = in + rough.at(x / 23, z / 23) * 0.0035 * place.cliff;
            double high = 11 + 24 * ease(-0.35, 0.45, swells.at(x / 260, z / 260 + 30));
            place.floor = 62.1 + lerp(place.cliff, 3.2 * ease(0, 0.05, in), high * ease(0.0005, 0.008, edge)) + rough.at(x / 9, z / 9) * 1.6 * rocky * ease(0.002, 0.01, in)
                    + 15 * ease(-0.1, 1.05, big) * ease(0.02, 0.24, in);
        }

        if (in < -0.2) {
            // The deep, 120 to 140 blocks down. Mostly it slopes down to it, and for a way it can be a wall.
            double sharp = lerp(ease(0.05, 0.35, trenches.at(x / 520 + 40, z / 520)), 0.08, 0.015);
            double past = -in + 0.05 * trenches.at(x / 300, z / 300) + 0.012 * trenches.at(x / 70 + 20, z / 70);
            place.abyss = ease(ABYSS - sharp, ABYSS + sharp, past);
            place.floor = lerp(place.abyss, place.floor, -66);
            if (place.abyss < 0.2) {
                place.reef = reefs.at(x, z, place.floor);
                place.trench = place.reef == null ? 0 : ease(0, 9, -place.reef.out());
            }
        }
        if (in < 0) {
            place.sea = seas.at(x, z, in, place.abyss);
        }
        // Near the sea and in it there are no mountains, so there's nothing to work out.
        if (in <= 0.02) {
            place.tallest = shape.peak() * 1.05;
        } else {
            mountains(place, x, z, wx, wz, wide);
            massif(place, x, z);
        }
        double slope = place.range;
        double foot = slope * slope * (3 - 2 * slope);
        // The tall ones are wider too, and not only ordinary ones pulled upwards.
        place.rise = place.tallest * (0.22 * foot + 0.78 * Math.pow(slope, 3 - 0.7 * place.giant)) * (0.86 + 0.34 * saddles.at(x / 340, z / 340));
        if (place.massif > 0) {
            place.rise = place.rise * (1 - place.mega) + place.massif;
            place.range = Math.max(place.range, 0.8 * place.mega);
            place.tallest = lerp(place.mega, place.tallest, shape.highest() - 80);
            place.broad *= 1 - place.mega;
            place.lowlands *= 1 - place.mega;
            place.riverlands *= 1 - place.mega;
            place.plains *= 1 - place.mega;
        }
        // Low enough for the streams to be level with the sea, like all the large rivers.
        place.floor = lerp(place.riverlands, place.floor, 63.5 + 0.9 * swells.at(x / 70, z / 70 + 60) + 0.5 * rough.at(x / 16 + 30, z / 16));
        place.swamp = ease(0.24, 0.34, wet.at(x / 620, z / 620)) * (1 - ease(70, 75, place.floor)) * ease(0.06, 0.1, in) * (1 - ease(0.02, 0.12, place.range)) * (1 - place.riverlands);
        river(place, x, z, windings);
        brook(place, x, z);
        lake(place, x, z);
        return place;
    }

    /** Which mountain range this belongs to, and how high it gets. */
    private void mountains(Place place, double x, double z, double wx, double wz, double wide) {
        // A range follows a winding line, and gets higher the closer you come to it.
        double line = Math.abs(ranges.layers(wx / wide + 7, wz / wide, 2));
        double near = clamp(1 - line / 0.66, 0, 1);
        double rare = ease(0, 0.16, epic.at(x / (wide * 2.7), z / (wide * 2.7)) - epicLimit());
        double strong = strength.at(x / (wide * 1.35), z / (wide * 1.35));
        // Ordinary ranges are short, with open land between them. Where the giants are, a range goes on for much longer.
        place.lowlands = place.inland <= 0.1 ? 0 : ease(0.36, 0.46, golden.at(x / 1050, z / 1050) + 0.1 * golden.at(x / 260 + 40, z / 260)) * ease(0.1, 0.17, place.inland);
        // These two come in patches that are some hundred blocks wide. Nothing else in the land is allowed to cut them up.
        place.riverlands = place.inland <= 0.1 ? 0 : ease(RIVERLANDS, RIVERLANDS + 0.24, meadows.at(x / 820, z / 820) + 0.09 * meadows.at(x / 190 + 40, z / 190)) * ease(0.1, 0.16, place.inland) * (1 - place.lowlands);
        place.plains = place.inland <= 0.06 ? 0 : ease(PLAINS, PLAINS + 0.12, meadows.at(x / 1150 + 300, z / 1150) + 0.07 * meadows.at(x / 240, z / 240 + 90)) * ease(0.06, 0.13, place.inland) * (1 - place.lowlands) * (1 - place.riverlands);
        double here = lerp(rare, ease(-0.22, 0.04, strong + 0.35 * strength.at(x / (wide * 0.6) + 50, z / (wide * 0.6))), ease(-0.55, -0.1, strong)) * ease(0.02, 0.28, place.inland) * (1 - place.lowlands) * (1 - place.riverlands) * (1 - place.plains);
        place.range = near * here;
        double giant = rare * ease(0.5, 0.9, here);
        place.giant = giant;
        place.broad = ease(-0.02, 0.26, kinds.at(x / 800, z / 800)) * (1 - 0.8 * giant);
        place.tallest = lerp(giant, shape.peak() * 1.05, shape.epicPeak() * 1.06);
    }

    private static final double RIVERLANDS = 0.255;
    private static final double PLAINS = 0.24;

    /** The sea floor without hills. Land, shallow water and the deep are all as good as above the surface. */
    private double seaFloor(double x, double z) {
        double wx = x + bend.layers(x / 640, z / 640, 3) * 150;
        double wz = z + bendZ.layers(x / 640, z / 640, 3) * 150;
        double out = -inland(wx, wz, 5);
        return out < 0.21 || out > ABYSS - 0.07 ? 99 : 37.3 - 22 * ease(0.1, 0.3, out);
    }

    /** The same, but for anywhere in the sea. */
    double seaFloorHere(double x, double z) {
        double wx = x + bend.layers(x / 640, z / 640, 3) * 150;
        double wz = z + bendZ.layers(x / 640, z / 640, 3) * 150;
        double out = Math.max(0, -inland(wx, wz, 5));
        return 61.3 - 8 * ease(0, 0.016, out) - 16 * ease(0.02, 0.1, out) - 22 * ease(0.1, 0.3, out);
    }

    /** The middle of the reef trench in the same large square as this, or null. */
    int[] reefIn(double x, double z) {
        return reefs.in(x, z);
    }

    private double inland(double bentX, double bentZ, int layers) {
        double sea = 2500 * shape.size();
        return continents.layers(bentX / sea, bentZ / sea, layers) * 1.5 + 0.11;
    }

    /**
     * A mega mountain. Everything else in the land comes out of noise that goes on forever, but this is one thing in one place.
     *
     * @param side which side of the large rivers it's on. They're pushed away to the other side, so none of them cuts it in two.
     */
    private record Mega(double x, double z, double wide, double side, double turnX, double turnZ) {
    }

    private static final Mega NO_MEGA = new Mega(0, 0, 0, 0, 0, 0);

    /** The only one that can reach here, or NO_MEGA. They never come near the edge of their square. */
    private Mega mega(double x, double z) {
        int cellX = (int) Math.floor(x / shape.megaApart());
        int cellZ = (int) Math.floor(z / shape.megaApart());
        long key = (long) cellX << 32 | cellZ & 0xffffffffL;
        Mega mega = knownMegas.get(key);
        if (mega == null) {
            mega = makeMega(cellX, cellZ);
            knownMegas.put(key, mega);
        }
        return mega;
    }

    private static final double MEGA_REACH = 1250;

    /** The middle of the mega mountain in this large square, as x and z, or null if it has none. */
    int[] megaIn(double x, double z) {
        Mega mega = mega(x, z);
        return mega == NO_MEGA ? null : new int[]{(int) mega.x, (int) mega.z};
    }

    private Mega makeMega(int cellX, int cellZ) {
        int apart = shape.megaApart();
        Mega best = NO_MEGA;
        double most = 0.16;
        for (int i = 0; i < 40; i++) {
            double x = cellX * (double) apart + MEGA_REACH + megas.random(cellX * 97 + i, cellZ * 5) * (apart - 2 * MEGA_REACH);
            double z = cellZ * (double) apart + MEGA_REACH + megas.random(cellX * 97 + i, cellZ * 5 + 1) * (apart - 2 * MEGA_REACH);
            double wide = 620 + 130 * megas.random(cellX * 97 + i, cellZ * 5 + 2);
            double line = plainWinding(x, z);
            // As far as possible from the large rivers, and with land all the way around.
            if (Math.abs(line) <= most || !isInland(x, z, 0.22)) {
                continue;
            }
            boolean land = true;
            for (int side = 0; side < 10 && land; side++) {
                land = isInland(x + Math.cos(side * Math.PI / 5) * wide, z + Math.sin(side * Math.PI / 5) * wide, 0.05);
            }
            if (land) {
                double turn = megas.random(cellX * 97 + i, cellZ * 5 + 3) * Math.PI;
                best = new Mega(x, z, wide, Math.signum(line), Math.cos(turn), Math.sin(turn));
                most = Math.abs(line);
            }
        }
        return best;
    }

    private boolean isInland(double x, double z, double least) {
        return inland(x + bend.layers(x / 640, z / 640, 3) * 150, z + bendZ.layers(x / 640, z / 640, 3) * 150, 5) > least;
    }

    /** One wide mountain with long ridges running out from it, soft at the foot and steeper the higher you get. */
    private void massif(Place place, double x, double z) {
        Mega mega = mega(x, z);
        double dx = x - mega.x;
        double dz = z - mega.z;
        if (mega == NO_MEGA || dx * dx + dz * dz > MEGA_REACH * MEGA_REACH) {
            return;
        }
        dx += 90 * megas.at(x / 420, z / 420) + 34 * megas.at(x / 170 + 30, z / 170);
        dz += 90 * megas.at(x / 420 + 60, z / 420) + 34 * megas.at(x / 170, z / 170 + 30);
        double out = Math.hypot((dx * mega.turnX + dz * mega.turnZ) * 0.86, (dz * mega.turnX - dx * mega.turnZ) * 1.12);
        // Ridges and the valleys between them. They all meet at the top, so there they have to even out.
        double far = Math.max(1, Math.hypot(dx, dz));
        double arms = megas.at(dx / far * 1.9 + mega.x, dz / far * 1.9 + mega.z);
        double wide = mega.wide * (1 + 0.5 * arms * ease(0.04, 0.5, out / mega.wide));
        double near = clamp(1 - out / wide, 0, 1) * ease(0.02, 0.16, place.inland);
        place.mega = ease(0, 0.2, near);
        place.massif = (shape.highest() - 104) * (0.25 * ease(0, 0.45, near) + 0.4 * Math.pow(near, 1.6) + 0.35 * Math.pow(near, 4));
    }

    /** The higher, the fewer lakes. */
    private static final double LAKES = 0.52;

    /** Lakes lie out in the open land, at the height of the sea like the rivers. Different sizes of noise give them bays, points and islands. */
    private void lake(Place place, double x, double z) {
        double deep = lakes.at(x / 620, z / 620);
        // Only where there's a lake already, so there are no puddles around it.
        deep += deep <= 0.28 ? 0 : (0.3 * lakes.at(x / 210 + 40, z / 210) + 0.13 * lakes.at(x / 78 + 80, z / 78) + 0.04 * lakes.at(x / 27, z / 27 + 60)) * ease(0.28, 0.5, deep);
        // Not in the mountains, and not so close to the coast that it's only a part of the sea.
        deep -= 1.2 * ease(0.1, 0.35, place.range) + 1.2 * (1 - ease(0.08, 0.16, place.inland)) + 1.2 * place.lowlands + 1.2 * place.riverlands;
        place.lake = (LAKES - deep) * 420;
        // A lake and a river that nearly touch become one, instead of having a thin strip of land between them.
        double between = Math.max(0, 44 - Math.abs(place.river - place.lake)) / 44;
        place.lake -= place.river < 44 && place.lake < 44 ? 11 * between * between : 0;
    }

    /** How many blocks inland it is where the land is this far from being sea. */
    private static final double COAST = 1150;
    /** Blocks between the large rivers, roughly. */
    private static final double BETWEEN = 860;
    private static final double STEP = 6;

    /**
     * Large rivers run where a slow noise is exactly zero, like in Minecraft's own worlds. Such a line never ends and never
     * starts out of nowhere. They're always at the height of the sea, so they run into it everywhere.
     */
    private void river(Place place, double x, double z, Windings windings) {
        double here = winding(x, z, windings);
        double dx = (winding(x + STEP, z, windings) - here) / STEP;
        double dz = (winding(x, z + STEP, windings) - here) / STEP;
        // Where the noise is nearly flat two rivers meet, and then there's a wide pool instead of a tangle.
        double distance = Math.abs(here) / Math.max(Math.hypot(dx, dz), 0.55 / BETWEEN);
        double wide = widths.layers(x / 800, z / 800, 2);
        place.half = 2.2 + 15 * ease(-0.35, 0.55, wide) + 7 * (1 - ease(0.0, 0.16, place.inland));
        // Now and then it spreads out into a long lake.
        place.half += 34 * ease(0.3, 0.55, widths.at(x / 420 + 60, z / 420)) * ease(0.1, 0.2, place.inland);
        place.half *= 1 + 0.8 * place.lowlands + 0.5 * place.riverlands;
        place.river = distance - place.half;
        if (place.inland >= 0) {
            // About how many blocks it is to the sea. A river widens into a mouth there, and doesn't run along behind the beach.
            place.river -= 20 * (1 - ease(6, 34, place.inland * COAST));
        }
    }

    /** About how many blocks there are between two streams in the Riverlands. */
    private static final double BROOKS = 66;

    /** Many small streams that split up and meet again. They follow a line the same way the large rivers do. */
    private void brook(Place place, double x, double z) {
        place.largeRiver = place.river;
        if (place.riverlands < 0.25) {
            return;
        }
        double here = brookLine(x, z);
        double dx = (brookLine(x + 3, z) - here) / 3;
        double dz = (brookLine(x, z + 3) - here) / 3;
        double distance = Math.abs(here) / Math.max(Math.hypot(dx, dz), 0.55 / BROOKS);
        // Some are only just too wide to jump over, and others are a good deal wider.
        double half = (1.5 + 2.6 * ease(-0.1, 0.6, widths.at(x / 130 + 20, z / 130))) * ease(0.35, 0.62, place.riverlands);
        double out = distance - half;
        if (half > 0.9 && out < place.river) {
            place.river = out;
            place.half = half;
            place.brook = true;
        }
    }

    private double brookLine(double x, double z) {
        double bentX = x + brooks.at(x / 40 + 9, z / 40) * 10 + brooks.at(x / 19, z / 19) * 4;
        double bentZ = z + brooks.at(x / 40, z / 40 + 70) * 10 + brooks.at(x / 19 + 30, z / 19) * 4;
        // The slow part makes them longer, so fewer of them only go around in a ring.
        return 0.72 * brooks.at(bentX / BROOKS, bentZ / BROOKS) + 0.4 * brooks.at(bentX / (BROOKS * 3.1) + 40, bentZ / (BROOKS * 3.1));
    }

    private double winding(double x, double z, Windings windings) {
        if (windings == null) {
            return winding(x, z);
        }
        int i = ((int) z - windings.startZ) * Windings.WIDE + (int) x - windings.startX;
        double known = windings.known[i];
        if (Double.isNaN(known)) {
            known = winding(x, z);
            windings.known[i] = known;
        }
        return known;
    }

    private double plainWinding(double x, double z) {
        double bentX = x + snakes.at(x / 360 + 9, z / 360) * 85 + snakes.at(x / 170, z / 170) * 62 + snakes.at(x / 72 + 30, z / 72) * 22;
        double bentZ = z + snakes.at(x / 360, z / 360 + 9) * 85 + snakes.at(x / 170 + 70, z / 170) * 62 + snakes.at(x / 72, z / 72 + 30) * 22;
        return rivers.layers(bentX / BETWEEN, bentZ / BETWEEN, 2);
    }

    /** Large rivers bend around a mega mountain. */
    private double winding(double x, double z) {
        double line = plainWinding(x, z);
        Mega mega = mega(x, z);
        if (mega == NO_MEGA) {
            return line;
        }
        double out = Math.hypot(x - mega.x, z - mega.z) / mega.wide;
        return out > 1.6 ? line : line + mega.side * 1.1 * (1 - ease(0.7, 1.6, out));
    }

    /** The bottom of a large river, this far outside its edge. Less than zero is in it. */
    static double riverBed(Place place, double out) {
        if (place.brook) {
            // Shallow enough to wade through, with a step down at the edge.
            return Shape.SEA - 0.9 - Math.min(0.5 + place.half * 0.25, -out * 0.5);
        }
        // Wide and shallow in the Lowlands, with banks of gravel.
        return Shape.SEA - 1 - Math.min(Math.min(1.2 + place.half * 0.33, lerp(place.lowlands, 10, 2.6)), -out * lerp(place.lowlands, 0.5, 0.22));
    }

    /** The bottom of a lake. It gets deep slowly, so you can wade out from the shore. */
    static double lakeBed(Place place) {
        double out = -place.lake;
        return Shape.SEA - 1 - Math.min(out * 0.16, 3) - 11 * ease(14, 75, out);
    }

    /** Blocks to the nearest large river or lake. */
    static double wide(Place place) {
        return Math.min(place.river, place.lake);
    }

    /** Opens a valley around the large rivers. The higher the land is, the wider the valley. */
    private double valley(Place place, double height, double x, double z) {
        if (place.brook && place.inland >= 0) {
            // Small streams have soft low banks, and don't open a valley of their own.
            height = Math.min(height, Shape.SEA + 0.4 + Math.max(0, place.river) * (0.34 + 2.2 * (1 - ease(0.42, 0.75, place.riverlands))));
        }
        double wide = Math.min(place.largeRiver, place.lake);
        // Level with the water, so you can walk right out of it. In some places the bank is one block high.
        double low = Shape.SEA + 0.1 + 0.9 * ease(0.25, 0.45, rough.at(x / 37, z / 37));
        if (height <= low || place.inland < 0) {
            return height;
        }
        double open = valleys.at(x / 310, z / 310);
        // Long soft slopes down to the water in open land, and steep sides between mountains.
        double soft = 1 - ease(12, 28, height - low);
        // On the plains the sides of a valley are always long and soft.
        soft = Math.max(soft, place.plains);
        double reach = Math.min(250, 26 + (height - low) * (1.0 + 0.35 * open + 2.6 * soft + 1.8 * place.plains));
        double out = wide - 2 - 12 * Math.max(0, open);
        // Gullies and ribs in the sides of deep valleys, so they aren't smooth walls.
        double deep = ease(38, 95, height - low) * ease(4, 40, wide);
        out += ((gullies.crests(x / 95, z / 95, 3) - 0.38) * reach * 0.42 + rough.layers(x / 24, z / 24, 2) * 7) * deep;
        // Cracks and corners in the rock.
        out += (rough.at(x / 11 + 20, z / 11) * 4 + rough.at(x / 5 + 60, z / 5) * 1.5) * ease(14, 34, height - low) * ease(4, 14, wide);
        double side = low + Math.min(0.9, Math.max(0, wide - 2) * 0.09) + (height - low) * ease(0, reach, out);
        return ledges(side, ease(18, 40, height - low) * ease(6, 18, side - low) * ease(5, 14, height - side), x, z);
    }

    /** Small steps in a rock wall. They come and go, and none of them goes on for long. */
    private double ledges(double height, double much, double x, double z) {
        much *= ease(-0.45, 0.1, shelves.at(x / 70 + 10, z / 70));
        if (much <= 0) {
            return height;
        }
        double step = 9;
        double shifted = (height + shelves.at(x / 44, z / 44 + 20) * 7) / step;
        double whole = Math.floor(shifted);
        return height + ((whole + ease(0.35, 0.95, shifted - whole)) - shifted) * step * much * 0.8;
    }

    /** The height without crests, gullies and shelves, which streams run down. Comes after {@link #height}. */
    double broad(Place place, double x, double z) {
        return valley(place, flatten(place.floor + place.rise * lerp(place.broad, 1, 0.8) + place.hills, x, z), x, z);
    }

    /** A place in the mountains where the ground is level: a shelf with a wall behind it, or a wide valley between the peaks. */
    private record Flat(int cellX, int cellZ, double x, double z, double wide, double side, double turnX, double turnZ, double level) {
    }

    private final AtomicReferenceArray<Flat> recentFlats = new AtomicReferenceArray<>(1024);

    private static Flat none(int cellX, int cellZ) {
        return new Flat(cellX, cellZ, 0, 0, 0, 0, 0, 0, 0);
    }

    /** At most one in every square this wide. */
    private static final int APART = 230;

    private Flat flat(int cellX, int cellZ) {
        int spot = (cellX & 31) << 5 | cellZ & 31;
        Flat recent = recentFlats.getAcquire(spot);
        if (recent != null && recent.cellX == cellX && recent.cellZ == cellZ) {
            return recent;
        }
        Flat flat = search(cellX, cellZ);
        recentFlats.setRelease(spot, flat);
        return flat;
    }

    private Flat search(int cellX, int cellZ) {
        long key = (long) cellX << 32 | cellZ & 0xffffffffL;
        Flat flat = known.get(key);
        if (flat == null) {
            if (known.size() > 60000) {
                known.clear();
            }
            flat = make(cellX, cellZ);
            known.put(key, flat);
        }
        return flat;
    }

    private Flat make(int cellX, int cellZ) {
        double luck = flats.random(cellX * 5, cellZ);
        if (luck > 0.66) {
            return none(cellX, cellZ);
        }
        double x = (cellX + 0.2 + 0.6 * flats.random(cellX * 5 + 1, cellZ)) * APART;
        double z = (cellZ + 0.2 + 0.6 * flats.random(cellX * 5 + 2, cellZ)) * APART;
        Place place = place(x, z);
        if (place.range < 0.28 || place.inland < 0.05 || place.rise < 14 || place.massif > 0.4 * (shape.highest() - 104)) {
            // And never on the top of a mega mountain, since that should be a real summit.
            return none(cellX, cellZ);
        }
        double size = flats.random(cellX * 5 + 3, cellZ);
        // One in four is a whole valley.
        boolean valley = luck < 0.17;
        double wide = valley ? 60 + 40 * size : 25 + 26 * size * size;
        // It lies at the height the land has here already, and a valley lies lower than what's around it.
        double[] around = new double[13];
        for (int i = 0; i < around.length; i++) {
            double turn = i * 2.4;
            double out = wide * 0.9 * Math.sqrt(i / 12.0);
            double aroundX = x + Math.cos(turn) * out;
            double aroundZ = z + Math.sin(turn) * out;
            around[i] = raw(place(aroundX, aroundZ), aroundX, aroundZ);
        }
        Arrays.sort(around);
        double turn = flats.random(cellX * 5 + 4, cellZ) * Math.PI;
        return new Flat(cellX, cellZ, x, z, wide, wide * 0.5 + 14, Math.cos(turn), Math.sin(turn), around[valley ? 2 : 6]);
    }

    private double flatten(double height, double x, double z) {
        int cellX = (int) Math.floor(x / APART);
        int cellZ = (int) Math.floor(z / APART);
        for (int i = cellX - 1; i <= cellX + 1; i++) {
            for (int j = cellZ - 1; j <= cellZ + 1; j++) {
                Flat flat = flat(i, j);
                double dx = x - flat.x;
                double dz = z - flat.z;
                double far = flat.wide * 1.9 + flat.side;
                if (flat.wide == 0 || dx * dx + dz * dz > far * far) {
                    continue;
                }
                // Longer than it's wide, and never a clean shape.
                double out = Math.hypot((dx * flat.turnX + dz * flat.turnZ) * 0.74, (dz * flat.turnX - dx * flat.turnZ) * 1.25);
                out -= flat.wide * (0.42 * flats.at(x / 64, z / 64) + 0.16 * flats.at(x / 23 + 40, z / 23));
                out += rough.at(x / 9 + 30, z / 9) * 3;
                double level = flat.level + flats.at(x / 48 + 70, z / 48) * 2.4 + hills.at(x / 90, z / 90) * 2;
                height = lerp(1 - ease(flat.wide, flat.wide + flat.side, out), height, level);
            }
        }
        return height;
    }

    private double epicLimit() {
        return 0.42 - shape.epicShare();
    }

    /** The finished dry land, with hills, crests and shelves. */
    double height(Place place, double x, double z) {
        double height = raw(place, x, z);
        if (place.inland < 0) {
            return height;
        }
        double even = flatten(height, x, z);
        // The wall behind a level place.
        height = ledges(even, ease(6, 16, Math.abs(height - even)) * 0.7, x, z);
        // No puddles of sea in the lowlands.
        height = Math.max(height, 62.1 + 2.1 * ease(0, 0.06, place.inland));
        // Swamps lie just at the height of the sea, with pools in them.
        height = lerp(place.swamp, height, 62.4 + rough.layers(x / 14, z / 14, 2) * 1.8);
        // The very top is pressed together, so nothing gets much taller than it should and no peak is cut flat.
        double most = Math.min(Shape.TOP, lerp(place.mega, 78 + shape.epicPeak() * 1.45, shape.highest()));
        double tall = most - shape.epicPeak() * 0.28;
        height = height < tall ? height : tall + (most - tall) * (1 - Math.exp(-(height - tall) / (most - tall)));
        return valley(place, height, x, z);
    }

    /** The land before level places and large rivers. */
    private double raw(Place place, double x, double z) {
        double lowland = 1 - ease(0.15, 0.6, place.range);
        if (place.inland < 0) {
            // Ridges and hollows on the sea floor, and none of them close to the shore.
            double deep = ease(0.03, 0.2, -place.inland);
            double sea = place.floor + (hills.layers(x / 150, z / 150, 3) * 20 + swells.at(x / 420, z / 420) * 12) * deep;
            sea += place.reef == null ? seas.rocks(place.sea, x, z) * deep : 0;
            if (place.reef != null) {
                // Less uneven around a trench, so it has the same depth all along.
                sea = place.floor + (sea - place.floor) * (0.3 + 0.7 * ease(10, 80, place.reef.out()));
                sea = place.reef.out() < 0 ? Math.min(sea, place.reef.height()) : sea;
            }
            // A river goes on along the bottom until the sea is as deep as the river.
            // It gets deep slowly, so there's no hole beside a beach.
            return place.river < 0 ? Math.min(sea, Shape.SEA - 1 - Math.min(Math.min(1.2 + place.half * 0.33, 10), -place.river * 0.4)) : sea;
        }
        // Long swells, hills on top of them, and small knolls. Some areas have a lot, and some are plains.
        double coast = ease(0.015, 0.14, place.inland);
        double lively = ease(-0.12, 0.6, hilly.at(x / 760, z / 760));
        double up = (swells.layers(x / 430, z / 430, 2) + 0.38) * lerp(lively, 7, 40)
                + (hills.layers(x / 165, z / 165, 3) + 0.28) * lerp(lively, 3.5, 36)
                + hills.at(x / 62 + 40, z / 62) * lerp(lively, 0.8, 5);
        // Never far below the lowlands, since that's where the rivers are.
        up = up < 0 ? up * 0.2 : up;
        // The Lowlands only have low waves and a mound here and there.
        double mound = 11 * ease(0.34, 0.62, golden.at(x / 88 + 20, z / 88)) * ease(-0.3, 0.1, golden.at(x / 330, z / 330 + 60));
        up = lerp(place.lowlands, up, 1.5 + 2.4 * swells.at(x / 210, z / 210) + 0.7 * hills.at(x / 40, z / 40) + mound);
        // The plains are long soft waves with nothing in the way, and the Riverlands are as good as flat.
        up = lerp(place.plains, up, 5 + 5.5 * swells.at(x / 185 + 90, z / 185) + 1.8 * hills.at(x / 95, z / 95 + 30));
        up *= 1 - place.riverlands;
        place.hills = up * coast * lerp(lowland, 0.75, 1);
        // Here and there the land goes down to a lower part. Mostly it's a long soft hillside, and for a short way it can be a wall of rock.
        double wall = ease(0.24, 0.48, hilly.at(x / 690 + 40, z / 690)) * ease(0.06, 0.16, place.inland) * lowland * (1 - place.lowlands) * (1 - place.riverlands) * (1 - place.plains);
        double sharp = ease(0.2, 0.5, hilly.at(x / 150 + 70, z / 150));
        double soft = lerp(sharp, 0.17, 0.02);
        place.hills += (15 + 6 * saddles.at(x / 190 + 50, z / 190)) * wall * ease(-soft, soft, shelves.at(x / 540 + 20, z / 540) + rough.at(x / 31, z / 31) * 0.012 + rough.at(x / 90, z / 90) * 0.03);
        double height = place.floor + place.rise + place.hills;

        double steep = ease(0.2, 0.75, place.range);
        // Looking a few blocks to the side makes cracks and ribs where it's steep, and does nothing where it's flat.
        double besideX = x + (rough.at(x / 13 + 50, z / 13) * 4.5 + rough.at(x / 6 + 90, z / 6) * 1.6) * steep;
        double besideZ = z + (rough.at(x / 13, z / 13 + 50) * 4.5 + rough.at(x / 6, z / 6 + 90) * 1.6) * steep;
        double crest = ridges.crests(besideX / 250, besideZ / 250, 4);
        height += (crest - 0.36) * place.rise * lerp(place.broad, 0.95, 0.4) * steep * (1 - 0.3 * place.giant) * lerp(place.mega, 1, 0.5);
        height += (gullies.crests(besideX / 115, besideZ / 115, 3) - 0.38) * lerp(place.broad, 32, 11) * steep;
        height += rough.layers(x / 26, z / 26, 2) * 5 * steep;

        // Natural shelves in the middle of some mountainsides.
        double above = height - place.floor - place.hills;
        double middle = ease(14, 26, above) * (1 - ease(0.62, 0.85, above / place.tallest));
        double some = ease(0.0, 0.3, shelves.at(x / 330, z / 330)) * middle * 0.85;
        if (some > 0) {
            double step = 14;
            double shifted = (height + shelves.at(x / 90, z / 90 + 50) * 9) / step;
            double whole = Math.floor(shifted);
            height += ((whole + ease(0.42, 0.95, shifted - whole)) - shifted) * step * some;
        }
        height = ledges(height, steep * (1 - place.broad) * 0.75, x, z);
        // Some mountains end in a wide open top instead of a peak.
        double top = place.floor + place.hills + place.tallest * (0.55 + 0.16 * saddles.at(x / 420 + 30, z / 420));
        if (height > top && place.broad > 0) {
            height = top + (height - top) * lerp(place.broad, 1, 0.1);
        }
        return height;
    }
}
