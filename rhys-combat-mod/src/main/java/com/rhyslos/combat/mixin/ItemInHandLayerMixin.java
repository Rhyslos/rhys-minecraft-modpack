package com.rhyslos.combat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.combat.client.Bend;
import com.rhyslos.combat.client.FightModel;
import com.rhyslos.combat.fight.Fighter;
import com.rhyslos.combat.fight.Style;
import com.rhyslos.combat.fight.Weapons;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A two-handed sword is held in both hands, so there's no room for anything else. */
@Mixin(ItemInHandLayer.class)
public class ItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void drawSword(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        Fighter fighter = FightModel.posing(entity);
        if (fighter == null || !(((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        if (stack == Weapons.held(entity)) {
            FightModel.drawSword(pose, buffers, entity, model, light);
        } else if (stack.getItem() instanceof ShieldItem && fighter.style() == Style.SHIELD) {
            FightModel.drawShield(pose, buffers, entity, model, light);
        } else if (!fighter.style().isTwoHanded() && !fighter.style().isPair()) {
            // A torch, or anything else, the normal way.
            return;
        }
        info.cancel();
    }

    /** What's in the other hand follows the elbow. */
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ArmedModel;translateToHand(Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", shift = At.Shift.AFTER))
    private void bendHand(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        if (((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model) {
            Bend bend = Bend.of(arm == HumanoidArm.LEFT ? model.leftArm : model.rightArm);
            if (bend != null) {
                pose.mulPose(bend.lower());
            }
        }
    }
}
