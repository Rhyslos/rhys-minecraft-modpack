package com.rhyslos.survival.client;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlockEntities;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModEntities;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.registry.ModMenus;
import com.rhyslos.survival.water.ClayPotBlock;
import com.rhyslos.survival.water.WaterContents;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.List;

@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class SurvivalClient {
    private SurvivalClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLING_TREE.get(), FallingTreeRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAPPLING_HOOK.get(), GrapplingHookRenderer::new);
        event.registerEntityRenderer(EntityType.ITEM, GroundItemRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPLITTING_LOG.get(), SplittingLogRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RACK.get(), RackRenderer::new);
    }

    @SubscribeEvent
    public static void setUp(FMLClientSetupEvent event) {
        event.enqueueWork(() -> List.of(ModItems.SMALL_WATERSKIN.get(), ModItems.LARGE_WATERSKIN.get()).forEach(skin ->
                ItemProperties.register(skin, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "filled"), (stack, level, entity, seed) -> WaterContents.get(stack).drinks() > 0 ? 1 : 0)));
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.BAGS.get(), BagsScreen::new);
    }

    @SubscribeEvent
    public static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BackpackLayer.MODEL, BackpackLayer::createModel);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new BackpackLayer(renderer, event.getEntityModels()));
            }
        }
    }

    /** The water in a pot is coloured by what kind it is. */
    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, index) -> state.getValue(ClayPotBlock.CONTENTS).color, ModBlocks.CLAY_POT.get(), ModBlocks.COPPER_POT.get());
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "heat_overlay"), TemperatureHud::renderHeat);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "frost"), ColdEffects::renderFrost);
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "water"), ThirstHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "thermometer"), TemperatureHud::renderThermometer);
    }
}
