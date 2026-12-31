package com.rhyslos.villagers.village;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Every village that has been found in a world. */
public class Villages extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Factory<Villages> FACTORY = new Factory<>(Villages::new, Villages::load, null);

    private final Map<UUID, Village> villages = new LinkedHashMap<>();
    /** Crossroads that already have been looked at. */
    private final Set<Long> hamlets = new HashSet<>();
    /** Changes when a Grand Master dies, so a new one arises in a village nobody has found yet. */
    private int grandMasterLuck;

    public static Villages of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "rhys_villages");
    }

    public Collection<Village> all() {
        return villages.values();
    }

    public Village get(UUID id) {
        return villages.get(id);
    }

    /** The village this spot belongs to, or null. */
    public Village at(BlockPos pos, int radius) {
        Village nearest = null;
        for (Village village : villages.values()) {
            double distance = flatDistance(village.center(), pos);
            if (distance < radius && (nearest == null || distance < flatDistance(nearest.center(), pos))) {
                nearest = village;
            }
        }
        return nearest;
    }

    public static double flatDistance(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    public void add(Village village) {
        villages.put(village.id(), village);
        setDirty();
    }

    /** Returns true the first time for each crossroads. */
    public boolean visitCrossroads(BlockPos pos) {
        setDirty();
        return hamlets.add(pos.atY(0).asLong());
    }

    public int grandMasterLuck() {
        return grandMasterLuck;
    }

    public void onGrandMasterDeath() {
        grandMasterLuck++;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        villages.values().forEach(village -> list.add(village.save(registries)));
        tag.put("Villages", list);
        tag.put("Hamlets", new LongArrayTag(hamlets.stream().mapToLong(Long::longValue).toArray()));
        tag.putInt("GrandMasterLuck", grandMasterLuck);
        return tag;
    }

    private static Villages load(CompoundTag tag, HolderLookup.Provider registries) {
        Villages data = new Villages();
        for (Tag entry : tag.getList("Villages", Tag.TAG_COMPOUND)) {
            try {
                Village village = Village.load((CompoundTag) entry, registries);
                data.villages.put(village.id(), village);
            } catch (RuntimeException e) {
                // One broken village shouldn't take all the others with it.
                LOGGER.error("Couldn't load a village", e);
            }
        }
        for (long pos : tag.getLongArray("Hamlets")) {
            data.hamlets.add(pos);
        }
        data.grandMasterLuck = tag.getInt("GrandMasterLuck");
        return data;
    }
}
