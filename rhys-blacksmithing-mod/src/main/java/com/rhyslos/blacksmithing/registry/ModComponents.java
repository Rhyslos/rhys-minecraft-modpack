package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Quality;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Blacksmithing.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Hot>> HOT = COMPONENTS.registerComponentType("hot",
            builder -> builder.persistent(Hot.CODEC).networkSynchronized(Hot.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Quality>> QUALITY = COMPONENTS.registerComponentType("quality",
            builder -> builder.persistent(Quality.CODEC).networkSynchronized(Quality.STREAM_CODEC));

    private ModComponents() {
    }
}
