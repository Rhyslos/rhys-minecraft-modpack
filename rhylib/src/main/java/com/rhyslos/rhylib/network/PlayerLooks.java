package com.rhyslos.rhylib.network;

import com.rhyslos.rhylib.Rhylib;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

/** Numbers about a player that everyone nearby can see, like whether they wear a backpack. */
public final class PlayerLooks {
    private static final Map<ResourceLocation, ToIntFunction<ServerPlayer>> LOOKS = new ConcurrentHashMap<>();
    /** What this game has been told about players, by entity number. */
    private static final Map<Integer, Map<ResourceLocation, Integer>> RECEIVED = new ConcurrentHashMap<>();

    public record Payload(int player, ResourceLocation look, int value) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Rhylib.MOD_ID, "player_look"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Payload::player,
                ResourceLocation.STREAM_CODEC, Payload::look,
                ByteBufCodecs.VAR_INT, Payload::value,
                Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    private PlayerLooks() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Payload.TYPE, Payload.CODEC, (payload, context) ->
                RECEIVED.computeIfAbsent(payload.player(), id -> new ConcurrentHashMap<>()).put(payload.look(), payload.value()));
    }

    /** Sets how to find out the number for a player. */
    public static void add(ResourceLocation look, ToIntFunction<ServerPlayer> value) {
        LOOKS.put(look, value);
    }

    /** Tells the player and everyone who can see them. Call it when the number has changed. */
    public static void update(ServerPlayer player, ResourceLocation look) {
        Payload payload = new Payload(player.getId(), look, LOOKS.get(look).applyAsInt(player));
        send(player, payload);
        PacketDistributor.sendToPlayersTrackingEntity(player, payload);
    }

    private static void send(ServerPlayer to, Payload payload) {
        // Fake players, like the ones in tests, can't receive anything.
        if (to.connection != null && to.connection.hasChannel(Payload.TYPE)) {
            PacketDistributor.sendToPlayer(to, payload);
        }
    }

    public static int received(Player player, ResourceLocation look) {
        return RECEIVED.getOrDefault(player.getId(), Map.of()).getOrDefault(look, 0);
    }

    @SubscribeEvent
    public static void onSee(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer seen) {
            LOOKS.forEach((look, value) -> send(watcher, new Payload(seen.getId(), look, value.applyAsInt(seen))));
        }
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        updateAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        updateAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        updateAll(event.getEntity());
    }

    private static void updateAll(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            LOOKS.keySet().forEach(look -> update(serverPlayer, look));
        }
    }
}
