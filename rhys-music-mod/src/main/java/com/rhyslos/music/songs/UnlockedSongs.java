package com.rhyslos.music.songs;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Which songs each player has heard out in the world. */
public class UnlockedSongs extends SavedData {
    private static final Factory<UnlockedSongs> FACTORY = new Factory<>(UnlockedSongs::new, UnlockedSongs::load, null);

    private final Map<UUID, Set<String>> unlocked = new HashMap<>();

    public static UnlockedSongs of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "rhys_music");
    }

    public boolean has(UUID player, String song) {
        return unlocked.getOrDefault(player, Set.of()).contains(song);
    }

    /** Returns false if they had it already. */
    public boolean unlock(UUID player, String song) {
        setDirty();
        return unlocked.computeIfAbsent(player, key -> new TreeSet<>()).add(song);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        unlocked.forEach((player, songs) -> {
            ListTag list = new ListTag();
            songs.forEach(song -> list.add(StringTag.valueOf(song)));
            tag.put(player.toString(), list);
        });
        return tag;
    }

    public static UnlockedSongs load(CompoundTag tag, HolderLookup.Provider registries) {
        UnlockedSongs data = new UnlockedSongs();
        for (String player : tag.getAllKeys()) {
            Set<String> songs = new TreeSet<>();
            tag.getList(player, Tag.TAG_STRING).forEach(song -> songs.add(song.getAsString()));
            data.unlocked.put(UUID.fromString(player), songs);
        }
        return data;
    }
}
