package com.rhyslos.farming.crops;

import com.mojang.serialization.Codec;
import com.rhyslos.farming.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** How good a harvest turned out. Normal vegetables have no grade. */
public enum Grade implements StringRepresentable {
    POOR(0.6F), FINE(1.4F);

    public static final Codec<Grade> CODEC = StringRepresentable.fromEnum(Grade::values);
    public static final StreamCodec<ByteBuf, Grade> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Grade::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), Grade::ordinal);

    private final float worth;

    Grade(float worth) {
        this.worth = worth;
    }

    /** Null for a normal harvest. */
    public static Grade from(float care) {
        return care >= 0.8F ? FINE : care <= 0.35F ? POOR : null;
    }

    public void applyTo(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) {
            return;
        }
        stack.set(ModComponents.GRADE, this);
        int nutrition = this == FINE ? Math.max(Math.round(food.nutrition() * worth), food.nutrition() + 1) : Math.max(Math.round(food.nutrition() * worth), 1);
        stack.set(DataComponents.FOOD, new FoodProperties(nutrition, food.saturation() * worth, food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects()));
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
