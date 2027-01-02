package com.rhyslos.music;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MusicConfig {
    private static final ModConfigSpec.Builder SERVER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue SENDING_SPEED = SERVER_BUILDER
            .comment("How many kilobytes of music the server sends each second, shared between everyone who is downloading.",
                    "600 is about 5 Mbit/s. Turn it down if the server lags when someone joins for the first time.")
            .defineInRange("sendingSpeed", 600, 20, 100000);
    public static final ModConfigSpec.IntValue DISCOVERY_REST = SERVER_BUILDER
            .comment("How many minutes each player has to wait after discovering a song before they can discover another one.",
                    "Until then, they only hear songs they know. 20 is one day in Minecraft, and 0 turns it off.")
            .defineInRange("discoveryRest", 20, 0, 1440);
    public static final ModConfigSpec.DoubleValue VOLUME = CLIENT_BUILDER
            .comment("The volume in the music player. Minecraft's own music volume counts too.")
            .defineInRange("volume", 0.7, 0, 1);

    public static final ModConfigSpec.BooleanValue STEREO = CLIENT_BUILDER
            .comment("Whether songs can sound different in the left and the right ear. Also in Minecraft's sound settings.")
            .define("stereo", false);

    public static final ModConfigSpec SERVER = SERVER_BUILDER.build();
    public static final ModConfigSpec CLIENT = CLIENT_BUILDER.build();

    private MusicConfig() {
    }
}
