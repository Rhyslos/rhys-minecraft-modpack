package com.rhyslos.rhylib;

import com.rhyslos.rhylib.client.WorkCamera;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Discoveries;
import com.rhyslos.rhylib.skills.SkillClient;
import com.rhyslos.rhylib.skills.Skills;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Only runs in a player's game, not on a server. */
@Mod(value = Rhylib.MOD_ID, dist = Dist.CLIENT)
public class RhylibClient {
    public RhylibClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, RhylibClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.register(WorkCamera.class);
        SkillClient.init();
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            PlayerStats.forget();
            PlayerLooks.forget();
            Discoveries.forget();
            Skills.forget();
        });
    }
}
