package com.rhyslos.rhylib;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** The core mod. It adds nothing to the game by itself. */
@Mod(Rhylib.MOD_ID)
public class Rhylib {
    public static final String MOD_ID = "rhylib";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Rhylib() {
        LOGGER.info("Rhylib loaded");
    }
}
