package com.rhyslos.farming;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_farming-server.toml. */
public final class FarmingConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue DAYS_PER_MONTH = BUILDER
            .comment("How many Minecraft days a month lasts.")
            .defineInRange("daysPerMonth", 10, 1, 1000);
    public static final ModConfigSpec.DoubleValue GROW_DAYS = BUILDER
            .comment("How many Minecraft days a well-tended crop takes to grow in a good month.")
            .defineInRange("growDays", 4.0, 0.1, 100.0);
    public static final ModConfigSpec.DoubleValue BAD_MONTH = BUILDER
            .comment("How fast crops grow in summer and winter, compared to a good month.")
            .defineInRange("badMonthSpeed", 0.35, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue BAD_MONTH_HARDY = BUILDER
            .comment("The same for hardy crops, like potatoes and carrots.")
            .defineInRange("badMonthSpeedHardy", 0.7, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue FERTILE = BUILDER
            .comment("How fast crops grow in fertile land, like the Riverlands from Rhy's Terrain Mod, compared to everywhere else.")
            .defineInRange("fertileLandSpeed", 1.2, 1.0, 5.0);
    public static final ModConfigSpec.DoubleValue DRY_SOIL = BUILDER
            .comment("How fast crops grow in dry soil, compared to watered soil.")
            .defineInRange("drySoilSpeed", 0.25, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue SOIL_DRIES = BUILDER
            .comment("How fast watered soil dries. At 0.25 it takes about one and a half Minecraft days.")
            .defineInRange("soilDryingSpeed", 0.25, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue WEEDS = BUILDER
            .comment("How often weeds show up. Dry soil gets many more of them.")
            .defineInRange("weeds", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue SEEDS_FROM_GRASS = BUILDER
            .comment("The chance of finding vegetable, grain or herb seeds when cutting grass.")
            .defineInRange("seedsFromGrassChance", 0.08, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue LONG_WINTER_NIGHTS = BUILDER
            .comment("Whether winter has shorter days and longer nights.")
            .define("longWinterNights", true);
    public static final ModConfigSpec.BooleanValue WINTER_SNOW = BUILDER
            .comment("Whether it snows lightly all winter, except in warm places.")
            .define("winterSnow", true);
    public static final ModConfigSpec.BooleanValue SNOW_ON_GROUND = BUILDER
            .comment("Whether snow covers the ground in winter, up to four layers. It melts in spring.")
            .define("snowOnGround", true);
    public static final ModConfigSpec.BooleanValue BLIZZARD = BUILDER
            .comment("Whether there's one blizzard every winter, up to 15 minutes long, which leaves deeper snow for a few days.")
            .define("blizzard", true);
    public static final ModConfigSpec.DoubleValue WINTER_FOG = BUILDER
            .comment("How foggy winter is. 0 turns the fog off.")
            .defineInRange("winterFog", 1.0, 0.0, 2.0);
    public static final ModConfigSpec.BooleanValue WINTER_ICE = BUILDER
            .comment("Whether lakes and ponds freeze over on winter nights. The ice melts in the morning.")
            .define("winterIce", true);
    public static final ModConfigSpec.IntValue BREW_DAYS = BUILDER
            .comment("How many Minecraft days drinks need in the brewing barrel.")
            .defineInRange("brewDays", 2, 1, 100);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private FarmingConfig() {
    }
}
