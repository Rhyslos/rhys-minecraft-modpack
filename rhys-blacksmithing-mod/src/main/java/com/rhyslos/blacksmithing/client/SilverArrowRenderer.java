package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.arrow.SilverArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class SilverArrowRenderer extends ArrowRenderer<SilverArrow> {
    private static final ResourceLocation TEXTURE = Blacksmithing.id("textures/entity/projectiles/silver_arrow.png");

    public SilverArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SilverArrow arrow) {
        return TEXTURE;
    }
}
