package com.rhyslos.terrain.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

import static com.rhyslos.terrain.plan.Noise.clamp;
import static com.rhyslos.terrain.plan.Noise.ease;
import static com.rhyslos.terrain.plan.Noise.lerp;

/**
 * The map of the whole world, worked out from the seed before any land exists.
 * Nothing in this package knows about Minecraft, so it can be drawn and tested without the game.
 */
public final class Plan {
    private final long seed;
    private final Shape shape;
    private final Land land;
    private final Rivers rivers;
    private final Noise edge;
    private final Halls halls;
    private final ConcurrentHashMap<Long, Tile> finished = new ConcurrentHashMap<>();
    private volatile Ways ways;
    private final ConcurrentHashMap<Long, Tile> tiles = new ConcurrentHashMap<>();
    /** The ones used last, which are found again without a search. Almost every question is about the same tile as the one before. */
    private static final int RECENT = 1024;
    private final AtomicReferenceArray<Tile> recentTiles = new AtomicReferenceArray<>(RECENT);
    private final AtomicReferenceArray<Tile> recentFinished = new AtomicReferenceArray<>(RECENT);

    private static int recent(int x, int z) {
        return (x >> 6 & 31) << 5 | z >> 6 & 31;
    }

    public Plan(long seed, Shape shape) {
        this.seed = seed;
        this.shape = shape;
        land = new Land(seed, shape);
        rivers = new Rivers(seed, shape, land);
        edge = new Noise(seed, 30);
        halls = new Halls(seed, land);
    }

    public Shape shape() {
        return shape;
    }

    public Tile tile(int x, int z) {
        Tile recent = recentTiles.getAcquire(recent(x, z));
        if (recent != null && recent.has(x, z)) {
            return recent;
        }
        Tile tile = search(x, z);
        recentTiles.setRelease(recent(x, z), tile);
        return tile;
    }

    private Tile search(int x, int z) {
        long key = (long) Math.floorDiv(x, Tile.SIZE) << 32 | Math.floorDiv(z, Tile.SIZE) & 0xffffffffL;
        Tile tile = tiles.get(key);
        if (tile == null) {
            // Two threads can end up making the same one. That's fine, since they're identical.
            tile = make(Math.floorDiv(x, Tile.SIZE) * Tile.SIZE, Math.floorDiv(z, Tile.SIZE) * Tile.SIZE);
            if (tiles.size() > 3000) {
                tiles.clear();
                rivers.forget();
                sites.clear();
                entrances.clear();
                halls.forget();
            }
            tiles.put(key, tile);
        }
        return tile;
    }

    public double height(int x, int z) {
        return tile(x, z).height[Tile.index(x, z)];
    }

    public int water(int x, int z) {
        return tile(x, z).water[Tile.index(x, z)];
    }

    public double above(int x, int z) {
        return tile(x, z).above[Tile.index(x, z)];
    }

    public double inland(int x, int z) {
        return tile(x, z).inland[Tile.index(x, z)];
    }

    public double swamp(int x, int z) {
        return tile(x, z).swamp[Tile.index(x, z)];
    }

    /** See {@link Land#coast}. */
    double coast(int x, int z) {
        return land.coast(x, z);
    }

    /** About how many blocks it is out to the nearest lake, and below zero in it. */
    public double lake(int x, int z) {
        return land.place(x, z).lake;
    }

    /** Whether there's sand here beside a lake. Other parts of the shore have grass all the way. */
    public boolean beach(int x, int z) {
        double out = lake(x, z);
        return out > 0 && out < 7 && water(x, z) == Tile.DRY && height(x, z) < Shape.SEA + 2.6 && out < 9 * edge.at(x / 70.0 + 30, z / 70.0) + 1.5;
    }

    // Caves

    /**
     * A way into the ground that you can walk down. The ground dips a little towards it.
     *
     * @param collapsed how wide the hole is where the roof of a cave has fallen in, or zero where it hasn't
     */
    record Entrance(double x, double z, double top, double turnX, double turnZ, double wide, double collapsed) {
        /** How far down from the land around it the ground goes. */
        double deep() {
            return collapsed > 0 ? 7 + collapsed * 0.5 : 4.5;
        }
    }

    private static final Entrance NO_ENTRANCE = new Entrance(0, 0, 0, 0, 0, 0, 0);
    /** At most one in every square this wide. */
    private static final int ENTRANCES = 270;
    private static final int TUNNEL = 46;
    private static final double COLLAPSED = 0.4;
    /** How far out the ground can follow an entrance down. */
    private static final int DIP = 36;
    /** Where the land is gentle, this much of the ground is kept whole above the caves. */
    private static final int ROOF = 12;
    private final ConcurrentHashMap<Long, Entrance> entrances = new ConcurrentHashMap<>();

