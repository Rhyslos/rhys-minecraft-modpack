package com.rhyslos.combat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.combat.client.WornArmour;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the gauntlets on your own arm in first person. */
@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    /** The sleeve of your skin would stick out through it. */
    @Inject(method = "renderHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V", ordinal = 1))
    private void hideSleeve(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo info) {
        sleeve.visible &= !WornArmour.hides(player, EquipmentSlot.CHEST, Piece.PAULDRONS, Piece.GAUNTLETS);
    }

    @Inject(method = "renderHand", at = @At("TAIL"))
    private void drawGauntlet(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo info) {
        WornArmour.drawArm(pose, buffers, player, arm, arm == ((PlayerRenderer) (Object) this).getModel().leftArm, light);
    }
}
