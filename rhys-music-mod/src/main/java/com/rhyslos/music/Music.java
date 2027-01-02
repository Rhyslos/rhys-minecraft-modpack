package com.rhyslos.music;

import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.music.songs.SongServer;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/** Knows how to play songs, but not which ones. They're in a folder on the server. */
@Mod(Music.MOD_ID)
public class Music {
    public static final String MOD_ID = RhyMods.MUSIC;
    /** Tells a player's game whether they're in a village, a tavern or a raid. */
    public static final ResourceLocation PLACE = id("place");

    /** Tells a player's game how many ticks it is until they can discover another song. */
    public static final ResourceLocation REST = id("rest");

    public Music(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, MusicConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, MusicConfig.CLIENT);
        modBus.addListener(Messages::register);
        Wiki.addMod(MOD_ID);
        NeoForge.EVENT_BUS.register(SongServer.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
