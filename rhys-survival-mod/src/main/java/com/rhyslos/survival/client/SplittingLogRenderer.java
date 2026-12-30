package com.rhyslos.survival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.rhyslos.survival.wood.SplittingLogBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/** Draws a thinner log with the bark and rings of whichever log it is, so it works for every kind of wood. */
public class SplittingLogRenderer implements BlockEntityRenderer<SplittingLogBlock.Entity> {
    private static final float MIN = 4 / 16F;
    private static final float MAX = 12 / 16F;
    private static final float HEIGHT = 14 / 16F;

    public SplittingLogRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SplittingLogBlock.Entity entity, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        VertexConsumer out = buffer.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
        TextureAtlasSprite bark = sprite(entity.logState(), Direction.NORTH);
        TextureAtlasSprite rings = sprite(entity.logState(), Direction.UP);
        PoseStack.Pose last = pose.last();

        side(out, last, bark, light, MAX, MIN, MIN, MIN, 0, -1);
        side(out, last, bark, light, MIN, MAX, MAX, MAX, 0, 1);
        side(out, last, bark, light, MIN, MIN, MIN, MAX, -1, 0);
        side(out, last, bark, light, MAX, MAX, MAX, MIN, 1, 0);

        // The whole end of the log, so the bark still goes around the edge.
        vertex(out, last, MIN, HEIGHT, MIN, rings.getU(0), rings.getV(0), light, 0, 1, 0);
        vertex(out, last, MIN, HEIGHT, MAX, rings.getU(0), rings.getV(1), light, 0, 1, 0);
        vertex(out, last, MAX, HEIGHT, MAX, rings.getU(1), rings.getV(1), light, 0, 1, 0);
        vertex(out, last, MAX, HEIGHT, MIN, rings.getU(1), rings.getV(0), light, 0, 1, 0);
    }

    /** One side, going from the left edge to the right edge as seen from outside. */
    private static void side(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite bark, int light, float x1, float x2, float z1, float z2, float nx, float nz) {
        float u1 = bark.getU(MIN);
        float u2 = bark.getU(MAX);
        float top = bark.getV(1 - HEIGHT);
        float bottom = bark.getV(1);
        vertex(out, pose, x1, HEIGHT, z1, u1, top, light, nx, 0, nz);
        vertex(out, pose, x1, 0, z1, u1, bottom, light, nx, 0, nz);
        vertex(out, pose, x2, 0, z2, u2, bottom, light, nx, 0, nz);
        vertex(out, pose, x2, HEIGHT, z2, u2, top, light, nx, 0, nz);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private static TextureAtlasSprite sprite(BlockState log, Direction side) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(log);
        List<BakedQuad> quads = model.getQuads(log, side, RandomSource.create(0), ModelData.EMPTY, null);
        return quads.isEmpty() ? model.getParticleIcon(ModelData.EMPTY) : quads.getFirst().getSprite();
    }
}
