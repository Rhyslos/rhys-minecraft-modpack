package com.rhyslos.music.songs;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Mixes the left and the right side of a song together, so both ears hear the same. */
public final class BothEars {
    private BothEars() {
    }

    /** Changes the sound in the buffer itself: 16 bits for the left ear, 16 for the right, and so on. */
    public static void mix(ByteBuffer sound) {
        ByteBuffer samples = sound.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        for (int i = samples.position(); i + 4 <= samples.limit(); i += 4) {
            short middle = (short) ((samples.getShort(i) + samples.getShort(i + 2)) / 2);
            samples.putShort(i, middle);
            samples.putShort(i + 2, middle);
        }
    }
}
