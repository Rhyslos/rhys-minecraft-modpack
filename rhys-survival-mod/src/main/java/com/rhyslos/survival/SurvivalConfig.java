package com.rhyslos.survival;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_survival-server.toml. */
public final class SurvivalConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue TREES_FALL = BUILDER
            .comment("Whether breaking a natural tree with an axe makes the whole tree fall over.")
            .define("treesFall", true);
    public static final ModConfigSpec.IntValue MAX_TREE_LOGS = BUILDER
            .comment("Trees with more logs than this don't fall.")
            .defineInRange("maxTreeLogs", 400, 1, 2000);
    public static final ModConfigSpec.IntValue CRUDE_PLANKS_PER_LOG = BUILDER
            .comment("How many crude planks you get from chopping one log on a woodcutting log.")
            .defineInRange("crudePlanksPerLog", 2, 1, 64);
    public static final ModConfigSpec.DoubleValue STICK_CHANCE = BUILDER
            .comment("The chance of an extra stick when a player breaks leaves. You need sticks before you have an axe.")
            .defineInRange("stickFromLeavesChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private SurvivalConfig() {
    }
}
