package com.rhyslos.terrain.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static com.rhyslos.terrain.plan.Noise.clamp;
import static com.rhyslos.terrain.plan.Noise.ease;

/** The great halls of the Deeps, far below everything else, and the caverns inside mega mountains. */
final class Halls {
    /**
     * One hall, and the passage that leads out of it.
     *
     * @param x       the middle
     * @param floor   how high up its floor is
     * @param tall    blocks from the floor to the highest part of the roof
     * @param longest half of how long it is
     * @param wide    half of how wide it is
     * @param turnX   which way it's longest
     * @param goX     which way the passage goes
     * @param far     how long the passage is
     * @param climb   how much the passage rises for each block
     * @param dwarves what the dwarves built here, long ago
     */
    record Hall(double x, double z, double floor, double tall, double longest, double wide, double turnX, double turnZ, double goX, double goZ, double far, double climb, Dwarves dwarves) {
        private double reach() {
            return Math.max(longest * 1.3, far + 8);
        }

        private boolean isNear(double minX, double minZ, double maxX, double maxZ) {
            double reach = reach();
            return x > minX - reach && x < maxX + reach && z > minZ - reach && z < maxZ + reach;
        }

        double top() {
            return floor + tall + 8 + Math.max(0, far * climb);
        }
    }

    /** What's left of the dwarves in a hall. */
    enum Dwarves {
        NOTHING, RUIN, CITY
    }

    static final Hall[] NONE = {};
    /** At most one in every square this wide. */
    static final int APART = 420;
    private static final int REACH = 230;
    private final Noise noise;
    private final Land land;
    private final ConcurrentHashMap<Long, Hall[]> deep = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Hall[]> high = new ConcurrentHashMap<>();

    Halls(long seed, Land land) {
        noise = new Noise(seed, 43);
        this.land = land;
    }

    void forget() {
        deep.clear();
        high.clear();
    }

    private Hall[] deepIn(int cellX, int cellZ) {
        return deep.computeIfAbsent((long) cellX << 32 | cellZ & 0xffffffffL, key -> {
            int row = cellX * 13;
            if (noise.random(row, cellZ) > 0.72) {
                return NONE;
            }
            double x = (cellX + 0.2 + 0.6 * noise.random(row + 1, cellZ)) * APART;
            double z = (cellZ + 0.2 + 0.6 * noise.random(row + 2, cellZ)) * APART;
            // Not under the deep sea, since the trenches go down there.
            if (land.place(x, z).inland < -0.15) {
                return NONE;
            }
            // Most are 20 to 35 tall, and a few are a good deal taller.
            double tall = noise.random(row + 3, cellZ) > 0.93 ? 42 : 20 + 15 * noise.random(row + 4, cellZ);
            double turn = noise.random(row + 5, cellZ) * Math.PI;
            double go = noise.random(row + 6, cellZ) * Math.PI * 2;
            double floor = -122 + 14 * noise.random(row + 7, cellZ);
            double longest = 42 + 42 * noise.random(row + 8, cellZ);
            double wide = 27 + 22 * noise.random(row + 9, cellZ);
            double luck = noise.random(row + 10, cellZ);
            Dwarves dwarves = luck < 0.16 ? Dwarves.CITY : luck < 0.42 ? Dwarves.RUIN : Dwarves.NOTHING;
            if (dwarves != Dwarves.NOTHING) {
                // They built straight, above the lava, and chose the largest halls for their cities.
                turn = turn < Math.PI / 2 ? 0 : Math.PI / 2;
                floor = Math.max(floor, -115);
                if (dwarves == Dwarves.CITY) {
                    longest = Math.max(longest, 78);
                    wide = Math.max(wide, 44);
                    tall = Math.max(tall, 33);
                }
            }
            // The passage goes up to where Minecraft's own caves are.
            return new Hall[]{new Hall(x, z, Math.rint(floor), tall, longest, wide, Math.rint(Math.cos(turn) * 1e6) / 1e6, Math.rint(Math.sin(turn) * 1e6) / 1e6, Math.cos(go), Math.sin(go), (-46 - floor) / 0.5, 0.5, dwarves)};
        });
    }

