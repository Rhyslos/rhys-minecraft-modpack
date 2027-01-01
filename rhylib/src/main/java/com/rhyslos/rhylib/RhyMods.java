package com.rhyslos.rhylib;

import net.neoforged.fml.ModList;

/**
 * Tells one mod whether another of Rhy's mods is installed, so it can fall back when it isn't.
 * Mods only ever depend on Rhylib, never directly on each other.
 */
public final class RhyMods {
    public static final String SURVIVAL = "rhys_survival";
    public static final String BLACKSMITHING = "rhys_blacksmithing";
    public static final String FARMING = "rhys_farming";
    public static final String VILLAGERS = "rhys_villagers";
    public static final String MUSIC = "rhys_music";
    public static final String ATLAS = "rhys_atlas";
    public static final String TERRAIN = "rhys_terrain";
    public static final String COMBAT = "rhys_combat";

    private RhyMods() {
    }

    public static boolean isInstalled(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
