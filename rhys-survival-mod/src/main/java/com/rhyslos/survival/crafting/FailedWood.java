package com.rhyslos.survival.crafting;

import com.rhyslos.survival.registry.ModItems;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** When an attempt at something wooden goes wrong, half of the planks can still be used. */
public final class FailedWood {
    private FailedWood() {
    }

    /** In quarters of a plank. */
    private static int worth(ItemStack stack) {
        return stack.is(ItemTags.PLANKS) || stack.is(ModItems.CRUDE_PLANKS) ? 4 : stack.is(ItemTags.LOGS) ? 8 : stack.is(ItemTags.WOODEN_SLABS) || stack.is(Items.STICK) ? 2 : 0;
    }

    public static void collect(ItemStack wanted, List<ItemStack> used, List<ItemStack> back) {
        int quarters = used.stream().mapToInt(FailedWood::worth).sum();
        if (quarters > 0) {
            used.removeIf(stack -> worth(stack) > 0);
            back.add(new ItemStack(ModItems.FAILED_WOODWORK.get(), Math.max(quarters / 8, 1)));
        }
    }
}
