package com.rhyslos.survival.mixin;

import com.rhyslos.survival.food.Freshness;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rotten food can't be cooked or crafted into something good. */
@Mixin(Ingredient.class)
public class IngredientMixin {
    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void refuseRotten(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (stack != null && Freshness.isRotten(stack)) {
            info.setReturnValue(false);
        }
    }
}
