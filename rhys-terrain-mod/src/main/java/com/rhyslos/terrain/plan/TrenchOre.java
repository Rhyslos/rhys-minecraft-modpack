package com.rhyslos.terrain.plan;

/** Which ore shows in the walls and on the floor of a reef trench. A trench is meant to be worth the trip, and not a whole mine. */
public enum TrenchOre {
    // About how many blocks there are in every 10,000 that show, and between which heights.
    COAL(38, -30, 30),
    COPPER(36, -40, 20),
    IRON(26, -70, 10),
    SILVER(13, -85, -15),
    LAPIS(13, -90, -35),
    REDSTONE(12, -100, -50),
    GOLD(44, -100, -5),
    DIAMOND(13, -101, -62),
    MITHRIL(2.2, -101, -80),
    SINANITE(2.6, -101, -88);

    private final double many;
    private final int low;
    private final int high;

    TrenchOre(double many, int low, int high) {
        this.many = many;
        this.low = low;
        this.high = high;
    }

    /** Ore lies in lumps of a few blocks. Null where there isn't any. */
    public static TrenchOre at(int x, int y, int z) {
        long lump = Noise.mix((x >> 1) * 0x632BE59BD9B4E019L ^ (y >> 1) * 0x9E3779B97F4A7C15L ^ (z >> 1) * 0xE220A8397B1DCDAFL);
        double luck = (lump >>> 11) * 0x1.0p-53 * 10000;
        for (TrenchOre ore : values()) {
            if (y < ore.low || y > ore.high) {
                continue;
            }
            // Three blocks out of four in each lump.
            if (luck < ore.many / 0.75) {
                return (Noise.mix(lump ^ x * 31L ^ y * 1009L ^ z * 77773L) & 3) == 0 ? null : ore;
            }
            luck -= ore.many / 0.75;
        }
        return null;
    }
}