    /** The caverns in the mega mountain that stands in the same large square as this. Each has a way out through the mountainside. */
    private Hall[] highIn(double x, double z) {
        int[] middle = land.megaIn(x, z);
        if (middle == null) {
            return NONE;
        }
        return high.computeIfAbsent((long) middle[0] << 32 | middle[1] & 0xffffffffL, key -> {
            List<Hall> found = new ArrayList<>();
            for (int i = 0; i < 24 && found.size() < 6; i++) {
                double turn = noise.random(middle[0] + i * 11, middle[1]) * Math.PI * 2;
                double out = 60 + 260 * noise.random(middle[0] + i * 11 + 1, middle[1]);
                double hallX = middle[0] + Math.cos(turn) * out;
                double hallZ = middle[1] + Math.sin(turn) * out;
                double floor = 88 + 75 * noise.random(middle[0] + i * 11 + 2, middle[1]);
                double tall = 16 + 14 * noise.random(middle[0] + i * 11 + 3, middle[1]);
                double longest = 24 + 20 * noise.random(middle[0] + i * 11 + 4, middle[1]);
                double lowest = 999;
                for (int side = 0; side < 8; side++) {
                    lowest = Math.min(lowest, height(hallX + Math.cos(side * Math.PI / 4) * longest * 1.2, hallZ + Math.sin(side * Math.PI / 4) * longest * 1.2));
                }
                if (lowest < floor + tall + 22 || found.stream().anyMatch(other -> Math.hypot(other.x - hallX, other.z - hallZ) < other.longest + longest + 14)) {
                    continue;
                }
                // Straight out, away from the middle, until it's in the open.
                double far = longest;
                while (far < 222 && height(hallX + Math.cos(turn) * far, hallZ + Math.sin(turn) * far) > floor) {
                    far += 4;
                }
                double lie = noise.random(middle[0] + i * 11 + 5, middle[1]) * Math.PI;
                found.add(new Hall(hallX, hallZ, floor, tall, longest, longest * 0.66, Math.cos(lie), Math.sin(lie), Math.cos(turn), Math.sin(turn), Math.min(222, far + 4), 0, Dwarves.NOTHING));
            }
            return found.toArray(NONE);
        });
    }

    private double height(double x, double z) {
        return land.height(land.place(x, z), x, z);
    }

    /** The middle of the hall in the square this is in, if the dwarves built there. */
    int[] dwarvesIn(int x, int z, Dwarves wanted) {
        Hall[] found = deepIn(Math.floorDiv(x, APART), Math.floorDiv(z, APART));
        return found.length == 0 || found[0].dwarves != wanted ? null : new int[]{(int) found[0].x, (int) found[0].floor, (int) found[0].z};
    }

    /** Every hall that comes into this tile. */
    Hall[] near(Tile tile) {
        Hall[] near = tile.halls;
        if (near == null) {
            List<Hall> found = new ArrayList<>();
            int endX = tile.startX + Tile.SIZE;
            int endZ = tile.startZ + Tile.SIZE;
            for (int i = Math.floorDiv(tile.startX - REACH, APART); i <= Math.floorDiv(endX + REACH, APART); i++) {
                for (int j = Math.floorDiv(tile.startZ - REACH, APART); j <= Math.floorDiv(endZ + REACH, APART); j++) {
                    for (Hall hall : deepIn(i, j)) {
                        if (hall.isNear(tile.startX, tile.startZ, endX, endZ)) {
                            found.add(hall);
                        }
                    }
                }
            }
            for (Hall hall : highIn(tile.startX + 32, tile.startZ + 32)) {
                if (hall.isNear(tile.startX, tile.startZ, endX, endZ)) {
                    found.add(hall);
                }
            }
            near = found.toArray(NONE);
            tile.halls = near;
        }
        return near;
    }

