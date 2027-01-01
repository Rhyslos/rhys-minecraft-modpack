package com.rhyslos.combat.mixin;

import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Skeletons can shoot with any bow, and not only Minecraft's own. */
@Mixin(AbstractSkeleton.class)
public class AbstractSkeletonMixin {
    @Redirect(method = "reassessWeaponGoal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
    private boolean anyBow(ItemStack stack, Item item) {
        return item == Items.BOW ? stack.getItem() instanceof BowItem : stack.is(item);
    }
}
