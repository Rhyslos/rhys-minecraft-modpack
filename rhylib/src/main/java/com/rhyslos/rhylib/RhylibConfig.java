package com.rhyslos.rhylib;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings for a whole world or server, in serverconfig/rhylib-server.toml. */
public final class RhylibConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SKILL_TREES = BUILDER
            .comment("Whether you have to learn how to make things. Without it, everyone can make everything from the start.")
            .define("skillTrees", true);
    public static final ModConfigSpec.DoubleValue LEARNING_SPEED = BUILDER
            .comment("How fast you learn. 2 is twice as fast. At 1, an apprentice box takes one Minecraft day (20 minutes), and a master box takes four.")
            .defineInRange("learningSpeed", 1.0, 0.05, 100.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private RhylibConfig() {
    }
}
