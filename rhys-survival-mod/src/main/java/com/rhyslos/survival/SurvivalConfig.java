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

    public static final ModConfigSpec.IntValue MIN_STONES = BUILDER
            .comment("The fewest loose stones you get from smashing a stone block with a mallet.")
            .defineInRange("minStonesPerBlock", 2, 1, 64);
    public static final ModConfigSpec.IntValue MAX_STONES = BUILDER
            .comment("The most loose stones you get from smashing a stone block with a mallet.")
            .defineInRange("maxStonesPerBlock", 3, 1, 64);
    public static final ModConfigSpec.DoubleValue STONE_FROM_GRAVEL_CHANCE = BUILDER
            .comment("The chance of finding a loose stone when digging gravel.")
            .defineInRange("stoneFromGravelChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GRASS_FIBRE_CHANCE = BUILDER
            .comment("The chance of grass fibre when cutting grass with flint or a blade.")
            .defineInRange("grassFibreChance", 0.6, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue NUGGET_FROM_GRAVEL_CHANCE = BUILDER
            .comment("The chance of finding an iron nugget when digging gravel.")
            .defineInRange("nuggetFromGravelChance", 0.08, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue RESIN_CHANCE = BUILDER
            .comment("The chance of resin for each log of a felled tree.")
            .defineInRange("resinPerLogChance", 0.2, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue TEMPERATURE = BUILDER
            .comment("Whether players can get cold and hot.")
            .define("temperature", true);
    public static final ModConfigSpec.BooleanValue THIRST = BUILDER
            .comment("Whether players get thirsty.")
            .define("thirst", true);
    public static final ModConfigSpec.DoubleValue THIRST_SPEED = BUILDER
            .comment("How fast players get thirsty. 2 is twice as fast.")
            .defineInRange("thirstSpeed", 0.5, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue STILL_WATER_SICKNESS_CHANCE = BUILDER
            .comment("The chance of getting sick each time you stop to drink from a lake or pond.")
            .defineInRange("stillWaterSicknessChance", 0.5, 0.0, 1.0);
    public static final ModConfigSpec.IntValue SICKNESS_SECONDS = BUILDER
            .comment("How long bad water makes you sick. You're slow for the first half of it.")
            .defineInRange("sicknessSeconds", 60, 1, 3600);
    public static final ModConfigSpec.IntValue BOIL_SECONDS = BUILDER
            .comment("How long a clay pot has to stand over a fire before it boils.")
            .defineInRange("boilSeconds", 20, 1, 3600);
    public static final ModConfigSpec.IntValue THIRST_FROM_SLEEP = BUILDER
            .comment("How much water a night's sleep costs. 2 is one drop.")
            .defineInRange("thirstFromSleep", 3, 0, 20);
    public static final ModConfigSpec.IntValue HUNGER_FROM_SLEEP = BUILDER
            .comment("How much hunger a night's sleep costs. 2 is one drumstick.")
            .defineInRange("hungerFromSleep", 3, 0, 20);

    public static final ModConfigSpec.BooleanValue PICK_UP_BLOCKS_BY_HAND = BUILDER
            .comment("Whether dropped blocks lie on the ground until you right-click them.")
            .define("pickUpBlocksByHand", true);

    public static final ModConfigSpec.BooleanValue ROTTING = BUILDER
            .comment("Whether food and raw hides get stale and rot.")
            .define("rotting", true);
    public static final ModConfigSpec.DoubleValue SHELF_LIFE = BUILDER
            .comment("How long food lasts. 2 is twice as long. Raw meat lasts 3 Minecraft days at 1.")
            .defineInRange("shelfLife", 1.0, 0.05, 100.0);
    public static final ModConfigSpec.IntValue CELLAR_LIGHT = BUILDER
            .comment("The brightest an underground room can be and still work as a cellar.")
            .defineInRange("cellarLight", 7, 0, 15);
    public static final ModConfigSpec.BooleanValue VARIETY = BUILDER
            .comment("Whether varied food fills you more, and the same food over and over fills you less.")
            .define("foodVariety", true);
    public static final ModConfigSpec.DoubleValue DRY_MINUTES = BUILDER
            .comment("How many minutes it takes to air-dry food or a hide on a rack. A whole Minecraft day is 20.")
            .defineInRange("dryMinutes", 20.0, 0.1, 1000.0);
    public static final ModConfigSpec.DoubleValue SMOKE_MINUTES = BUILDER
            .comment("How many minutes it takes to smoke food on a rack over a fuelled campfire.")
            .defineInRange("smokeMinutes", 4.0, 0.1, 1000.0);

    public static final ModConfigSpec.BooleanValue WOODWORKING_BENCH = BUILDER
            .comment("Whether planks, furniture and other woodwork can only be made at the woodworking bench.")
            .define("woodworkingBench", true);
    public static final ModConfigSpec.IntValue SAWMILL_PLANKS = BUILDER
            .comment("How many planks a sawmill cuts from one log.")
            .defineInRange("sawmillPlanksPerLog", 6, 1, 64);
    public static final ModConfigSpec.IntValue SAW_SECONDS = BUILDER
            .comment("How many seconds a sawmill needs for one log.")
            .defineInRange("sawSeconds", 5, 1, 600);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private SurvivalConfig() {
    }
}
