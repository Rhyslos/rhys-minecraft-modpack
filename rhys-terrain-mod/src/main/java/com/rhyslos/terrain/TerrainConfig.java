package com.rhyslos.terrain;

import com.rhyslos.terrain.plan.Shape;
import net.neoforged.neoforge.common.ModConfigSpec;

/** How the land looks, in serverconfig/rhys_terrain-server.toml. Changing it in a world that's in use leaves steps between old and new land. */
public final class TerrainConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue PEAK = BUILDER
            .comment("How many blocks an ordinary mountain rises above the land around it. Changing any of these in a world that's in use leaves steps between old and new land.")
            .defineInRange("mountainHeight", Shape.DEFAULT.peak(), 20, 250);
    public static final ModConfigSpec.IntValue EPIC_PEAK = BUILDER
            .comment("The same for the tallest of the ordinary ranges.")
            .defineInRange("tallMountainHeight", Shape.DEFAULT.epicPeak(), 60, 300);
    public static final ModConfigSpec.DoubleValue EPIC_SHARE = BUILDER
            .comment("How common the really tall ranges are. 0 is almost never, and 1 is everywhere.")
            .defineInRange("tallMountainShare", Shape.DEFAULT.epicShare(), 0, 1);
    public static final ModConfigSpec.IntValue HIGHEST = BUILDER
            .comment("How high up the tops of the mega mountains can be. They're very rare, and as wide as they should be for their height.")
            .defineInRange("megaMountainTop", Shape.DEFAULT.highest(), 200, 500);
    public static final ModConfigSpec.IntValue MEGA_APART = BUILDER
            .comment("About how many blocks there are between two mega mountains. With the highest number there are almost none.")
            .defineInRange("blocksBetweenMegaMountains", Shape.DEFAULT.megaApart(), 3000, 1000000);
    public static final ModConfigSpec.IntValue TREELINE = BUILDER
            .comment("How many blocks above the land around it the last trees grow on a mountain. Spruces grow almost twice as high up.")
            .defineInRange("treesUpTo", Shape.DEFAULT.treeline(), 10, 400);
    public static final ModConfigSpec.DoubleValue SIZE = BUILDER
            .comment("How big mountain ranges and seas are. 1 is normal, 0.7 is smaller and closer together, and 2 is twice as wide. Heights and biomes stay the same.")
            .defineInRange("size", Shape.DEFAULT.size(), 0.5, 4);
    public static final ModConfigSpec.IntValue LEDGE = BUILDER
            .comment("How many blocks wide the flat shelf is where a road crosses a steep mountainside. The road itself takes 3. Needs Rhy's Villagers Mod, which makes the roads.")
            .defineInRange("ledge", Shape.DEFAULT.ledge(), 3, 21);
    public static final ModConfigSpec.IntValue WATERFALL = BUILDER
            .comment("How many blocks a river has to drop from one bend to the next before it becomes a waterfall.")
            .defineInRange("waterfall", Shape.DEFAULT.waterfall(), 4, 100);

    public static final ModConfigSpec.DoubleValue BIG_TREES = BUILDER
            .comment("How many of the wild trees are big. 0 is only Minecraft's own, and 1 is only big ones. Saplings always grow into ordinary trees.")
            .defineInRange("bigTrees", 0.88, 0, 1);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private TerrainConfig() {
    }

    public static Shape shape() {
        return new Shape(PEAK.get(), EPIC_PEAK.get(), EPIC_SHARE.get(), HIGHEST.get(), MEGA_APART.get(), TREELINE.get(), SIZE.get(), LEDGE.get(), WATERFALL.get());
    }
}
