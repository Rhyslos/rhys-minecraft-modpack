package com.rhyslos.atlas.map;

import com.rhyslos.rhylib.network.Send;
import com.rhyslos.atlas.AtlasConfig;
import com.rhyslos.atlas.party.PartyServer;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.shared.Cartography;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Remembers the land everyone walks through, draws it in the atlases they carry, and keeps open books up to date. */
public final class Surveying {
    private static final int EVERY = 20;
    /** How many new places are drawn each time, so nobody notices the work. */
    private static final int MOST = 40;
    private static final int TILES_PER_MESSAGE = 16000;
    private static final int MOST_MARKS = 400;

    private static final class Reader {
        final UUID atlas;
        final ResourceLocation dimension;
        int changes;
        int markChanges;
        boolean fresh = true;
        int pages;

        Reader(UUID atlas, ResourceLocation dimension, int changes, int markChanges) {
            this.atlas = atlas;
            this.dimension = dimension;
            this.changes = changes;
            this.markChanges = markChanges;
        }
    }

    private static final Map<UUID, Reader> READERS = new HashMap<>();
    /** Which atlases each player had the last time anyone looked. */
    private static final Map<UUID, Set<UUID>> CARRIED = new HashMap<>();

    private Surveying() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if ((player.tickCount + player.getId()) % EVERY == 0) {
                survey(player);
            }
            if (player.tickCount % 10 == 0) {
                update(player);
            }
            if (player.tickCount % 5 == 0 && READERS.containsKey(player.getUUID())) {
                PartyServer.showMates(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        READERS.remove(event.getEntity().getUUID());
        CARRIED.remove(event.getEntity().getUUID());
    }

    // Drawing

    /** Deep underground you can't see what the land above looks like. */
    private static boolean canSee(ServerLevel level, BlockPos pos) {
        return !level.dimensionType().hasSkyLight() || level.getBrightness(LightLayer.SKY, pos) > 0 || pos.getY() > level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 12;
    }

    /** The player remembers the land around them, and it's drawn in every atlas they carry. */
    public static void survey(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos here = player.blockPosition();
        AtlasMap memory = AtlasStore.memory(player);
        Set<UUID> carried = AtlasStore.carried(player);
        Set<UUID> before = CARRIED.put(player.getUUID(), carried);
        for (UUID id : carried) {
            if (before == null || !before.contains(id)) {
                // An atlas that was just picked up gets everything the player has seen without it.
                AtlasStore.map(player.server, id).add(memory);
            }
        }
        if (!canSee(level, here)) {
            return;
        }
        ResourceLocation dimension = level.dimension().location();
        ChunkPos middle = new ChunkPos(here);
        DimensionMap seen = memory.in(dimension);
        List<Mark> landmarks = findLandmarks(level, here).stream().map(Surveying::toMark).toList();
        boolean remembered = drawAround(level, seen, middle);
        for (Mark landmark : landmarks) {
            remembered |= seen.mark(landmark);
        }
        if (remembered) {
            memory.setDirty();
        }
        for (UUID id : carried) {
            AtlasMap atlas = AtlasStore.map(player.server, id);
            DimensionMap map = atlas.in(dimension);
            boolean changed = copyAround(seen, map, middle);
            for (Mark landmark : landmarks) {
                changed |= map.mark(landmark);
            }
            if (changed) {
                atlas.setDirty();
            }
        }
    }

    /** Only looks at the nearest land, because an atlas got the rest when it was picked up. */
    private static boolean copyAround(DimensionMap from, DimensionMap to, ChunkPos middle) {
        int sight = AtlasConfig.SIGHT.get();
        boolean changed = false;
        for (int x = -sight; x <= sight; x++) {
            for (int z = -sight; z <= sight; z++) {
                ChunkPos pos = new ChunkPos(middle.x + x, middle.z + z);
                if (from.isSeen(pos) && (x == 0 && z == 0 || !to.isSeen(pos))) {
                    changed |= to.draw(pos, from.tile(pos), from.roads(pos), false);
                }
            }
        }
        return changed;
    }

    private static boolean drawAround(ServerLevel level, DimensionMap map, ChunkPos middle) {
        int sight = AtlasConfig.SIGHT.get();
        int left = MOST;
        // Where you stand is always looked at again, in case it has changed.
        boolean changed = draw(level, map, middle);
        for (int ring = 1; ring <= sight; ring++) {
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != ring || x * x + z * z > sight * sight + sight) {
                        continue;
                    }
                    ChunkPos pos = new ChunkPos(middle.x + x, middle.z + z);
                    if (!map.isSeen(pos) && draw(level, map, pos)) {
                        changed = true;
                        if (--left <= 0) {
                            return true;
                        }
                    }
                }
            }
        }
        return changed;
    }

    private static boolean draw(ServerLevel level, DimensionMap map, ChunkPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        int[] roads = chunk == null ? null : Cartography.roads(level, pos);
        // Without the roads it's drawn a little later instead.
        return roads != null && map.draw(pos, MapTile.look(level, chunk), roads, false);
    }

    public static Mark toMark(Cartography.Landmark landmark) {
        return new Mark(landmark.key(), landmark.kind(), landmark.name(), landmark.pos().getX(), landmark.pos().getZ());
    }

    private static List<Cartography.Landmark> findLandmarks(ServerLevel level, BlockPos here) {
        if (!RhyMods.isInstalled(RhyMods.VILLAGERS)) {
            // Normal villages don't have names.
            StructureStart village = level.structureManager().getStructureWithPieceAt(here, StructureTags.VILLAGE);
            if (village.isValid()) {
                return List.of(new Cartography.Landmark("village " + village.getChunkPos(), "village", Component.translatable("mark.rhys_atlas.village").getString(), village.getBoundingBox().getCenter()));
            }
        }
        return Cartography.landmarks(level, here);
    }

    // Open books

    private static boolean carries(ServerPlayer player, UUID atlas) {
        return AtlasStore.carried(player).contains(AtlasStore.of(player.server).resolve(atlas));
    }

    public static void onOpen(ServerPlayer player, Messages.Open message) {
        if (carries(player, message.atlas())) {
            // A book that was linked while it was closed starts over, because it shows another map now.
            boolean same = AtlasStore.of(player.server).resolve(message.atlas()).equals(message.atlas());
            READERS.put(player.getUUID(), new Reader(message.atlas(), message.dimension(), same ? message.changes() : 0, message.markChanges()));
            update(player);
        }
    }

    static void onClose(ServerPlayer player) {
        READERS.remove(player.getUUID());
    }

    private static void update(ServerPlayer player) {
        Reader reader = READERS.get(player.getUUID());
        if (reader == null) {
            return;
        }
        if (!carries(player, reader.atlas)) {
            READERS.remove(player.getUUID());
            return;
        }
        AtlasMap atlas = AtlasStore.map(player.server, reader.atlas);
        // Asking about a world the atlas knows nothing about shouldn't add a page for it.
        DimensionMap map = atlas.dimensions().getOrDefault(reader.dimension, new DimensionMap());
        if (reader.changes < map.changes()) {
            newTiles(reader.atlas, reader.dimension, map, reader.changes).forEach(message -> Send.to(player, message));
            reader.changes = map.changes();
        }
        if (reader.fresh || reader.markChanges != map.markChanges() || reader.pages != atlas.dimensions().size()) {
            Send.to(player, new Messages.Marks(reader.atlas, reader.dimension, map.markChanges(), List.copyOf(map.marks().values()), List.copyOf(atlas.dimensions().keySet())));
            reader.markChanges = map.markChanges();
            reader.fresh = false;
            reader.pages = atlas.dimensions().size();
        }
    }

    /** Open books get everything again after some atlases have been linked. */
    public static void startOver() {
        READERS.values().forEach(reader -> {
            reader.changes = 0;
            reader.fresh = true;
        });
    }

    public static List<Messages.Tiles> newTiles(UUID atlas, ResourceLocation dimension, DimensionMap map, int since) {
        List<Messages.Tiles> messages = new ArrayList<>();
        List<Long> positions = new ArrayList<>();
        List<Byte> tiles = new ArrayList<>();
        List<Messages.Road> roads = new ArrayList<>();
        Runnable finish = () -> {
            byte[] bytes = new byte[tiles.size()];
            for (int i = 0; i < bytes.length; i++) {
                bytes[i] = tiles.get(i);
            }
            messages.add(new Messages.Tiles(atlas, dimension, map.changes(), List.copyOf(positions), bytes, List.copyOf(roads)));
            positions.clear();
            tiles.clear();
            roads.clear();
        };
        map.newerThan(since, (pos, tile, road) -> {
            if (road != null) {
                roads.add(new Messages.Road(positions.size(), Arrays.stream(road).boxed().toList()));
            }
            positions.add(pos);
            tiles.add(tile);
            if (positions.size() >= TILES_PER_MESSAGE) {
                finish.run();
            }
        });
        if (!positions.isEmpty()) {
            finish.run();
        }
        return messages;
    }

    // Marks

    public static void onSetMark(ServerPlayer player, Messages.SetMark message) {
        Mark wanted = message.mark();
        String name = StringUtil.filterText(wanted.name()).strip();
        if (!carries(player, message.atlas()) || !Mark.KINDS.contains(wanted.kind()) || name.length() > Mark.LONGEST_NAME) {
            return;
        }
        AtlasMap atlas = AtlasStore.map(player.server, message.atlas());
        DimensionMap map = atlas.dimensions().get(message.dimension());
        if (map == null) {
            return;
        }
        Mark old = map.marks().get(wanted.key());
        if (wanted.key().isEmpty() ? map.marks().size() >= MOST_MARKS : old == null || !old.isOwn()) {
            return;
        }
        map.mark(new Mark(wanted.key().isEmpty() ? DimensionMap.newKey() : wanted.key(), wanted.kind(), name, wanted.x(), wanted.z()).withShared(wanted.shared()));
        atlas.setDirty();
        update(player);
    }

    public static void onRemoveMark(ServerPlayer player, Messages.RemoveMark message) {
        if (!carries(player, message.atlas())) {
            return;
        }
        AtlasMap atlas = AtlasStore.map(player.server, message.atlas());
        DimensionMap map = atlas.dimensions().get(message.dimension());
        Mark old = map == null ? null : map.marks().get(message.key());
        if (old != null && old.isOwn() && map.unmark(message.key())) {
            atlas.setDirty();
            update(player);
        }
    }
}
