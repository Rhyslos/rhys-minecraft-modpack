package com.rhyslos.music.client;

import com.mojang.logging.LogUtils;
import com.rhyslos.music.Music;
import com.rhyslos.music.MusicConfig;
import com.rhyslos.music.songs.BothEars;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.valueproviders.ConstantFloat;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import javax.sound.sampled.AudioFormat;

/** Plays a song straight from a file, a little at a time, and fades in and out. */
public class SongSound extends AbstractTickableSoundInstance {
    private final Path file;
    private float fade;
    private float target = 1;
    private float step;

    /** @param fadeIn how many ticks it takes to reach full volume */
    public SongSound(Path file, int fadeIn) {
        super(SoundEvent.createVariableRangeEvent(Music.id("song")), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.file = file;
        this.step = 1F / Math.max(fadeIn, 1);
        this.attenuation = Attenuation.NONE;
        this.relative = true;
        this.volume = 0;
    }

    public void fadeOut(int ticks) {
        target = 0;
        step = 1F / Math.max(ticks, 1);
    }

    @Override
    public void tick() {
        fade = Mth.approach(fade, target, step);
        volume = fade * MusicConfig.VOLUME.get().floatValue();
        if (target == 0 && fade == 0) {
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    /** There's no list of sounds with this one in it, so it makes its own entry. */
    @Override
    public WeighedSoundEvents resolve(SoundManager manager) {
        sound = new Sound(getLocation(), ConstantFloat.of(1), ConstantFloat.of(1), 1, Sound.Type.FILE, true, false, 16);
        return new WeighedSoundEvents(getLocation(), null);
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                InputStream in = new BufferedInputStream(Files.newInputStream(file), 65536);
                try {
                    return new InBothEars(new JOrbisAudioStream(in));
                } catch (Exception e) {
                    in.close();
                    throw e;
                }
            } catch (Exception e) {
                LogUtils.getLogger().warn("Couldn't play a song", e);
                return new Silence();
            }
        });
    }

    /** The setting is looked at all the time, so changing it is heard within a second or so. */
    private record InBothEars(AudioStream song) implements AudioStream {
        @Override
        public AudioFormat getFormat() {
            return song.getFormat();
        }

        @Override
        public ByteBuffer read(int size) throws IOException {
            ByteBuffer sound = song.read(size);
            if (sound != null && song.getFormat().getChannels() == 2 && !MusicConfig.STEREO.get()) {
                BothEars.mix(sound);
            }
            return sound;
        }

        @Override
        public void close() throws IOException {
            song.close();
        }
    }

    /** Ends right away, so the next song gets its turn. */
    private static class Silence implements AudioStream {
        @Override
        public AudioFormat getFormat() {
            return new AudioFormat(44100, 16, 1, true, false);
        }

        @Override
        public ByteBuffer read(int size) {
            return null;
        }

        @Override
        public void close() {
        }
    }
}
