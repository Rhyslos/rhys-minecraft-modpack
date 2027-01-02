package com.rhyslos.combat;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Experience is gone. Your stamina is where its bar was, and enchanting only costs lapis. */
public final class NoExperience {
    /**
     * Everyone quietly has this many levels all the time, and nobody sees it. So whatever asks for levels, like an
     * enchanting table, always gets them, also in other mods.
     */
    public static final int LEVELS = 100;

    private NoExperience() {
    }

    public static boolean isOn() {
        return CombatConfig.SPEC.isLoaded() && CombatConfig.NO_EXPERIENCE.get();
    }

    @SubscribeEvent
    public static void onOrb(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ExperienceOrb && !event.getLevel().isClientSide && isOn()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGain(PlayerXpEvent.XpChange event) {
        if (isOn()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player instanceof net.minecraft.server.level.ServerPlayer server && server.experienceLevel != LEVELS && isOn()) {
            server.setExperienceLevels(LEVELS);
            server.setExperiencePoints(0);
        }
    }
}
