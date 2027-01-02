package com.rhyslos.atlas.gametest;

import com.rhyslos.atlas.Atlas;
import com.rhyslos.atlas.AtlasConfig;
import com.rhyslos.atlas.AtlasItem;
import com.rhyslos.atlas.CartographerWork;
import com.rhyslos.atlas.map.AtlasMap;
import com.rhyslos.atlas.map.AtlasStore;
import com.rhyslos.atlas.map.DimensionMap;
import com.rhyslos.atlas.map.MapSharing;
import com.rhyslos.atlas.map.MapTile;
import com.rhyslos.atlas.map.Mark;
import com.rhyslos.atlas.map.Messages;
import com.rhyslos.atlas.map.Surveying;
import com.rhyslos.atlas.party.Parties;
import com.rhyslos.atlas.party.PartyMessages;
import com.rhyslos.atlas.party.PartyServer;
import com.rhyslos.rhylib.shared.Cartography;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.rhyslos.atlas.gametest.TestHelp.player;

@GameTestHolder(Atlas.MOD_ID)
@PrefixGameTestTemplate(false)
public class AtlasTests {
    private static ItemStack give(ServerPlayer player) {
        ItemStack book = new ItemStack(Atlas.ATLAS.get());
        AtlasItem.id(book);
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).isEmpty()) {
                player.getInventory().setItem(i, book);
                return player.getInventory().getItem(i);
            }
        }
        throw new IllegalStateException("No room");
    }

    private static DimensionMap map(ServerPlayer player, ItemStack book) {
        return AtlasStore.map(player.server, AtlasItem.id(book)).in(player.level().dimension().location());
    }

    @GameTest(template = "empty")
    public static void drawsWhereYouWalk(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemStack book = give(player);
        Surveying.survey(player);
        ChunkPos here = player.chunkPosition();
        int size = map(player, book).size();
        helper.assertTrue(map(player, book).isSeen(here) && map(player, book).tile(here) == MapTile.PLAINS, "Drew " + map(player, book).tile(here));
        helper.assertFalse(map(player, book).isSeen(new ChunkPos(here.x + 60, here.z)), "Drew something far away");
        int changes = map(player, book).changes();
        Surveying.survey(player);
        helper.assertTrue(map(player, book).size() >= size && (map(player, book).size() > size || map(player, book).changes() == changes), "Drew the same thing twice");
        helper.succeed();
    }

    /** You never have to walk somewhere twice because the book was at home, or because you lost it. */
    @GameTest(template = "empty")
    public static void youRememberWithoutABook(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ChunkPos here = player.chunkPosition();
        ChunkPos far = new ChunkPos(here.x + 90, here.z);
        ResourceLocation nether = ResourceLocation.withDefaultNamespace("the_nether");
        Surveying.survey(player);
        helper.assertTrue(AtlasStore.books(player).isEmpty() && AtlasStore.memory(player).in(player.level().dimension().location()).isSeen(here), "Nothing was remembered");
        AtlasStore.memory(player).in(player.level().dimension().location()).draw(far, MapTile.SWAMP, new int[]{7}, false);
        AtlasStore.memory(player).in(nether).draw(far, MapTile.WARPED, new int[0], false);

        ItemStack first = give(player);
        Surveying.survey(player);
        helper.assertTrue(map(player, first).isSeen(here) && map(player, first).tile(far) == MapTile.SWAMP && map(player, first).roads(far).length == 1
                && AtlasStore.map(player.server, AtlasItem.id(first)).in(nether).tile(far) == MapTile.WARPED, "The first book is missing something");

        // Notes belong to the book, and so does what someone else has drawn in it.
        map(player, first).mark(new Mark(DimensionMap.newKey(), "house", "Home", 3, 4));
        map(player, first).draw(new ChunkPos(here.x, here.z + 90), MapTile.DESERT, new int[0], true);
        Surveying.survey(player);
        player.getInventory().clearContent();
        Surveying.survey(player);
        ItemStack second = give(player);
        Surveying.survey(player);
        helper.assertTrue(map(player, second).isSeen(here) && map(player, second).isSeen(far), "Losing the book lost the land");
        helper.assertTrue(map(player, second).marks().values().stream().noneMatch(Mark::isOwn) && map(player, second).tile(new ChunkPos(here.x, here.z + 90)) == MapTile.EMPTY, "Remembered something that was only in the book");
        helper.succeed();
    }

    /** Land you've only heard about still counts as unknown on the map, so the player's game has to know the difference. */
    @GameTest(template = "empty")
    public static void hearsayLooksDifferent(GameTestHelper helper) {
        DimensionMap map = new DimensionMap();
        map.draw(new ChunkPos(1, 1), MapTile.DESERT, new int[0], true);
        byte heard = Surveying.newTiles(UUID.randomUUID(), ResourceLocation.withDefaultNamespace("overworld"), map, 0).getFirst().tiles()[0];
        map.draw(new ChunkPos(1, 1), MapTile.DESERT, new int[0], false);
        byte seen = Surveying.newTiles(UUID.randomUUID(), ResourceLocation.withDefaultNamespace("overworld"), map, 0).getFirst().tiles()[0];
        helper.assertTrue(heard < 0 && (heard & 127) == MapTile.DESERT.ordinal() && seen == MapTile.DESERT.ordinal(), "Sent " + heard + " and " + seen);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeWorks(GameTestHelper helper) {
        helper.assertTrue(TestHelp.hasRecipe(helper, Atlas.id("atlas")), "No recipe");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void copiesGoTheirOwnWay(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemStack book = give(player);
        map(player, book).draw(new ChunkPos(1, 2), MapTile.SWAMP, new int[]{5}, false);
        map(player, book).mark(new Mark(DimensionMap.newKey(), "house", "Home", 3, 4));
        Cartography.atlases().copy(player);
        List<ItemStack> books = AtlasStore.books(player);
        helper.assertTrue(books.size() == 2 && Cartography.atlases().count(player) == 2, "Has " + books.size() + " books");
        DimensionMap copy = map(player, books.get(1));
        helper.assertTrue(copy.tile(new ChunkPos(1, 2)) == MapTile.SWAMP && copy.roads(new ChunkPos(1, 2)).length == 1 && copy.marks().size() == 1, "The copy isn't complete");
        copy.draw(new ChunkPos(9, 9), MapTile.DESERT, new int[0], false);
        helper.assertTrue(map(player, books.get(0)).tile(new ChunkPos(9, 9)) == MapTile.EMPTY, "The original changed too");
        helper.succeed();
    }

    /** Two friends link their atlases, and one of them links with a third friend later. */
    @GameTest(template = "empty")
    public static void linkedAtlasesShareEverything(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemStack mine = give(player);
        ItemStack friends = give(player);
        map(player, mine).draw(new ChunkPos(0, 0), MapTile.FOREST, new int[0], false);
        map(player, friends).draw(new ChunkPos(5, 5), MapTile.JUNGLE, new int[0], false);
        map(player, mine).mark(new Mark(DimensionMap.newKey(), "house", "Mine", 1, 1));
        map(player, friends).mark(new Mark(DimensionMap.newKey(), "star", "Theirs", 2, 2));
        helper.assertTrue(Cartography.atlases().link(player) && Cartography.atlases().count(player) == 1, "Not linked");
        helper.assertTrue(map(player, mine).tile(new ChunkPos(5, 5)) == MapTile.JUNGLE && map(player, friends).tile(new ChunkPos(0, 0)) == MapTile.FOREST && map(player, mine).marks().size() == 2, "Something is missing");
        map(player, friends).draw(new ChunkPos(7, 7), MapTile.CHERRY, new int[0], false);
        helper.assertTrue(map(player, mine).tile(new ChunkPos(7, 7)) == MapTile.CHERRY, "New things don't show up in both");
        helper.assertFalse(Cartography.atlases().link(player), "Linked something that's linked already");

        // The friend goes home with their book, and a third one is linked to mine.
        ItemStack away = friends.copy();
        friends.shrink(1);
        ItemStack third = give(player);
        map(player, third).draw(new ChunkPos(-3, -3), MapTile.BADLANDS, new int[0], false);
        Cartography.atlases().link(player);
        helper.assertTrue(map(player, away).tile(new ChunkPos(-3, -3)) == MapTile.BADLANDS && map(player, away).tile(new ChunkPos(7, 7)) == MapTile.CHERRY, "The friend who was away lost the link");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyNewThingsAreSent(GameTestHelper helper) {
        DimensionMap map = new DimensionMap();
        for (int i = 0; i < 20000; i++) {
            map.draw(new ChunkPos(i % 200, i / 200), MapTile.PLAINS, i % 50 == 0 ? new int[]{i & 0xFFFF} : new int[0], false);
        }
        UUID id = UUID.randomUUID();
        ResourceLocation world = ResourceLocation.withDefaultNamespace("overworld");
        List<Messages.Tiles> all = Surveying.newTiles(id, world, map, 0);
        helper.assertTrue(all.size() == 2 && all.stream().mapToInt(message -> message.tiles().length).sum() == 20000 && all.stream().mapToInt(message -> message.roads().size()).sum() == 400, "Sent " + all.size() + " messages");
        int known = map.changes();
        helper.assertTrue(Surveying.newTiles(id, world, map, known).isEmpty(), "Sent something that's known");
        helper.assertFalse(map.draw(new ChunkPos(3, 3), MapTile.PLAINS, new int[0], false), "Nothing changed");
        map.draw(new ChunkPos(3, 3), MapTile.HILLS, new int[0], false);
        List<Messages.Tiles> one = Surveying.newTiles(id, world, map, known);
        helper.assertTrue(one.size() == 1 && one.getFirst().tiles().length == 1 && one.getFirst().tiles()[0] == MapTile.HILLS.ordinal(), "Sent too much");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sketchesAreReplaced(GameTestHelper helper) {
        DimensionMap map = new DimensionMap();
        ChunkPos pos = new ChunkPos(4, 4);
        map.draw(pos, MapTile.DESERT, new int[]{77}, true);
        helper.assertTrue(!map.isSeen(pos) && map.tile(pos) == MapTile.DESERT, "Not a sketch");
        map.draw(pos, MapTile.WATER, new int[0], false);
        helper.assertTrue(map.isSeen(pos) && map.tile(pos) == MapTile.WATER && map.roads(pos).length == 1, "The sketch is still there, or the road is gone");
        map.draw(pos, MapTile.DESERT, new int[0], true);
        helper.assertTrue(map.tile(pos) == MapTile.WATER, "A sketch replaced something real");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void marksAreChecked(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemStack book = give(player);
        ResourceLocation world = player.level().dimension().location();
        DimensionMap map = map(player, book);
        UUID id = AtlasItem.id(book);
        map.mark(new Mark("village Testham", "village", "Testham", 0, 0));
        Surveying.onSetMark(player, new Messages.SetMark(id, world, new Mark("", "skull", "Danger", 5, 5)));
        helper.assertTrue(map.marks().size() == 2, "No mark");
        String key = map.marks().values().stream().filter(Mark::isOwn).findFirst().orElseThrow().key();
        Surveying.onSetMark(player, new Messages.SetMark(id, world, new Mark(key, "heart", "Safe", 5, 5)));
        helper.assertTrue(map.marks().get(key).name().equals("Safe"), "Couldn't change it");
        // None of these are allowed.
        Surveying.onSetMark(player, new Messages.SetMark(id, world, new Mark("", "village", "Fake village", 5, 5)));
        Surveying.onSetMark(player, new Messages.SetMark(id, world, new Mark("village Testham", "cross", "Gone", 5, 5)));
        Surveying.onSetMark(player, new Messages.SetMark(id, world, new Mark("", "cross", "x".repeat(200), 5, 5)));
        Surveying.onSetMark(player, new Messages.SetMark(UUID.randomUUID(), world, new Mark("", "cross", "Not my book", 5, 5)));
        Surveying.onRemoveMark(player, new Messages.RemoveMark(id, world, "village Testham"));
        helper.assertTrue(map.marks().size() == 2 && map.marks().containsKey("village Testham"), "Marks: " + map.marks());
        Surveying.onRemoveMark(player, new Messages.RemoveMark(id, world, key));
        helper.assertTrue(map.marks().size() == 1, "Couldn't remove it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everythingIsSaved(GameTestHelper helper) {
        AtlasMap atlas = new AtlasMap();
        DimensionMap map = atlas.in(ResourceLocation.withDefaultNamespace("the_nether"));
        map.draw(new ChunkPos(-100, 40), MapTile.WARPED, new int[]{1, 2}, false);
        map.draw(new ChunkPos(-101, 40), MapTile.LAVA, new int[0], true);
        map.mark(new Mark(DimensionMap.newKey(), "skull", "Ghasts", -1600, 640));
        CompoundTag saved = atlas.save(new CompoundTag(), helper.getLevel().registryAccess());
        DimensionMap again = AtlasMap.load(saved.copy(), helper.getLevel().registryAccess()).in(ResourceLocation.withDefaultNamespace("the_nether"));
        helper.assertTrue(again.tile(new ChunkPos(-100, 40)) == MapTile.WARPED && again.roads(new ChunkPos(-100, 40)).length == 2 && !again.isSeen(new ChunkPos(-101, 40)) && again.marks().size() == 1
                && again.changes() == map.changes(), "Forgot something");
        helper.succeed();
    }

    /** Only matters without the villager mod, but the table's work is the same. */
    @GameTest(template = "empty")
    public static void cartographyTable(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        give(player);
        CartographerWork.useTable(player);
        helper.assertTrue(AtlasStore.books(player).size() == 1, "A free copy");
        player.getInventory().add(new ItemStack(Items.BOOK));
        player.getInventory().add(new ItemStack(Items.INK_SAC));
        CartographerWork.useTable(player);
        helper.assertTrue(AtlasStore.books(player).size() == 2 && player.getInventory().countItem(Items.BOOK) == 0, "No copy");
        CartographerWork.useTable(player);
        helper.assertTrue(AtlasStore.carried(player).size() == 2, "Linked for free");
        player.getInventory().add(new ItemStack(Items.EMERALD, 10));
        CartographerWork.useTable(player);
        helper.assertTrue(AtlasStore.carried(player).size() == 1 && player.getInventory().countItem(Items.EMERALD) == 2, "Not linked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void biomesLookRight(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Map<ResourceKey<Biome>, MapTile> wanted = new HashMap<>(Map.of(Biomes.PLAINS, MapTile.PLAINS, Biomes.DARK_FOREST, MapTile.DARK_FOREST, Biomes.CHERRY_GROVE, MapTile.CHERRY, Biomes.SNOWY_TAIGA, MapTile.SNOWY_TAIGA, Biomes.GROVE, MapTile.SNOWY_TAIGA,
                Biomes.WINDSWEPT_HILLS, MapTile.MOUNTAINS, Biomes.JAGGED_PEAKS, MapTile.SNOWY_PEAKS, Biomes.STONY_PEAKS, MapTile.MOUNTAINS, Biomes.FROZEN_OCEAN, MapTile.ICE, Biomes.DEEP_OCEAN, MapTile.DEEP_WATER));
        wanted.putAll(Map.of(Biomes.RIVER, MapTile.WATER, Biomes.MANGROVE_SWAMP, MapTile.SWAMP, Biomes.OLD_GROWTH_SPRUCE_TAIGA, MapTile.TAIGA, Biomes.WOODED_BADLANDS, MapTile.BADLANDS, Biomes.SOUL_SAND_VALLEY, MapTile.SOUL, Biomes.END_MIDLANDS, MapTile.END,
                Biomes.SNOWY_PLAINS, MapTile.SNOW, Biomes.MEADOW, MapTile.FLOWERS, Biomes.BEACH, MapTile.BEACH, Biomes.BAMBOO_JUNGLE, MapTile.JUNGLE));
        StringBuilder wrong = new StringBuilder();
        wanted.forEach((key, tile) -> {
            if (MapTile.of(biomes.getHolderOrThrow(key)) != tile) {
                wrong.append(key.location()).append(" is ").append(MapTile.of(biomes.getHolderOrThrow(key))).append("; ");
            }
        });
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    // Parties

    @GameTest(template = "empty")
    public static void makingAParty(GameTestHelper helper) {
        Parties parties = new Parties();
        Parties.Person a = new Parties.Person(UUID.randomUUID(), "A");
        Parties.Person b = new Parties.Person(UUID.randomUUID(), "B");
        Parties.Person c = new Parties.Person(UUID.randomUUID(), "C");
        Parties.Person d = new Parties.Person(UUID.randomUUID(), "D");
        helper.assertFalse(parties.accept(b, a.id(), 0), "Joined without being invited");
        helper.assertTrue(parties.invite(a, b, 0) && !parties.invite(a, b, 0) && !parties.invite(a, a, 0), "Inviting went wrong");
        helper.assertFalse(parties.accept(b, a.id(), Parties.INVITATION + 1), "An old invitation still works");
        parties.invite(a, b, 0);
        helper.assertTrue(parties.accept(b, a.id(), 10) && parties.areTogether(a.id(), b.id()) && parties.isLeader(a.id()), "Not together");
        helper.assertTrue(parties.invite(b, c, 0) && parties.accept(c, b.id(), 1) && parties.party(a.id()).size() == 3, "A member couldn't invite");
        helper.assertFalse(parties.invite(d, c, 0), "Invited someone who's in a party");
        var overview = PartyServer.overview(parties, a.id(), List.of(a, b, d), 5);
        helper.assertTrue(overview.party().size() == 3 && overview.party().get(2).status() == 0 && overview.others().size() == 1 && overview.others().getFirst().status() == PartyMessages.FREE, "Overview: " + overview);

        Parties again = Parties.load(parties.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(again.party(c.id()).equals(parties.party(c.id())), "Forgot the party after a restart");
        helper.assertFalse(parties.remove(b.id(), c.id()), "Someone who isn't the leader removed a member");
        helper.assertTrue(parties.remove(a.id(), c.id()) && parties.party(c.id()).isEmpty(), "The leader couldn't remove someone");
        helper.assertTrue(parties.invite(a, c, 20) && parties.accept(c, a.id(), 21) && parties.leave(a.id()) && parties.isLeader(b.id()), "Nobody took over as the leader");
        parties.leave(b.id());
        helper.assertTrue(parties.party(c.id()).isEmpty() && parties.all().isEmpty(), "A party of one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void partiesShareMaps(GameTestHelper helper) {
        ServerPlayer me = player(helper, Items.AIR);
        ServerPlayer friend = player(helper, Items.AIR);
        DimensionMap mine = map(me, give(me));
        DimensionMap theirs = map(friend, give(friend));
        List<ServerPlayer> party = List.of(me, friend);
        mine.draw(new ChunkPos(1, 1), MapTile.FOREST, new int[]{9}, false);
        theirs.draw(new ChunkPos(2, 2), MapTile.DESERT, new int[0], false);
        String home = DimensionMap.newKey();
        mine.mark(new Mark(home, "house", "Home", 1, 1).withShared(true));
        String secret = DimensionMap.newKey();
        mine.mark(new Mark(secret, "chest", "My secret", 2, 2));
        mine.mark(new Mark("village Testham", "village", "Testham", 3, 3));
        MapSharing.share(me.server, party, true);
        helper.assertTrue(theirs.marks().containsKey("village Testham") && !theirs.marks().containsKey(secret), "They got " + theirs.marks());
        helper.assertTrue(theirs.tile(new ChunkPos(1, 1)) == MapTile.FOREST && theirs.roads(new ChunkPos(1, 1)).length == 1 && mine.tile(new ChunkPos(2, 2)) == MapTile.DESERT && theirs.marks().containsKey(home), "Not shared");
        // When nothing happens, nothing is sent back and forth.
        MapSharing.share(me.server, party, true);
        int changes = mine.changes() + theirs.changes() + mine.markChanges() + theirs.markChanges();
        MapSharing.share(me.server, party, true);
        MapSharing.share(me.server, party, true);
        helper.assertTrue(changes == mine.changes() + theirs.changes() + mine.markChanges() + theirs.markChanges(), "They never stop telling each other");

        theirs.mark(new Mark(home, "heart", "Our home", 1, 1).withShared(true));
        MapSharing.share(me.server, party, true);
        helper.assertTrue(mine.marks().get(home).name().equals("Our home"), "The change didn't arrive");
        mine.mark(new Mark(home, "house", "Home", 1, 1).withShared(true));
        MapSharing.share(me.server, party, true);
        helper.assertTrue(theirs.marks().get(home).name().equals("Home"), "Changing it back didn't work");
        mine.unmark(home);
        MapSharing.share(me.server, party, true);
        MapSharing.share(me.server, party, true);
        helper.assertTrue(!mine.marks().containsKey(home) && !theirs.marks().containsKey(home), "The mark came back");

        // After leaving, everyone keeps what they have, but gets nothing new.
        MapSharing.share(me.server, List.of(me), true);
        mine.draw(new ChunkPos(5, 5), MapTile.CHERRY, new int[0], false);
        MapSharing.share(me.server, List.of(me), true);
        helper.assertTrue(theirs.tile(new ChunkPos(5, 5)) == MapTile.EMPTY && theirs.tile(new ChunkPos(1, 1)) == MapTile.FOREST, "Still sharing");
        helper.succeed();
    }

    /** The one without a book still finds things for the others, and remembers what they find. */
    @GameTest(template = "empty")
    public static void partiesShareWithoutBooks(GameTestHelper helper) {
        ServerPlayer me = player(helper, Items.AIR);
        ServerPlayer friend = player(helper, Items.AIR);
        ServerPlayer third = player(helper, Items.AIR);
        ResourceLocation world = me.level().dimension().location();
        DimensionMap mine = map(me, give(me));
        DimensionMap seen = AtlasStore.memory(friend).in(world);
        List<ServerPlayer> party = List.of(me, friend, third);
        seen.draw(new ChunkPos(1, 1), MapTile.FOREST, new int[]{9}, false);
        mine.draw(new ChunkPos(2, 2), MapTile.DESERT, new int[0], false);
        mine.draw(new ChunkPos(3, 3), MapTile.SWAMP, new int[0], true);

        // While sharing is off, nothing happens. What was found in the meantime comes when it's turned on.
        MapSharing.share(me.server, party, false);
        helper.assertTrue(mine.tile(new ChunkPos(1, 1)) == MapTile.EMPTY && !seen.isSeen(new ChunkPos(2, 2)), "Shared anyway");
        MapSharing.share(me.server, party, true);
        helper.assertTrue(mine.isSeen(new ChunkPos(1, 1)) && mine.roads(new ChunkPos(1, 1)).length == 1 && seen.isSeen(new ChunkPos(2, 2)) && AtlasStore.memory(me).in(world).isSeen(new ChunkPos(1, 1)), "Not shared");
        helper.assertTrue(seen.tile(new ChunkPos(3, 3)) == MapTile.EMPTY, "Remembers something nobody has seen");
        MapSharing.share(me.server, party, false);
        seen.draw(new ChunkPos(4, 4), MapTile.CHERRY, new int[0], false);
        MapSharing.share(me.server, party, false);
        helper.assertTrue(mine.tile(new ChunkPos(4, 4)) == MapTile.EMPTY, "Still sharing");
        MapSharing.share(me.server, party, true);
        helper.assertTrue(mine.isSeen(new ChunkPos(4, 4)), "Sharing didn't catch up");

        // A book that's made later has everything.
        ItemStack book = give(third);
        Surveying.survey(third);
        helper.assertTrue(map(third, book).isSeen(new ChunkPos(1, 1)) && map(third, book).isSeen(new ChunkPos(2, 2)) && map(third, book).isSeen(new ChunkPos(4, 4)), "The new book is missing something");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theLeaderDecidesAboutSharing(GameTestHelper helper) {
        Parties parties = new Parties();
        Parties.Person a = new Parties.Person(UUID.randomUUID(), "A");
        Parties.Person b = new Parties.Person(UUID.randomUUID(), "B");
        helper.assertFalse(parties.shares(a.id()) || parties.setShares(a.id(), true), "Shares with nobody");
        parties.invite(a, b, 0);
        parties.accept(b, a.id(), 1);
        helper.assertTrue(parties.shares(a.id()) && parties.shares(b.id()), "New parties don't share");
        helper.assertFalse(parties.setShares(b.id(), false), "A member changed it");
        CompoundTag old = parties.save(new CompoundTag(), helper.getLevel().registryAccess());
        old.remove("Shares");
        helper.assertTrue(Parties.load(old, helper.getLevel().registryAccess()).shares(a.id()), "Parties from before don't share");
        helper.assertTrue(parties.setShares(a.id(), false) && !parties.shares(b.id()) && !PartyServer.overview(parties, b.id(), List.of(a, b), 5).shares(), "The leader couldn't change it");
        helper.assertFalse(Parties.load(parties.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess()).shares(a.id()), "Forgot it after a restart");
        helper.succeed();
    }

    /** A party that doesn't share its discoveries only gets the marks someone chose to share. */
    @GameTest(template = "empty")
    public static void chosenMarksAreShared(GameTestHelper helper) {
        ServerPlayer me = player(helper, Items.AIR);
        ServerPlayer friend = player(helper, Items.AIR);
        ItemStack book = give(me);
        DimensionMap mine = map(me, book);
        DimensionMap theirs = map(friend, give(friend));
        List<ServerPlayer> party = List.of(me, friend);
        UUID id = AtlasItem.id(book);
        ResourceLocation world = me.level().dimension().location();
        mine.draw(new ChunkPos(1, 1), MapTile.FOREST, new int[0], false);
        // The same way as when someone makes them on the screen.
        Surveying.onSetMark(me, new Messages.SetMark(id, world, new Mark("", "chest", "Treasure", 5, 5).withShared(true)));
        Surveying.onSetMark(me, new Messages.SetMark(id, world, new Mark("", "house", "My secret", 6, 6)));
        MapSharing.share(me.server, party, false);
        helper.assertTrue(theirs.marks().size() == 1 && theirs.marks().values().iterator().next().name().equals("Treasure"), "They got " + theirs.marks());
        helper.assertTrue(theirs.tile(new ChunkPos(1, 1)) == MapTile.EMPTY, "They got the land too");

        // My friend changes it, and I get the change.
        Mark treasure = theirs.marks().values().iterator().next();
        theirs.mark(treasure.withName("Empty now"));
        MapSharing.share(me.server, party, false);
        helper.assertTrue(mine.marks().get(treasure.key()).name().equals("Empty now"), "The change didn't come back");

        // The secret is shared later, and the treasure is removed for both.
        Mark secret = mine.marks().values().stream().filter(mark -> mark.name().equals("My secret")).findFirst().orElseThrow();
        Surveying.onSetMark(me, new Messages.SetMark(id, world, secret.withShared(true)));
        Surveying.onRemoveMark(me, new Messages.RemoveMark(id, world, treasure.key()));
        MapSharing.share(me.server, party, false);
        helper.assertTrue(theirs.marks().size() == 1 && theirs.marks().containsKey(secret.key()), "They have " + theirs.marks());

        // I stop sharing it. They keep theirs, but can't change mine any more.
        Surveying.onSetMark(me, new Messages.SetMark(id, world, mine.marks().get(secret.key()).withShared(false)));
        theirs.mark(theirs.marks().get(secret.key()).withName("Changed"));
        theirs.mark(theirs.marks().get(secret.key()).withName("Changed again"));
        MapSharing.share(me.server, party, false);
        helper.assertTrue(mine.marks().get(secret.key()).name().equals("My secret") && theirs.marks().containsKey(secret.key()), "Mine is " + mine.marks());

        // It's remembered after a restart.
        CompoundTag saved = AtlasStore.map(friend.server, AtlasItem.id(AtlasStore.books(friend).getFirst())).save(new CompoundTag(), me.registryAccess());
        helper.assertTrue(AtlasMap.load(saved, me.registryAccess()).in(world).marks().get(secret.key()).shared(), "Forgot that it's shared");
        helper.succeed();
    }

    /** Both of these change the setting, so they're in one test and put it back before anything else runs. */
    @GameTest(template = "empty")
    public static void linkingCanBeTurnedOff(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        give(player);
        give(player);
        boolean before = AtlasConfig.LINKING.get();
        AtlasConfig.LINKING.set(false);
        boolean linked = Cartography.atlases().link(player);
        AtlasConfig.LINKING.set(before);
        helper.assertTrue(before && !linked && AtlasConfig.PARTIES_SHARE.get(), "Linked anyway");
        helper.succeed();
    }

    /** Marks from the first version of the mod only had a number. */
    @GameTest(template = "empty")
    public static void oldMarksStillWork(GameTestHelper helper) {
        AtlasMap atlas = new AtlasMap();
        ResourceLocation world = ResourceLocation.withDefaultNamespace("overworld");
        atlas.in(world).mark(new Mark("1", "house", "Home", 3, 4));
        CompoundTag saved = atlas.save(new CompoundTag(), helper.getLevel().registryAccess());
        AtlasMap other = new AtlasMap();
        other.in(world).mark(new Mark("1", "star", "Something else", 5, 6));
        AtlasMap both = AtlasMap.load(saved, helper.getLevel().registryAccess());
        both.add(AtlasMap.load(other.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess()));
        both.add(AtlasMap.load(saved.copy(), helper.getLevel().registryAccess()));
        helper.assertTrue(both.in(world).marks().size() == 2, "Marks: " + both.in(world).marks());
        helper.succeed();
    }
}
