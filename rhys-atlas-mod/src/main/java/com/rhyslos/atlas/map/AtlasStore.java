package com.rhyslos.atlas.map;

import com.rhyslos.atlas.AtlasItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Finds the map that belongs to a book, and remembers which books have been linked. */
public class AtlasStore extends SavedData {
    private static final Factory<AtlasStore> FACTORY = new Factory<>(AtlasStore::new, AtlasStore::load, null);

    /** An atlas that was linked to another points to that one. Books far away find their way through this. */
    private final Map<UUID, UUID> linked = new HashMap<>();

    public static AtlasStore of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "rhys_atlas");
    }

    public UUID resolve(UUID id) {
        while (linked.containsKey(id)) {
            id = linked.get(id);
        }
        return id;
    }

    public static AtlasMap map(MinecraftServer server, UUID id) {
        return server.overworld().getDataStorage().computeIfAbsent(AtlasMap.FACTORY, "rhys_atlas_" + of(server).resolve(id));
    }

    /** What a player has seen with their own eyes, whether or not they had an atlas with them. */
    public static AtlasMap memory(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(AtlasMap.FACTORY, "rhys_atlas_seen_" + player.getUUID());
    }

    /** Every atlas a player carries. */
    public static List<ItemStack> books(ServerPlayer player) {
        List<ItemStack> books = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof AtlasItem) {
                books.add(player.getInventory().getItem(i));
            }
        }
        return books;
    }

    /** The different maps a player carries. */
    public static Set<UUID> carried(ServerPlayer player) {
        AtlasStore store = of(player.server);
        Set<UUID> ids = new LinkedHashSet<>();
        books(player).forEach(book -> ids.add(store.resolve(AtlasItem.id(book))));
        return ids;
    }

    /** Makes a new atlas that starts with the same content, and goes its own way from there. */
    public static ItemStack copy(MinecraftServer server, ItemStack book) {
        ItemStack copy = book.copyWithCount(1);
        UUID id = UUID.randomUUID();
        AtlasItem.setId(copy, id);
        map(server, id).add(map(server, AtlasItem.id(book)));
        return copy;
    }

    /** Puts these atlases together into one map, which all of them show from now on. */
    public static void link(MinecraftServer server, Set<UUID> ids) {
        AtlasStore store = of(server);
        List<UUID> all = ids.stream().map(store::resolve).distinct().toList();
        for (UUID other : all.subList(1, all.size())) {
            map(server, all.getFirst()).add(map(server, other));
            store.linked.put(other, all.getFirst());
        }
        store.setDirty();
        Surveying.startOver();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        linked.forEach((from, to) -> tag.putUUID(from.toString(), to));
        return tag;
    }

    private static AtlasStore load(CompoundTag tag, HolderLookup.Provider registries) {
        AtlasStore store = new AtlasStore();
        tag.getAllKeys().forEach(key -> store.linked.put(UUID.fromString(key), tag.getUUID(key)));
        return store;
    }
}
