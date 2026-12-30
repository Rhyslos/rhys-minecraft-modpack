package com.rhyslos.rhylib.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/** Draws a normal grey Minecraft window of any height, with a box for every slot. */
public final class Panel {
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private Panel() {
    }

    public static void draw(GuiGraphics graphics, AbstractContainerMenu menu, int x, int y, int height) {
        graphics.blit(CHEST, x, y, 0, 0, 176, 4);
        for (int row = 4; row < height - 4; row++) {
            graphics.blit(CHEST, x, y + row, 0, 5, 176, 1);
        }
        graphics.blit(CHEST, x, y + height - 4, 0, 218, 176, 4);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                graphics.blit(CHEST, x + slot.x - 1, y + slot.y - 1, 7, 17, 18, 18);
            }
        }
    }

    public static void bar(GuiGraphics graphics, int x, int y, int width, int height, float full, int color) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF373737);
        graphics.fill(x, y, x + width, y + height, 0xFF8B8B8B);
        graphics.fill(x, y, x + Math.round(width * full), y + height, color);
    }
}
