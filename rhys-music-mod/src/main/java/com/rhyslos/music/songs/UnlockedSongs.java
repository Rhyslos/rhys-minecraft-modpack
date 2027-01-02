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

    /** Everything else in the file is a player's id. */
    private static final String LAST = "LastDiscovery";

    private final Map<UUID, Set<String>> unlocked = new HashMap<>();
    /** When each player discovered something last, in the world's own time. */
    private final Map<UUID, Long> last = new HashMap<>();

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

    /** How many ticks a player has to wait before the next discovery. */
    public long rest(UUID player, long now, long rest) {
        return last.containsKey(player) ? Math.clamp(last.get(player) + rest - now, 0, rest) : 0;
    }

    /** Unlocks a song someone has listened to, unless it's too soon after the last one or they had it already. */
    public boolean discover(UUID player, String song, long now, long rest) {
        if (has(player, song) || rest(player, now, rest) > 0) {
            return false;
        }
        last.put(player, now);
        return unlock(player, song);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        unlocked.forEach((player, songs) -> {
            ListTag list = new ListTag();
            songs.forEach(song -> list.add(StringTag.valueOf(song)));
            tag.put(player.toString(), list);
        });
        CompoundTag times = new CompoundTag();
        last.forEach((player, time) -> times.putLong(player.toString(), time));
        tag.put(LAST, times);
        return tag;
    }

    public static UnlockedSongs load(CompoundTag tag, HolderLookup.Provider registries) {
        UnlockedSongs data = new UnlockedSongs();
        for (String player : tag.getAllKeys()) {
            if (player.equals(LAST)) {
                continue;
            }
            Set<String> songs = new TreeSet<>();
            tag.getList(player, Tag.TAG_STRING).forEach(song -> songs.add(song.getAsString()));
            data.unlocked.put(UUID.fromString(player), songs);
        }
        CompoundTag times = tag.getCompound(LAST);
        times.getAllKeys().forEach(player -> data.last.put(UUID.fromString(player), times.getLong(player)));
        return data;
    }
}
