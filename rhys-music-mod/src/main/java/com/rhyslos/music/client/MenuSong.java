package com.rhyslos.music.client;

import com.mojang.logging.LogUtils;
import com.rhyslos.music.songs.Messages;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/**
 * The song on the main menu. There's no server to ask there, so the game remembers which one it was
 * the last time it was in a world that has one.
 */
public final class MenuSong {
    private static final RandomSource RANDOM = RandomSource.create();
    private static boolean loaded;
    /** Where the song is, seen from the game's folder, or empty. */
    private static String song = "";
    /** Which server chose it, so that only the same one can take it away again. */
    private static String from = "";
    private static SongSound sound;
    private static int played;
    private static int pause = 20;

    private MenuSong() {
    }

    private static Path game() {
        return FMLPaths.GAMEDIR.get().toAbsolutePath();
    }

    private static Path memory() {
        return game().resolve("rhys_music_downloads").resolve("main_menu.txt");
    }

    /** The song to play, or null. */
    public static Path file() {
        if (!loaded) {
            loaded = true;
            try {
                if (Files.exists(memory())) {
                    List<String> lines = Files.readAllLines(memory());
                    song = lines.isEmpty() ? "" : lines.get(0);
                    from = lines.size() < 2 ? "" : lines.get(1);
                }
            } catch (IOException e) {
                LogUtils.getLogger().warn("Couldn't read which song the main menu has", e);
            }
        }
        try {
            return song.isEmpty() ? null : game().resolve(song);
        } catch (InvalidPathException e) {
            song = "";
            return null;
        }
    }

    public static boolean isPlaying() {
        return sound != null;
    }

    /** Called now and then in a world. */
    static void remember() {
        if (!SongFiles.isKnown()) {
            return;
        }
        file();
        Minecraft minecraft = Minecraft.getInstance();
        String here = minecraft.hasSingleplayerServer() ? "own" : minecraft.getCurrentServer() == null ? "other" : minecraft.getCurrentServer().ip;
        Messages.Song chosen = SongFiles.menuSong();
        if (chosen == null) {
            if (!song.isEmpty() && here.equals(from)) {
                save("", "");
            }
            return;
        }
        Path file = SongFiles.file(chosen.id());
        if (file == null) {
            // It's still on its way.
            return;
        }
        file = file.toAbsolutePath();
        String path = (file.startsWith(game()) ? game().relativize(file) : file).toString();
        if (!path.equals(song) || !here.equals(from)) {
            save(path, here);
        }
    }

    private static void save(String path, String here) {
        song = path;
        from = here;
        try {
            Files.createDirectories(memory().getParent());
            Files.writeString(memory(), path + "\n" + here + "\n");
        } catch (IOException e) {
            LogUtils.getLogger().warn("Couldn't save which song the main menu has", e);
        }
    }

    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null || SongPlayer.isMuted()) {
            if (sound != null) {
                sound.fadeOut(20);
                sound = null;
            }
            pause = 20;
            return;
        }
        // Sounds only work when the game has finished loading.
        if (minecraft.getOverlay() != null || minecraft.screen == null) {
            return;
        }
        if (sound != null) {
            if (++played > 40 && !minecraft.getSoundManager().isActive(sound)) {
                // A few seconds of silence before it starts over.
                sound = null;
                pause = 80 + RANDOM.nextInt(80);
            }
        } else if (pause > 0) {
            pause--;
        } else {
            Path file = file();
            if (file == null || !Files.isRegularFile(file)) {
                // Taken away, so Minecraft's own music may play again.
                song = "";
                return;
            }
            played = 0;
            sound = new SongSound(file, 20);
            minecraft.getSoundManager().play(sound);
        }
    }
}
