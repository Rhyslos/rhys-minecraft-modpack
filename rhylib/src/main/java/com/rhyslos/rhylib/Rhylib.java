package com.rhyslos.rhylib;

import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.rhylib.shared.Warmth;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Discoveries;
import com.rhyslos.rhylib.skills.Skills;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/** The core mod. It adds nothing to the game by itself, except the skill trees that the other mods fill. */
@Mod(Rhylib.MOD_ID)
public class Rhylib {
    public static final String MOD_ID = "rhylib";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Rhylib(IEventBus modBus, ModContainer container) {
        modBus.addListener(PlayerStats::register);
        modBus.addListener(PlayerActions::register);
        modBus.addListener(PlayerLooks::register);
        modBus.addListener(Discoveries::register);
        modBus.addListener(Skills::register);
        // Before anything is registered, also when no other mod has any skills.
        Skills.init();
        Discoveries.ATTACHMENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, RhylibConfig.SPEC);
        Wiki.addMod(MOD_ID);
        NeoForge.EVENT_BUS.register(PlayerLooks.class);
        NeoForge.EVENT_BUS.register(Discoveries.class);
        NeoForge.EVENT_BUS.register(Warmth.class);
        NeoForge.EVENT_BUS.register(Skills.class);
        LOGGER.info("Rhylib loaded");
    }
}
