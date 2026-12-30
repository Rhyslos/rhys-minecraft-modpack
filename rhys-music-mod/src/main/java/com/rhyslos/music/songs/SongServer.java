package com.rhyslos.music.songs;

import com.mojang.logging.LogUtils;
import com.rhyslos.music.Music;
import com.rhyslos.music.MusicConfig;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Places;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** The server's side: which songs there are, who has unlocked what, and sending them out. */
public final class SongServer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LOOK_EVERY = 100;
    /** Reading files happens here, so the game never waits for the disk. */
    private static final ExecutorService LOOKING = worker("Songs");
    private static final ExecutorService SENDING = worker("Song sender");
    private static final AtomicBoolean BUSY = new AtomicBoolean();

    private static volatile SongLibrary library;
    private static volatile MinecraftServer running;
    private static final SongSender SENDER = new SongSender(SongServer::send);

    private SongServer() {
    }

    private static ExecutorService worker(String name) {
        return Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, name);
            thread.setDaemon(true);
            return thread;
        });
    }

    /** The songs of the world that runs on this computer, or null. */
    public static SongLibrary library() {
        return library;
    }

    @SubscribeEvent
    public static void onStart(ServerStartedEvent event) {
        running = event.getServer();
        library = new SongLibrary(FMLPaths.CONFIGDIR.get().resolve(Music.MOD_ID));
        BUSY.set(false);
        look(event.getServer());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        running = null;
        library = null;
        SENDER.clear();
    }

    private static void look(MinecraftServer server) {
        SongLibrary songs = library;
        if (songs == null || !BUSY.compareAndSet(false, true)) {
            return;
        }
        LOOKING.execute(() -> {
            try {
                if (songs.scan()) {
                    LOGGER.info("There are {} songs, and {} files that can't be played", songs.songs().size(), songs.problems().size());
                    server.execute(() -> sendListToAll(server));
                }
            } finally {
                BUSY.set(false);
            }
        });
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (library == null) {
            return;
        }
        SENDER.tick(MusicConfig.SENDING_SPEED.get());
        if (server.getTickCount() % LOOK_EVERY == 0) {
            look(server);
        }
        if (server.getTickCount() % 40 == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                PlayerStats.send(player, Music.PLACE, Places.at(player.serverLevel(), player.blockPosition()).ordinal());
            }
        }
    }

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendList(player);
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        SENDER.forget(event.getEntity().getUUID());
    }

    // The list

    public static boolean canEdit(ServerPlayer player) {
        return player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile());
    }

    public static Messages.SongList list(ServerPlayer player, SongLibrary songs, boolean canEdit) {
        UnlockedSongs unlocked = UnlockedSongs.of(player.server);
        List<Messages.Song> list = new ArrayList<>();
        for (SongLibrary.Entry song : songs.songs().values()) {
            boolean has = unlocked.has(player.getUUID(), song.id());
            // The name isn't even sent until it's unlocked.
            list.add(new Messages.Song(song.id(), has || canEdit ? song.name() : "", song.size(), song.seconds(), has, songs.places(song.id())));
        }
        return new Messages.SongList(list, canEdit, canEdit ? songs.problems() : List.of());
    }

    private static void sendList(ServerPlayer player) {
        SongLibrary songs = library;
        if (songs != null) {
            send(player, list(player, songs, canEdit(player)));
        }
    }

    private static void sendListToAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(SongServer::sendList);
    }

    // What players ask for

    static void onWanted(ServerPlayer player, Messages.Wanted wanted) {
        SongLibrary.Entry song = library == null ? null : library.songs().get(wanted.song());
        if (song != null) {
            SENDER.onWanted(player.getUUID(), song, wanted.received());
        }
    }

    public static void onHeard(ServerPlayer player, String id) {
        SongLibrary.Entry song = library == null ? null : library.songs().get(id);
        if (song != null && UnlockedSongs.of(player.server).unlock(player.getUUID(), id)) {
            send(player, new Messages.Unlocked(id, song.name()));
        }
    }

    public static void onSetPlaces(ServerPlayer player, Messages.SetPlaces message) {
        if (library != null && canEdit(player) && library.songs().containsKey(message.song())) {
            library.setPlaces(message.song(), message.places());
            sendListToAll(player.server);
        }
    }

    // Sending

    private static void send(UUID id, String song, Path file, int start, int length) {
        SENDING.execute(() -> {
            MinecraftServer server = running;
            ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
            if (player == null) {
                return;
            }
            byte[] bytes = new byte[length];
            try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
                in.seek(start);
                in.readFully(bytes);
            } catch (IOException e) {
                LOGGER.warn("Couldn't read a song, so it isn't sent: {}", e.toString());
                return;
            }
            send(player, new Messages.Piece(song, start, bytes));
        });
    }

    private static void send(ServerPlayer player, CustomPacketPayload message) {
        if (player.connection != null && player.connection.hasChannel(message.type())) {
            PacketDistributor.sendToPlayer(player, message);
        }
    }
}
