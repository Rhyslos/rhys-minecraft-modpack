package com.rhyslos.blacksmithing;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_blacksmithing-server.toml. */
public final class BlacksmithingConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue HOT_SECONDS = BUILDER
            .comment("How long metal stays hot after you take it out of the fire.")
            .defineInRange("hotSeconds", 90, 5, 3600);
    public static final ModConfigSpec.DoubleValue HITS_MULTIPLIER = BUILDER
            .comment("Bigger pieces take more hits. This multiplies all of them, so 2 means twice as many.")
            .defineInRange("hitsMultiplier", 1.0, 0.1, 10.0);
    public static final ModConfigSpec.IntValue REPAIR_HITS = BUILDER
            .comment("How many hits it takes to repair something.")
            .defineInRange("hitsToRepair", 6, 1, 40);
    public static final ModConfigSpec.BooleanValue HOT_METAL_BURNS = BUILDER
            .comment("Whether carrying hot metal without tongs in one hand hurts.")
            .define("hotMetalBurns", true);
    public static final ModConfigSpec.IntValue BELLOWS_SECONDS = BUILDER
            .comment("How long one pump of the bellows keeps a forge hot.")
            .defineInRange("bellowsSeconds", 30, 1, 600);
    public static final ModConfigSpec.DoubleValue TIN_FROM_GRAVEL_CHANCE = BUILDER
            .comment("The chance of finding a bit of tin when digging gravel by a river.")
            .defineInRange("tinFromGravelChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue EXPLOSIVE_ARROW_RADIUS = BUILDER
            .comment("How big the blast of an explosive arrow is. A creeper is 3 and TNT is 4.")
            .defineInRange("explosiveArrowRadius", 1.5, 0.5, 5.0);
    public static final ModConfigSpec.BooleanValue EXPLOSIVE_ARROWS_BREAK_BLOCKS = BUILDER
            .comment("Whether explosive arrows also break blocks.")
            .define("explosiveArrowsBreakBlocks", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private BlacksmithingConfig() {
    }
}
