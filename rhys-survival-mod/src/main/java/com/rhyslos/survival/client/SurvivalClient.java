package com.rhyslos.survival.client;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlockEntities;
import com.rhyslos.survival.registry.ModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class SurvivalClient {
    private SurvivalClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLING_TREE.get(), FallingTreeRenderer::new);
        event.registerEntityRenderer(EntityType.ITEM, GroundItemRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPLITTING_LOG.get(), SplittingLogRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "heat_overlay"), TemperatureHud::renderHeat);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "frost"), ColdEffects::renderFrost);
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "thermometer"), TemperatureHud::renderThermometer);
    }
}
