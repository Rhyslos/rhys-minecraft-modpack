package com.rhyslos.blacksmithing;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_blacksmithing-server.toml. */
public final class BlacksmithingConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue HOT_SECONDS = BUILDER
            .comment("How long metal stays hot after you take it out of the fire.")
            .defineInRange("hotSeconds", 90, 5, 3600);
    public static final ModConfigSpec.IntValue HAMMER_SECONDS = BUILDER
            .comment("How long you have to finish a piece on the anvil before it's too cold.")
            .defineInRange("hammerSeconds", 20, 5, 600);
    public static final ModConfigSpec.IntValue HITS = BUILDER
            .comment("How many hits it takes to shape a piece.")
            .defineInRange("hits", 5, 1, 20);
    public static final ModConfigSpec.IntValue BELLOWS_SECONDS = BUILDER
            .comment("How long one pump of the bellows keeps a forge hot.")
            .defineInRange("bellowsSeconds", 30, 1, 600);
    public static final ModConfigSpec.DoubleValue TIN_FROM_GRAVEL_CHANCE = BUILDER
            .comment("The chance of finding a bit of tin when digging gravel by a river.")
            .defineInRange("tinFromGravelChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private BlacksmithingConfig() {
    }
}
