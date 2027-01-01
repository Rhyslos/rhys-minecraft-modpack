package com.rhyslos.terrain.plan;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tells Minecraft what kind of land the plan has made, in the three numbers it picks biomes by.
 * Warmth and rain are still Minecraft's own, so biomes stay as big as they've always been.
 */
public final class Climate {
    /** Blocks on each side of a square that has the same kind of land all over. */
    private static final int CELL = 16;
    private static final int TILE = 16;
    /** Patches with fewer squares than this become a part of what's around them. 16 is 64 by 64 blocks. */
    static final int SMALLEST = 16;
    private static final int WINDOW = TILE + SMALLEST * 2;

    private static final int LOW = 0;
    private static final int FOOTHILLS = 1;
    private static final int HIGH = 2;
    private static final int PEAKS = 4;
    private static final int SWAMP = 5;
    /** Added for the other version of a biome, like a flower forest instead of a forest. */
    private static final int OTHER = 8;

    private final Plan plan;
    private final Noise variant;
    private final Noise edge;
    private final Noise bend;
    private final Map<Long, byte[]> zones = new ConcurrentHashMap<>();

    public Climate(Plan plan, long seed) {
        this.plan = plan;
        variant = new Noise(seed, 40);
        edge = new Noise(seed, 41);
        bend = new Noise(seed, 42);
    }

    /** From deep sea to far inland. */
    public double continents(int x, int z) {
        double inland = plan.inland(x, z);
        if (inland < -0.17) {
            return -0.6;
        }
        if (isBeach(x, z)) {
            return -0.15;
        }
        if (inland < 0) {
            return -0.32;
        }
        return inland < 0.16 ? -0.04 : inland < 0.75 ? 0.15 : 0.5;
    }

    /** Low in the mountains, and high where it's flat. */
    public double erosion(int x, int z) {
        if (isRiver(x, z)) {
            return 0.2;
        }
        return switch (zone(x, z) % OTHER) {
            case SWAMP -> 0.75;
            case PEAKS -> -0.9;
            case HIGH -> -0.55;
            case FOOTHILLS -> -0.3;
            default -> 0.15;
        };
    }

    /** Close to zero in rivers, and far from it on peaks. Which side of zero it's on picks between two versions of a biome. */
    public double ridges(int x, int z) {
        if (isRiver(x, z)) {
            return 0;
        }
        int zone = zone(x, z);
        double far = isBeach(x, z) ? 0.15 : switch (zone % OTHER) {
            case PEAKS -> 0.66;
            case FOOTHILLS -> 0.48;
            default -> 0.33;
        };
        return zone >= OTHER ? -far : far;
    }

    /** Biomes are only looked up every fourth block, so the nearest bank counts too. Otherwise narrow streams would be missed. */
    private boolean isRiver(int x, int z) {
        return plan.inland(x, z) >= 0 && (plan.water(x, z) != Tile.DRY || plan.shore(x, z) < 2.5);
    }

    /** Sand all the way from the water and up to where the land starts to rise. */
    private boolean isBeach(int x, int z) {
        double inland = plan.inland(x, z);
        if (inland >= 0) {
            return inland < 0.09 && plan.height(x, z) < 65.6;
        }
        // Minecraft lets borders between biomes wander a few blocks. The beach goes a bit out into the water, so it's never grass that meets the sea.
        if (inland > -0.05) {
            for (int dx = -7; dx <= 7; dx += 7) {
                for (int dz = -7; dz <= 7; dz += 7) {
                    if (plan.inland(x + dx, z + dz) >= 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private int zone(int x, int z) {
        // Winding borders, so nobody sees the squares.
        int bentX = x + (int) Math.round(bend.at(x / 34.0, z / 34.0) * 11);
        int bentZ = z + (int) Math.round(bend.at(x / 34.0 + 90, z / 34.0) * 11);
        int cellX = Math.floorDiv(bentX, CELL);
        int cellZ = Math.floorDiv(bentZ, CELL);
        long key = (long) Math.floorDiv(cellX, TILE) << 32 | Math.floorDiv(cellZ, TILE) & 0xffffffffL;
        byte[] tile = zones.get(key);
        if (tile == null) {
            tile = tidy(Math.floorDiv(cellX, TILE) * TILE, Math.floorDiv(cellZ, TILE) * TILE);
            if (zones.size() > 4000) {
                zones.clear();
            }
            zones.put(key, tile);
        }
        return tile[Math.floorMod(cellZ, TILE) * TILE + Math.floorMod(cellX, TILE)];
    }

    /** What one square would be by itself. */
    private byte raw(int cellX, int cellZ) {
        int x = cellX * CELL + CELL / 2;
        int z = cellZ * CELL + CELL / 2;
        double above = (plan.aboveQuick(x, z) * 2 + plan.aboveQuick(x + 20, z) + plan.aboveQuick(x - 20, z) + plan.aboveQuick(x, z + 20) + plan.aboveQuick(x, z - 20)) / 6
                + edge.at(x / 60.0, z / 60.0) * 6;
        int kind = plan.swampQuick(x, z) > 0.5 ? SWAMP : above > 100 ? PEAKS : above > 64 ? HIGH : above > 20 ? FOOTHILLS : LOW;
        return (byte) (kind + (variant.layers(x / 560.0, z / 560.0, 2) < 0 ? OTHER : 0));
    }

    /** Finds patches that are too small, and gives them to the neighbour they share the longest border with. */
    private byte[] tidy(int startX, int startZ) {
        byte[] raw = new byte[WINDOW * WINDOW];
        for (int i = 0; i < raw.length; i++) {
            raw[i] = raw(startX - SMALLEST + i % WINDOW, startZ - SMALLEST + i / WINDOW);
        }
        byte[] tidy = new byte[TILE * TILE];
        // Zero is not looked at yet, one is big enough, and everything above is the new kind plus two.
        byte[] answer = new byte[raw.length];
        int[] patch = new int[raw.length];
        boolean[] seen = new boolean[raw.length];
        for (int i = 0; i < tidy.length; i++) {
            int at = (i / TILE + SMALLEST) * WINDOW + i % TILE + SMALLEST;
            if (answer[at] == 0) {
                int size = 0;
                int[] borders = new int[OTHER * 2];
                patch[size++] = at;
                seen[at] = true;
                for (int p = 0; p < size; p++) {
                    int here = patch[p];
                    for (int side = 0; side < 4; side++) {
                        int nextX = here % WINDOW + (side == 0 ? 1 : side == 1 ? -1 : 0);
                        int nextZ = here / WINDOW + (side == 2 ? 1 : side == 3 ? -1 : 0);
                        if (nextX < 0 || nextZ < 0 || nextX >= WINDOW || nextZ >= WINDOW) {
                            continue;
                        }
                        int next = nextZ * WINDOW + nextX;
                        if (raw[next] != raw[at]) {
                            borders[raw[next]]++;
                        } else if (!seen[next]) {
                            seen[next] = true;
                            patch[size++] = next;
                        }
                    }
                }
                byte result = 1;
                if (size < SMALLEST) {
                    int best = raw[at];
                    for (int kind = 0; kind < borders.length; kind++) {
                        if (borders[kind] > (best == raw[at] ? 0 : borders[best])) {
                            best = kind;
                        }
                    }
                    result = (byte) (best + 2);
                }
                for (int p = 0; p < size; p++) {
                    answer[patch[p]] = result;
                }
            }
            tidy[i] = answer[at] == 1 ? raw[at] : (byte) (answer[at] - 2);
        }
        return tidy;
    }
}
