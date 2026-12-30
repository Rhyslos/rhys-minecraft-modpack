package com.rhyslos.atlas;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AtlasConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    /** How maps are shared. */
    public enum Sharing {
        /** Everyone in a party gets what the others draw, for as long as they're in it. */
        PARTY,
        /** Only atlases that have been linked share a map. */
        LINK,
        /** Every atlas is on its own. */
        OFF
    }

    public static final ModConfigSpec.EnumValue<Sharing> SHARING = BUILDER
            .comment("How players share maps. Party mates always see each other on the map, and the marks someone chose to share.",
                    "PARTY: atlases in a party share everything by themselves. Cartographers can link atlases too.",
                    "LINK: only atlases that a cartographer has linked share a map.",
                    "OFF: maps aren't shared, and atlases can't be linked. Ones that were linked before stay linked.")
            .defineEnum("sharing", Sharing.LINK);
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
