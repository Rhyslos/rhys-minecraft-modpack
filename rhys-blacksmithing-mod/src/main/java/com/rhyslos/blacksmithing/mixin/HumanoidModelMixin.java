package com.rhyslos.blacksmithing.mixin;

import com.rhyslos.blacksmithing.client.Hammering;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes a player's body swing the hammer. */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void hammer(LivingEntity entity, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (entity instanceof Player player) {
            Hammering.pose(player, (HumanoidModel<?>) (Object) this, age - entity.tickCount);
        }
    }
}
