package com.rhyslos.atlas;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AtlasConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue SIGHT = BUILDER
            .comment("How many chunks around you are drawn while you walk.")
            .defineInRange("sight", 5, 1, 16);
    public static final ModConfigSpec.IntValue LINK_EMERALDS = BUILDER
            .comment("What linking atlases at a cartography table costs, when there are no cartographers to do it.")
            .defineInRange("linkEmeralds", 8, 0, 64);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private AtlasConfig() {
    }
}
