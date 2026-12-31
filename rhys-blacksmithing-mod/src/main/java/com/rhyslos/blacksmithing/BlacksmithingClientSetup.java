package com.rhyslos.blacksmithing;

import com.rhyslos.blacksmithing.client.AnvilScreen;
import com.rhyslos.blacksmithing.smithing.Forging;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Only runs in a player's game, not on a server. */
@Mod(value = Blacksmithing.MOD_ID, dist = Dist.CLIENT)
public class BlacksmithingClientSetup {
    public BlacksmithingClientSetup(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, BlacksmithingClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        Forging.openList = pos -> Minecraft.getInstance().setScreen(new AnvilScreen());
    }
}
