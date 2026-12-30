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
        SongFiles.useOwnFiles = false;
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
                    Scene.picture("62-set-up-songs");
                    SongPlayer.followPlaces();
                }
                when(isPlaying("Beep Night") && SongPlayer.secondsPlayed() >= 6, "follows the place again", minecraft::stop);
            }
            default -> {
            }
        }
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
