package com.rhyslos.farming.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.farming.Farming;
import com.rhyslos.farming.crops.Grade;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Farming.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Grade>> GRADE = COMPONENTS.registerComponentType("grade",
            builder -> builder.persistent(Grade.CODEC).networkSynchronized(Grade.STREAM_CODEC));
    /** How many times a watering can can still water. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER = COMPONENTS.registerComponentType("water",
            builder -> builder.persistent(Codec.intRange(0, 1000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModComponents() {
    }
}
