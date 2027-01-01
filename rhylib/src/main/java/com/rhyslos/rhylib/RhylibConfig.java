package com.rhyslos.rhylib;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings for a whole world or server, in serverconfig/rhylib-server.toml. */
public final class RhylibConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SKILL_TREES = BUILDER
            .comment("Whether you have to learn how to make things. Without it, everyone can make everything from the start.")
            .define("skillTrees", true);
    public static final ModConfigSpec.DoubleValue FIRST_CHANCE = BUILDER
            .comment("The chance that your first attempt at something new works out. 0.1 is 10%.")
            .defineInRange("firstChance", 0.1, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue EXTRA_CHANCE = BUILDER
            .comment("How much the chance goes up each time it fails.")
            .defineInRange("extraChance", 0.05, 0.0, 1.0);
    public static final ModConfigSpec.IntValue MOST_TRIES = BUILDER
            .comment("The attempt that always works.")
            .defineInRange("mostAttempts", 10, 1, 1000);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private RhylibConfig() {
    }
}
