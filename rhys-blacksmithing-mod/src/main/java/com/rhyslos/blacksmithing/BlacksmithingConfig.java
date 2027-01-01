package com.rhyslos.blacksmithing;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_blacksmithing-server.toml. */
public final class BlacksmithingConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue HOT_TIME = BUILDER
            .comment("How long metal stays hot enough to hammer. 2 is twice as long. From the start it's between 18 and 25 seconds, depending on the metal.")
            .defineInRange("hotTimeMultiplier", 1.0, 0.1, 20.0);
    public static final ModConfigSpec.DoubleValue HEATING_TIME = BUILDER
            .comment("How long it takes to heat metal. 2 is twice as long. From the start it's between 10 and 15 seconds.")
            .defineInRange("heatingTimeMultiplier", 1.0, 0.05, 20.0);
    public static final ModConfigSpec.IntValue FREE_COLD_HITS = BUILDER
            .comment("How many perfect hits on metal that's too cold are forgiven, before it costs quality.")
            .defineInRange("freeColdHits", 2, 0, 100);
    public static final ModConfigSpec.DoubleValue QUENCH_SECONDS = BUILDER
            .comment("How long you hold hot metal in water to cool it.")
            .defineInRange("quenchSeconds", 5.0, 0.1, 60.0);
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

    public static final ModConfigSpec.DoubleValue SILVER_BONUS = BUILDER
            .comment("How much more silver hurts the undead. 0.5 is 50 percent more.")
            .defineInRange("silverAgainstUndead", 0.5, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue BLACK_STEEL_BONUS = BUILDER
            .comment("How much less explosions hurt in a full set of black steel.")
            .defineInRange("blackSteelAgainstExplosions", 0.6, 0.0, 1.0);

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
