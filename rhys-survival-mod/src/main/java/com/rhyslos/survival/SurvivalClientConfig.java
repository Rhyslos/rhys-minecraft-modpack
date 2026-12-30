package com.rhyslos.survival;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Things each player can choose for themselves, in config/rhys_survival-client.toml. */
public final class SurvivalClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue FROST = BUILDER
            .comment("How far the frost creeps in from the corners when you're cold. 0 turns it off.")
            .defineInRange("frost", 1.0, 0.0, 1.5);
    public static final ModConfigSpec.DoubleValue SHIVER = BUILDER
            .comment("How much the view shakes when you're cold. 0 turns it off.")
            .defineInRange("shiver", 1.0, 0.0, 3.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private SurvivalClientConfig() {
    }
}
