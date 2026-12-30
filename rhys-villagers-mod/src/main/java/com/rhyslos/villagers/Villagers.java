package com.rhyslos.villagers;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.shared.Cartography;
import com.rhyslos.rhylib.shared.Places;
import com.rhyslos.villagers.dialogue.Dialogue;
import com.rhyslos.villagers.dialogue.DialoguePayload;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.QuestBookItem;
import com.rhyslos.villagers.registry.ModEntities;
import com.rhyslos.villagers.registry.ModFeatures;
import com.rhyslos.villagers.registry.ModItems;
import com.rhyslos.villagers.roads.ForAtlases;
import com.rhyslos.villagers.trade.Goods;
import com.rhyslos.villagers.trade.TradePayload;
import com.rhyslos.villagers.trade.Trading;
import com.rhyslos.villagers.village.VillageEvents;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Villagers.MOD_ID)
public class Villagers {
    public static final String MOD_ID = RhyMods.VILLAGERS;

    public Villagers(IEventBus modBus, ModContainer container) {
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModFeatures.FEATURES.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, VillagersConfig.SPEC);

        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(ModEntities.VILLAGER.get(), RhyVillager.attributes().build()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(DialoguePayload.TYPE, DialoguePayload.CODEC, (payload, context) -> DialoguePayload.onReceived.accept(payload))
                .playToClient(TradePayload.TYPE, TradePayload.CODEC, (payload, context) -> TradePayload.onReceived.accept(payload))
                .playToClient(QuestBookItem.Payload.TYPE, QuestBookItem.Payload.CODEC, (payload, context) -> QuestBookItem.Payload.onReceived.accept(payload)));
        PlayerActions.handle(Talk.REPLY, Talk::onReply);
        PlayerActions.handle(Talk.LEAVE, (player, value) -> Talk.leave(player));
        PlayerActions.handle(Talk.BACK, (player, value) -> Talk.back(player));
        PlayerActions.handle(Trading.PICK, Trading::pick);

        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> {
            event.addListener(new Dialogue());
            event.addListener(new Goods());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> Talk.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.register(VillageEvents.class);
        Places.add(VillageEvents::placeAt);
        Cartography.add(new ForAtlases());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Fake players, like the ones in tests, can't receive anything. */
    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
