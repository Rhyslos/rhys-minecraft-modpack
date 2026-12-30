package com.rhyslos.survival.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.water.Drinking;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Ten drops above the hunger bar. */
public final class ThirstHud {
    private static final ResourceLocation EMPTY = sprite("water_empty");
    private static final ResourceLocation HALF = sprite("water_half");
    private static final ResourceLocation FULL = sprite("water_full");

    private ThirstHud() {
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "hud/" + name);
    }

    public static float water() {
        return PlayerStats.received(Drinking.STAT, Drinking.OFF);
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        int water = Math.round(water());
        if (TemperatureHud.hidden() || water < 0) {
            return;
        }
        int right = graphics.guiWidth() / 2 + 91;
        int y = graphics.guiHeight() - minecraft.gui.rightHeight;
        // Moves the air bubbles up, so they don't overlap.
        minecraft.gui.rightHeight += 10;
        RenderSystem.enableBlend();
        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            graphics.blitSprite(EMPTY, x, y, 9, 9);
            if (water > i * 2) {
                graphics.blitSprite(water == i * 2 + 1 ? HALF : FULL, x, y, 9, 9);
            }
        }
        RenderSystem.disableBlend();
    }
}
