package com.rhyslos.music.songs;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Reads just enough of a file to know whether Minecraft can play it, and how long it is. */
public final class OggInfo {
    private static final byte[] PAGE = "OggS".getBytes(StandardCharsets.US_ASCII);

    private OggInfo() {
    }

    /** Returns the length in seconds, or -1 if it isn't Ogg Vorbis. */
    public static int seconds(Path file) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
            byte[] start = new byte[(int) Math.min(in.length(), 64)];
            in.readFully(start);
            // The first page has one packet: 28 bytes of page, then 1, "vorbis", version, channels and sample rate.
            if (start.length < 44 || !matches(start, 0, PAGE) || !matches(start, 29, "vorbis".getBytes(StandardCharsets.US_ASCII))) {
                return -1;
            }
            int rate = ByteBuffer.wrap(start).order(ByteOrder.LITTLE_ENDIAN).getInt(40);
            // The last page knows how many samples there were in total.
            byte[] end = new byte[(int) Math.min(in.length(), 70000)];
            in.seek(in.length() - end.length);
            in.readFully(end);
            for (int i = end.length - 14; i >= 0; i--) {
                if (matches(end, i, PAGE)) {
                    long samples = ByteBuffer.wrap(end).order(ByteOrder.LITTLE_ENDIAN).getLong(i + 6);
                    return rate <= 0 || samples < 0 ? 0 : (int) Math.min(samples / rate, 100000);
                }
            }
            return 0;
        }
    }

    private static boolean matches(byte[] bytes, int at, byte[] wanted) {
        for (int i = 0; i < wanted.length; i++) {
            if (at + i >= bytes.length || bytes[at + i] != wanted[i]) {
                return false;
            }
        }
        return true;
    }
}
