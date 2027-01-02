package com.rhyslos.atlas.map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lets a party fill out each other's maps. Everyone keeps what they have when they leave, because each player
 * and each book still has a map of their own.
 */
public final class MapSharing {
    private record Way(UUID from, UUID to, ResourceLocation dimension) {
    }

    /** @param all whether places were told too, and not only the marks that players chose to share */
    private record Told(int changes, int markChanges, boolean all) {
    }

    /** A map that belongs to someone: a book they carry, or what they remember. */
    private record Owned(UUID player, UUID id, AtlasMap map, boolean memory) {
    }

    /** How much each map has told each of the others, so only new things have to be looked at. */
    private static final Map<Way, Told> TOLD = new HashMap<>();

    private MapSharing() {
    }

    public static void forget() {
        TOLD.clear();
    }

    /**
     * Marks that players chose to share always go to the others' books.
     *
     * @param party the ones who are online
     * @param all   the land, roads and places too. They're also remembered, so nobody needs a book with them.
     */
    public static void share(MinecraftServer server, List<ServerPlayer> party, boolean all) {
        if (party.size() < 2) {
            return;
        }
        List<Owned> maps = new ArrayList<>();
        for (ServerPlayer player : party) {
            if (all) {
                maps.add(new Owned(player.getUUID(), player.getUUID(), AtlasStore.memory(player), true));
            }
            AtlasStore.carried(player).forEach(id -> maps.add(new Owned(player.getUUID(), id, AtlasStore.map(server, id), false)));
        }
        for (Owned from : maps) {
            for (Map.Entry<ResourceLocation, DimensionMap> page : List.copyOf(from.map.dimensions().entrySet())) {
                // Most of the others know equally much, so this is only worked out once.
                Map<Integer, long[]> news = new HashMap<>();
                for (Owned to : maps) {
                    if (!from.player.equals(to.player) && !from.id.equals(to.id)) {
                        tell(from, to, page.getKey(), page.getValue(), all, news);
                    }
                }
            }
        }
    }

    private static void tell(Owned from, Owned to, ResourceLocation dimension, DimensionMap map, boolean all, Map<Integer, long[]> news) {
        Way way = new Way(from.id, to.id, dimension);
        Told told = TOLD.getOrDefault(way, new Told(0, 0, false));
        // The land found while sharing is off is told when it's turned on again.
        Told now = new Told(all ? map.changes() : told.changes, map.markChanges(), all);
        if (told.equals(now)) {
            return;
        }
        boolean changed = false;
        // A world the other one has never seen only gets a page if there's something to put on it.
        if (told.changes != now.changes) {
            long[] positions = news.computeIfAbsent(told.changes, map::changedSince);
            if (positions.length > 0) {
                changed = to.map.in(dimension).addTiles(map, positions, to.memory);
            }
        }
        boolean newMarks = told.markChanges != now.markChanges;
        if (all && (newMarks || !told.all) && map.hasPlaces()) {
            changed |= to.map.in(dimension).addPlaces(map);
        }
        if (newMarks && !from.memory && !to.memory && (to.map.dimensions().containsKey(dimension) || map.hasSharedMarks())) {
            changed |= to.map.in(dimension).addSharedMarks(map);
        }
        if (changed) {
            to.map.setDirty();
        }
        TOLD.put(way, now);
    }
}
