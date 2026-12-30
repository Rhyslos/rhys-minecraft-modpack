package com.rhyslos.atlas.map;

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

/** What the server and a player with an open atlas tell each other. */
public final class Messages {
    /** "I'm looking at this page, and I know everything up to these changes." */
    public record Open(UUID atlas, ResourceLocation dimension, int changes, int markChanges) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Atlas.id("open"));
        static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Open::atlas, ResourceLocation.STREAM_CODEC, Open::dimension, ByteBufCodecs.VAR_INT, Open::changes, ByteBufCodecs.VAR_INT, Open::markChanges, Open::new);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    public record Close() implements CustomPacketPayload {
        public static final Type<Close> TYPE = new Type<>(Atlas.id("close"));
        static final StreamCodec<ByteBuf, Close> CODEC = StreamCodec.unit(new Close());

        @Override
        public Type<Close> type() {
            return TYPE;
        }
    }

    /** A road piece belongs to the tile with that index. */
    public record Road(int index, List<Integer> pieces) {
        static final StreamCodec<ByteBuf, Road> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Road::index, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Road::pieces, Road::new);
    }

    public record Tiles(UUID atlas, ResourceLocation dimension, int changes, List<Long> positions, byte[] tiles, List<Road> roads) implements CustomPacketPayload {
        public static final Type<Tiles> TYPE = new Type<>(Atlas.id("tiles"));
        static final StreamCodec<ByteBuf, Tiles> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Tiles::atlas, ResourceLocation.STREAM_CODEC, Tiles::dimension, ByteBufCodecs.VAR_INT, Tiles::changes,
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Tiles::positions, ByteBufCodecs.BYTE_ARRAY, Tiles::tiles, Road.CODEC.apply(ByteBufCodecs.list()), Tiles::roads, Tiles::new);

        @Override
        public Type<Tiles> type() {
            return TYPE;
        }
    }

    /** @param pages every world this atlas has something from */
    public record Marks(UUID atlas, ResourceLocation dimension, int changes, List<Mark> marks, List<ResourceLocation> pages) implements CustomPacketPayload {
        public static final Type<Marks> TYPE = new Type<>(Atlas.id("marks"));
        static final StreamCodec<ByteBuf, Marks> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Marks::atlas, ResourceLocation.STREAM_CODEC, Marks::dimension, ByteBufCodecs.VAR_INT, Marks::changes,
                Mark.CODEC.apply(ByteBufCodecs.list()), Marks::marks, ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Marks::pages, Marks::new);

        @Override
        public Type<Marks> type() {
            return TYPE;
        }
    }

    /** A new mark has an empty key. */
    public record SetMark(UUID atlas, ResourceLocation dimension, Mark mark) implements CustomPacketPayload {
        public static final Type<SetMark> TYPE = new Type<>(Atlas.id("set_mark"));
        static final StreamCodec<ByteBuf, SetMark> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, SetMark::atlas, ResourceLocation.STREAM_CODEC, SetMark::dimension, Mark.CODEC, SetMark::mark, SetMark::new);

        @Override
        public Type<SetMark> type() {
            return TYPE;
        }
    }

    public record RemoveMark(UUID atlas, ResourceLocation dimension, String key) implements CustomPacketPayload {
        public static final Type<RemoveMark> TYPE = new Type<>(Atlas.id("remove_mark"));
        static final StreamCodec<ByteBuf, RemoveMark> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, RemoveMark::atlas, ResourceLocation.STREAM_CODEC, RemoveMark::dimension, ByteBufCodecs.STRING_UTF8, RemoveMark::key, RemoveMark::new);

        @Override
        public Type<RemoveMark> type() {
            return TYPE;
        }
    }

    /** Set by the player's own game. */
    public static Consumer<Tiles> onTiles = message -> {
    };
    public static Consumer<Marks> onMarks = message -> {
    };

    private Messages() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Tiles.TYPE, Tiles.CODEC, (message, context) -> onTiles.accept(message));
        registrar.playToClient(Marks.TYPE, Marks.CODEC, (message, context) -> onMarks.accept(message));
        registrar.playToServer(Open.TYPE, Open.CODEC, (message, context) -> Surveying.onOpen((ServerPlayer) context.player(), message));
        registrar.playToServer(Close.TYPE, Close.CODEC, (message, context) -> Surveying.onClose((ServerPlayer) context.player()));
        registrar.playToServer(SetMark.TYPE, SetMark.CODEC, (message, context) -> Surveying.onSetMark((ServerPlayer) context.player(), message));
        registrar.playToServer(RemoveMark.TYPE, RemoveMark.CODEC, (message, context) -> Surveying.onRemoveMark((ServerPlayer) context.player(), message));
    }

    static void send(ServerPlayer player, CustomPacketPayload message) {
        if (player.connection != null && player.connection.hasChannel(message.type())) {
            PacketDistributor.sendToPlayer(player, message);
        }
    }
}
