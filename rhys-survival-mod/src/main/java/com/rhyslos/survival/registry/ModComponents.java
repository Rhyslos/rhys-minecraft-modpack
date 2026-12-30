package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.water.WaterContents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Survival.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WaterContents>> WATER = COMPONENTS.registerComponentType("water",
            builder -> builder.persistent(WaterContents.CODEC).networkSynchronized(WaterContents.STREAM_CODEC));

    private ModComponents() {
    }
}
