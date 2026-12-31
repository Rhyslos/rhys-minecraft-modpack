package com.rhyslos.music.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.music.Music;
import com.rhyslos.music.client.MusicScreen;
import com.rhyslos.music.client.SetUpScreen;
import com.rhyslos.music.client.SongFiles;
import com.rhyslos.music.client.SongPlayer;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.rhylib.scene.Scene;
import net.minecraft.client.Minecraft;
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

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        SongFiles.useOwnFiles = step >= 8;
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
                if (SongFiles.songs().size() >= 12 && SongFiles.songs().stream().allMatch(song -> SongFiles.isReady(song.id()))) {
                    put("Beep Plains", "plains", "forest");
                    put("Beep Night", "night");
                    put("Beep Desert", "desert");
                    next("downloaded " + SongFiles.songs().size() + " songs, with problems " + SongFiles.problems());
                }
            }
            case 2 -> when(isPlaying("Beep Plains") && SongPlayer.secondsPlayed() >= 6, "plays in plains", () -> minecraft.setScreen(new MusicScreen()));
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
            case 5 -> when(waited == 80, "went on", () -> Scene.run("time set 18000"));
            case 6 -> when(isPlaying("Beep Night") && SongPlayer.secondsPlayed() >= 12 && song("Beep Night").unlocked(), "changed at night", () -> SongPlayer.pick(song("Beep Plains").id()));
            case 7 -> when(isPlaying("Beep Plains") && SongPlayer.isPicked() && SongPlayer.secondsPlayed() >= 10, "plays my own pick at night", () -> minecraft.setScreen(new SetUpScreen()));
            case 8 -> {
                if (waited == 10) {
                    SongPlayer.followPlaces();
                }
                if (waited == 60 || waited == 260) {
                    click(minecraft, 3);
                    report(minecraft, "right after Listen " + waited);
                }
                if (waited == 200) {
                    report(minecraft, "7 seconds later");
                    Scene.picture("63-listening");
                    SongPlayer.skip();
                    minecraft.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0);
                }
                if (waited == 262 || waited == 400) {
                    report(minecraft, "music slider at 0, " + waited);
                }
                when(waited == 420, "done", minecraft::stop);
            }
            default -> {
            }
        }
    }

    private static void click(Minecraft minecraft, int row) {
        var screen = minecraft.screen;
        int left = (screen.width - 320) / 2, top = (screen.height - 220) / 2;
        screen.mouseClicked(left + 40, top + 44 + row * 13 + 5, 0);
        for (var child : screen.children()) {
            if (child instanceof net.minecraft.client.gui.components.Button button && button.getMessage().getString().equals("Listen")) {
                boolean hit = screen.mouseClicked(button.getX() + 20, button.getY() + 9, 0);
                LogUtils.getLogger().info("rhys_music LISTEN active {} hit {}", button.active, hit);
            }
        }
    }

    private static void report(Minecraft minecraft, String when) {
        LogUtils.getLogger().info("rhys_music LISTEN {}: {} at {} s, picked {}, places {}", when, SongPlayer.playing() == null ? "nothing" : SongPlayer.playing().name(), SongPlayer.secondsPlayed(), SongPlayer.isPicked(), SongPlayer.places());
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
