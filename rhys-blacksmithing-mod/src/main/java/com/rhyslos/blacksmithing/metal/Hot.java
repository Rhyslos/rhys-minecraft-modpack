package com.rhyslos.blacksmithing.metal;

import com.mojang.serialization.Codec;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Metal fresh from the fire. All hot metal counts as equal, so it still stacks. */
public record Hot(long until) {
    public static final Codec<Hot> CODEC = Codec.LONG.xmap(Hot::new, Hot::until);
    public static final StreamCodec<ByteBuf, Hot> STREAM_CODEC = ByteBufCodecs.VAR_LONG.map(Hot::new, Hot::until);

    public static boolean isHot(ItemStack stack) {
        return stack.has(ModComponents.HOT);
    }

    public static ItemStack heat(ItemStack stack, Level level) {
        stack.set(ModComponents.HOT, new Hot(level.getGameTime() + BlacksmithingConfig.HOT_SECONDS.get() * 20L));
        return stack;
    }

    /** Cooling in water hardens the metal. */
    public static void quench(ItemStack stack) {
        stack.remove(ModComponents.HOT);
        settle(stack);
    }

    /** Finished gear gets its final strength once it's cold. */
    public static void settle(ItemStack stack) {
        if (stack.has(ModComponents.QUALITY) && Metal.ofGear(stack) != null) {
            Quality.of(stack).applyTo(stack);
        }
    }

    /** Metal that's left to cool by itself gets softer, which only matters once it has been shaped. */
    public static void coolDown(ItemStack stack, Level level) {
        Hot hot = stack.get(ModComponents.HOT);
        if (hot == null || level.getGameTime() < hot.until) {
            return;
        }
        stack.remove(ModComponents.HOT);
        if (stack.has(ModComponents.QUALITY)) {
            stack.set(ModComponents.QUALITY, Quality.of(stack).worse());
        }
        settle(stack);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Hot;
    }

    @Override
    public int hashCode() {
        return 1;
    }
}
