package com.rhyslos.music.client;

import com.rhyslos.music.Music;
import com.rhyslos.music.songs.Messages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Music.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MusicClient {
    public static final KeyMapping OPEN = new KeyMapping("key.rhys_music.open", GLFW.GLFW_KEY_M, "key.categories.misc");

    private MusicClient() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        Messages.onSongs = SongFiles::onSongs;
        Messages.onPiece = SongFiles::onPiece;
        Messages.onUnlocked = SongPlayer::onUnlocked;
        NeoForge.EVENT_BUS.addListener(SongPlayer::onStream);
        NeoForge.EVENT_BUS.addListener(SongPlayer::onSelectMusic);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut left) -> SongPlayer.leave());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> {
            SongPlayer.tick();
            MenuSong.tick();
            Minecraft minecraft = Minecraft.getInstance();
            while (OPEN.consumeClick()) {
                if (minecraft.screen == null && minecraft.player != null) {
                    minecraft.setScreen(new MusicScreen());
                }
            }
        });
    }
}
