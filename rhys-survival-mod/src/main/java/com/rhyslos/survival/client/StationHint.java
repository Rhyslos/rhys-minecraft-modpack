package com.rhyslos.survival.client;

import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.crafting.Stations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Tells you which station a recipe needs when you try it in the wrong place. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class StationHint {
    private StationHint() {
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        boolean crafting = event.getScreen() instanceof CraftingScreen || event.getScreen() instanceof InventoryScreen;
        if (crafting && event.getScreen() instanceof AbstractContainerScreen<?> screen && PlayerStats.received(Stations.HINT, 0) == 1) {
            event.getGuiGraphics().drawCenteredString(Minecraft.getInstance().font, Component.translatable("message.rhys_survival.needs_woodworking_bench"),
                    screen.getGuiLeft() + screen.getXSize() / 2, screen.getGuiTop() - 12, 0xFFD060);
        }
    }
}
