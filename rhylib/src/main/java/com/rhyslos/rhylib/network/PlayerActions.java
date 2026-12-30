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
import java.util.function.ObjIntConsumer;

/**
 * Lets a player's game ask the server to do something, like picking up a block. The server has to check
 * for itself that it's allowed.
 */
public final class PlayerActions {
    private static final Map<ResourceLocation, ObjIntConsumer<ServerPlayer>> ACTIONS = new ConcurrentHashMap<>();

    public record Payload(ResourceLocation action, int value) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Rhylib.MOD_ID, "player_action"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Payload::action,
                ByteBufCodecs.VAR_INT, Payload::value,
                Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    private PlayerActions() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Payload.TYPE, Payload.CODEC, (payload, context) -> {
            ObjIntConsumer<ServerPlayer> action = ACTIONS.get(payload.action());
            if (action != null && context.player() instanceof ServerPlayer player) {
                action.accept(player, payload.value());
            }
        });
    }

    /** Sets what the server does when a player asks for this action. */
    public static void handle(ResourceLocation action, ObjIntConsumer<ServerPlayer> handler) {
        ACTIONS.put(action, handler);
    }

    /** Called from the player's game. */
    public static void send(ResourceLocation action, int value) {
        PacketDistributor.sendToServer(new Payload(action, value));
    }
}
