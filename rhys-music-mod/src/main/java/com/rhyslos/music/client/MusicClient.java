package com.rhyslos.music.client;

import com.rhyslos.music.Music;
import com.rhyslos.music.MusicConfig;
import com.rhyslos.music.songs.Messages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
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

    /** In Minecraft's own sound settings, which are also in the pause menu. */
    private static void addSetting(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SoundOptionsScreen)) {
            return;
        }
        for (GuiEventListener listener : event.getListenersList()) {
            if (listener instanceof OptionsList list) {
                list.addBig(OptionInstance.createBoolean("options.rhys_music.stereo", OptionInstance.cachedConstantTooltip(Component.translatable("options.rhys_music.stereo.tooltip")), MusicConfig.STEREO.get(), on -> {
                    MusicConfig.STEREO.set(on);
                    MusicConfig.STEREO.save();
                }));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        Messages.onSongs = SongFiles::onSongs;
        Messages.onPiece = SongFiles::onPiece;
        Messages.onUnlocked = SongPlayer::onUnlocked;
        NeoForge.EVENT_BUS.addListener(SongPlayer::onStream);
        NeoForge.EVENT_BUS.addListener(SongPlayer::onSelectMusic);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut left) -> SongPlayer.leave());
        NeoForge.EVENT_BUS.addListener(MusicClient::addSetting);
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
