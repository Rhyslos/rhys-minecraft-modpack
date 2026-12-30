package com.rhyslos.music.songs;

import com.rhyslos.music.Music;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.function.Consumer;

/** Everything the server and the players tell each other about songs. A song's id is worked out from the file itself. */
public final class Messages {
    /** @param name empty when it's still a secret */
    public record Song(String id, String name, int size, int seconds, boolean unlocked, List<String> places) {
        static final StreamCodec<ByteBuf, Song> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Song::id, ByteBufCodecs.STRING_UTF8, Song::name, ByteBufCodecs.VAR_INT, Song::size, ByteBufCodecs.VAR_INT, Song::seconds,
                ByteBufCodecs.BOOL, Song::unlocked, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Song::places, Song::new);
    }

    /** @param problems files that can't be played. Only for those who can edit. */
    public record SongList(List<Song> songs, boolean canEdit, List<String> problems) implements CustomPacketPayload {
        public static final Type<SongList> TYPE = new Type<>(Music.id("songs"));
        static final StreamCodec<ByteBuf, SongList> CODEC = StreamCodec.composite(
                Song.CODEC.apply(ByteBufCodecs.list()), SongList::songs, ByteBufCodecs.BOOL, SongList::canEdit, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SongList::problems, SongList::new);

        @Override
        public Type<SongList> type() {
            return TYPE;
        }
    }

    /** A piece of a song. */
    public record Piece(String song, int start, byte[] bytes) implements CustomPacketPayload {
        public static final Type<Piece> TYPE = new Type<>(Music.id("piece"));
        static final StreamCodec<ByteBuf, Piece> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Piece::song, ByteBufCodecs.VAR_INT, Piece::start, ByteBufCodecs.byteArray(65536), Piece::bytes, Piece::new);

        @Override
        public Type<Piece> type() {
            return TYPE;
        }
    }

    public record Unlocked(String song, String name) implements CustomPacketPayload {
        public static final Type<Unlocked> TYPE = new Type<>(Music.id("unlocked"));
        static final StreamCodec<ByteBuf, Unlocked> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Unlocked::song, ByteBufCodecs.STRING_UTF8, Unlocked::name, Unlocked::new);

        @Override
        public Type<Unlocked> type() {
            return TYPE;
        }
    }

    /** Asks for a song, and tells how much of it has arrived. */
    public record Wanted(String song, int received) implements CustomPacketPayload {
        public static final Type<Wanted> TYPE = new Type<>(Music.id("wanted"));
        static final StreamCodec<ByteBuf, Wanted> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Wanted::song, ByteBufCodecs.VAR_INT, Wanted::received, Wanted::new);

        @Override
        public Type<Wanted> type() {
            return TYPE;
        }
    }

    public record Heard(String song) implements CustomPacketPayload {
        public static final Type<Heard> TYPE = new Type<>(Music.id("heard"));
        static final StreamCodec<ByteBuf, Heard> CODEC = ByteBufCodecs.STRING_UTF8.map(Heard::new, Heard::song);

        @Override
        public Type<Heard> type() {
            return TYPE;
        }
    }

    public record SetPlaces(String song, List<String> places) implements CustomPacketPayload {
        public static final Type<SetPlaces> TYPE = new Type<>(Music.id("set_places"));
        static final StreamCodec<ByteBuf, SetPlaces> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SetPlaces::song, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(300)), SetPlaces::places, SetPlaces::new);

        @Override
        public Type<SetPlaces> type() {
            return TYPE;
        }
    }

    /** Set by the player's own game. */
    public static Consumer<SongList> onSongs = message -> {
    };
    public static Consumer<Piece> onPiece = message -> {
    };
    public static Consumer<Unlocked> onUnlocked = message -> {
    };

    private Messages() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(SongList.TYPE, SongList.CODEC, (message, context) -> onSongs.accept(message));
        registrar.playToClient(Piece.TYPE, Piece.CODEC, (message, context) -> onPiece.accept(message));
        registrar.playToClient(Unlocked.TYPE, Unlocked.CODEC, (message, context) -> onUnlocked.accept(message));
        registrar.playToServer(Wanted.TYPE, Wanted.CODEC, (message, context) -> SongServer.onWanted((ServerPlayer) context.player(), message));
        registrar.playToServer(Heard.TYPE, Heard.CODEC, (message, context) -> SongServer.onHeard((ServerPlayer) context.player(), message.song()));
        registrar.playToServer(SetPlaces.TYPE, SetPlaces.CODEC, (message, context) -> SongServer.onSetPlaces((ServerPlayer) context.player(), message));
    }
}
