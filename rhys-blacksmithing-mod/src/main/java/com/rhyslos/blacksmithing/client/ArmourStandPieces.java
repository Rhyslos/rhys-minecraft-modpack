package com.rhyslos.blacksmithing.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.smithing.UnfinishedArmourItem;
import com.rhyslos.rhylib.client.ArmourPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** Draws the pieces of armour hanging on a stand, until they're strapped together. */
@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class ArmourStandPieces {
    private ArmourStandPieces() {
    }

    /** How high up, how far out and how big. */
    private static float[] place(Shape shape) {
        return switch (shape) {
            case SKULL_CAP -> new float[]{1.8F, 0.2F, 0.6F};
            case VISOR -> new float[]{1.62F, 0.24F, 0.5F};
            case PAULDRONS -> new float[]{1.36F, 0.2F, 0.75F};
            case BREASTPLATE -> new float[]{1.14F, 0.17F, 0.65F};
            case GAUNTLETS -> new float[]{0.9F, 0.22F, 0.75F};
            case CUISSES -> new float[]{0.68F, 0.18F, 0.55F};
            case GREAVES -> new float[]{0.36F, 0.2F, 0.5F};
            default -> new float[]{0.16F, 0.24F, 0.5F};
        };
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Post<?, ?> event) {
        if (!(event.getEntity() instanceof ArmorStand stand) || ArmourPreview.drawsStands.get() && !stand.isSmall()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        for (ItemStack armour : stand.getArmorSlots()) {
            for (ItemStack piece : UnfinishedArmourItem.pieces(armour)) {
                Shape shape = Shape.of(piece);
                if (shape == null) {
                    continue;
                }
                float[] place = place(shape);
                pose.pushPose();
                float scale = stand.isSmall() ? 0.5F : 1;
                pose.scale(scale, scale, scale);
                pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(event.getPartialTick(), stand.yBodyRotO, stand.yBodyRot)));
                pose.translate(0, place[0], -place[1]);
                pose.scale(place[2], place[2], place[2]);
                Minecraft.getInstance().getItemRenderer().renderStatic(piece, ItemDisplayContext.FIXED, event.getPackedLight(), OverlayTexture.NO_OVERLAY, pose, event.getMultiBufferSource(), stand.level(), stand.getId());
                pose.popPose();
            }
        }
    }
}
