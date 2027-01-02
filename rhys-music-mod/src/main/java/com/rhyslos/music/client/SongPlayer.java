package com.rhyslos.music.client;

import com.mojang.blaze3d.audio.Channel;
import com.rhyslos.music.Music;
import com.rhyslos.music.songs.Groups;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Places;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Decides what plays right now. Everyone's own game does this for itself. */
public final class SongPlayer {
    /** How long you have to listen before a song is unlocked. */
    private static final int HEARD = 100;
    /** How long you have to be somewhere else before the music follows, so borders don't flip back and forth. */
    private static final int AWAY = 120;
    private static final int FADE = 50;

    private static SongSound sound;
    private static volatile Channel channel;
    private static String playing;
    private static String last;
    private static int played;
    private static int away;
    private static int pause = 40;
    private static boolean toldServer;

    /** The player chose this one themselves, so it doesn't follow the biome. */
    private static boolean picked;
    private static boolean repeat;
    private static boolean paused;

    private static List<String> places = List.of();
    private static List<String> fitting = List.of();
    /** The ones that fit if only songs you know may play. */
    private static List<String> familiar = List.of();
    /** Started while there was nothing new to discover. Then it isn't cut short when that changes. */
    private static boolean resting;

    private SongPlayer() {
    }

    // What the screens show and do

    public static Messages.Song playing() {
        return playing == null ? null : SongFiles.song(playing);
    }

    public static int secondsPlayed() {
        return played / 20;
    }

    public static boolean isPicked() {
        return picked;
    }

    public static boolean isRepeating() {
        return repeat;
    }

    public static boolean isPaused() {
        return paused;
    }

    /** How many minutes it is until you can discover another song, or 0. */
    public static int minutesOfRest() {
        return PlayerStats.received(Music.REST, 0) <= 0 ? 0 : (int) Math.ceil(PlayerStats.received(Music.REST, 0) / 1200);
    }

    /** Until the server has said something, nothing new is played. */
    private static boolean isResting() {
        return PlayerStats.received(Music.REST, 1) > 0;
    }

    /** What the place you're in counts as, with the most special first. */
    public static List<String> places() {
        return places;
    }

    public static void pick(String song) {
        if (SongFiles.isReady(song) && !isMuted()) {
            stop(10);
            paused = false;
            picked = true;
            play(song);
        }
    }

    public static void followPlaces() {
        if (picked) {
            stop(20);
            picked = false;
            pause = 20;
        }
        repeat = false;
        paused = false;
    }

    public static void toggleRepeat() {
        repeat = !repeat;
    }

    public static void togglePause() {
        if (sound != null) {
            paused = !paused;
        }
    }

    public static void skip() {
        stop(10);
        paused = false;
        picked = false;
        pause = 10;
    }

    /** Stops for a little while, and then the music follows the biomes again. */
    public static void quiet() {
        skip();
        pause = 200;
    }

    /** Whether music or all sound is turned off in Minecraft's own settings. */
    public static boolean isMuted() {
        Options options = Minecraft.getInstance().options;
        return options.getSoundSourceVolume(SoundSource.MUSIC) <= 0 || options.getSoundSourceVolume(SoundSource.MASTER) <= 0;
    }

    public static void unmute() {
        Options options = Minecraft.getInstance().options;
        for (SoundSource source : List.of(SoundSource.MUSIC, SoundSource.MASTER)) {
            if (options.getSoundSourceVolume(source) <= 0) {
                options.getSoundSourceOptionInstance(source).set(0.5);
            }
        }
        options.save();
    }

    // Playing

    private static void play(String song) {
        Path file = SongFiles.file(song);
        if (file == null) {
            return;
        }
        playing = song;
        last = song;
        played = 0;
        away = 0;
        toldServer = false;
        resting = isResting();
        channel = null;
        sound = new SongSound(file, picked ? 10 : FADE);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    private static void stop(int fade) {
        if (sound != null) {
            if (paused && channel != null) {
                channel.unpause();
            }
            sound.fadeOut(fade);
        }
        sound = null;
        channel = null;
        playing = null;
    }

    public static void leave() {
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().stop(sound);
        }
        sound = null;
        channel = null;
        playing = null;
        picked = false;
        repeat = false;
        paused = false;
        pause = 40;
        places = List.of();
        fitting = List.of();
        familiar = List.of();
        SongFiles.leave();
    }

    /** The game tells which speaker a song got, which is needed to pause it. */
    public static void onStream(PlayStreamingSourceEvent event) {
        if (event.getSound() == sound) {
            channel = event.getChannel();
        }
    }

