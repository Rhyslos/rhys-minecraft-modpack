package com.rhyslos.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.combat.Combat;
import com.rhyslos.combat.fight.ThrownSpear;
import com.rhyslos.combat.fight.TwoHanded;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ThrownSpearRenderer extends EntityRenderer<ThrownSpear> {
    public ThrownSpearRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ThrownSpear thrown, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (thrown.tickCount < 6 && entityRenderDispatcher.distanceToSqr(thrown) < 4.5 * 4.5) {
            // You'd look right into the end of it when you've just thrown it.
            return;
        }
        ArmourShapes.Shape shape = ArmourShapes.get("sword", "spear");
        if (shape == null || !(thrown.spear().getItem() instanceof TwoHanded spear)) {
            return;
        }
        float around = Mth.lerp(partialTick, thrown.yRotO, thrown.getYRot()) * Mth.DEG_TO_RAD;
        float up = Mth.lerp(partialTick, thrown.xRotO, thrown.getXRot()) * Mth.DEG_TO_RAD;
        Vector3f ahead = new Vector3f(Mth.sin(around) * Mth.cos(up), Mth.sin(up), Mth.cos(around) * Mth.cos(up));
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), ahead));
        // The point is where it hits.
        pose.translate(0, -28 / 16F, 0);
        pose.mulPose(new Quaternionf().rotationX(Mth.PI));
        shape.draw(true, pose.last(), ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(shape.texture()), thrown.spear().hasFoil()), light, new ArmourShapes.Colours(spear.metal().colour, -1, 0));
        pose.popPose();
        super.render(thrown, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownSpear thrown) {
        return Combat.id("textures/armour/sword/spear.png");
    }
}
