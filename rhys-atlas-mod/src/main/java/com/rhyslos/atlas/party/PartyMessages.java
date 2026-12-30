package com.rhyslos.atlas.party;

import com.rhyslos.atlas.Atlas;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** What the party menu and the map need to know. */
public final class PartyMessages {
    /** What can be done with someone in the menu. */
    public static final int INVITE = 0;
    public static final int ACCEPT = 1;
    public static final int DECLINE = 2;
    public static final int LEAVE = 3;
    public static final int REMOVE = 4;

    /** How someone who isn't in your party is doing. */
    public static final int FREE = 0;
    public static final int INVITED = 1;
    public static final int TAKEN = 2;

    /** @param status one of the above, or for someone in your own party whether they're online */
    public record Someone(UUID id, String name, int status) {
        static final StreamCodec<ByteBuf, Someone> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Someone::id, ByteBufCodecs.STRING_UTF8, Someone::name, ByteBufCodecs.VAR_INT, Someone::status, Someone::new);
    }

    /** @param party the leader comes first */
    public record Overview(List<Someone> party, List<Someone> invitations, List<Someone> others) implements CustomPacketPayload {
        public static final Type<Overview> TYPE = new Type<>(Atlas.id("party"));
        private static final StreamCodec<ByteBuf, List<Someone>> PEOPLE = Someone.CODEC.apply(ByteBufCodecs.list());
        static final StreamCodec<ByteBuf, Overview> CODEC = StreamCodec.composite(PEOPLE, Overview::party, PEOPLE, Overview::invitations, PEOPLE, Overview::others, Overview::new);

        @Override
        public Type<Overview> type() {
            return TYPE;
        }
    }

    /** Where someone in your party is. */
    public record Mate(UUID id, String name, ResourceLocation world, int x, int z) {
        static final StreamCodec<ByteBuf, Mate> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, ResourceLocation.STREAM_CODEC, Mate::world, ByteBufCodecs.VAR_INT, Mate::x, ByteBufCodecs.VAR_INT, Mate::z, Mate::new);
    }

    public record Mates(List<Mate> mates) implements CustomPacketPayload {
        public static final Type<Mates> TYPE = new Type<>(Atlas.id("mates"));
        static final StreamCodec<ByteBuf, Mates> CODEC = Mate.CODEC.apply(ByteBufCodecs.list()).map(Mates::new, Mates::mates);

        @Override
        public Type<Mates> type() {
            return TYPE;
        }
    }

    public record Act(int what, UUID who) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(Atlas.id("party_act"));
        static final StreamCodec<ByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::what, UUIDUtil.STREAM_CODEC, Act::who, Act::new);

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }

    /** Set by the player's own game. */
    public static Consumer<Overview> onOverview = message -> {
    };
    public static Consumer<Mates> onMates = message -> {
    };

    private PartyMessages() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Overview.TYPE, Overview.CODEC, (message, context) -> onOverview.accept(message));
        registrar.playToClient(Mates.TYPE, Mates.CODEC, (message, context) -> onMates.accept(message));
        registrar.playToServer(Act.TYPE, Act.CODEC, (message, context) -> PartyServer.onAct((ServerPlayer) context.player(), message));
    }

    static void send(ServerPlayer player, CustomPacketPayload message) {
        if (player.connection != null && player.connection.hasChannel(message.type())) {
            PacketDistributor.sendToPlayer(player, message);
        }
    }
}
