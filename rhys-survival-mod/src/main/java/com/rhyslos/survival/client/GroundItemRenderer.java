package com.rhyslos.survival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.survival.ground.GroundItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Dropped blocks lie still, instead of floating and spinning. */
public class GroundItemRenderer extends ItemEntityRenderer {
    private final ItemRenderer items;

    public GroundItemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ItemEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        ItemStack stack = entity.getItem();
        if (!GroundItems.isPickedUpByHand(stack)) {
            super.render(entity, yaw, partialTick, pose, buffer, light);
            return;
        }
        BakedModel model = items.getModel(stack, entity.level(), null, entity.getId());
        boolean block = model.isGui3d();
        RandomSource random = RandomSource.create(entity.getId() * 31L);
        // A few on top of each other for bigger stacks.
        int shown = stack.getCount() > 32 ? 4 : stack.getCount() > 16 ? 3 : stack.getCount() > 1 ? 2 : 1;
        for (int i = 0; i < shown; i++) {
            pose.pushPose();
            if (i > 0) {
                pose.translate((random.nextFloat() - 0.5F) * 0.35F, block ? 0 : i * 0.03F, (random.nextFloat() - 0.5F) * 0.35F);
            }
            if (block) {
                // The model floats a little above its own origin, so this sets it down on the ground.
                pose.translate(0, -0.06F + i * 0.002F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
            } else {
                pose.translate(0, 0.03F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.translate(0, -0.12F, 0);
            }
            items.render(stack, ItemDisplayContext.GROUND, false, pose, buffer, light, OverlayTexture.NO_OVERLAY, model);
            pose.popPose();
        }
    }
}
