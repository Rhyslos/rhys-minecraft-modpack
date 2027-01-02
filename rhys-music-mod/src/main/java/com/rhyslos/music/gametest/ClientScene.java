package com.rhyslos.music.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.music.Music;
import com.rhyslos.music.MusicConfig;
import com.rhyslos.music.client.MenuSong;
import com.rhyslos.music.client.MusicScreen;
import com.rhyslos.music.client.SetUpScreen;
import com.rhyslos.music.client.SongFiles;
import com.rhyslos.music.client.SongPlayer;
import com.rhyslos.music.songs.Groups;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.rhylib.scene.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Plays beeps that the build makes, and records what comes out of the speakers.
 * build-setup/test_music.py makes the beeps and listens to the recording afterwards.
 */
@EventBusSubscriber(modid = Music.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static int step;
    private static int waited;
    private static boolean leaving;
    private static int menu;
    private static boolean settings;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        SongFiles.useOwnFiles = false;
        if (leaving) {
            onMainMenu();
            return;
        }
        int time = Scene.tick(Music.MOD_ID);
        if (time < 40) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (++waited > 2400) {
            Scene.picture("stuck");
            throw new IllegalStateException("Got stuck at step " + step + " with " + SongPlayer.playing() + " in " + SongPlayer.places());
        }
        switch (step) {
            case 0 -> {
                Scene.prepare();
                next("started");
            }
            // Every song has to come over the network first.
            case 1 -> {
                if (SongFiles.songs().size() >= 13 && SongFiles.songs().stream().allMatch(song -> SongFiles.isReady(song.id()))) {
                    put("Beep Plains", "plains", "forest");
                    put("Beep Night", "night");
                    put("Beep Desert", "desert");
                    next("downloaded " + SongFiles.songs().size() + " songs, with problems " + SongFiles.problems());
                }
            }
            case 2 -> when(isPlaying("Beep Plains") && SongPlayer.secondsPlayed() >= 2, "plays in plains", () -> minecraft.setScreen(new MusicScreen()));
            case 3 -> {
                if (waited == 10) {
                    Scene.picture("60-music-player-locked");
                }
                when(song("Beep Plains").unlocked() && waited > 40, "unlocked", () -> Scene.picture("61-music-player"));
            }
            case 4 -> {
                if (waited == 1) {
                    SongPlayer.togglePause();
                }
                when(waited == 100 && isPlaying("Beep Plains"), "paused for five seconds", SongPlayer::togglePause);
            }
            case 5 -> {
                // Opening the pause menu shouldn't stop it. The recording would have a hole in it.
                if (waited == 20) {
                    minecraft.setScreen(null);
                    minecraft.pauseGame(false);
                }
                if (waited == 130 && !minecraft.isPaused()) {
                    throw new IllegalStateException("The game should be paused, with " + minecraft.screen);
                }
                when(waited == 140, "went on", () -> {
                minecraft.setScreen(null);
                Scene.run("time set 18000");
                });
            }
            case 6 -> {
                // Just found a song, so the new one for the night has to wait, and the known one goes on.
                if (waited < 300 && !isPlaying("Beep Plains")) {
                    throw new IllegalStateException("It should rest after a discovery, but plays " + SongPlayer.playing());
                }
                if (waited == 200) {
                    minecraft.setScreen(new MusicScreen());
                }
                if (waited == 210) {
                    Scene.picture("61-resting");
                    minecraft.setScreen(null);
                }
                if (waited == 300) {
                    MusicConfig.DISCOVERY_REST.set(0);
                }
                if (isPlaying("Beep Night") && SongPlayer.secondsPlayed() == 7) {
                    Scene.picture("68-discovered");
                }
                when(isPlaying("Beep Night") && SongPlayer.secondsPlayed() >= 12 && song("Beep Night").unlocked(), "changed at night", () -> {
                SongPlayer.pick(song("Beep Plains").id());
            });
            }
            case 7 -> when(isPlaying("Beep Plains") && SongPlayer.isPicked() && SongPlayer.secondsPlayed() >= 10, "plays my own pick at night", () -> minecraft.setScreen(new SetUpScreen()));
            case 8 -> {
                // Listen starts another song, from the button next to it.
                if (waited == 10) {
                    Scene.picture("62-set-up-songs");
                    click(minecraft, 16, 0);
                }
                when(waited > 10 && isPlaying("Beep Desert") && SongPlayer.secondsPlayed() >= 6, "listens to a song", () -> {
                    Scene.picture("63-listening");
                    press(minecraft, "Stop");
                });
            }
            case 9 -> {
                if (waited == 1 && SongPlayer.playing() != null) {
                    throw new IllegalStateException("Stop should stop the song");
                }
                if (waited == 60) {
                    minecraft.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
                }
                if (waited == 70) {
                    Scene.picture("64-music-is-off");
                    press(minecraft, "Turn it on");
                }
                when(waited == 80 && !SongPlayer.isMuted(), "turned the music on", () -> {
                    // The second song, and then its tick box for the main menu.
                    click(minecraft, 60, 1);
                    int wide = Math.min(minecraft.screen.width - 6, 420);
                    minecraft.screen.mouseClicked((minecraft.screen.width - wide) / 2.0 + wide * 2 / 5 + 12, Math.max((minecraft.screen.height - 236) / 2, 0) + 56, 0);
                });
            }
            case 10 -> when(waited > 40 && song("Beep Menu").places().equals(List.of("menu")), "has a song for the main menu", () -> {
                Scene.picture("65-main-menu-song");
            });
            case 11 -> {
                if (waited == 1) {
                    clickPlace(minecraft, 11);
                }
                if (waited == 5) {
                    "cherry".chars().forEach(letter -> minecraft.screen.charTyped((char) letter, 0));
                }
                if (waited == 10) {
                    clickPlace(minecraft, 0);
                }
                when(waited > 30 && song("Beep Menu").places().equals(List.of("menu", "minecraft:cherry_grove")), "has one particular biome", () -> {
                    Scene.picture("67-one-biome");
                    minecraft.screen.onClose();
                });
            }
            case 12 -> {
                if (waited == 1) {
                    int wide = Math.min(minecraft.screen.width - 6, 420);
                    minecraft.screen.mouseClicked((minecraft.screen.width + wide) / 2.0 - 40, Math.max((minecraft.screen.height - 236) / 2, 0) + 56, 0);
                }
                if (waited == 18) {
                    if (!song("Beep Menu").places().contains(Groups.KNOWN)) {
                        throw new IllegalStateException("It should be known from the start, but has " + song("Beep Menu").places());
                    }
                    Scene.picture("67-known-from-start");
                }
                when(waited == 20, "left the world", () -> {
                leaving = true;
                minecraft.tell(() -> {
                    minecraft.level.disconnect();
                    minecraft.disconnect();
                    minecraft.setScreen(new TitleScreen());
                });
                });
            }
            default -> {
            }
        }
    }

    /** There's no world here, so the scene has no clock of its own. */
    private static void onMainMenu() {
        Minecraft minecraft = Minecraft.getInstance();
        if (settings && ++menu > 320) {
            Scene.picture("69-sound-settings");
            minecraft.stop();
            return;
        }
        if (settings || minecraft.level != null || !(minecraft.screen instanceof TitleScreen)) {
            return;
        }
        if (++menu == 300) {
            if (!MenuSong.isPlaying()) {
                throw new IllegalStateException("The main menu should have a song, from " + MenuSong.file());
            }
            Scene.picture("66-main-menu");
            minecraft.setScreen(new SoundOptionsScreen(minecraft.screen, minecraft.options));
            settings = true;
            minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0, minecraft.screen.height / 2.0, 0, -50);
            LogUtils.getLogger().info("rhys_music scene: plays on the main menu");
        }
    }

    /** @param x how far into the list of songs */
    private static void click(Minecraft minecraft, int x, int row) {
        int wide = Math.min(minecraft.screen.width - 6, 420);
        minecraft.screen.mouseClicked((minecraft.screen.width - wide) / 2.0 + x, Math.max((minecraft.screen.height - 236) / 2, 0) + 63 + row * 14 + 7, 0);
    }

    private static void clickPlace(Minecraft minecraft, int row) {
        int wide = Math.min(minecraft.screen.width - 6, 420);
        minecraft.screen.mouseClicked((minecraft.screen.width - wide) / 2.0 + wide * 2 / 5 + 12, Math.max((minecraft.screen.height - 236) / 2, 0) + 67 + row * 11 + 5, 0);
    }

    private static void press(Minecraft minecraft, String text) {
        for (var child : List.copyOf(minecraft.screen.children())) {
            if (child instanceof Button button && button.visible && button.active && button.getMessage().getString().equals(text)) {
                minecraft.screen.mouseClicked(button.getX() + 5, button.getY() + 5, 0);
                return;
            }
        }
        throw new IllegalStateException("There's no button that says " + text);
    }

    private static void when(boolean done, String what, Runnable then) {
        if (done) {
            then.run();
            next(what);
        }
    }

    private static void next(String what) {
        LogUtils.getLogger().info("rhys_music scene: {}", what);
        step++;
        waited = 0;
    }

    private static Messages.Song song(String name) {
        return SongFiles.songs().stream().filter(song -> song.name().equals(name)).findFirst().orElseThrow();
    }

    private static boolean isPlaying(String name) {
        return SongPlayer.playing() != null && SongPlayer.playing().name().equals(name);
    }

    private static void put(String name, String... places) {
        PacketDistributor.sendToServer(new Messages.SetPlaces(song(name).id(), List.of(places)));
    }
}
