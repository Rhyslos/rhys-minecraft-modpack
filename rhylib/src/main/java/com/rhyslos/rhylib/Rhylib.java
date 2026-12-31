package com.rhyslos.rhylib;

import com.rhyslos.rhylib.shared.Warmth;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Discoveries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** The core mod. It adds nothing to the game by itself. */
@Mod(Rhylib.MOD_ID)
public class Rhylib {
    public static final String MOD_ID = "rhylib";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Rhylib(IEventBus modBus) {
        modBus.addListener(PlayerStats::register);
        modBus.addListener(PlayerActions::register);
        modBus.addListener(PlayerLooks::register);
        modBus.addListener(Discoveries::register);
        Discoveries.ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.register(PlayerLooks.class);
        NeoForge.EVENT_BUS.register(Discoveries.class);
        NeoForge.EVENT_BUS.register(Warmth.class);
        LOGGER.info("Rhylib loaded");
    }
}
