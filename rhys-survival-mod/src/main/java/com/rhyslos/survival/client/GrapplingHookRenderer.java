package com.rhyslos.survival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.grapple.GrapplingHook;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The hook, and the rope down to whoever threw it. */
public class GrapplingHookRenderer extends EntityRenderer<GrapplingHook> {
    private static final ResourceLocation ROPE = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "textures/block/rope.png");
    private static final float HALF_WIDTH = 0.0625F;

    private final ItemRenderer items;

    public GrapplingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(GrapplingHook hook, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        pose.scale(0.6F, 0.6F, 0.6F);
        items.renderStatic(new ItemStack(ModItems.GRAPPLING_HOOK.get()), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffer, hook.level(), hook.getId());
        pose.popPose();

        Vec3 end;
        if (hook.state() == GrapplingHook.State.HANGING) {
            end = new Vec3(0, -hook.length(), 0);
        } else if (hook.level().getEntity(hook.ownerId()) instanceof Player player) {
            // A little to the side, so it doesn't fill the view of whoever holds it.
            float turn = (float) Math.toRadians(player == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                    ? player.getViewYRot(partialTick) : player.getPreciseBodyRotation(partialTick));
            end = player.getPosition(partialTick).add(-Math.cos(turn) * 0.35, 1.0, -Math.sin(turn) * 0.35).subtract(hook.getPosition(partialTick));
        } else {
            return;
        }
        double length = end.length();
        if (length < 0.1) {
            return;
        }
        Vec3 along = end.scale(1 / length);
        Vec3 side = (Math.abs(along.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).cross(along).normalize();
        Vec3 other = side.cross(along).normalize();
        VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(ROPE));
        for (double from = 0; from < length; from++) {
            double to = Math.min(from + 1, length);
            piece(out, pose.last(), along, side, from, to, light);
            piece(out, pose.last(), along, other, from, to, light);
        }
    }

    private static void piece(VertexConsumer out, PoseStack.Pose pose, Vec3 along, Vec3 side, double from, double to, int light) {
        // The rope is two pixels wide, in the middle of its texture.
        vertex(out, pose, along.scale(from).add(side.scale(-HALF_WIDTH)), 7 / 16F, 0, light);
        vertex(out, pose, along.scale(to).add(side.scale(-HALF_WIDTH)), 7 / 16F, (float) (to - from), light);
        vertex(out, pose, along.scale(to).add(side.scale(HALF_WIDTH)), 9 / 16F, (float) (to - from), light);
        vertex(out, pose, along.scale(from).add(side.scale(HALF_WIDTH)), 9 / 16F, 0, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 at, float u, float v, int light) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(GrapplingHook hook) {
        return ROPE;
    }
}
