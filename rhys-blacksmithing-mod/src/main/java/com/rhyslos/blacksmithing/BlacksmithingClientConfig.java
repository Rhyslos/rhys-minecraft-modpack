package com.rhyslos.blacksmithing;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What each player picks for themselves, in the mod list or config/rhys_blacksmithing-client.toml. */
public final class BlacksmithingClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue OVER_THE_SHOULDER = BUILDER
            .comment("See yourself from over your shoulder while you work at an anvil.")
            .define("overTheShoulder", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private BlacksmithingClientConfig() {
    }
}