    private Entrance entrance(int cellX, int cellZ) {
        return entrances.computeIfAbsent((long) cellX << 32 | cellZ & 0xffffffffL, key -> {
            if (edge.random(cellX * 7, cellZ + 900) > 0.85) {
                return NO_ENTRANCE;
            }
            int x = (int) ((cellX + 0.15 + 0.7 * edge.random(cellX * 7 + 1, cellZ + 900)) * ENTRANCES);
            int z = (int) ((cellZ + 0.15 + 0.7 * edge.random(cellX * 7 + 2, cellZ + 900)) * ENTRANCES);
            int top = groundQuick(x, z);
            // High enough to stay dry, and not where someone lives.
            if (top < Shape.SEA + 9 || Land.wide(land.place(x, z)) < 55 || Math.abs(groundQuick(x + 14, z) - top) > 9 || Math.abs(groundQuick(x, z + 14) - top) > 9) {
                return NO_ENTRANCE;
            }
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    Site site = site(Math.floorDiv(x, SPACING) + i, Math.floorDiv(z, SPACING) + j);
                    if (Math.hypot(site.x - x, site.z - z) < 110) {
                        return NO_ENTRANCE;
                    }
                }
            }
            double turn = edge.random(cellX * 7 + 3, cellZ + 900) * Math.PI * 2;
            // About one in every 1000 by 1000 blocks is a cave whose roof has fallen in.
            double collapsed = edge.random(cellX * 7 + 5, cellZ + 900) < COLLAPSED ? 12 + 8 * edge.random(cellX * 7 + 6, cellZ + 900) : 0;
            for (int side = 0; side < 8 && collapsed > 0; side++) {
                // On a hillside one of the walls would be far too high.
                collapsed = Math.abs(groundQuick(x + (int) (26 * Math.cos(side * Math.PI / 4)), z + (int) (26 * Math.sin(side * Math.PI / 4))) - top) > 6 ? 0 : collapsed;
            }
            return new Entrance(x, z, top, Math.cos(turn), Math.sin(turn), collapsed > 0 ? 4.6 : 2.4 + 1.3 * edge.random(cellX * 7 + 4, cellZ + 900), collapsed);
        });
    }

    /** The entrance to a cave that's closest, or null if there isn't one within reach. */
    private Entrance entranceNear(double x, double z, double reach) {
        int cellX = (int) Math.floor(x / ENTRANCES);
        int cellZ = (int) Math.floor(z / ENTRANCES);
        for (int i = cellX - 1; i <= cellX + 1; i++) {
            for (int j = cellZ - 1; j <= cellZ + 1; j++) {
                Entrance entrance = entrance(i, j);
                if (entrance != NO_ENTRANCE && Math.abs(entrance.x - x) < reach && Math.abs(entrance.z - z) < reach) {
                    return entrance;
                }
            }
        }
        return null;
    }

    /** Blocks to the nearest way down into a cave, up to 99. */
    public double entranceAt(int x, int z) {
        Entrance entrance = entranceNear(x, z, 40);
        return entrance == null ? 99 : Math.hypot(entrance.x - x, entrance.z - z);
    }

    /** The ground dips towards an entrance, with an uneven edge. */
    private double dip(double height, int x, int z) {
        Entrance entrance = entranceNear(x, z, DIP);
        if (entrance == null) {
            return height;
        }
        double out = Math.hypot(x - entrance.x, z - entrance.z) + edge.at(x / 6.0, z / 6.0) * 2.5;
        if (entrance.collapsed > 0) {
            // Steep on the far side, and a slope of loose stones that you can walk down where the cave goes in.
            double ahead = ((x - entrance.x) * entrance.turnX + (z - entrance.z) * entrance.turnZ) / Math.max(1, Math.hypot(x - entrance.x, z - entrance.z));
            double soft = entrance.collapsed * (0.45 + 0.35 * ease(-0.2, 0.9, ahead));
            return height - entrance.deep() * (1 - ease(entrance.collapsed - soft, entrance.collapsed + 3, out + edge.at(x / 13.0, z / 13.0 + 40) * 3));
        }
        return height - entrance.deep() * (1 - ease(3, 17, out));
    }

    /** The ways down whose tunnels come into this tile. */
    private Entrance[] entrances(Tile tile) {
        Entrance[] near = tile.entrances;
        if (near == null) {
            List<Entrance> found = new ArrayList<>();
            int reach = TUNNEL + 12;
            for (int i = Math.floorDiv(tile.startX - reach, ENTRANCES); i <= Math.floorDiv(tile.startX + Tile.SIZE + reach, ENTRANCES); i++) {
                for (int j = Math.floorDiv(tile.startZ - reach, ENTRANCES); j <= Math.floorDiv(tile.startZ + Tile.SIZE + reach, ENTRANCES); j++) {
                    Entrance entrance = entrance(i, j);
                    if (entrance != NO_ENTRANCE && entrance.x > tile.startX - reach && entrance.x < tile.startX + Tile.SIZE + reach && entrance.z > tile.startZ - reach && entrance.z < tile.startZ + Tile.SIZE + reach) {
                        found.add(entrance);
                    }
                }
            }
            near = found.toArray(new Entrance[0]);
            tile.entrances = near;
        }
        return near;
    }

    /** How far outside the tunnel down from an entrance this is, in blocks. Below zero is in it. */
    public double tunnel(Tile tile, int x, int y, int z) {
        double nearest = 99;
        for (Entrance entrance : entrances(tile)) {
            double start = entrance.top + 1.5 - entrance.deep();
            if (y > start + 6 || y < start - 41 || Math.abs(x - entrance.x) > TUNNEL + 12 || Math.abs(z - entrance.z) > TUNNEL + 12) {
                continue;
            }
            // It starts just below the bottom of the dip, and goes down about as steep as stairs.
            double along = clamp(((x - entrance.x) * entrance.turnX + (z - entrance.z) * entrance.turnZ + (start - y) * 0.7) / 1.49, -2, TUNNEL);
            double dy = (y - (start - along * 0.7)) * 0.95;
            if (Math.abs(dy) > 12) {
                continue;
            }
            double bend = edge.at(along / 17, entrance.x) * 5 * ease(4, 14, along);
            double dx = x - entrance.x - entrance.turnX * along + entrance.turnZ * bend;
            double dz = z - entrance.z - entrance.turnZ * along - entrance.turnX * bend;
            double out = Math.sqrt(dx * dx + dy * dy + dz * dz) - entrance.wide - 1.6 * along / TUNNEL;
            nearest = Math.min(nearest, out > 8 ? out : out - edge.at(x / 7.0 + y / 9.0, z / 7.0) * 0.8);
        }
        return nearest;
    }

    /** How far outside the nearest great hall this is, in about blocks. Below zero is in it. */
    public double hall(Tile tile, int x, int y, int z) {
        Halls.Hall[] near = halls.near(tile);
        return near.length == 0 ? 99 : halls.out(near, x, y, z);
    }

    /**
     * A hall where the dwarves have built, for whoever puts up their buildings.
     *
     * @param longest half of how long it is
     * @param wide    half of how wide it is
     * @param alongX  whether it's longest from west to east
     * @param city    or only a ruin
     */
    public record Dwarven(int x, int floor, int z, int longest, int wide, boolean alongX, boolean city) {
    }

    /** The dwarven halls that come near this place. */
    public List<Dwarven> dwarves(int x, int z) {
        List<Dwarven> found = new ArrayList<>();
        for (Halls.Hall hall : halls.near(tile(x, z))) {
            if (hall.dwarves() != Halls.Dwarves.NOTHING) {
                found.add(new Dwarven((int) Math.floor(hall.x()), (int) hall.floor(), (int) Math.floor(hall.z()), (int) hall.longest(), (int) hall.wide(), Math.abs(hall.turnX()) > 0.5, hall.dwarves() == Halls.Dwarves.CITY));
            }
        }
        return found;
    }

    /** The nearest dwarven city within this many squares, as x, y and z, or null. */
    public int[] nearestCity(int x, int z, int far) {
        int[] best = null;
        for (int dx = -far; dx <= far; dx++) {
            for (int dz = -far; dz <= far; dz++) {
                int[] found = halls.dwarvesIn(x + dx * Halls.APART, z + dz * Halls.APART, Halls.Dwarves.CITY);
                if (found != null && (best == null || Math.hypot(found[0] - x, found[2] - z) < Math.hypot(best[0] - x, best[2] - z))) {
                    best = found;
                }
            }
        }
        return best;
    }

    /** How much of a collapsed cave there is here: how far inside its edge this is, or below zero outside it. */
    public double collapsed(int x, int z) {
        Entrance entrance = entranceNear(x, z, DIP);
        return entrance == null || entrance.collapsed == 0 ? -99 : entrance.collapsed + 4 - Math.hypot(entrance.x - x, entrance.z - z);
    }

    /**
     * How many blocks down from the surface the ground has to stay whole here, so no cave may open in it. Every block asks, so the answer is remembered.
     *
     * @param tile the finished land, or the land without roads if they aren't ready
     */
    public int whole(Tile tile, int x, int z) {
        int i = Tile.index(x, z);
        int known = tile.whole[i];
        if (known == 0) {
            known = wholeBlocks(tile, x, z) + 1;
            tile.whole[i] = (byte) known;
        }
        return known - 1;
    }

    private int wholeBlocks(Tile tile, int x, int z) {
        double inland = inland(x, z);
        if (inland < 0) {
            // No holes in the sea floor near a beach.
            return inland > -0.12 ? ROOF + 2 : 0;
        }
        if (water(x, z) != Tile.DRY) {
            return ROOF + 2;
        }
        if (shore(x, z) <= 6 || isVillage(x, z) || tile.road != null && tile.road[Tile.index(x, z)] <= 6) {
            return 10;
        }
        double height = height(x, z);
        // A hillside keeps its roof too. Only in a real wall can a cave come out, through the side, and only here and there.
        double wall = Math.max(Math.abs(height(x + 2, z) - height(x - 2, z)), Math.abs(height(x, z + 2) - height(x, z - 2)));
        return wall > 9 && height - Math.max(lowest(x, z), Shape.SEA) > 13 && edge.at(x / 55.0 + 70, z / 55.0) > 0.12 ? 3 : ROOF;
    }

    /** For Minecraft's own guesses about underground water. Rivers don't count, or every cave near one would be flooded. */
    public double lowestForWater(int x, int z) {
        double lowest = lowest(x, z);
        return inland(x, z) > 0.02 ? Math.max(lowest, Shape.SEA + 5) + 2 : lowest - 8;
    }

    // Trees

    /** From 0 in a clearing to 1 where the forest is thick. */
    public double thick(int x, int z) {
        double many = 0.62 * edge.at(x / 185.0 + 11, z / 185.0) + 0.38 * edge.at(x / 66.0, z / 66.0 + 23);
        return ease(-0.3, -0.06, many) * lerp(ease(-0.25, 0.3, edge.at(x / 340.0 + 5, z / 340.0 + 90)), 0.42, 1);
    }

    /** From 0 out in the open to 1 in a small grove. */
    public double grove(int x, int z) {
        double many = 0.6 * edge.at(x / 120.0 + 200, z / 120.0) + 0.4 * edge.at(x / 47.0, z / 47.0 + 200);
        return ease(0.24, 0.42, many) * ease(-0.35, 0, edge.at(x / 420.0 + 30, z / 420.0));
    }

    /** How much this is the Lowlands, from 0 to 1. */
    public double lowlands(int x, int z) {
        return land.place(x, z).lowlands;
    }

    /** How much this is the Riverlands, from 0 to 1. */
    public double riverlands(int x, int z) {
        return land.place(x, z).riverlands;
    }

    /** How much this is wide open plains, from 0 to 1. */
    public double plains(int x, int z) {
        return land.place(x, z).plains;
    }

    /** How much of a deep trench in the sea this is, from 0 to 1. */
    public double trench(int x, int z) {
        return inland(x, z) > -0.2 ? 0 : land.place(x, z).trench;
    }

    /** Blocks out from the edge of the nearest reef trench, and below zero in it. 999 if there's none close by. */
    public double reef(int x, int z) {
        Trenches.Spot reef = inland(x, z) > -0.2 ? null : land.place(x, z).reef;
        return reef == null ? 999 : reef.out();
    }

    /** Whether something large can be built under the ground here without sticking out into a reef trench, a collapsed cave or a cavern in a mega mountain. */
    public boolean hasRoomBelow(int x, int z) {
        for (int i = 0; i < 9; i++) {
            int besideX = x + (i % 3 - 1) * 70;
            int besideZ = z + (i / 3 - 1) * 70;
            if (reefQuick(besideX, besideZ) < 50 || i % 2 == 0 && collapsed(besideX, besideZ) > -30) {
                return false;
            }
        }
        return true;
    }

    /** Whether the sea floor is even enough for an ocean monument, which is 58 blocks wide. */
    public boolean isLevelSeaFloor(int x, int z) {
        int low = 999;
        int high = -999;
        for (int i = 0; i < 25; i++) {
            int y = groundQuick(x + (i % 5 - 2) * 15, z + (i / 5 - 2) * 15);
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        return high - low < 20;
    }

    private double reefQuick(int x, int z) {
        Trenches.Spot reef = land.place(x, z).reef;
        return reef == null ? 999 : reef.out();
    }

    /** The middle of the reef trench in the same large square as this, as x and z, or null if it has none. */
    public int[] reefIn(int x, int z) {
        return land.reefIn(x, z);
    }

    /** What kind of sea floor there is here. Sand on land. */
    public Seas.Area sea(int x, int z) {
        Seas.Patch patch = land.place(x, z).sea;
        return patch == null ? Seas.Area.SAND : patch.area();
    }

    /** How much this is the deepest part of the sea, from 0 to 1. */
    public double abyss(int x, int z) {
        return land.place(x, z).abyss;
    }

    /** The middle of the mega mountain in the same large square as this, as x and z, or null if it has none. */
    public int[] megaMountain(int x, int z) {
        return land.megaIn(x, z);
    }

    /** How much this is a part of a mega mountain, from 0 outside it to 1. */
    public double mega(int x, int z) {
        return land.place(x, z).mega;
    }

    /** Whether this is so high up on a mega mountain that there's always snow, whatever the weather is further down. */
    boolean isSnowCap(int x, int z) {
        return groundQuick(x, z) + edge.at(x / 50.0, z / 50.0) * 14 > SNOW && land.place(x, z).mega > 0.5;
    }

    private static final int SNOW = 228;

    /** How high the mountains right around here are, above the lowlands. */
    public double mountainsNear(int x, int z) {
        return Math.max(Math.max(aboveQuick(x + 38, z), aboveQuick(x - 38, z)), Math.max(aboveQuick(x, z + 38), aboveQuick(x, z - 38)));
    }

    /** Whether houses can be here, so the ground should hold. */
    public boolean isVillage(int x, int z) {
        boolean[] village = tile(x, z).village;
        return village != null && village[Tile.index(x, z)];
    }

    /** Spruces grow this much higher up than other trees. */
    private static final double HARDY = 2;

    public double trees(int x, int z) {
        return trees(x, z, false);
    }

    /** How likely a tree that wanted to grow here gets to, from 0 to 1. Spruces are hardy. */
    public double trees(int x, int z, boolean hardy) {
        double above = above(x, z);
        double steep = Math.max(Math.abs(height(x + 2, z) - height(x - 2, z)), Math.abs(height(x, z + 2) - height(x, z - 2)));
        double line = shape.treeline() * (hardy ? HARDY : 1);
        return steep > (hardy ? 8 : 6) || road(x, z) < 4 ? 0 : 1 - Noise.ease(line * (hardy ? 0.7 : 0.45), line, above + edge.at(x / 40.0, z / 40.0) * 6);
    }

    /** Blocks from the bank and out to here in a large river. */
    double middle(int x, int z) {
        return -land.place(x, z).river;
    }

    public double shore(int x, int z) {
        return tile(x, z).shore[Tile.index(x, z)];
    }

    /** The highest solid block when the land is finished. */
    public int top(int x, int z) {
        return (int) Math.floor(finished(x, z).height[Tile.index(x, z)] + 0.5);
    }

    /** Blocks to the middle of the nearest road, up to 99. */
    public double road(int x, int z) {
        float[] road = finished(x, z).road;
        return road == null ? 99 : road[Tile.index(x, z)];
    }

    /** The highest solid block, before there are any roads. */
    public int ground(int x, int z) {
        return (int) Math.floor(height(x, z) + 0.5);
    }

    /** What one place is like without working out everything around it. */
    private record Quick(int x, int z, int ground, int water, double above, double swamp) {
    }

    /** How high up this is on its mountain, for trees and biomes. On a mega mountain everything goes further up. */
    private static double felt(Land.Place place, double height) {
        return (height - place.floor - place.hills) * lerp(place.mega, 1, 0.58);
    }

    private static final int QUICKS = 1 << 14;
    private final AtomicReferenceArray<Quick> recentQuicks = new AtomicReferenceArray<>(QUICKS);

    /** The same places are asked about again and again, by roads, villages and biomes. */
    private Quick quick(int x, int z) {
        int spot = (x * 73856093 ^ z * 19349663) >>> 7 & QUICKS - 1;
        Quick quick = recentQuicks.getAcquire(spot);
        if (quick == null || quick.x != x || quick.z != z) {
            Land.Place place = land.place(x, z);
            double height = land.height(place, x, z);
            quick = new Quick(x, z, (int) Math.round(height), place.inland < 0 || Land.wide(place) <= 0 ? Shape.SEA : Tile.DRY, felt(place, height), place.swamp);
            recentQuicks.setRelease(spot, quick);
        }
        return quick;
    }

    /** The height without rivers, for looking at a large area without working all of it out. */
    public int groundQuick(int x, int z) {
        return quick(x, z).ground;
    }

    /** The water in large rivers and the sea, or DRY, without working out everything around it. */
    public int waterQuick(int x, int z) {
        return quick(x, z).water;
    }

    /** How high this is above the lowlands, without rivers. */
    public double aboveQuick(int x, int z) {
        return quick(x, z).above;
    }

    double swampQuick(int x, int z) {
        return quick(x, z).swamp;
    }

    /** A place in the same tile where water falls at least this far, as x, y and z of the top, or null. */
    public int[] waterfall(int x, int z, int drop) {
        int startX = Math.floorDiv(x, Tile.SIZE) * Tile.SIZE;
        int startZ = Math.floorDiv(z, Tile.SIZE) * Tile.SIZE;
        for (int dx = 0; dx < Tile.SIZE; dx++) {
            for (int dz = 0; dz < Tile.SIZE; dz++) {
                int here = water(startX + dx, startZ + dz);
                if (here != Tile.DRY && (fallsFrom(startX + dx, startZ + dz, here) >= here + drop)) {
                    return new int[]{startX + dx, fallsFrom(startX + dx, startZ + dz, here), startZ + dz};
                }
            }
        }
        return null;
    }

    /** A spot where a village may be. The ground there is evened out a little, and it stays a hillside if it was one. */
    private record Site(int x, int z, double middle, int uneven) {
    }

    /** Blocks between villages and how much of that they can move around in, like in Minecraft's own villages.json. */
    private static final int SPACING = 34 * 16;
    private static final int ROOM = 26;
    /** Blocks between the highest and the lowest ground, where there can still be a village. */
    private static final int ROUGHEST = 38;
    private static final int FLAT = 50;
    private static final int FADE = 95;
    private final ConcurrentHashMap<Long, Site> sites = new ConcurrentHashMap<>();

    private Site site(int squareX, int squareZ) {
        long key = (long) squareX << 32 | squareZ & 0xffffffffL;
        Site site = sites.get(key);
        if (site == null) {
            Site best = harbour(squareX, squareZ);
            best = best != null ? best : gentlest(squareX, squareZ);
            double sum = 0;
            for (int dx = -40; dx <= 40; dx += 20) {
                for (int dz = -40; dz <= 40; dz += 20) {
                    sum += land.height(land.place(best.x + dx, best.z + dz), best.x + dx, best.z + dz);
                }
            }
            site = new Site(best.x, best.z, sum / 25, best.uneven);
            sites.put(key, site);
        }
        return site;
    }

    private Site gentlest(int squareX, int squareZ) {
        Random random = new Random(Noise.mix(seed ^ squareX * 0x632BE59BD9B4E019L ^ squareZ * 0xE220A8397B1DCDAFL));
        List<Site> spots = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            int x = squareX * SPACING + random.nextInt(ROOM) * 16 + 8;
            int z = squareZ * SPACING + random.nextInt(ROOM) * 16 + 8;
            spots.add(new Site(x, z, 0, uneven(x, z)));
        }
        spots.sort(Comparator.comparingInt(Site::uneven));
        // The gentlest ones are looked at once more, now with the rivers.
        Site best = null;
        int least = Integer.MAX_VALUE;
        for (Site spot : spots.subList(0, 9)) {
            if (best != null && spot.uneven >= least) {
                // It only gets worse from here, since rivers never make the land more even.
                break;
            }
            int rough = spot.uneven > ROUGHEST ? 999 : Math.max(spot.uneven, unevenByRivers(spot.x, spot.z)) + (int) (wet(spot.x, spot.z) * 130);
            // Rather down in the valleys than on top of a mountain.
            rough += rough < 999 ? Math.max(0, groundQuick(spot.x, spot.z) - 125) / 9 : 0;
            if (rough < least) {
                least = rough;
                best = new Site(spot.x, spot.z, 0, rough);
            }
        }
        return best;
    }

    /** How many of the villages that could lie by a calm coast do, from 0 to 1. By a lake they all do. */
    private static final double HARBOURS = 0.6;

    /** The gentlest spot with a good shore close by, or null. The land stays as it is, so most squares don't have one. */
    private Site harbour(int squareX, int squareZ) {
        Random random = new Random(Noise.mix(seed ^ squareX * 0x9E3779B97F4A7C15L ^ squareZ * 0x632BE59BD9B4E019L));
        boolean coast = edge.random(squareX, squareZ + 5000) < HARBOURS;
        List<Site> spots = new ArrayList<>();
        // Every second chunk both ways, since a lake is small and only a few spots are right.
        for (int i = 0; i < ROOM * ROOM / 4; i++) {
            int x = squareX * SPACING + (i % (ROOM / 2) * 2 + random.nextInt(2)) * 16 + 8;
            int z = squareZ * SPACING + (i / (ROOM / 2) * 2 + random.nextInt(2)) * 16 + 8;
            // Most spots are nowhere near the right distance from any water, and that's quick to see.
            Land.Place here = land.place(x, z);
            boolean lake = here.lake > 15 && here.lake < 160 && here.inland > 0.1;
            if (!lake && (!coast || here.inland < 0.015 || here.inland > 0.16)) {
                continue;
            }
            if (facesWater(x, z)) {
                // Lakes are rare, so a spot by one goes before the coast.
                spots.add(new Site(x, z, 0, uneven(x, z) - (here.inland > 0.14 ? 12 : 0)));
            }
        }
        spots.sort(Comparator.comparingInt(Site::uneven));
        Site best = null;
        int least = 30;
        for (Site spot : spots.subList(0, Math.min(5, spots.size()))) {
            if (best != null && spot.uneven >= least) {
                break;
            }
            int rough = spot.uneven > 24 ? 999 : Math.max(uneven(spot.x, spot.z), unevenByRivers(spot.x, spot.z)) + (int) (wet(spot.x, spot.z) * 40);
            if (rough < least) {
                least = rough;
                best = new Site(spot.x, spot.z, 0, rough);
            }
        }
        return best;
    }

    /** Whether there's a low shore with wide, deep water outside it at the right distance from here. Mods that build harbours look more closely. */
    private boolean facesWater(int x, int z) {
        if (groundQuick(x, z) < Shape.SEA + 1 || groundQuick(x, z) > Shape.SEA + 22) {
            return false;
        }
        for (int side = 0; side < 4; side++) {
            int outX = side == 0 ? 1 : side == 1 ? -1 : 0;
            int outZ = side == 2 ? 1 : side == 3 ? -1 : 0;
            int edge = 36;
            while (edge <= 70 && waterQuick(x + outX * edge, z + outZ * edge) == Tile.DRY) {
                edge += 4;
            }
            if (edge == 36 || edge > 70) {
                continue;
            }
            // The bottom of a lake isn't a part of the quick height, but it's deep this far from its shore.
            Land.Place deep = land.place(x + outX * (edge + 20), z + outZ * (edge + 20));
            boolean good = deep.inland >= 0 ? deep.lake < -14 : groundQuick(x + outX * (edge + 20), z + outZ * (edge + 20)) < Shape.SEA - 2;
            for (int along = -16; along <= 16 && good; along += 16) {
                good = groundQuick(x + outX * (edge - 9) - outZ * along, z + outZ * (edge - 9) + outX * along) < Shape.SEA + 5;
                for (int out = 12; out <= 34 && good; out += 11) {
                    good = waterQuick(x + outX * (edge + out) - outZ * along, z + outZ * (edge + out) + outX * along) != Tile.DRY;
                }
            }
            if (good) {
                return true;
            }
        }
        return false;
    }

    /** The middle of the gentlest spot for a village in this square of 34 by 34 chunks, as x and z. */
    public int[] village(int squareX, int squareZ) {
        Site site = site(squareX, squareZ);
        return new int[]{site.x, site.z};
    }

    /** Some places are too rough even after they're evened out. */
    public boolean allowsVillage(int x, int z) {
        int squareX = Math.floorDiv(x, SPACING);
        int squareZ = Math.floorDiv(z, SPACING);
        Site site = site(squareX, squareZ);
        return site.x == x && site.z == z && isAllowed(site, squareX, squareZ);
    }

    /** Blocks there has to be between two villages. */
    private static final int APART = 300;

    /** Of two villages that would be too close, only one is there. */
    private boolean isAllowed(Site site, int squareX, int squareZ) {
        if (site.uneven > ROUGHEST) {
            return false;
        }
        for (int x = squareX - 1; x <= squareX + 1; x++) {
            for (int z = squareZ - 1; z <= squareZ + 1; z++) {
                Site other = site(x, z);
                if (other.uneven <= ROUGHEST && Math.hypot(other.x - site.x, other.z - site.z) < APART
                        && (edge.random(x, z) > edge.random(squareX, squareZ))) {
                    return false;
                }
            }
        }
        return true;
    }

    private List<Site> sitesNear(int startX, int startZ) {
        List<Site> near = new ArrayList<>();
        for (int x = Math.floorDiv(startX - FADE, SPACING); x <= Math.floorDiv(startX + Tile.SIZE + FADE, SPACING); x++) {
            for (int z = Math.floorDiv(startZ - FADE, SPACING); z <= Math.floorDiv(startZ + Tile.SIZE + FADE, SPACING); z++) {
                Site site = site(x, z);
                if (isAllowed(site, x, z) && site.x > startX - FADE && site.x < startX + Tile.SIZE + FADE && site.z > startZ - FADE && site.z < startZ + Tile.SIZE + FADE) {
                    near.add(site);
                }
            }
        }
        return near;
    }

    private static double settle(List<Site> sites, double height, int x, int z) {
        for (Site site : sites) {
            double near = 1 - ease(FLAT, FADE, Math.hypot(x - site.x, z - site.z));
            // The rougher it was, the more it takes.
            height = lerp(near * ease(4, 30, site.uneven) * 0.72, height, site.middle);
        }
        return height;
    }

    private int unevenByRivers(int x, int z) {
        Rivers.Near near = rivers.near(x - 48, z - 48, x + 48, z + 48);
        Tile spot = new Tile(0, 0);
        double low = 9999;
        double high = -9999;
        for (int dx = -48; dx <= 48; dx += 12) {
            for (int dz = -48; dz <= 48; dz += 12) {
                Land.Place place = land.place(x + dx, z + dz);
                double y = wash(spot, 0, near, place, land.height(place, x + dx, z + dz), x + dx, z + dz);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return (int) (high - low);
    }

    /** How much of a village here would be in or right beside water, from 0 to 1. */
    private double wet(int x, int z) {
        Rivers.Near near = rivers.near(x - 64, z - 64, x + 64, z + 64);
        int wet = 0;
        for (int dx = -64; dx <= 64; dx += 16) {
            for (int dz = -64; dz <= 64; dz += 16) {
                Land.Place place = land.place(x + dx, z + dz);
                // A stream through a village is only nice, as long as it's small.
                boolean here = Land.wide(place) < (place.brook ? 1 : 3) || place.inland < 0;
                for (Rivers.Stretch river : near.rivers()) {
                    for (int p = 0; p < river.x.length && !here; p += 2) {
                        here = Math.hypot(river.x[p] - x - dx, river.z[p] - z - dz) < river.half[p] + 4;
                    }
                }
                wet += here ? 1 : 0;
            }
        }
        return wet / 81.0;
    }

    /** How uneven a village here would be, as the difference between the highest and the lowest ground. */
    public int uneven(int x, int z) {
        int low = 9999;
        int high = -9999;
        for (int dx = -48; dx <= 48; dx += 16) {
            for (int dz = -48; dz <= 48; dz += 16) {
                int y = groundQuick(x + dx, z + dz);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return low < Shape.SEA ? 999 : high - low;
    }

    /** The highest water right beside this water, which falls down here. */
    public int fallsFrom(int x, int z, int here) {
        int highest = here;
        highest = Math.max(highest, water(x + 1, z));
        highest = Math.max(highest, water(x - 1, z));
        highest = Math.max(highest, water(x, z + 1));
        return Math.max(highest, water(x, z - 1));
    }

    /** The lowest land near here. Minecraft uses this to tell caves from open sky, also beside cliffs. */
    public double lowest(int x, int z) {
        Tile tile = tile(x, z);
        int wide = Tile.SIZE / 4;
        int spot = ((z & Tile.SIZE - 1) >> 2) * wide + ((x & Tile.SIZE - 1) >> 2);
        float least = tile.lowest[spot];
        if (least == 0) {
            least = 9999;
            for (int dx = -24; dx <= 24; dx += 8) {
                for (int dz = -24; dz <= 24; dz += 8) {
                    least = Math.min(least, (float) height((x & -4) + dx, (z & -4) + dz));
                }
            }
            // Zero means that nobody has asked yet.
            tile.lowest[spot] = least == 0 ? 0.001F : least;
        }
        return least;
    }

    /** The land with roads cut into it. This is what Minecraft builds. */
    public Tile finished(int x, int z) {
        Tile recent = recentFinished.getAcquire(recent(x, z));
        if (recent != null && recent.has(x, z)) {
            return recent;
        }
        boolean settled = isSettled();
        Tile tile = searchFinished(x, z);
        if (settled) {
            recentFinished.setRelease(recent(x, z), tile);
        }
        return tile;
    }

    private Tile searchFinished(int x, int z) {
        Ways now = ways;
        if (now == null) {
            return tile(x, z);
        }
        int startX = Math.floorDiv(x, Tile.SIZE) * Tile.SIZE;
        int startZ = Math.floorDiv(z, Tile.SIZE) * Tile.SIZE;
        long key = (long) startX << 32 | startZ & 0xffffffffL;
        Tile tile = finished.get(key);
        if (tile == null) {
            if (!now.isReady()) {
                return tile(x, z);
            }
            List<Way> near = now.near(startX - Cutter.REACH, startZ - Cutter.REACH, startX + Tile.SIZE + Cutter.REACH, startZ + Tile.SIZE + Cutter.REACH);
            tile = near.isEmpty() ? tile(x, z) : Cutter.cut(this, near, startX, startZ);
            if (finished.size() > 3000) {
                finished.clear();
            }
            finished.put(key, tile);
        }
        return tile;
    }

    /** Whether the finished land can be trusted to stay the same. */
    public boolean isSettled() {
        return ways == null || ways.isReady();
    }

    /** Who makes the roads, or null. Has to be set before any land is made. */
    public void setWays(Ways maker) {
        for (int i = 0; i < RECENT; i++) {
            recentFinished.set(i, null);
        }
        ways = maker;
    }

    private Tile make(int startX, int startZ) {
        Tile tile = new Tile(startX, startZ);
        Arrays.fill(tile.water, Tile.DRY);
        Rivers.Near near = rivers.near(startX, startZ, startX + Tile.SIZE, startZ + Tile.SIZE);
        List<Site> sites = sitesNear(startX, startZ);
        Land.Windings windings = new Land.Windings(startX, startZ);
        // Most tiles have no way down into a cave, and then nobody has to look for one in every column.
        boolean dips = Arrays.stream(entrances(tile)).anyMatch(entrance -> entrance.x > startX - DIP && entrance.x < startX + Tile.SIZE + DIP && entrance.z > startZ - DIP && entrance.z < startZ + Tile.SIZE + DIP);
        for (int dz = 0; dz < Tile.SIZE; dz++) {
            for (int dx = 0; dx < Tile.SIZE; dx++) {
                int x = startX + dx;
                int z = startZ + dz;
                int i = Tile.index(x, z);
                Land.Place place = land.place(x, z, windings);
                double height = land.height(place, x, z);
                // The sea floor stays as it is.
                height = place.inland < 0 ? height : lerp(ease(0, 0.03, place.inland), height, settle(sites, height, x, z));
                tile.inland[i] = (float) place.inland;
                for (Site site : sites) {
                    if (Math.hypot(x - site.x, z - site.z) < FLAT) {
                        tile.village = tile.village == null ? new boolean[Tile.SIZE * Tile.SIZE] : tile.village;
                        tile.village[i] = true;
                    }
                }
                tile.swamp[i] = (float) place.swamp;
                height = wash(tile, i, near, place, dips && place.inland > 0.05 ? dip(height, x, z) : height, x, z);
                tile.height[i] = (float) height;
                tile.above[i] = (float) felt(place, height);
            }
        }
        lip(tile, near, startX, startZ);
        return tile;
    }

    /** Right beside the top of a waterfall the ground has to hold the water in. Everywhere else it already does. */
    private void lip(Tile tile, Rivers.Near near, int startX, int startZ) {
        Tile beside = new Tile(0, 0);
        for (int dz = 0; dz < Tile.SIZE; dz++) {
            for (int dx = 0; dx < Tile.SIZE; dx++) {
                int i = Tile.index(startX + dx, startZ + dz);
                if (tile.water[i] != Tile.DRY || tile.shore[i] > 5) {
                    continue;
                }
                int highest = Shape.SEA;
                for (int side = 0; side < 4; side++) {
                    int x = dx + (side == 0 ? 1 : side == 1 ? -1 : 0);
                    int z = dz + (side == 2 ? 1 : side == 3 ? -1 : 0);
                    if (x >= 0 && z >= 0 && x < Tile.SIZE && z < Tile.SIZE) {
                        highest = Math.max(highest, tile.water[Tile.index(startX + x, startZ + z)]);
                    } else {
                        // Just outside this tile, so that one place is worked out by itself.
                        beside.water[0] = Tile.DRY;
                        Land.Place place = land.place(startX + x, startZ + z);
                        wash(beside, 0, near, place, land.height(place, startX + x, startZ + z), startX + x, startZ + z);
                        highest = Math.max(highest, beside.water[0]);
                    }
                }
                if (highest > Shape.SEA && tile.height[i] < highest) {
                    tile.height[i] = highest + 0.3f;
                }
            }
        }
    }

    /** Cuts rivers and lakes into the land, and shapes the land around them so it meets the water. */
    private double wash(Tile tile, int i, Rivers.Near near, Land.Place place, double dry, int x, int z) {
        double uneven = edge.layers(x / 17.0, z / 17.0, 2) * 2.2;
        double strongest = 0;
        double weights = 0;
        double levels = 0;
        double closest = 99;
        int level = 0;
        double inside = 0;
        for (Rivers.Stretch river : near.rivers()) {
            if (x < river.minX - river.valley - 14 || x > river.maxX + river.valley + 14 || z < river.minZ - river.valley - 14 || z > river.maxZ + river.valley + 14) {
                continue;
            }
            double best = 1e18;
            int point = 0;
            for (int p = 0; p < river.x.length; p++) {
                double ox = river.x[p] - x;
                double oz = river.z[p] - z;
                double distance = ox * ox + oz * oz;
                if (distance < best) {
                    best = distance;
                    point = p;
                }
            }
            // The points are a few blocks apart, so it's the line between them that counts. Narrow streams would have dry gaps otherwise.
            double away = Math.min(Math.sqrt(best), Math.min(river.toLine(point - 1, x, z), river.toLine(point, x, z)));
            double out = away - river.half[point] - uneven * clamp((river.half[point] - 1) * 0.3, 0.1, 0.45);
            double weight = 1 - ease(0, river.valley, out);
            if (weight > 0) {
                weights += weight * weight * weight;
                // Right by a waterfall the ground drops with it, and further away it slopes down instead of being a long wall.
                levels += weight * weight * weight * lerp(ease(2, 20, out), river.smooth[point], river.sloping[point]);
                strongest += Math.pow(weight, 4);
            }
            if (out < closest || out <= 0 && river.level[point] < level) {
                if (out <= 0 && closest <= 0 && river.level[point] >= level) {
                    continue;
                }
                closest = out;
                level = river.level[point];
                inside = river.half[point];
            }
        }
        // The large rivers. Their valleys are already there.
        double wide = place.inland < 0 ? 99 : place.river - uneven * 0.3;
        if (wide <= 0) {
            tile.shore[i] = 0;
            tile.water[i] = (short) Shape.SEA;
            // Close to the sea it's shallow at the edges, like the beach beside it.
            double bed = place.inland < 0.03 ? Math.max(Land.riverBed(place, wide), Shape.SEA - 1.5 + wide * 0.4) : Land.riverBed(place, wide);
            return Math.min(bed, place.lake <= 0 ? Land.lakeBed(place) : 999);
        }
        // The shore of a lake is as it is, since it already has enough bays.
        if (place.inland >= 0 && place.lake <= 0) {
            tile.shore[i] = 0;
            tile.water[i] = (short) Shape.SEA;
            return Land.lakeBed(place);
        }
        wide = Math.min(wide, place.inland < 0 ? 99 : place.lake);
        tile.shore[i] = (float) clamp(Math.min(closest, wide), 0, 99);
        if (closest <= 0) {
            double bed = level - 1 - Math.min(Math.min(1.2 + inside * 0.35, 9), -closest * 0.55);
            // Where a river reaches the sea, the sea floor goes on down.
            if (place.inland < 0) {
                return Math.min(dry, level == Shape.SEA ? bed : dry);
            }
            tile.water[i] = (short) level;
            return bed;
        }
        // Close to the strongest of them, but without a sharp edge on the ridge between two rivers.
        strongest = Math.min(1, Math.pow(strongest, 0.25));
        // Rivers don't shape the sea floor.
        strongest *= ease(0, 0.015, place.inland);
        if (strongest > 0) {
            double bank = levels / weights + 0.1 + Math.min(closest, 9) * 0.21;
            double height = lerp(strongest, dry, bank);
            // The ground right beside water is never lower than the water.
            if (closest < 7) {
                height = Math.max(height, level);
            }
            return wide < 4 ? Math.max(height, Shape.SEA) : height;
        }
        return wide < 4 ? Math.max(dry, Shape.SEA) : dry;
    }
}
