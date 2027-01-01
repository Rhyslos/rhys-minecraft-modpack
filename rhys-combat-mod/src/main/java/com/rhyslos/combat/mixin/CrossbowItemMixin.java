package com.rhyslos.combat.mixin;

import com.rhyslos.combat.archery.CombatCrossbow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Each of our crossbows takes its own time to load. The game asks here for everything, also for the picture of your arms. */
@Mixin(CrossbowItem.class)
public class CrossbowItemMixin {
    /** Minecraft's own takes this many ticks without enchantments. */
    private static final float NORMAL = 25;

    @Inject(method = "getChargeDuration", at = @At("RETURN"), cancellable = true)
    private static void ownTime(ItemStack crossbow, LivingEntity shooter, CallbackInfoReturnable<Integer> info) {
        if (crossbow.getItem() instanceof CombatCrossbow ours) {
            info.setReturnValue(Math.max(Math.round(info.getReturnValue() * ours.kind.load / NORMAL), 1));
        }
    }
}
