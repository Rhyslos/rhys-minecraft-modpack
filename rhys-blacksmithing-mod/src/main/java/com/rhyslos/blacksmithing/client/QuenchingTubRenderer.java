package com.rhyslos.blacksmithing.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** What you're holding in the water, turning from orange to its own colour. */
public class QuenchingTubRenderer implements BlockEntityRenderer<QuenchingTubBlockEntity> {
    public QuenchingTubRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(QuenchingTubBlockEntity tub, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = tub.dipped();
        if (stack.isEmpty()) {
            return;
        }
        float time = tub.getLevel().getGameTime() % 24000 + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0.62 + Mth.sin(time * 0.25F) * 0.02, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(25));
        // Standing up, with the head of a tool in the water.
        pose.mulPose(Axis.XP.rotationDegrees(-80));
        pose.scale(0.85F, 0.85F, 0.85F);
        WorkpieceRenderer.drawMetal(pose, buffers, MetalShape.of(stack), Metal.of(stack), Hot.warmth(stack, tub.getLevel()), true, WorkpieceRenderer.thickness(stack), light);
        pose.popPose();
    }
}
