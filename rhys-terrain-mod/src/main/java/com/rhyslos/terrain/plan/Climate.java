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
        if (shore(x, z) != Shore.NONE) {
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
        // Minecraft has stone instead of sand where a coast is this rugged.
        Shore shore = shore(x, z);
        if (shore != Shore.NONE) {
            return shore == Shore.STONE ? -0.5 : 0.15;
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
        double far = shore(x, z) != Shore.NONE ? 0.15 : switch (zone % OTHER) {
            case PEAKS -> 0.66;
            case FOOTHILLS -> 0.48;
            default -> 0.33;
        };
        return zone >= OTHER ? -far : far;
    }

    /** Biomes are only looked up every fourth block, so the nearest bank counts too. Otherwise narrow streams would be missed. */
    private boolean isRiver(int x, int z) {
        return plan.inland(x, z) >= 0 && (plan.water(x, z) != Tile.DRY || plan.shore(x, z) < 2.5)
                // Out on a beach the sand goes all the way to the river.
                && (shore(x, z) != Shore.SAND || plan.water(x, z) != Tile.DRY && plan.middle(x, z) > 6);
    }

    private enum Shore {
        NONE, SAND, STONE
    }

    /** What's between the land and the sea here. In some places that's nothing, and then there's grass down to the water. */
    private Shore shore(int x, int z) {
        double inland = plan.inland(x, z);
        if (inland > 0.05 || inland < -0.05) {
            return Shore.NONE;
        }
        double coast = plan.coast(x, z);
        if (coast < Land.GRASS) {
            return Shore.NONE;
        }
        Shore kind = coast > Land.ROCKS ? Shore.STONE : Shore.SAND;
        if (inland >= 0) {
            return inland < 0.009 || coast < Land.CLIFFS && plan.height(x, z) < 65.6 ? kind : Shore.NONE;
        }
        // Minecraft lets borders between biomes wander a few blocks, so this goes a bit out into the water.
        for (int dx = -7; dx <= 7; dx += 7) {
            for (int dz = -7; dz <= 7; dz += 7) {
                if (plan.inland(x + dx, z + dz) >= 0) {
                    return kind;
                }
            }
        }
        return Shore.NONE;
    }

    /** Whether this is the Lowlands. */
    public boolean isLowlands(int x, int z) {
        return plan.inland(x, z) > 0.05 && plan.lowlands(x, z) > 0.5 && !isRiver(x, z);
    }

    /** Whether this is the Riverlands, streams and all. */
    public boolean isRiverlands(int x, int z) {
        return plan.inland(x, z) > 0.1 && plan.riverlands(x, z) > 0.5;
    }

    /** Whether this is wide open plains. */
    public boolean isPlains(int x, int z) {
        return plan.inland(x, z) > 0.06 && plan.plains(x, z) > 0.5 && !isRiver(x, z);
    }

    /** About half of the savannas are plains instead. */
    public boolean isMild(int x, int z) {
        return variant.layers(x / 900.0 + 60, z / 900.0 + 60, 2) > 0;
    }

    /** Whether there are maples here. */
    public boolean isMaple(int x, int z) {
        return variant.layers(x / 620.0 + 300, z / 620.0, 2) > 0.3;
    }

    /** Where the forests in the mountains give way to whatever Minecraft wants there. */
    public boolean isBroken(int x, int z) {
        return variant.layers(x / 430.0, z / 430.0 + 300, 2) > 0.13;
    }

    /** Whether this is the white top of a mega mountain. */
    public boolean isSnowCap(int x, int z) {
        return plan.isSnowCap(x, z);
    }

    /** What kind of sea floor there is, or sand on land and close to it. */
    public Seas.Area sea(int x, int z) {
        return plan.inland(x, z) > -0.03 ? Seas.Area.SAND : plan.sea(x, z);
    }

    public boolean isTrench(int x, int z) {
        return plan.inland(x, z) < -0.2 && plan.reef(x, z) < Trenches.GARDEN;
    }

    /** How far up a mountain this is: 0 in the lowlands, 1 on the lower slopes, 2 higher up and 3 at the top. Below zero for water, coasts and swamps. */
    public int slope(int x, int z) {
        if (plan.inland(x, z) < 0 || isRiver(x, z) || shore(x, z) != Shore.NONE) {
            return -1;
        }
        return switch (zone(x, z) % OTHER) {
            case SWAMP -> -1;
            case FOOTHILLS -> 1;
            case HIGH -> 2;
            case PEAKS -> 3;
            default -> 0;
        };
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

    /** Squares to each side that decide what a square is, in the eight directions around it. */
    private static final int ROUND = 5;
    private static final int[][] AROUND = {{5, 0}, {4, 4}, {0, 5}, {-4, 4}, {-5, 0}, {-4, -4}, {0, -5}, {4, -4}};
    private static final int WIDE = WINDOW + ROUND * 2;

    /**
     * What one square would be by itself.
     *
     * @param heights how high up each square is, also the ones around the window. Every one of them is needed many times.
     * @param at      where this square is among those
     */
    private byte raw(int cellX, int cellZ, double[] heights, int at) {
        int x = cellX * CELL + CELL / 2;
        int z = cellZ * CELL + CELL / 2;
        double above = (heights[at] * 2 + heights[at + 1] + heights[at - 1] + heights[at + WIDE] + heights[at - WIDE]) / 6
                + edge.at(x / 60.0, z / 60.0) * 6;
        int kind = plan.swampQuick(x, z) > 0.5 ? SWAMP : above > 76 ? PEAKS : above > 46 ? HIGH : above > 15 ? FOOTHILLS : LOW;
        if (kind == LOW) {
            // The foot of a mountain and the valleys between them belong to the mountains, all the way down to the river.
            double around = 0;
            for (int[] side : AROUND) {
                around += Math.min(50, heights[at + side[1] * WIDE + side[0]]) / 8;
            }
            kind = around > 13 ? FOOTHILLS : LOW;
        }
        return (byte) (kind + (variant.layers(x / 560.0, z / 560.0, 2) < 0 ? OTHER : 0));
    }

    /** Finds patches that are too small, and gives them to the neighbour they share the longest border with. */
    private byte[] tidy(int startX, int startZ) {
        double[] heights = new double[WIDE * WIDE];
        for (int i = 0; i < heights.length; i++) {
            heights[i] = plan.aboveQuick((startX - SMALLEST - ROUND + i % WIDE) * CELL + CELL / 2, (startZ - SMALLEST - ROUND + i / WIDE) * CELL + CELL / 2);
        }
        byte[] raw = new byte[WINDOW * WINDOW];
        for (int i = 0; i < raw.length; i++) {
            raw[i] = raw(startX - SMALLEST + i % WINDOW, startZ - SMALLEST + i / WINDOW, heights, (i / WINDOW + ROUND) * WIDE + i % WINDOW + ROUND);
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
