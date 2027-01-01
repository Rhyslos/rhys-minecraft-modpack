package com.rhyslos.blacksmithing.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.smelting.HearthBlock;
import com.rhyslos.blacksmithing.smelting.HearthBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

import java.util.List;

/** The metal in the fire. It gets more and more orange, and glistens when it's ready. */
public class HearthRenderer implements BlockEntityRenderer<HearthBlockEntity> {
    private static final int STARS = 5;

    public HearthRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(HearthBlockEntity hearth, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<HearthBlockEntity.Piece> pieces = hearth.pieces();
        float time = (hearth.getLevel().getGameTime() % 24000 + partialTick) / 20;
        pose.pushPose();
        pose.translate(0.5, 1 / 16F + 0.002, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - hearth.getBlockState().getValue(HearthBlock.FACING).toYRot()));
        for (int i = 0; i < pieces.size(); i++) {
            HearthBlockEntity.Piece piece = pieces.get(i);
            boolean unfinished = piece.stack.has(ModComponents.WORK);
            pose.pushPose();
            if (!unfinished) {
                // Side by side with the ends towards you, and the last ones behind.
                float side = pieces.size() == 1 ? 0 : (i % 2 == 0 ? 0.17F : -0.17F);
                pose.translate(side, 0, pieces.size() < 3 ? -0.05F : i < 2 ? -0.2F : 0.17F);
                pose.mulPose(Axis.YP.rotationDegrees(90));
                pose.scale(0.8F, 1, 0.9F);
            } else {
                pose.scale(0.95F, 1, 0.95F);
            }
            WorkpieceRenderer.drawMetal(pose, buffers, MetalShape.of(piece.stack), Metal.of(piece.stack), piece.heat(), false, WorkpieceRenderer.thickness(piece.stack), light);
            if (piece.isReady()) {
                glisten(pose, buffers, time + i * 0.7F, unfinished ? 0.3F : 0.18F);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /** Small stars that come and go, like light on wet metal. */
    private static void glisten(PoseStack pose, MultiBufferSource buffers, float time, float width) {
        for (int i = 0; i < STARS; i++) {
            float shine = (float) Math.pow(Math.max(Mth.sin(time * (3.2F + i * 0.45F) + i * 2.1F), 0), 4);
            if (shine < 0.05F) {
                continue;
            }
            pose.pushPose();
            pose.translate((i * 37 % 10 / 9F - 0.5F) * 2 * width, 0.15F, (i * 53 % 10 / 9F - 0.5F) * 0.2F);
            // Always turned towards you, whatever way the block and the metal point.
            pose.mulPose(pose.last().pose().getUnnormalizedRotation(new Quaternionf()).invert());
            pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            pose.scale(0.05F + shine * 0.09F, 0.05F + shine * 0.09F, 1);
            WorkpieceRenderer.star(pose, buffers, shine);
            pose.popPose();
        }
    }
}
