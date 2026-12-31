package com.rhyslos.survival.clothing;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
import com.rhyslos.survival.temperature.Climate;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** How warm clothes are. One piece of plain leather armour is 1. */
public final class Clothing {
    public static final float LINING_WARMTH = 2;
    public static final float COOLING_PER_PIECE = 15;

    private Clothing() {
    }

    public static float warmth(ItemStack stack) {
        Float own = stack.getItemHolder().getData(ModDataMaps.WARMTH);
        return (own != null ? own : 0) + (stack.has(ModComponents.LINING) || stack.is(ModTags.SUITS_ANY_WEATHER) ? LINING_WARMTH : 0);
    }

    /** How many degrees a cooling inlay takes off in the heat. */
    public static float cooling(ItemStack stack) {
        if (stack.is(ModTags.SUITS_ANY_WEATHER)) {
            // Also takes away the heat from its own warmth.
            return COOLING_PER_PIECE + LINING_WARMTH * Climate.HEAT_PER_WARMTH;
        }
        return stack.has(ModComponents.COOLING) ? COOLING_PER_PIECE : 0;
    }

    /** Bare metal is cold in the cold and hot in the heat. A lining fixes that. */
    public static boolean isBareMetal(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem && !stack.is(ModTags.WARM_CLOTHING) && !stack.has(ModComponents.LINING) && !stack.is(ModTags.SUITS_ANY_WEATHER);
    }

    /** Heavy armour sinks into the snow, unless it's lined. */
    public static boolean isHeavy(ItemStack stack) {
        return (isBareMetal(stack) || stack.is(ModTags.SUITS_ANY_WEATHER)) && !stack.is(ModTags.LIGHT_ARMOUR);
    }
}
