package com.rhyslos.combat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.combat.client.WornArmour;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armour with shapes is drawn by WornArmour instead. */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {
    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void drawShapes(PoseStack pose, MultiBufferSource buffers, LivingEntity wearer, EquipmentSlot slot, int light, HumanoidModel<?> model, float walk, float walkAmount, float partialTick, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> body && WornArmour.draw(pose, buffers, wearer, slot, light, body, partialTick)) {
            info.cancel();
        }
    }
}
