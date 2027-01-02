package com.rhyslos.music.gametest;

import java.util.ArrayList;
import com.rhyslos.music.Music;
import com.rhyslos.music.songs.BothEars;
import com.rhyslos.music.songs.Groups;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.music.songs.OggInfo;
import com.rhyslos.music.songs.SongLibrary;
import com.rhyslos.music.songs.SongSender;
import com.rhyslos.music.songs.SongServer;
import com.rhyslos.music.songs.UnlockedSongs;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.rhyslos.music.gametest.TestHelp.player;

@GameTestHolder(Music.MOD_ID)
@PrefixGameTestTemplate(false)
public class MusicTests {
    /** The first and last bits of a song, with nothing to hear in between. */
    private static byte[] song(int seconds, int filler) {
        ByteBuffer bytes = ByteBuffer.allocate(58 + filler + 28).order(ByteOrder.LITTLE_ENDIAN);
        bytes.put(0, "OggS".getBytes(StandardCharsets.US_ASCII));
        bytes.put(28, (byte) 1);
        bytes.put(29, "vorbis".getBytes(StandardCharsets.US_ASCII));
        bytes.put(39, (byte) 2);
        bytes.putInt(40, 44100);
        bytes.put(58 + filler, "OggS".getBytes(StandardCharsets.US_ASCII));
        bytes.putLong(58 + filler + 6, 44100L * seconds);
        return bytes.array();
    }

    private static Path folder() throws IOException {
        return Files.createTempDirectory("rhys_music_test");
    }

