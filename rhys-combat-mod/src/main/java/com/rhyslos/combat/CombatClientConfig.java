package com.rhyslos.combat;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What each player can choose for themselves, in config/rhys_combat-client.toml. */
public final class CombatClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue NEW_ARMOUR = BUILDER
            .comment("Whether armour has its new shapes. Turn it off for the look armour has in normal Minecraft.")
            .define("newArmourShapes", true);

    public static final ModConfigSpec.BooleanValue CAMERA_MOVES = BUILDER
            .comment("Whether the camera moves a little with each cut of a two-handed sword. Turn it off if it makes you dizzy.")
            .define("cameraMovesWithSword", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private CombatClientConfig() {
    }
}
