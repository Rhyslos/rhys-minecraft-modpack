package com.rhyslos.combat.mixin;

import com.rhyslos.combat.client.FightModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pose of someone with a two-handed sword. */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Unique
    private boolean rhys$posed;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void forget(LivingEntity entity, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (rhys$posed) {
            FightModel.reset((HumanoidModel<?>) (Object) this);
            rhys$posed = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void pose(LivingEntity entity, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        rhys$posed = FightModel.apply((HumanoidModel<?>) (Object) this, entity);
    }
}