    @GameTest(template = "empty")
    public static void lostPiecesAreSentAgain(GameTestHelper helper) {
        UUID player = UUID.randomUUID();
        List<Integer> starts = new ArrayList<>();
        SongSender sender = new SongSender((to, id, file, start, length) -> starts.add(start));
        SongLibrary.Entry song = new SongLibrary.Entry("a", "A", Path.of("a"), 3_000_001, 100);
        sender.onWanted(player, song, 0);
        for (int i = 0; i < 60; i++) {
            sender.tick(600);
        }
        int before = starts.size();
        // Nothing came through, so it asks from the start again.
        sender.onWanted(player, song, 0);
        for (int i = 0; i < 20; i++) {
            sender.tick(600);
        }
        helper.assertTrue(starts.size() > before && starts.get(before) == 0, "it should start over, but sent " + starts.subList(before, starts.size()));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void readsTheFolder(GameTestHelper helper) throws IOException {
        Path root = folder();
        SongLibrary library = new SongLibrary(root);
        Files.write(library.folder().resolve("Beep Two.ogg"), song(125, 100));
        Files.write(library.folder().resolve("beep one.ogg"), song(61, 200));
        Files.write(library.folder().resolve("The same again.ogg"), song(61, 200));
        Files.writeString(library.folder().resolve("Wrong kind.mp3"), "nothing");
        Files.writeString(library.folder().resolve("Not really.ogg"), "nothing");
        helper.assertTrue(library.scan(), "Found nothing");
        List<String> names = library.songs().values().stream().map(SongLibrary.Entry::name).toList();
        helper.assertTrue(names.equals(List.of("beep one", "Beep Two")), "Found " + names);
        helper.assertTrue(library.songs().values().iterator().next().seconds() == 61, "Wrong length");
        helper.assertTrue(library.problems().size() == 2, "Problems: " + library.problems());
        helper.assertFalse(library.scan(), "Something changed by itself");

        // A file that's still being copied has to wait until it stops growing.
        Path late = library.folder().resolve("Late.ogg");
        Files.write(late, song(10, 50));
        helper.assertFalse(library.scan(), "Took a file that was being copied");
        Files.write(late, song(10, 5000));
        helper.assertFalse(library.scan(), "Took a file that was still growing");
        helper.assertTrue(library.scan() && library.songs().size() == 3, "Never took the new file");
        Files.delete(late);
        helper.assertTrue(library.scan() && library.songs().size() == 2, "Still has the removed file");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placesSurviveRenaming(GameTestHelper helper) throws IOException {
        Path root = folder();
        SongLibrary library = new SongLibrary(root);
        Files.write(library.folder().resolve("Old name.ogg"), song(30, 10));
        library.scan();
        String id = library.songs().keySet().iterator().next();
        library.setPlaces(id, List.of("night", "minecraft:cherry_grove", "forest", "forest", "Not A Place!"));
        helper.assertTrue(library.places(id).equals(List.of("forest", "minecraft:cherry_grove", "night")), "Saved " + library.places(id));

        Files.move(library.folder().resolve("Old name.ogg"), library.folder().resolve("New name.ogg"));
        SongLibrary again = new SongLibrary(root);
        again.scan();
        helper.assertTrue(again.songs().get(id).name().equals("New name") && again.places(id).size() == 3, "Forgot where it plays");

        // Someone made a mistake in the file. It's kept, and the mod still starts.
        Files.writeString(root.resolve("places.json"), "[{oops");
        SongLibrary broken = new SongLibrary(root);
        helper.assertTrue(broken.places(id).isEmpty() && Files.exists(root.resolve("places-broken.json")), "Didn't keep the broken file");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bothEarsHearTheSame(GameTestHelper helper) {
        ByteBuffer sound = ByteBuffer.allocateDirect(12).order(ByteOrder.LITTLE_ENDIAN);
        for (int sample : new int[]{1000, 0, -30000, -32768, 500, -500}) {
            sound.putShort((short) sample);
        }
        sound.flip();
        BothEars.mix(sound);
        helper.assertTrue(sound.remaining() == 12, "no sound should get lost");
        int[] wanted = {500, 500, -31384, -31384, 0, 0};
        for (int i = 0; i < wanted.length; i++) {
            helper.assertTrue(sound.getShort(i * 2) == wanted[i], "sample " + i + " should be " + wanted[i] + ", not " + sound.getShort(i * 2));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyOneSongOnTheMainMenu(GameTestHelper helper) throws IOException {
        Path root = folder();
        SongLibrary library = new SongLibrary(root);
        Files.write(library.folder().resolve("One.ogg"), song(30, 10));
        Files.write(library.folder().resolve("Two.ogg"), song(30, 20));
        library.scan();
        List<String> ids = List.copyOf(library.songs().keySet());
        library.setPlaces(ids.get(0), List.of(Groups.MENU, "night"));
        library.setPlaces(ids.get(1), List.of(Groups.MENU));
        SongLibrary again = new SongLibrary(root);
        helper.assertTrue(again.places(ids.get(0)).equals(List.of("night")), "the first song should only have lost the menu, but has " + again.places(ids.get(0)));
        helper.assertTrue(again.places(ids.get(1)).equals(List.of(Groups.MENU)), "the second song should have the menu, but has " + again.places(ids.get(1)));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sendsAtTheRightSpeed(GameTestHelper helper) {
        UUID fast = UUID.randomUUID();
        UUID slow = UUID.randomUUID();
        Map<UUID, Integer> got = new HashMap<>();
        SongSender[] sender = new SongSender[1];
        SongLibrary.Entry song = new SongLibrary.Entry("a", "A", Path.of("a"), 3_000_001, 100);
        sender[0] = new SongSender((player, id, file, start, length) -> {
            helper.assertTrue(start == got.getOrDefault(player, 0), "Pieces came in the wrong order");
            got.merge(player, length, Integer::sum);
        });
        sender[0].onWanted(fast, song, 0);
        sender[0].onWanted(slow, song, 0);
        for (int second = 1; second <= 20; second++) {
            int before = got.values().stream().mapToInt(Integer::intValue).sum();
            for (int tick = 0; tick < 20; tick++) {
                sender[0].tick(600);
                // One keeps telling how far they've got, and the other never answers.
                sender[0].onWanted(fast, song, got.getOrDefault(fast, 0));
            }
            int sent = got.values().stream().mapToInt(Integer::intValue).sum() - before;
            helper.assertTrue(sent <= 640 * 1024, "Sent " + sent / 1024 + " kB in a second");
        }
        helper.assertTrue(got.get(fast) == song.size(), "Only sent " + got.get(fast));
        helper.assertTrue(got.get(slow) == SongSender.ON_THE_WAY, "Kept sending to someone who didn't answer: " + got.get(slow));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lockedSongsStaySecret(GameTestHelper helper) throws IOException {
        SongLibrary library = new SongLibrary(folder());
        Files.write(library.folder().resolve("Secret.ogg"), song(30, 77));
        library.scan();
        String id = library.songs().keySet().iterator().next();
        library.setPlaces(id, List.of("swamp"));
        ServerPlayer player = player(helper, Items.AIR);
        Messages.Song locked = SongServer.list(player, library, false).songs().getFirst();
        helper.assertTrue(locked.name().isEmpty() && !locked.unlocked() && locked.places().equals(List.of("swamp")), "Showed " + locked);
        helper.assertTrue(SongServer.list(player, library, true).songs().getFirst().name().equals("Secret"), "Those who set it up can't see the name");

        UnlockedSongs unlocked = UnlockedSongs.of(player.server);
        helper.assertTrue(unlocked.unlock(player.getUUID(), id) && !unlocked.unlock(player.getUUID(), id), "Unlocked twice");
        helper.assertTrue(SongServer.list(player, library, false).songs().getFirst().name().equals("Secret"), "Still a secret");
        UnlockedSongs again = UnlockedSongs.load(unlocked.save(new CompoundTag(), player.registryAccess()), player.registryAccess());
        helper.assertTrue(again.has(player.getUUID(), id), "Forgot after a restart");
        helper.succeed();
    }

    /** Walking back and forth between biomes doesn't give a new song each time. */
    @GameTest(template = "empty")
    public static void discoveriesTakeTime(GameTestHelper helper) {
        UnlockedSongs songs = new UnlockedSongs();
        UUID player = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        long rest = 24000;
        helper.assertTrue(songs.rest(player, 1000, rest) == 0 && songs.discover(player, "a", 1000, rest), "The first one should come right away");
        helper.assertFalse(songs.discover(player, "b", 1200, rest), "Discovered two songs in ten seconds");
        helper.assertTrue(songs.rest(player, 1200, rest) == rest - 200 && !songs.has(player, "b"), "Waits " + songs.rest(player, 1200, rest));
        helper.assertTrue(songs.discover(friend, "b", 1200, rest), "Has to wait for someone else");

        // Leaving and coming back doesn't help, and hearing something you have doesn't make it longer.
        UnlockedSongs again = UnlockedSongs.load(songs.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(again.has(player, "a") && !again.discover(player, "b", 24999, rest) && !again.discover(player, "a", 25000, rest), "Forgot the time after a restart");
        helper.assertTrue(again.rest(player, 25000, rest) == 0 && again.discover(player, "b", 25000, rest), "Never gets another one");
        helper.assertTrue(again.discover(player, "c", 25001, 0), "Can't be turned off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void someSongsAreKnownFromTheStart(GameTestHelper helper) throws IOException {
        Path root = folder();
        SongLibrary library = new SongLibrary(root);
        Files.write(library.folder().resolve("Everyday.ogg"), song(30, 91));
        library.scan();
        String id = library.songs().keySet().iterator().next();
        library.setPlaces(id, List.of("plains", Groups.KNOWN));
        ServerPlayer player = player(helper, Items.AIR);
        Messages.Song known = SongServer.list(player, new SongLibraryAgain(root).library(), false).songs().getFirst();
        helper.assertTrue(known.unlocked() && known.name().equals("Everyday"), "Still a secret: " + known);
        library.setPlaces(id, List.of("plains"));
        helper.assertFalse(SongServer.list(player, library, false).songs().getFirst().unlocked(), "Stays known after it's turned off");
        helper.assertTrue(Groups.isAnywhere(List.of(Groups.KNOWN)) && !Groups.isAnywhere(List.of(Groups.KNOWN, "plains")) && !Groups.isAnywhere(List.of()), "Plays in the wrong places");
        helper.succeed();
    }

    /** The same folder after a restart. */
    private record SongLibraryAgain(Path root) {
        SongLibrary library() {
            SongLibrary library = new SongLibrary(root);
            library.scan();
            return library;
        }
    }

    @GameTest(template = "empty")
    public static void onlyOwnersSetUpSongs(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.assertFalse(SongServer.canEdit(player), "Anyone can change the songs");
        player.server.getPlayerList().getOps().add(new ServerOpListEntry(player.getGameProfile(), 4, false));
        boolean can = SongServer.canEdit(player);
        player.server.getPlayerList().deop(player.getGameProfile());
        helper.assertTrue(can, "An operator can't change the songs");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void biomesAreSorted(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Map<ResourceKey<Biome>, String> wanted = new HashMap<>(Map.of(Biomes.PLAINS, "plains", Biomes.SUNFLOWER_PLAINS, "plains", Biomes.BIRCH_FOREST, "forest", Biomes.DARK_FOREST, "forest", Biomes.OLD_GROWTH_PINE_TAIGA, "taiga",
                Biomes.SNOWY_TAIGA, "snow", Biomes.ICE_SPIKES, "snow", Biomes.MANGROVE_SWAMP, "swamp", Biomes.WINDSWEPT_HILLS, "mountain", Biomes.FROZEN_OCEAN, "ocean"));
        wanted.putAll(Map.of(Biomes.BAMBOO_JUNGLE, "jungle", Biomes.DESERT, "desert", Biomes.ERODED_BADLANDS, "badlands", Biomes.SAVANNA_PLATEAU, "savanna", Biomes.MUSHROOM_FIELDS, "mushroom", Biomes.WARPED_FOREST, "nether", Biomes.END_HIGHLANDS, "end",
                Biomes.LUSH_CAVES, "cave", Biomes.DEEP_DARK, "cave", Biomes.RIVER, "river"));
        StringBuilder wrong = new StringBuilder();
        wanted.forEach((key, group) -> {
            Holder<Biome> biome = biomes.getHolderOrThrow(key);
            if (!Groups.of(biome).equals(group)) {
                wrong.append(key.location()).append(" is ").append(Groups.of(biome)).append("; ");
            }
        });
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lengthsAreRight(GameTestHelper helper) throws IOException {
        Path file = folder().resolve("song.ogg");
        Files.write(file, song(200, 200_000));
        helper.assertTrue(OggInfo.seconds(file) == 200, "Got " + OggInfo.seconds(file));
        Files.write(file, new byte[3]);
        helper.assertTrue(OggInfo.seconds(file) == -1, "A tiny file counts as a song");
        helper.succeed();
    }
}
