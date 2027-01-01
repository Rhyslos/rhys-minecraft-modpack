package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.smithing.Work;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Blacksmithing.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Hot>> HOT = COMPONENTS.registerComponentType("hot",
            builder -> builder.persistent(Hot.CODEC).networkSynchronized(Hot.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Quality>> QUALITY = COMPONENTS.registerComponentType("quality",
            builder -> builder.persistent(Quality.CODEC).networkSynchronized(Quality.STREAM_CODEC));

    /** What an unfinished piece is going to be. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Work>> WORK = COMPONENTS.registerComponentType("work",
            builder -> builder.persistent(Work.CODEC).networkSynchronized(Work.STREAM_CODEC));
    /** The pieces on armour that isn't strapped together yet. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> PIECES = COMPONENTS.registerComponentType("pieces",
            builder -> builder.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC));
    /** What failed metalwork is made of. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Metal>> METAL = COMPONENTS.registerComponentType("metal",
            builder -> builder.persistent(Metal.CODEC).networkSynchronized(ByteBufCodecs.idMapper(number -> Metal.values()[Math.clamp(number, 0, Metal.values().length - 1)], Metal::ordinal)));
    /** On tongs that carry something hot, so they look like it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CARRYING = COMPONENTS.registerComponentType("carrying",
            builder -> builder.networkSynchronized(ByteBufCodecs.BOOL));

    private ModComponents() {
    }
}
