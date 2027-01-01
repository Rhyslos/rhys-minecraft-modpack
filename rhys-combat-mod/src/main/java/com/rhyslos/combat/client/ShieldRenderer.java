package com.rhyslos.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.combat.shield.CombatShield;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Draws our shields everywhere, in the same place as Minecraft's own. */
public class ShieldRenderer extends BlockEntityWithoutLevelRenderer {
    /** Made the first time it's needed, because the game isn't ready yet when items get theirs. */
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private ShieldRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) {
                renderer = new ShieldRenderer();
            }
            return renderer;
        }
    };

    private ShieldRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ArmourShapes.Shape shape = stack.getItem() instanceof CombatShield shield ? ArmourShapes.get("shield", shield.kind.shape()) : null;
        if (shape != null) {
            pose.pushPose();
            pose.scale(1, -1, -1);
            shape.draw(true, pose.last(), ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(shape.texture()), stack.hasFoil()), light, new ArmourShapes.Colours(0xFFC8CCD2, -1, 0));
            pose.popPose();
        }
    }
}