    /** How far outside the nearest hall this is, in about blocks. Below zero is in it. */
    double out(Hall[] halls, int x, int y, int z) {
        double nearest = 99;
        for (Hall hall : halls) {
            if (y < hall.floor - 6 || y > hall.top()) {
                continue;
            }
            nearest = Math.min(nearest, Math.min(room(hall, x, y, z), passage(hall, x, y, z)));
        }
        return nearest;
    }

    private double room(Hall hall, int x, int y, int z) {
        double dx = x - hall.x;
        double dz = z - hall.z;
        double reach = hall.longest * 1.3;
        if (dx * dx + dz * dz > reach * reach || y > hall.floor + hall.tall + 7) {
            return 99;
        }
        double out = Math.hypot((dx * hall.turnX + dz * hall.turnZ) / hall.longest, (dz * hall.turnX - dx * hall.turnZ) / hall.wide);
        out += 0.2 * noise.at(x / 27.0, z / 27.0) + 0.07 * noise.at(x / 9.0, z / 9.0);
        if (out > 1.15) {
            return 99;
        }
        // The floor is nearly level in the middle, and rises towards the walls.
        boolean built = hall.dwarves != Dwarves.NOTHING;
        double floor = hall.floor + (built ? 0.6 : 2.6) * noise.at(x / 21.0 + 50, z / 21.0) + 7 * ease(built ? 0.8 : 0.62, 1, out);
        double roof = hall.floor + hall.tall * Math.sqrt(Math.max(0, 1 - out * out * out)) + 3.4 * noise.at(x / 13.0, z / 13.0 + 50);
        double from = Math.max(floor - y, y - roof);
        // Where the dwarves have been, all the pillars are their own.
        return from > 3 || built ? from : Math.max(from, -pillar(hall, x, y, z, out));
    }

    /** Blocks between two pillars. */
    private static final int PILLARS = 19;

    /** How far it is to the nearest pillar. They're thickest where they meet the floor and the roof. */
    private double pillar(Hall hall, int x, int y, int z, double out) {
        double nearest = 99;
        int cellX = Math.floorDiv(x, PILLARS);
        int cellZ = Math.floorDiv(z, PILLARS);
        double up = clamp((y - hall.floor) / hall.tall, 0, 1) * 2 - 1;
        for (int i = cellX - 1; i <= cellX + 1; i++) {
            for (int j = cellZ - 1; j <= cellZ + 1; j++) {
                if (noise.random(i * 3, j + 7000) > 0.42) {
                    continue;
                }
                double dx = x - (i + 0.15 + 0.7 * noise.random(i * 3 + 1, j + 7000)) * PILLARS;
                double dz = z - (j + 0.15 + 0.7 * noise.random(i * 3 + 2, j + 7000)) * PILLARS;
                nearest = Math.min(nearest, Math.hypot(dx, dz) - 1.7 - 2.8 * up * up);
            }
        }
        // None right by the walls, where they'd only be in the way.
        return out > 0.9 ? 99 : nearest;
    }

    private double passage(Hall hall, int x, int y, int z) {
        double dx = x - hall.x;
        double dz = z - hall.z;
        double along = clamp(dx * hall.goX + dz * hall.goZ, 0, hall.far);
        double level = hall.floor + 3 + along * hall.climb;
        double dy = y - level;
        if (Math.abs(dy) > 9) {
            return 99;
        }
        double bend = 7 * noise.at(along / 24, hall.x) * ease(0, 20, hall.far - along);
        double side = (dz - hall.goZ * along) * hall.goX - (dx - hall.goX * along) * hall.goZ - bend;
        double past = (dx - hall.goX * along) * hall.goX + (dz - hall.goZ * along) * hall.goZ;
        double out = Math.sqrt(side * side + past * past + dy * dy * 0.9) - 3.4;
        return out > 6 ? out : out - noise.at(x / 7.0 + y / 9.0, z / 7.0) * 0.9;
    }
}
