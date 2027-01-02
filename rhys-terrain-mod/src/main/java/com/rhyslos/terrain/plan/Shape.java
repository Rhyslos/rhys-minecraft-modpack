package com.rhyslos.terrain.plan;

/**
 * The numbers that decide how the land looks. They come from the settings file.
 *
 * @param peak      how high an ordinary mountain stands above the land around it
 * @param epicPeak  the same for the rare, really tall ones
 * @param epicShare how much of the mountain land is epic, from 0 to 1
 * @param highest   how high up the tops of the mega mountains can be. There are very few of them, and each one is a whole landscape by itself.
 * @param megaApart about how many blocks there are between two of them
 * @param treeline  how far above the land around it the last trees grow
 * @param size      how big mountain ranges and seas are. 1 is normal, and 2 is twice as wide.
 * @param ledge     how wide the flat shelf is where a road crosses a steep mountainside
 * @param waterfall how far a river has to drop before it becomes a waterfall
 */
public record Shape(int peak, int epicPeak, double epicShare, int highest, int megaApart, int treeline, double size, int ledge, int waterfall) {
    public static final Shape DEFAULT = new Shape(78, 128, 0.12, 330, 10000, 45, 1, 9, 12);
    /** The highest water block in the sea. */
    public static final int SEA = 62;
    public static final int TOP = 535;
}
