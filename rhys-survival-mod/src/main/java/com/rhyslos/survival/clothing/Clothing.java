package com.rhyslos.survival.clothing;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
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
        return (own != null ? own : 0) + (stack.has(ModComponents.LINING) ? LINING_WARMTH : 0);
    }

    /** How many degrees a cooling inlay takes off in the heat. */
    public static float cooling(ItemStack stack) {
        return stack.has(ModComponents.COOLING) ? COOLING_PER_PIECE : 0;
    }

    /** Bare metal is cold, heavy and sinks into the snow. A lining fixes that. */
    public static boolean isBareMetal(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem && !stack.is(ModTags.WARM_CLOTHING) && !stack.has(ModComponents.LINING);
    }
}
