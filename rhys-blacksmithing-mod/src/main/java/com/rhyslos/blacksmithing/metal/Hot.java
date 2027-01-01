package com.rhyslos.blacksmithing.metal;

import com.mojang.serialization.Codec;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.smithing.Work;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Metal fresh from the fire. It cools bit by bit until it has no heat left. All hot metal counts as equal, so it still stacks.
 *
 * @param until when it has gone completely cold
 */
public record Hot(long until) {
    public static final Codec<Hot> CODEC = Codec.LONG.xmap(Hot::new, Hot::until);
    public static final StreamCodec<ByteBuf, Hot> STREAM_CODEC = ByteBufCodecs.VAR_LONG.map(Hot::new, Hot::until);

    /** Below this it's too cold to shape, even though it's still warm. */
    public static final float TOO_COLD = 0.25F;
    /** Something you've just finished stays hot for at least this long, so there's time to get it to the water. */
    private static final int TIME_TO_QUENCH = 400;

    public static boolean isHot(ItemStack stack) {
        return stack.has(ModComponents.HOT);
    }

    /** How long it takes from white-hot to completely cold, in ticks. */
    public static long life(Metal metal) {
        return Math.max(Math.round(metal.hotSeconds * 20 * BlacksmithingConfig.HOT_TIME.get() / (1 - TOO_COLD)), 20);
    }

    /** From 1 when it's white-hot to 0 when it's cold. */
    public static float warmth(ItemStack stack, Level level) {
        Hot hot = stack.get(ModComponents.HOT);
        return hot == null ? 0 : Math.clamp((hot.until - level.getGameTime()) / (float) life(Metal.of(stack)), 0, 1);
    }

    public static ItemStack heat(ItemStack stack, Level level) {
        return heat(stack, level, 1);
    }

    /** @param amount 1 for white-hot. More than that stays white-hot for a while. */
    public static ItemStack heat(ItemStack stack, Level level, float amount) {
        stack.set(ModComponents.HOT, new Hot(level.getGameTime() + Math.round(life(Metal.of(stack)) * (double) amount)));
        Work work = stack.get(ModComponents.WORK);
        if (work != null) {
            stack.set(ModComponents.WORK, work.reheated());
        }
        return stack;
    }

    /** For something that just got its last hit. */
    public static void keepForWater(ItemStack stack, Level level) {
        Hot hot = stack.get(ModComponents.HOT);
        stack.set(ModComponents.HOT, new Hot(Math.max(hot == null ? 0 : hot.until, level.getGameTime() + TIME_TO_QUENCH)));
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
