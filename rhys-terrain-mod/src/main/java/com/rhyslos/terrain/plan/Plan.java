package com.rhyslos.terrain.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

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
    private final ConcurrentHashMap<Long, Tile> finished = new ConcurrentHashMap<>();
    private volatile Ways ways;
    private final ConcurrentHashMap<Long, Tile> tiles = new ConcurrentHashMap<>();

    public Plan(long seed, Shape shape) {
        this.seed = seed;
        this.shape = shape;
        land = new Land(seed, shape);
        rivers = new Rivers(seed, shape, land);
        edge = new Noise(seed, 30);
    }

    public Shape shape() {
        return shape;
    }

    public Tile tile(int x, int z) {
        long key = (long) Math.floorDiv(x, Tile.SIZE) << 32 | Math.floorDiv(z, Tile.SIZE) & 0xffffffffL;
        Tile tile = tiles.get(key);
        if (tile == null) {
            // Two threads can end up making the same one. That's fine, since they're identical.
            tile = make(Math.floorDiv(x, Tile.SIZE) * Tile.SIZE, Math.floorDiv(z, Tile.SIZE) * Tile.SIZE);
            if (tiles.size() > 3000) {
                tiles.clear();
                rivers.forget();
                sites.clear();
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
    private static final double HARDY = 1.75;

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

    /** The height without rivers, for looking at a large area without working all of it out. */
    public int groundQuick(int x, int z) {
        return (int) Math.round(land.height(land.place(x, z), x, z));
    }

    /** The water in large rivers and the sea, or DRY, without working out everything around it. */
    public int waterQuick(int x, int z) {
        Land.Place place = land.place(x, z);
        return place.inland < 0 || Land.wide(place) <= 0 ? Shape.SEA : Tile.DRY;
    }

    /** How high this is above the lowlands, without rivers. */
    public double aboveQuick(int x, int z) {
        Land.Place place = land.place(x, z);
        return land.height(place, x, z) - place.floor - place.hills;
    }

    double swampQuick(int x, int z) {
        return land.place(x, z).swamp;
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
                int rough = spot.uneven > ROUGHEST ? 999 : Math.max(spot.uneven, unevenByRivers(spot.x, spot.z)) + (int) (wet(spot.x, spot.z) * 130);
                // Rather down in the valleys than on top of a mountain.
                rough += rough < 999 ? Math.max(0, groundQuick(spot.x, spot.z) - 125) / 9 : 0;
                if (rough < least || best == null) {
                    least = rough;
                    best = new Site(spot.x, spot.z, 0, rough);
                }
            }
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
        Tile spot = new Tile();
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
                boolean here = Land.wide(place) < 3 || place.inland < 0;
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
        float[] lowest = tile.lowest;
        int wide = Tile.SIZE / 4;
        if (lowest == null) {
            int startX = Math.floorDiv(x, Tile.SIZE) * Tile.SIZE;
            int startZ = Math.floorDiv(z, Tile.SIZE) * Tile.SIZE;
            lowest = new float[wide * wide];
            for (int i = 0; i < lowest.length; i++) {
                float least = 9999;
                for (int dx = -24; dx <= 24; dx += 8) {
                    for (int dz = -24; dz <= 24; dz += 8) {
                        least = Math.min(least, (float) height(startX + i % wide * 4 + dx, startZ + i / wide * 4 + dz));
                    }
                }
                lowest[i] = least;
            }
            tile.lowest = lowest;
        }
        return lowest[((z & Tile.SIZE - 1) >> 2) * wide + ((x & Tile.SIZE - 1) >> 2)];
    }

    /** The land with roads cut into it. This is what Minecraft builds. */
    public Tile finished(int x, int z) {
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
        ways = maker;
    }

    private Tile make(int startX, int startZ) {
        Tile tile = new Tile();
        Arrays.fill(tile.water, Tile.DRY);
        Rivers.Near near = rivers.near(startX, startZ, startX + Tile.SIZE, startZ + Tile.SIZE);
        List<Site> sites = sitesNear(startX, startZ);
        for (int dz = 0; dz < Tile.SIZE; dz++) {
            for (int dx = 0; dx < Tile.SIZE; dx++) {
                int x = startX + dx;
                int z = startZ + dz;
                int i = Tile.index(x, z);
                Land.Place place = land.place(x, z);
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
                height = wash(tile, i, near, place, height, x, z);
                tile.height[i] = (float) height;
                tile.above[i] = (float) (height - place.floor - place.hills);
            }
        }
        lip(tile, near, startX, startZ);
        return tile;
    }

    /** Right beside the top of a waterfall the ground has to hold the water in. Everywhere else it already does. */
    private void lip(Tile tile, Rivers.Near near, int startX, int startZ) {
        Tile beside = new Tile();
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
            return Math.min(Land.riverBed(place, wide), place.lake <= 0 ? Land.lakeBed(place) : 999);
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
