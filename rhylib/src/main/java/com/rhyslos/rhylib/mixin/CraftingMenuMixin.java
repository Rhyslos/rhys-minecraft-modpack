package com.rhyslos.rhylib.mixin;

import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Used by both the crafting table and the grid in the inventory. */
@Mixin(CraftingMenu.class)
public class CraftingMenuMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void checkSkills(AbstractContainerMenu menu, Level level, Player player, CraftingContainer grid, ResultContainer result, RecipeHolder<CraftingRecipe> recipe, CallbackInfo info) {
        Skills.checkGrid(menu, player, result);
    }
}
