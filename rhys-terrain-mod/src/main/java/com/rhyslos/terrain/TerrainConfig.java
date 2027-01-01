package com.rhyslos.terrain;

import com.rhyslos.terrain.plan.Shape;
import net.neoforged.neoforge.common.ModConfigSpec;

/** How the land looks, in serverconfig/rhys_terrain-server.toml. Changing it in a world that's in use leaves steps between old and new land. */
public final class TerrainConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue PEAK = BUILDER
            .comment("How many blocks an ordinary mountain rises above the land around it. Changing any of these in a world that's in use leaves steps between old and new land.")
            .defineInRange("peak", Shape.DEFAULT.peak(), 40, 250);
    public static final ModConfigSpec.IntValue EPIC_PEAK = BUILDER
            .comment("The same for the rare, really tall mountain ranges.")
            .defineInRange("epicPeak", Shape.DEFAULT.epicPeak(), 100, 450);
    public static final ModConfigSpec.DoubleValue EPIC_SHARE = BUILDER
            .comment("How common the really tall ranges are. 0 is almost never, and 1 is everywhere.")
            .defineInRange("epicShare", Shape.DEFAULT.epicShare(), 0, 1);
    public static final ModConfigSpec.IntValue TREELINE = BUILDER
            .comment("How many blocks above the land around it the last trees grow on a mountain.")
            .defineInRange("treeline", Shape.DEFAULT.treeline(), 10, 400);
    public static final ModConfigSpec.IntValue WATERFALL = BUILDER
            .comment("How many blocks a river has to drop from one bend to the next before it becomes a waterfall.")
            .defineInRange("waterfall", Shape.DEFAULT.waterfall(), 4, 100);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private TerrainConfig() {
    }

    public static Shape shape() {
        return new Shape(PEAK.get(), EPIC_PEAK.get(), EPIC_SHARE.get(), TREELINE.get(), WATERFALL.get());
    }
}
