package com.rhyslos.music;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MusicConfig {
    private static final ModConfigSpec.Builder SERVER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue SENDING_SPEED = SERVER_BUILDER
            .comment("How many kilobytes of music the server sends each second, shared between everyone who is downloading.",
                    "600 is about 5 Mbit/s. Turn it down if the server lags when someone joins for the first time.")
            .defineInRange("sendingSpeed", 600, 20, 100000);
    public static final ModConfigSpec.DoubleValue VOLUME = CLIENT_BUILDER
            .comment("The volume in the music player. Minecraft's own music volume counts too.")
            .defineInRange("volume", 0.7, 0, 1);

    public static final ModConfigSpec SERVER = SERVER_BUILDER.build();
    public static final ModConfigSpec CLIENT = CLIENT_BUILDER.build();

    private MusicConfig() {
    }
}
