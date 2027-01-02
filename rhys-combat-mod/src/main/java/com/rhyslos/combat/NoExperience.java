package com.rhyslos.combat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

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
        if (player instanceof ServerPlayer server && server.experienceLevel != LEVELS && isOn()) {
            server.setExperienceLevels(LEVELS);
            server.setExperiencePoints(0);
        }
    }

    /** Mending used experience, so it's gone too. It's taken out of loot and trades with tags, and here out of the creative menu. */
    public static void hideMending(BuildCreativeModeTabContentsEvent event) {
        for (ItemStack stack : List.copyOf(event.getParentEntries())) {
            if (isMending(stack)) {
                event.remove(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            }
        }
        for (ItemStack stack : List.copyOf(event.getSearchEntries())) {
            if (isMending(stack)) {
                event.remove(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
            }
        }
    }

    private static boolean isMending(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) && stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream().anyMatch(enchantment -> enchantment.is(Enchantments.MENDING));
    }
}
