package com.rhyslos.rhylib.shared;

import com.rhyslos.rhylib.Rhylib;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Recipes a player has found out by trying. Any mod can use it, with its own recipe names. */
public final class Discoveries {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Rhylib.MOD_ID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<List<ResourceLocation>>> KNOWN = ATTACHMENTS.register("discoveries",
            () -> AttachmentType.<List<ResourceLocation>>builder(() -> new ArrayList<>()).serialize(ResourceLocation.CODEC.listOf().xmap(ArrayList::new, list -> list)).copyOnDeath().build());

    /** What this game's own player knows. */
    private static volatile List<ResourceLocation> received = List.of();

    public record Payload(List<ResourceLocation> known) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Rhylib.MOD_ID, "discoveries"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Payload::new, Payload::known);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    private Discoveries() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Payload.TYPE, Payload.CODEC, (payload, context) -> received = payload.known());
    }

    /** Returns true the first time. */
    public static boolean learn(ServerPlayer player, ResourceLocation recipe) {
        List<ResourceLocation> known = player.getData(KNOWN);
        if (known.contains(recipe)) {
            return false;
        }
        known.add(recipe);
        send(player);
        return true;
    }

    public static boolean knows(ServerPlayer player, ResourceLocation recipe) {
        return player.getData(KNOWN).contains(recipe);
    }

    public static List<ResourceLocation> received() {
        return received;
    }

    private static void send(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(Payload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new Payload(List.copyOf(player.getData(KNOWN))));
        }
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player);
        }
    }
}
