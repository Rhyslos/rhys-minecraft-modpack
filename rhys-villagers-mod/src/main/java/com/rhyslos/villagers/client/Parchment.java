package com.rhyslos.villagers.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Draws a 256x256 panel texture at any size, keeping its edges. */
final class Parchment {
    static final int INK = 0xFF3B2A1A;
    static final int FAINT = 0xFF7A6446;
    static final int GOOD = 0xFF2F6B2F;
    static final int BAD = 0xFF9A2F22;
    private static final int EDGE = 4;

    private Parchment() {
    }

    static void draw(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {
        int w = width - EDGE;
        int h = height - EDGE;
        int rest = 256 - EDGE;
        graphics.blit(texture, x, y, 0, 0, w, h);
        graphics.blit(texture, x + w, y, rest, 0, EDGE, h);
        graphics.blit(texture, x, y + h, 0, rest, w, EDGE);
        graphics.blit(texture, x + w, y + h, rest, rest, EDGE, EDGE);
    }

    /** A row that lights up when it's pointed at. */
    static void row(GuiGraphics graphics, int x, int y, int width, int height, boolean hovered) {
        graphics.fill(x, y, x + width, y + height, hovered ? 0x60FFF4D0 : 0x285A3E26);
        graphics.renderOutline(x, y, width, height, hovered ? 0xFF8A6236 : 0x605A3E26);
    }
}
