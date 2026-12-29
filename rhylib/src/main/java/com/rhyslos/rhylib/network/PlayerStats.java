package com.rhyslos.rhylib.network;

import com.rhyslos.rhylib.Rhylib;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sends a player their own numbers, like temperature or mana, so they can be shown on screen.
 * The server always decides the value, and the player's game only displays it.
 */
public final class PlayerStats {
    /** The latest values this game has received. Only filled on the player's side. */
    private static final Map<ResourceLocation, Float> RECEIVED = new ConcurrentHashMap<>();

    public record Payload(ResourceLocation stat, float value) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Rhylib.MOD_ID, "player_stat"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Payload::stat,
                ByteBufCodecs.FLOAT, Payload::value,
                Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    private PlayerStats() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Payload.TYPE, Payload.CODEC, (payload, context) -> RECEIVED.put(payload.stat(), payload.value()));
    }

    public static void send(ServerPlayer player, ResourceLocation stat, float value) {
        // Fake players, like the ones in tests, can't receive anything.
        if (player.connection != null && player.connection.hasChannel(Payload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new Payload(stat, value));
        }
    }

    public static float received(ResourceLocation stat, float fallback) {
        return RECEIVED.getOrDefault(stat, fallback);
    }
}
