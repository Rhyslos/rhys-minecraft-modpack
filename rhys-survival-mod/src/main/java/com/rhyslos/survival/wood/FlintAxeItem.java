package com.rhyslos.survival.wood;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/** The first tool. It stays in the grid, a little more worn, when used in a recipe. */
public class FlintAxeItem extends AxeItem {
    private static final Tier FLINT = new SimpleTier(BlockTags.INCORRECT_FOR_WOODEN_TOOL, 64, 3.0F, 0.0F, 5, () -> Ingredient.of(Items.FLINT));

    public FlintAxeItem() {
        super(FLINT, new Item.Properties().attributes(AxeItem.createAttributes(FLINT, 5.0F, -3.2F)));
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return stack.getDamageValue() + 1 < stack.getMaxDamage();
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (!hasCraftingRemainingItem(stack)) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copyWithCount(1);
        worn.setDamageValue(stack.getDamageValue() + 1);
        return worn;
    }
}
