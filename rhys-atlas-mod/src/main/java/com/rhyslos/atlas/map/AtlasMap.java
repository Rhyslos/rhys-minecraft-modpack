package com.rhyslos.atlas.map;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.TreeMap;

/** Everything in one atlas. Linked atlases share the same one. What a player remembers is kept the same way. */
public class AtlasMap extends SavedData {
    static final Factory<AtlasMap> FACTORY = new Factory<>(AtlasMap::new, AtlasMap::load, null);

    private final Map<ResourceLocation, DimensionMap> dimensions = new TreeMap<>();

    public DimensionMap in(ResourceLocation dimension) {
        return dimensions.computeIfAbsent(dimension, key -> new DimensionMap());
    }

    public Map<ResourceLocation, DimensionMap> dimensions() {
        return dimensions;
    }

    public void add(AtlasMap other) {
        other.dimensions.forEach((dimension, map) -> in(dimension).add(map));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        dimensions.forEach((dimension, map) -> tag.put(dimension.toString(), map.save()));
        return tag;
    }

    public static AtlasMap load(CompoundTag tag, HolderLookup.Provider registries) {
        AtlasMap atlas = new AtlasMap();
        tag.getAllKeys().forEach(key -> atlas.dimensions.put(ResourceLocation.parse(key), DimensionMap.load(tag.getCompound(key))));
        return atlas;
    }
}
