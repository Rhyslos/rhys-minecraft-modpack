package com.rhyslos.music.songs;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hands out songs in small pieces, never faster than allowed. It only decides what goes when,
 * and leaves reading and sending to someone else.
 */
public final class SongSender {
    public static final int PIECE = 16 * 1024;
    /** How much can be on its way to someone at once, so a slow connection doesn't get clogged. */
    public static final int ON_THE_WAY = 256 * 1024;

    public interface Output {
        void send(UUID player, String song, Path file, int start, int length);
    }

    private static final class Download {
        final String song;
        final Path file;
        final int size;
        int sent;
        int received;

        Download(String song, Path file, int size, int received) {
            this.song = song;
            this.file = file;
            this.size = size;
            this.sent = received;
            this.received = received;
        }
    }

    private final Map<UUID, Download> downloads = new LinkedHashMap<>();
    private final Output output;
    private double budget;
    private int turn;

    public SongSender(Output output) {
        this.output = output;
    }

    /** Someone wants a song, or tells how far they've got. */
    /** Asking again without having got further means that something was lost, so it starts over from there. */
    public void onWanted(UUID player, SongLibrary.Entry song, int received) {
        if (received < 0 || received >= song.size()) {
            downloads.remove(player);
            return;
        }
        Download download = downloads.get(player);
        if (download == null || !download.song.equals(song.id()) || !download.file.equals(song.file())
                || received <= download.received || received > download.sent) {
            downloads.put(player, new Download(song.id(), song.file(), song.size(), received));
        } else {
            download.received = received;
        }
    }

    public void forget(UUID player) {
        downloads.remove(player);
    }

    public void clear() {
        downloads.clear();
    }

    /** @param speed kilobytes per second, shared between everyone */
    public void tick(int speed) {
        budget = Math.min(budget + speed * 1024 / 20.0, Math.max(speed * 1024 / 4.0, PIECE));
        List<Map.Entry<UUID, Download>> waiting = new ArrayList<>(downloads.entrySet());
        int idle = 0;
        while (budget >= PIECE && idle < waiting.size()) {
            // Everyone gets a piece in turn.
            Map.Entry<UUID, Download> next = waiting.get(Math.floorMod(turn++, waiting.size()));
            Download download = next.getValue();
            int length = Math.min(PIECE, download.size - download.sent);
            if (length <= 0 || download.sent - download.received >= ON_THE_WAY) {
                idle++;
                continue;
            }
            idle = 0;
            output.send(next.getKey(), download.song, download.file, download.sent, length);
            download.sent += length;
            budget -= length;
        }
    }
}
