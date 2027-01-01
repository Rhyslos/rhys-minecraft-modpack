package com.rhyslos.blacksmithing.client;

import com.rhyslos.rhylib.client.WorkCamera;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.smithing.Work;
import com.rhyslos.blacksmithing.smithing.WorkpieceEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Draws the metal on the anvil. Every hit makes it look less like an ingot and more like what it's going to be. */
public class WorkpieceRenderer extends EntityRenderer<WorkpieceEntity> {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** How big one pixel of the item's picture is on the anvil. */
    private static final float PIXEL = 0.042F;
    /** From cold to white-hot. The first is replaced by the metal's own colour. */
    private static final int[] HEAT = {0, 0x6E1D12, 0xC23A14, 0xF07A1E, 0xFFC04A};

    public WorkpieceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(WorkpieceEntity entity) {
        return WHITE;
    }

    private static int spotPixel(WorkpieceEntity piece, MetalShape shape) {
        return shape.pick(piece.getId() * 31 + piece.work().hits() * 7);
    }

    /** Where to hit, or null when there's nothing to hit. */
    public static Vec3 spot(WorkpieceEntity piece) {
        if (!piece.canBeHit()) {
            return null;
        }
        MetalShape shape = MetalShape.of(piece.work());
        int pixel = spotPixel(piece, shape);
        Vec3 local = new Vec3((pixel % MetalShape.SIZE - 7.5) * PIXEL, 0, (pixel / MetalShape.SIZE - 7.5) * PIXEL);
        return piece.position().add(local.yRot(-piece.getYRot() * Mth.DEG_TO_RAD));
    }

    private static int own(Metal metal) {
        return switch (metal) {
            case COPPER -> 0xB9684A;
            case BRONZE -> 0xA97C36;
            case IRON -> 0xB4B4B4;
            case STEEL -> 0x7F8994;
            case MITHRIL -> 0x7F9CCB;
            case SINANITE -> 0x3F8259;
            case NETHERITE -> 0x4C4348;
            case SILVER -> 0xC9D0D8;
            case DARK_SILVER -> 0x6C6C71;
            case BLACK_STEEL -> 0x2A2C33;
        };
    }

    private static int blend(float amount, int from, int to) {
        return FastColor.ARGB32.lerp(Mth.clamp(amount, 0, 1), from | 0xFF000000, to | 0xFF000000);
    }

    private static int heatColor(float heat, int cold) {
        float at = Mth.clamp((float) Math.pow(heat, 0.8), 0, 0.999F) * (HEAT.length - 1);
        int step = (int) at;
        return blend(at - step, step == 0 ? cold : HEAT[step], HEAT[step + 1]);
    }

