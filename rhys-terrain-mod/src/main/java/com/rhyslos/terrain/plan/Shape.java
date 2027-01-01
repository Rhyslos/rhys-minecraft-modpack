package com.rhyslos.terrain.plan;

/**
 * The numbers that decide how the land looks. They come from the settings file.
 *
 * @param peak      how high an ordinary mountain stands above the land around it
 * @param epicPeak  the same for the rare, really tall ones
 * @param epicShare how much of the mountain land is epic, from 0 to 1
 * @param treeline  how far above the land around it the last trees grow
 * @param waterfall how far a river has to drop before it becomes a waterfall
 */
public record Shape(int peak, int epicPeak, double epicShare, int treeline, int waterfall) {
    public static final Shape DEFAULT = new Shape(115, 360, 0.12, 55, 12);
    /** The highest water block in the sea. */
    public static final int SEA = 62;
    public static final int TOP = 535;
}