    /** Minecraft's own music stays quiet while there's a song for this place. */
    public static void onSelectMusic(SelectMusicEvent event) {
        if (Minecraft.getInstance().level == null ? MenuSong.file() != null : sound != null || fitting.stream().anyMatch(SongFiles::isReady)) {
            event.setMusic(null);
        }
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        if (minecraft.isPaused()) {
            playInPauseMenu(minecraft, player);
            return;
        }
        if (player.tickCount % 10 == 0) {
            places = findPlaces(player);
            familiar = findFitting(true);
            fitting = isResting() ? familiar : findFitting(false);
        }
        SongFiles.tick(fitting);
        if (player.tickCount % 20 == 0) {
            MenuSong.remember();
        }
        if (isMuted()) {
            // Nobody would hear it, so it doesn't count either.
            stop(1);
            picked = false;
            paused = false;
            return;
        }
        if (sound == null) {
            if (pause > 0) {
                pause--;
            } else {
                String next = choose(player.getRandom());
                if (next != null) {
                    play(next);
                }
            }
            return;
        }
        if (paused) {
            // Coming back from the pause menu starts every sound again, so this is done all the time.
            if (channel != null) {
                channel.pause();
            }
            return;
        }
        if (channel != null) {
            channel.unpause();
        }
        played++;
        if (played > 40 && !minecraft.getSoundManager().isActive(sound)) {
            ended(player.getRandom());
            return;
        }
        Messages.Song song = playing();
        if (!picked && !toldServer && song != null && !song.unlocked() && played >= Math.min(HEARD, song.seconds() * 20 / 2)) {
            toldServer = true;
            PacketDistributor.sendToServer(new Messages.Heard(playing));
        }
        if (!picked) {
            away = fitting.contains(playing) || resting && familiar.contains(playing) ? 0 : away + 1;
            boolean urgent = places.contains("raid") && !fitting.isEmpty();
            if (away > (urgent ? 10 : AWAY)) {
                stop(FADE);
                pause = urgent ? 0 : FADE;
            }
        }
    }

    /** Minecraft stops every sound when the game is paused, so this takes care of the song by itself. */
    private static void playInPauseMenu(Minecraft minecraft, LocalPlayer player) {
        if (sound == null) {
            String next = --pause > 0 || isMuted() ? null : choose(player.getRandom());
            if (next != null) {
                play(next);
            }
            return;
        }
        if (paused) {
            return;
        }
        sound.tick();
        if (channel != null) {
            channel.setVolume(Math.clamp(sound.getVolume() * minecraft.options.getSoundSourceVolume(SoundSource.MUSIC), 0, 1));
            channel.unpause();
        }
        Messages.Song song = playing();
        if (song != null && song.seconds() > 0 && ++played > song.seconds() * 20 + 20) {
            minecraft.getSoundManager().stop(sound);
            ended(player.getRandom());
        }
    }

    private static void ended(RandomSource random) {
        String song = playing;
        sound = null;
        channel = null;
        playing = null;
        if (repeat && song != null) {
            play(song);
        } else {
            // A little silence between songs.
            pause = picked ? 40 : 100 + random.nextInt(200);
            picked = false;
        }
    }

    /** Songs you haven't heard yet come up more often, but not right after you discovered one. */
    private static String choose(RandomSource random) {
        List<String> tickets = new ArrayList<>();
        List<String> here = fitting.stream().filter(SongFiles::isReady).toList();
        for (String id : here) {
            Messages.Song song = SongFiles.song(id);
            if (song == null || id.equals(last) && here.size() > 1 || !song.unlocked() && isResting()) {
                continue;
            }
            for (int i = 0; i < (song.unlocked() ? 1 : 3); i++) {
                tickets.add(id);
            }
        }
        return tickets.isEmpty() ? null : tickets.get(random.nextInt(tickets.size()));
    }

    // Where the player is

    private static List<String> findPlaces(LocalPlayer player) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        List<String> found = new ArrayList<>();
        int special = (int) PlayerStats.received(Music.PLACE, 0);
        if (special == Places.Place.RAID.ordinal()) {
            found.add("raid");
        }
        if (special == Places.Place.TAVERN.ordinal()) {
            found.add("tavern");
        }
        if (special >= Places.Place.VILLAGE.ordinal()) {
            found.add("village");
        }
        Holder<Biome> biome = level.getBiome(pos);
        String name = biome.unwrapKey().map(key -> key.location().toString()).orElse("");
        boolean hasSky = level.dimensionType().hasSkyLight();
        if (biome.is(Tags.Biomes.IS_CAVE)) {
            // One particular kind of cave comes before caves in general.
            found.add(name);
        }
        if (biome.is(Tags.Biomes.IS_CAVE) || hasSky && pos.getY() < level.getSeaLevel() - 8 && level.getBrightness(LightLayer.SKY, pos) == 0 && level.getBrightness(LightLayer.SKY, player.blockPosition().above()) == 0) {
            found.add("cave");
        }
        long time = level.getDayTime() % 24000;
        if (hasSky && time > 13000 && time < 23000) {
            found.add("night");
        }
        if (!found.contains(name)) {
            found.add(name);
        }
        String group = Groups.of(biome);
        if (!found.contains(group)) {
            found.add(group);
        }
        return found;
    }

    /** @param onlyKnown skips places where every song is still a secret */
    private static List<String> findFitting(boolean onlyKnown) {
        for (String place : places) {
            List<String> songs = SongFiles.songs().stream().filter(song -> song.places().contains(place) && (song.unlocked() || !onlyKnown)).map(Messages.Song::id).toList();
            if (!songs.isEmpty()) {
                return songs;
            }
        }
        return SongFiles.songs().stream().filter(song -> Groups.isAnywhere(song.places())).map(Messages.Song::id).toList();
    }

    public static void onUnlocked(Messages.Unlocked message) {
        SongFiles.onUnlocked(message);
        SystemToast.add(Minecraft.getInstance().getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.translatable("message.rhys_music.new_song"), Component.literal(message.name()));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.rhys_music.discovered", Component.literal(message.name()).withStyle(ChatFormatting.GOLD)), false);
        }
    }
}
