package com.rhyslos.survival.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.temperature.Climate;
import com.rhyslos.survival.temperature.TemperatureEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** A thermometer to the left of the hotbar, and a screen edge that freezes over or glows with heat. */
public final class TemperatureHud {
    private static final ResourceLocation FREEZING_OVERLAY = texture("textures/misc/freezing_overlay.png");
    private static final ResourceLocation HEAT_OVERLAY = texture("textures/misc/heat_overlay.png");

    private TemperatureHud() {
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, path);
    }

    private static float temperature() {
        return PlayerStats.received(TemperatureEvents.STAT, 0);
    }

    private static boolean hidden() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.options.hideGui || minecraft.player == null || minecraft.player.isCreative() || minecraft.player.isSpectator();
    }

    public static void renderThermometer(GuiGraphics graphics, DeltaTracker delta) {
        if (hidden()) {
            return;
        }
        float now = temperature();
        String state = now < Climate.FREEZING ? "freezing" : now < Climate.COLD ? "cold" : now > Climate.BURNING ? "burning" : now > Climate.HOT ? "hot" : "normal";
        graphics.blitSprite(texture("hud/temperature_" + state), graphics.guiWidth() / 2 - 134, graphics.guiHeight() - 18, 9, 14);
    }

    public static void renderOverlay(GuiGraphics graphics, DeltaTracker delta) {
        if (hidden()) {
            return;
        }
        float now = temperature();
        float strength = now < 0 ? (Climate.COLD - now) / 40 : (now - Climate.HOT - 10) / 40;
        if (strength <= 0) {
            return;
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, Math.min(strength, 1));
        graphics.blit(now < 0 ? FREEZING_OVERLAY : HEAT_OVERLAY, 0, 0, -90, 0, 0, graphics.guiWidth(), graphics.guiHeight(), graphics.guiWidth(), graphics.guiHeight());
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
