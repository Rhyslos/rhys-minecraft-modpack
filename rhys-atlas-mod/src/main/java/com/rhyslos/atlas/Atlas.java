package com.rhyslos.atlas;

import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.atlas.map.Messages;
import com.rhyslos.atlas.map.Surveying;
import com.rhyslos.atlas.party.PartyMessages;
import com.rhyslos.atlas.party.PartyServer;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.shared.Cartography;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.UUID;

@Mod(Atlas.MOD_ID)
public class Atlas {
    public static final String MOD_ID = RhyMods.ATLAS;

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DeferredItem<AtlasItem> ATLAS = ITEMS.register("atlas", AtlasItem::new);
    /** Which map is in the book. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> MAP_ID = COMPONENTS.registerComponentType("map_id",
            builder -> builder.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    public Atlas(IEventBus modBus, ModContainer container) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, AtlasConfig.SPEC);
        modBus.addListener(Messages::register);
        modBus.addListener(PartyMessages::register);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(ATLAS.get());
            }
        });
        Wiki.addMod(MOD_ID);
        NeoForge.EVENT_BUS.register(Surveying.class);
        NeoForge.EVENT_BUS.register(PartyServer.class);
        Cartography.setAtlases(new CartographerWork());
        NeoForge.EVENT_BUS.addListener(CartographerWork::onTable);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
