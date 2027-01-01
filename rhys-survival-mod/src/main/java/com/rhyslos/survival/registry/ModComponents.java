package com.rhyslos.survival.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.food.Freshness;
import com.rhyslos.survival.water.WaterContents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Survival.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WaterContents>> WATER = COMPONENTS.registerComponentType("water",
            builder -> builder.persistent(WaterContents.CODEC).networkSynchronized(WaterContents.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Freshness>> FRESHNESS = COMPONENTS.registerComponentType("freshness",
            builder -> builder.persistent(Freshness.CODEC).networkSynchronized(Freshness.STREAM_CODEC));
    /** On raw hides that have been scraped clean. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> SCRAPED = COMPONENTS.registerComponentType("scraped",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    /** On armour with a warm lining. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> LINING = COMPONENTS.registerComponentType("lining",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** What the lining is made of, so it can be drawn: "sheep" or "fur". */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LINING_KIND = COMPONENTS.registerComponentType("lining_kind",
            builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** On armour with a cooling inlay. Never together with a lining. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> COOLING = COMPONENTS.registerComponentType("cooling",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    /** How many blocks of rope a grappling hook has. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ROPE_LENGTH = COMPONENTS.registerComponentType("rope_length",
            builder -> builder.persistent(Codec.intRange(1, 256)).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModComponents() {
    }
}
