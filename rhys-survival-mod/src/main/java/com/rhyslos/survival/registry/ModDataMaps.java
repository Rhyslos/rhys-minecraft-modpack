package com.rhyslos.survival.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.survival.Survival;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public final class ModDataMaps {
    /** How much water a food or drink gives. 2 is one drop on the bar. */
    public static final DataMapType<Item, Integer> WATER = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "water"), Registries.ITEM, Codec.INT)
            .synced(Codec.INT, false).build();

    private ModDataMaps() {
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(WATER);
    }
}
