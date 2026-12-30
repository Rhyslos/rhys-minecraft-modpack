package com.rhyslos.survival.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.survival.Survival;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public final class ModDataMaps {
    /** How much water a food or drink gives. 2 is one drop on the bar. */
    public static final DataMapType<Item, Integer> WATER = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "water"), Registries.ITEM, Codec.INT)
            .synced(Codec.INT, false).build();

    /** How many Minecraft days something lasts before it's rotten. */
    public static final DataMapType<Item, Float> SHELF_LIFE = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "shelf_life"), Registries.ITEM, Codec.FLOAT)
            .synced(Codec.FLOAT, false).build();
    /** Which leather or fur a raw hide becomes on a drying rack. */
    public static final DataMapType<Item, Item> DRIES_INTO = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "dries_into"), Registries.ITEM, BuiltInRegistries.ITEM.byNameCodec())
            .synced(BuiltInRegistries.ITEM.byNameCodec(), false).build();

    /** How warm clothing is. One piece of leather armour is 1. */
    public static final DataMapType<Item, Float> WARMTH = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "warmth"), Registries.ITEM, Codec.FLOAT)
            .synced(Codec.FLOAT, false).build();

    private ModDataMaps() {
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(WATER);
        event.register(SHELF_LIFE);
        event.register(DRIES_INTO);
        event.register(WARMTH);
    }
}
