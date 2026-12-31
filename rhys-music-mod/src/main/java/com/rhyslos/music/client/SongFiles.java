package com.rhyslos.music.client;

import com.mojang.logging.LogUtils;
import com.rhyslos.music.Music;
import com.rhyslos.music.songs.Groups;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.music.songs.SongLibrary;
import com.rhyslos.music.songs.SongSender;
import com.rhyslos.music.songs.SongServer;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/** Which songs the server has, and getting them here one at a time in the background. */
public final class SongFiles {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern ID = Pattern.compile("[0-9a-f]{40}");
    private static final int MOST_SONGS = 500;
    private static final long MOST_BYTES = 4L * 1024 * 1024 * 1024;
    private static final int TELL_EVERY = SongSender.ON_THE_WAY / 4;
    private static final ExecutorService WRITING = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Song downloads");
        thread.setDaemon(true);
        return thread;
    });
    /** The world's own computer has the files already. The build turns this off to test downloading. */
    public static boolean useOwnFiles = true;

    private static List<Messages.Song> songs = List.of();
    private static boolean canEdit;
    /** Whether the server has told about its songs yet. */
    private static boolean known;
    private static List<String> problems = List.of();
    private static final Set<String> ready = new HashSet<>();
    private static final Map<String, Integer> failed = new HashMap<>();

    private static Messages.Song downloading;
    private static int received;
    private static int told;
    private static int quiet;
    /** Goes up when a download is left, so late news about it is ignored. */
    private static int round;

    private SongFiles() {
    }

    public static List<Messages.Song> songs() {
        return songs;
    }

    public static Messages.Song song(String id) {
        return songs.stream().filter(song -> song.id().equals(id)).findFirst().orElse(null);
    }

    public static boolean isKnown() {
        return known;
    }

    /** The one for the main menu, or null. */
    public static Messages.Song menuSong() {
        return songs.stream().filter(song -> song.places().contains(Groups.MENU)).findFirst().orElse(null);
    }

    public static boolean canEdit() {
        return canEdit;
    }

    public static List<String> problems() {
        return problems;
    }

    private static Path folder() {
        return FMLPaths.GAMEDIR.get().resolve("rhys_music_downloads");
    }

    /** Where the song is on this computer, or null if it isn't here yet. */
    public static Path file(String id) {
        SongLibrary own = useOwnFiles ? SongServer.library() : null;
        if (own != null && own.songs().containsKey(id)) {
            return own.songs().get(id).file();
        }
        return ready.contains(id) ? folder().resolve(id + ".ogg") : null;
    }

    public static boolean isReady(String id) {
        return file(id) != null;
    }

    /** How much of a song is here, from 0 to 100, or -1 if it's still waiting for its turn. */
    public static int percent(Messages.Song song) {
        return downloading != null && downloading.id().equals(song.id()) ? (int) (received * 100L / Math.max(song.size(), 1)) : -1;
    }

    // News from the server

    public static void onSongs(Messages.SongList list) {
        long[] total = {0};
        // Never more than makes sense, whatever a server says.
        songs = list.songs().stream().filter(song -> ID.matcher(song.id()).matches() && song.size() > 0 && song.size() <= SongLibrary.BIGGEST && (total[0] += song.size()) <= MOST_BYTES).limit(MOST_SONGS).toList();
        canEdit = list.canEdit();
        known = true;
        if (downloading != null && song(downloading.id()) == null) {
            // It was taken away or changed while it was on its way.
            downloading = null;
            round++;
        }
        problems = list.problems();
        for (Messages.Song song : songs) {
            try {
                Path file = folder().resolve(song.id() + ".ogg");
                if (Files.exists(file) && Files.size(file) == song.size()) {
                    ready.add(song.id());
                }
            } catch (IOException e) {
                LOGGER.warn("Couldn't look at a downloaded song", e);
            }
        }
    }

    public static void onUnlocked(Messages.Unlocked message) {
        songs = songs.stream().map(song -> song.id().equals(message.song()) ? new Messages.Song(song.id(), message.name(), song.size(), song.seconds(), true, song.places()) : song).toList();
    }

    public static void leave() {
        songs = List.of();
        problems = List.of();
        canEdit = false;
        known = false;
        downloading = null;
        round++;
        failed.clear();
    }

    // Downloading

    /** @param first the songs that fit where the player is, which are fetched before the others */
    public static void tick(List<String> first) {
        if (downloading != null) {
            // Asks again if nothing has come for a while.
            if (++quiet > 200) {
                quiet = 0;
                tell();
            }
            return;
        }
        Messages.Song next = null;
        for (Messages.Song song : songs) {
            if (isReady(song.id()) || failed.getOrDefault(song.id(), 0) >= 3) {
                continue;
            }
            if (first.contains(song.id())) {
                next = song;
                break;
            }
            if (song.places().contains(Groups.MENU)) {
                next = song;
            } else if (next == null && (song.unlocked() || canEdit || !song.places().isEmpty())) {
                next = song;
            }
        }
        if (next != null) {
            start(next);
        }
    }

    private static void start(Messages.Song song) {
        downloading = song;
        quiet = 0;
        int mine = ++round;
        Path part = part(song.id());
        WRITING.execute(() -> {
            long there = 0;
            try {
                Files.createDirectories(folder());
                // Continues where it stopped last time.
                there = Files.exists(part) ? Files.size(part) : 0;
                if (there >= song.size()) {
                    Files.delete(part);
                    there = 0;
                }
            } catch (IOException e) {
                LOGGER.warn("Couldn't prepare a download", e);
            }
            int from = (int) there;
            Minecraft.getInstance().execute(() -> {
                if (round == mine) {
                    received = from;
                    tell();
                }
            });
        });
    }

    private static Path part(String id) {
        return folder().resolve(id + ".part");
    }

    private static void tell() {
        if (Minecraft.getInstance().getConnection() != null) {
            told = received;
            PacketDistributor.sendToServer(new Messages.Wanted(downloading.id(), received));
        }
    }

    public static void onPiece(Messages.Piece piece) {
        if (downloading == null || !downloading.id().equals(piece.song()) || piece.start() != received || received + piece.bytes().length > downloading.size()) {
            return;
        }
        quiet = 0;
        received += piece.bytes().length;
        Messages.Song song = downloading;
        int mine = round;
        boolean last = received == song.size();
        WRITING.execute(() -> write(song, piece, last, mine));
        if (last || received - told >= TELL_EVERY) {
            tell();
        }
    }

    private static void write(Messages.Song song, Messages.Piece piece, boolean last, int mine) {
        Path part = part(song.id());
        boolean good = false;
        try {
            try (RandomAccessFile out = new RandomAccessFile(part.toFile(), "rw")) {
                out.seek(piece.start());
                out.write(piece.bytes());
            }
            if (last) {
                // The id is worked out from the file, so this also shows that every byte is right.
                good = SongLibrary.id(part).equals(song.id());
                if (good) {
                    Files.move(part, folder().resolve(song.id() + ".ogg"), StandardCopyOption.REPLACE_EXISTING);
                } else {
                    Files.delete(part);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Couldn't save a song", e);
            good = false;
        }
        if (last) {
            boolean done = good;
            Minecraft.getInstance().execute(() -> {
                if (done) {
                    ready.add(song.id());
                    LOGGER.info("{} downloaded a song of {} kB", Music.MOD_ID, song.size() / 1024);
                } else {
                    failed.merge(song.id(), 1, Integer::sum);
                }
                if (round == mine) {
                    downloading = null;
                }
            });
        }
    }
}
