package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.arrow.ExplosiveArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ExplosiveArrowRenderer extends ArrowRenderer<ExplosiveArrow> {
    private static final ResourceLocation TEXTURE = Blacksmithing.id("textures/entity/projectiles/explosive_arrow.png");

    public ExplosiveArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ExplosiveArrow arrow) {
        return TEXTURE;
    }
}
