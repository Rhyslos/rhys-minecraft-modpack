package com.rhyslos.survival;

import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.RhyMods;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(Survival.MOD_ID)
public class Survival {
    public static final String MOD_ID = RhyMods.SURVIVAL;
    private static final Logger LOGGER = LogUtils.getLogger();

    public Survival() {
        LOGGER.info("Rhy's Survival Mod loaded");
    }
}
