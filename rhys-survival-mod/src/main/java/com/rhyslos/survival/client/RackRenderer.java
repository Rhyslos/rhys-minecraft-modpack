package com.rhyslos.survival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.survival.food.RackBlock;
import com.rhyslos.survival.food.RackBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Shows what's hanging on a rack: one hide in the middle, or four pieces of food. */
public class RackRenderer implements BlockEntityRenderer<RackBlockEntity> {
    private final ItemRenderer items;

    public RackRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(RackBlockEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        boolean hides = rack.getBlockState().getBlock() instanceof RackBlock block && block.forHides;
        float turn = rack.getBlockState().getValue(RackBlock.FACING).toYRot();
        for (int i = 0; i < RackBlockEntity.SIZE; i++) {
            ItemStack stack = rack.item(i);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-turn));
            if (!hides) {
                pose.translate(i % 2 == 0 ? -0.2F : 0.2F, i < 2 ? 0.2F : -0.2F, 0);
            }
            float size = hides ? 0.75F : 0.38F;
            pose.scale(size, size, size);
            items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffer, rack.getLevel(), i);
            pose.popPose();
        }
    }
}
