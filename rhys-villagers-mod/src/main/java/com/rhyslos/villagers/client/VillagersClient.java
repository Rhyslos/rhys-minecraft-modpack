package com.rhyslos.villagers.client;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.dialogue.DialoguePayload;
import com.rhyslos.villagers.quests.QuestBookItem;
import com.rhyslos.villagers.registry.ModEntities;
import com.rhyslos.villagers.trade.TradePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Villagers.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class VillagersClient {
    private VillagersClient() {
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        DialoguePayload.onReceived = VillagersClient::talk;
        TradePayload.onReceived = trade -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen instanceof TradeScreen screen) {
                screen.show(trade);
            } else if (minecraft.screen instanceof DialogueScreen) {
                minecraft.setScreen(new TradeScreen(trade));
            }
        };
        QuestBookItem.Payload.onReceived = book -> Minecraft.getInstance().setScreen(new QuestScreen(book.entries()));
    }

    private static void talk(DialoguePayload talk) {
        Minecraft minecraft = Minecraft.getInstance();
        if (talk.text().isEmpty()) {
            if (minecraft.screen instanceof DialogueScreen || minecraft.screen instanceof TradeScreen) {
                minecraft.setScreen(null);
            }
        } else if (minecraft.screen instanceof DialogueScreen screen) {
            screen.show(talk);
        } else {
            minecraft.setScreen(new DialogueScreen(talk));
        }
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(VillagerRenderer.LAYER, VillagerRenderer::layer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.VILLAGER.get(), VillagerRenderer::new);
    }
}
