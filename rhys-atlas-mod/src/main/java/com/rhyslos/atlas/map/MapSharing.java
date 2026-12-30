package com.rhyslos.atlas.map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Keeps the atlases in a party alike. Each book still has its own map, so everyone keeps what they have when they leave. */
public final class MapSharing {
    private record Way(UUID from, UUID to, ResourceLocation dimension) {
    }

    private record Told(int changes, int markChanges) {
    }

    /** How much each atlas has told each of the others, so only new things have to be looked at. */
    private static final Map<Way, Told> TOLD = new HashMap<>();

    private static boolean everything;

    private MapSharing() {
    }

    public static void forget() {
        TOLD.clear();
    }

    /**
     * @param party the ones who are online
     * @param all   the whole map, and not only the marks that players chose to share
     */
    public static void share(MinecraftServer server, List<ServerPlayer> party, boolean all) {
        if (all != everything) {
            // The setting has been changed, so what they've told each other before doesn't count.
            everything = all;
            TOLD.clear();
        }
        if (party.size() < 2) {
            return;
        }
        Set<UUID> ids = new LinkedHashSet<>();
        party.forEach(player -> ids.addAll(AtlasStore.carried(player)));
        for (UUID from : ids) {
            for (UUID to : ids) {
                if (!from.equals(to)) {
                    tell(from, AtlasStore.map(server, from), to, AtlasStore.map(server, to), all);
                }
            }
        }
    }

    private static void tell(UUID from, AtlasMap source, UUID to, AtlasMap target, boolean all) {
        for (Map.Entry<ResourceLocation, DimensionMap> entry : List.copyOf(source.dimensions().entrySet())) {
            Way way = new Way(from, to, entry.getKey());
            DimensionMap map = entry.getValue();
            Told told = TOLD.getOrDefault(way, new Told(0, 0));
            Told now = new Told(all ? map.changes() : 0, map.markChanges());
            if (told.equals(now)) {
                continue;
            }
            if (!all) {
                // A world the other atlas has never seen only gets a page if there's something to put on it.
                if ((target.dimensions().containsKey(entry.getKey()) || map.hasSharedMarks()) && target.in(entry.getKey()).addSharedMarks(map)) {
                    target.setDirty();
                }
                TOLD.put(way, now);
                continue;
            }
            DimensionMap other = target.in(entry.getKey());
            boolean changed = map.changes() != told.changes && other.addTiles(map, told.changes);
            changed |= map.markChanges() != told.markChanges && other.addMarks(map);
            if (changed) {
                target.setDirty();
            }
            TOLD.put(way, now);
        }
    }
}
