package com.rhyslos.survival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.survival.wood.FallingTree;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

/** Draws the tree's blocks, tipping over the edge of the lowest log. */
public class FallingTreeRenderer extends EntityRenderer<FallingTree> {
    private final BlockRenderDispatcher blocks;

    public FallingTreeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(FallingTree tree, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        Direction direction = tree.fallDirection();
        float edgeX = direction.getStepX() * 0.5F;
        float edgeZ = direction.getStepZ() * 0.5F;

        pose.pushPose();
        pose.translate(edgeX, 0.0F, edgeZ);
        pose.mulPose(new Quaternionf().rotationAxis(tree.angle(partialTick), direction.getStepZ(), 0.0F, -direction.getStepX()));
        pose.translate(-edgeX, 0.0F, -edgeZ);
        for (FallingTree.Part part : tree.parts()) {
            pose.pushPose();
            pose.translate(part.offset().getX() - 0.5F, part.offset().getY(), part.offset().getZ() - 0.5F);
            blocks.renderSingleBlock(part.state(), pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(tree, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FallingTree tree) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
