package com.rhyslos.rhylib;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What each player picks for themselves, in the mod list or config/rhylib-client.toml. It counts for all of Rhy's mods. */
public final class RhylibClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue OVER_THE_SHOULDER = BUILDER
            .comment("See yourself from over your shoulder while you work at an anvil or another station.")
            .translation("rhylib.configuration.overTheShoulder")
            .define("overTheShoulder", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private RhylibClientConfig() {
    }
}
