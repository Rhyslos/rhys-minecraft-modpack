package com.rhyslos.villagers;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_villagers-server.toml. */
public final class VillagersConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue DAYS_TO_FILL_JOB = BUILDER
            .comment("How many days an empty job waits before someone in the village takes over by themselves.")
            .defineInRange("daysToFillJob", 12, 1, 1000);
    public static final ModConfigSpec.IntValue TIER_2_EXPERIENCE = BUILDER
            .comment("How much experience a villager needs for tier 2. A day of work or a trade gives 1.")
            .defineInRange("tier2Experience", 12, 1, 10000);
    public static final ModConfigSpec.IntValue TIER_3_EXPERIENCE = BUILDER
            .comment("How much experience a villager needs for tier 3.")
            .defineInRange("tier3Experience", 45, 1, 10000);
    public static final ModConfigSpec.IntValue GRAND_MASTER_RARITY = BUILDER
            .comment("One in this many villages has a Grand Master.")
            .defineInRange("grandMasterRarity", 25, 1, 10000);
    public static final ModConfigSpec.IntValue DAYS_BETWEEN_RAIDS = BUILDER
            .comment("How many days there are between raids on a village, on average. Raids only come while a player is near. 0 turns them off.")
            .defineInRange("daysBetweenRaids", 15, 0, 10000);
    public static final ModConfigSpec.IntValue BANKER_COINS_PER_DAY = BUILDER
            .comment("How many coins one banker gives each player for gold in a day.")
            .defineInRange("bankerCoinsPerDay", 30, 0, 100000);
    public static final ModConfigSpec.IntValue DAYS_TO_GROW_UP = BUILDER
            .comment("How many days it takes a child to grow up.")
            .defineInRange("daysToGrowUp", 4, 1, 1000);
    public static final ModConfigSpec.IntValue MOST_VILLAGERS = BUILDER
            .comment("A village stops having children at this size.")
            .defineInRange("mostVillagers", 24, 2, 200);
    public static final ModConfigSpec.BooleanValue ROADS = BUILDER
            .comment("Whether new land gets roads between villages.")
            .define("roads", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private VillagersConfig() {
    }
}
