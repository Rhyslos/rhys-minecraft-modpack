package com.rhyslos.combat.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.combat.Combat;
import com.rhyslos.combat.armour.Part;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Combat.MOD_ID);

    /** The shape of a loose piece. Without it, it has the basic one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SHAPE = COMPONENTS.registerComponentType("shape",
            builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    /** What finished armour was put together from. Without it, it's all basic shapes in one metal. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Part>>> PARTS = COMPONENTS.registerComponentType("parts",
            builder -> builder.persistent(Part.CODEC.listOf()).networkSynchronized(Part.STREAM_CODEC.apply(ByteBufCodecs.list())));
    /** The colour of the cape on armour for the chest. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAPE = COMPONENTS.registerComponentType("cape",
            builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT));

    /** Which kind of arrow in a quiver is used next. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SELECTED = COMPONENTS.registerComponentType("selected",
            builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModComponents() {
    }
}
