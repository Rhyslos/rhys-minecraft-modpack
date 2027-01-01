package com.rhyslos.combat.mixin;

import com.rhyslos.combat.archery.Quiver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Arrows you pull out of the ground go in your quiver. */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    @Inject(method = "tryPickup", at = @At("HEAD"), cancellable = true)
    private void intoQuiver(Player player, CallbackInfoReturnable<Boolean> info) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        ItemStack stack = arrow.getPickupItemStackOrigin().copy();
        if (arrow.pickup == AbstractArrow.Pickup.ALLOWED && Quiver.collect(player, stack) > 0) {
            info.setReturnValue(true);
        }
    }
}
