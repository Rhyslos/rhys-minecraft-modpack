package com.rhyslos.survival.water;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.survival.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** The water in an item, and how many drinks there are. */
public record WaterContents(Water water, int drinks) {
    public static final WaterContents EMPTY = new WaterContents(Water.NONE, 0);
    public static final Codec<WaterContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Water.CODEC.fieldOf("water").forGetter(WaterContents::water),
            Codec.intRange(0, 64).fieldOf("drinks").forGetter(WaterContents::drinks)
    ).apply(instance, WaterContents::of));
    public static final StreamCodec<ByteBuf, WaterContents> STREAM_CODEC = StreamCodec.composite(
            Water.STREAM_CODEC, WaterContents::water,
            ByteBufCodecs.VAR_INT, WaterContents::drinks,
            WaterContents::of);

    public static WaterContents of(Water water, int drinks) {
        return drinks <= 0 || water == Water.NONE ? EMPTY : new WaterContents(water, drinks);
    }

    public static WaterContents get(ItemStack stack) {
        return stack.getOrDefault(ModComponents.WATER, EMPTY);
    }

    public static void set(ItemStack stack, WaterContents contents) {
        if (contents.drinks <= 0) {
            stack.remove(ModComponents.WATER);
        } else {
            stack.set(ModComponents.WATER, contents);
        }
    }

    public WaterContents withDrinks(int amount) {
        return of(water, amount);
    }
}
