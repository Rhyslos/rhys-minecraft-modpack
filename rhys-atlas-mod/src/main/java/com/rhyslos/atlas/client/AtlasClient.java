package com.rhyslos.atlas.client;

import com.rhyslos.atlas.Atlas;
import com.rhyslos.atlas.AtlasItem;
import com.rhyslos.atlas.map.Messages;
import com.rhyslos.atlas.party.PartyMessages;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = Atlas.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AtlasClient {
    private AtlasClient() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(PartyClient.OPEN);
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        Messages.onTiles = AtlasPages::onTiles;
        Messages.onMarks = AtlasPages::onMarks;
        PartyMessages.onOverview = PartyClient::onOverview;
        PartyMessages.onMates = PartyClient::onMates;
        // Before Minecraft looks at its own keys.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre tick) -> PartyClient.tick());
        AtlasItem.onOpen = book -> {
            if (AtlasItem.idOrNull(book) != null) {
                Minecraft.getInstance().setScreen(new AtlasScreen(AtlasItem.idOrNull(book)));
            }
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut left) -> {
            AtlasPages.clear();
            PartyClient.leave();
        });
    }
}
