package com.rhyslos.atlas.client;

import com.rhyslos.atlas.map.Mark;
import com.rhyslos.atlas.map.Messages;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What this player's game remembers from books it has opened, so the server only has to send what's new. */
public final class AtlasPages {
    public static final class Page {
        public final Long2ByteOpenHashMap tiles = new Long2ByteOpenHashMap();
        public final Long2ObjectOpenHashMap<List<Integer>> roads = new Long2ObjectOpenHashMap<>();
        public List<Mark> marks = List.of();
        public int changes;
        public int markChanges;

        public int tile(int x, int z) {
            return tiles.get(ChunkPos.asLong(x, z)) & 127;
        }

        /** Whether someone has really been here, and not only heard about it. */
        public boolean isSeen(int x, int z) {
            // Sketched ones have the highest bit set, which makes them less than zero.
            return tiles.get(ChunkPos.asLong(x, z)) > 0;
        }
    }

    private static final Map<UUID, Map<ResourceLocation, Page>> BOOKS = new HashMap<>();
    private static final Map<UUID, List<ResourceLocation>> WORLDS = new HashMap<>();

    private AtlasPages() {
    }

    public static Page page(UUID atlas, ResourceLocation dimension) {
        return BOOKS.computeIfAbsent(atlas, key -> new HashMap<>()).computeIfAbsent(dimension, key -> new Page());
    }

    /** Every world the book has something from. */
    public static List<ResourceLocation> worlds(UUID atlas) {
        return WORLDS.getOrDefault(atlas, List.of());
    }

    public static void onTiles(Messages.Tiles message) {
        Page page = page(message.atlas(), message.dimension());
        for (int i = 0; i < message.tiles().length; i++) {
            page.tiles.put((long) message.positions().get(i), message.tiles()[i]);
        }
        message.roads().forEach(road -> page.roads.put((long) message.positions().get(road.index()), road.pieces()));
        page.changes = message.changes();
    }

    public static void onMarks(Messages.Marks message) {
        Page page = page(message.atlas(), message.dimension());
        page.marks = message.marks();
        page.markChanges = message.changes();
        WORLDS.put(message.atlas(), message.pages());
    }

    public static void clear() {
        BOOKS.clear();
        WORLDS.clear();
    }
}