    @Override
    public void render(WorkpieceEntity piece, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Work work = piece.work();
        if (work == null) {
            return;
        }
        MetalShape shape = MetalShape.of(work);
        float heat = piece.heat();
        float thick = thickness(piece.piece());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-piece.getYRot()));
        pose.translate(0, 0.002F, 0);
        drawMetal(pose, buffers, shape, work.metal(), heat, work.repair(), thick, light);
        pose.translate(-8 * PIXEL, 0, -8 * PIXEL);
        if (piece.canBeHit()) {
            drawSpot(piece, partialTick, pose, buffers, shape, thick);
        }
        pose.popPose();
        if (WorkCamera.isOn() && Hammering.aimedAt() == piece) {
            Vec3 aim = Hammering.aim(Minecraft.getInstance().player, piece, partialTick);
            if (aim != null) {
                pose.pushPose();
                pose.translate(aim.x - piece.getX(), thick + 0.02F, aim.z - piece.getZ());
                VertexConsumer mark = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                flat(pose.last(), mark, -0.035F, -0.005F, 0.035F, 0.005F, 0, 0xFFFFFFFF);
                flat(pose.last(), mark, -0.005F, -0.035F, 0.005F, 0.035F, 0, 0xFFFFFFFF);
                pose.popPose();
            }
        }
        super.render(piece, yaw, partialTick, pose, buffers, light);
    }

    /** Metal gets thinner as it's shaped. */
    static float thickness(ItemStack stack) {
        Work work = stack.get(ModComponents.WORK);
        float done = work == null ? Metal.ofIngot(stack) == null ? 1 : 0 : work.repair() ? 1 : Math.min(work.hits() / (float) work.needed(), 1);
        return Mth.lerp(done, 3.2F, 1.6F) * PIXEL;
    }

    /** Metal lying flat with its middle here, glowing as much as it's hot. With its own colours, it looks like the finished thing once it has cooled. */
    static void drawMetal(PoseStack pose, MultiBufferSource buffers, MetalShape shape, Metal kind, float heat, boolean ownColours, float thick, int light) {
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), Math.round(Math.min(heat * 3, 1) * 15)), LightTexture.sky(light));
        pose.pushPose();
        pose.translate(-8 * PIXEL, 0, -8 * PIXEL);
        VertexConsumer metal = buffers.getBuffer(RenderType.entitySolid(WHITE));
        for (int y = 0; y < MetalShape.SIZE; y++) {
            for (int x = 0; x < MetalShape.SIZE; x++) {
                if (!shape.has(x, y)) {
                    continue;
                }
                boolean edge = !shape.has(x - 1, y) || !shape.has(x + 1, y) || !shape.has(x, y - 1) || !shape.has(x, y + 1);
                int color = heatColor(heat * (edge ? Mth.lerp(heat, 0.7F, 0.9F) : 1), own(kind));
                if (ownColours) {
                    color = blend(Math.min(heat * 2, 0.8F), shape.color(x, y), color);
                }
                // A little rough, like real metal.
                float rough = 0.93F + ((x * 73 ^ y * 151) & 7) / 7F * 0.1F;
                color = blend(1 - Math.min(rough, 1), color, 0);
                box(pose.last(), metal, x * PIXEL, y * PIXEL, thick, shape, x, y, color, lit);
            }
        }
        pose.popPose();
    }

    /** A star with four points, facing you. */
    static void star(PoseStack pose, MultiBufferSource buffers, float shine) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        for (int i = 0; i < 4; i++) {
            float length = 1 - i * 0.24F;
            float wide = 0.06F + i * 0.06F;
            int color = (int) (shine * 255) << 24 | 0xFFFBE0;
            upright(pose.last(), buffer, -length, -wide, length, wide, i * 0.002F, color);
            upright(pose.last(), buffer, -wide, -length, wide, length, i * 0.002F, color);
        }
    }

    private static void upright(PoseStack.Pose pose, VertexConsumer buffer, float x1, float y1, float x2, float y2, float z, int color) {
        quad(pose, buffer, color, LightTexture.FULL_BRIGHT, 0, 1, 0, x1, y1, z, x2, y1, z, x2, y2, z, x1, y2, z);
    }

    private static void drawSpot(WorkpieceEntity piece, float partialTick, PoseStack pose, MultiBufferSource buffers, MetalShape shape, float thick) {
        int pixel = spotPixel(piece, shape);
        float glow = piece.glow(partialTick);
        pose.pushPose();
        pose.translate((pixel % MetalShape.SIZE + 0.5F) * PIXEL, thick, (pixel / MetalShape.SIZE + 0.5F) * PIXEL);
        VertexConsumer light = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        // A blocky round spot: a wide faint one, and a bright one that grows inside it.
        disc(pose.last(), light, 2.6F, 0.004F, (int) (50 + glow * 90) << 24 | 0xFFF0A0);
        disc(pose.last(), light, 0.6F + glow * 1.4F, 0.008F, (int) (70 + glow * 185) << 24 | 0xFFFFF4);
        pose.popPose();
    }

    private static void disc(PoseStack.Pose pose, VertexConsumer buffer, float pixels, float height, int color) {
        float r = pixels * PIXEL;
        float s = r * 0.6F;
        flat(pose, buffer, -s, -r, s, r, height, color);
        flat(pose, buffer, -r, -s, -s, s, height, color);
        flat(pose, buffer, s, -s, r, s, height, color);
    }

    private static void flat(PoseStack.Pose pose, VertexConsumer buffer, float x1, float z1, float x2, float z2, float y, int color) {
        quad(pose, buffer, color, LightTexture.FULL_BRIGHT, 0, 1, 0, x1, y, z1, x1, y, z2, x2, y, z2, x2, y, z1);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer buffer, float x1, float z1, float top, MetalShape shape, int x, int y, int color, int light) {
        float x2 = x1 + PIXEL;
        float z2 = z1 + PIXEL;
        quad(pose, buffer, color, light, 0, 1, 0, x1, top, z1, x1, top, z2, x2, top, z2, x2, top, z1);
        if (!shape.has(x, y + 1)) {
            quad(pose, buffer, color, light, 0, 0, 1, x1, top, z2, x1, 0, z2, x2, 0, z2, x2, top, z2);
        }
        if (!shape.has(x, y - 1)) {
            quad(pose, buffer, color, light, 0, 0, -1, x2, top, z1, x2, 0, z1, x1, 0, z1, x1, top, z1);
        }
        if (!shape.has(x + 1, y)) {
            quad(pose, buffer, color, light, 1, 0, 0, x2, top, z2, x2, 0, z2, x2, 0, z1, x2, top, z1);
        }
        if (!shape.has(x - 1, y)) {
            quad(pose, buffer, color, light, -1, 0, 0, x1, top, z1, x1, 0, z1, x1, 0, z2, x1, top, z2);
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int color, int light, float nx, float ny, float nz, float... corners) {
        for (int i = 0; i < 12; i += 3) {
            buffer.addVertex(pose, corners[i], corners[i + 1], corners[i + 2]).setColor(color).setUv(0.5F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }
}
