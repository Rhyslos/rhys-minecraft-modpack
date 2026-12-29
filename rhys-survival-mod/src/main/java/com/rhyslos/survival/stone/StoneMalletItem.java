package com.rhyslos.survival.stone;

import com.rhyslos.survival.registry.ModItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/** The first mining tool. Slower than a pickaxe, and it smashes stone into loose stones. */
public class StoneMalletItem extends DiggerItem {
    private static final Tier MALLET = new SimpleTier(BlockTags.INCORRECT_FOR_STONE_TOOL, 120, 2.0F, 0.0F, 5, () -> Ingredient.of(ModItems.LOOSE_STONE.get()));

    public StoneMalletItem() {
        super(MALLET, BlockTags.MINEABLE_WITH_PICKAXE, new Item.Properties().attributes(DiggerItem.createAttributes(MALLET, 3.0F, -3.2F)));
    }
}
