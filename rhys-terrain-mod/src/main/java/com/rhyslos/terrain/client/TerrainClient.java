package com.rhyslos.terrain.client;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.client.wild.FawnModel;
import com.rhyslos.terrain.client.wild.WildRenderer;
import com.rhyslos.terrain.sea.ModSea;
import com.rhyslos.terrain.wild.ModWild;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Terrain.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class TerrainClient {
    private TerrainClient() {
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ModSea.ANIMALS.forEach((species, type) -> event.registerEntityRenderer(type.get(), context -> new SeaRenderer(context, species)));
        ModWild.ANIMALS.forEach((species, type) -> event.registerEntityRenderer(type.get(), context -> new WildRenderer(context, species)));
    }

    @SubscribeEvent
    public static void onModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        WildRenderer.SHAPES.forEach((species, shape) -> event.registerLayerDefinition(WildRenderer.layer(species.id()), shape.model()));
        event.registerLayerDefinition(WildRenderer.FAWN, FawnModel::createModel);
    }
}
