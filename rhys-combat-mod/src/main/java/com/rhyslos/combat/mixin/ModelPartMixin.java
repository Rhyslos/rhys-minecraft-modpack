package com.rhyslos.combat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.rhyslos.combat.client.Bend;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets arms and legs bend. Sleeves and armour copy it from what's under them. */
@Mixin(ModelPart.class)
public class ModelPartMixin implements Bend.Bendable {
    @Unique
    private Bend rhys$bend;

    @Override
    public Bend rhysBend() {
        return rhys$bend;
    }

    @Override
    public void rhysBend(Bend bend) {
        rhys$bend = bend;
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void copyBend(ModelPart other, CallbackInfo info) {
        rhys$bend = Bend.of(other);
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"), cancellable = true)
    private void drawBent(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour, CallbackInfo info) {
        ModelPart part = (ModelPart) (Object) this;
        if (rhys$bend == null) {
            return;
        }
        if (part.visible && !part.skipDraw) {
            pose.pushPose();
            part.translateAndRotate(pose);
            rhys$bend.draw(part, pose.last(), buffer, light, overlay, colour);
            pose.popPose();
        }
        info.cancel();
    }
}
