package com.rhyslos.music.client;

import com.rhyslos.music.songs.Groups;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Colours and small pieces the two music screens share. */
final class Look {
    static final int TEXT = 0xFFEDE6D6;
    static final int FAINT = 0xFF9A93A6;
    static final int GOLD = 0xFFE9B44C;
    static final int WARNING = 0xFFE0806A;
    private static final int PANEL = 0xF01E1B26;
    private static final int EDGE = 0xFF5B4F73;

    private Look() {
    }

    static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.renderOutline(x, y, width, height, EDGE);
    }

    static void list(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0x60000000);
        graphics.renderOutline(x, y, width, height, 0xFF3A3348);
    }

    static void scrollbar(GuiGraphics graphics, int x, int y, int height, int scroll, int shown, int all) {
        if (all > shown) {
            int thumb = Math.max(height * shown / all, 10);
            int top = y + (height - thumb) * scroll / (all - shown);
            graphics.fill(x, y, x + 3, y + height, 0x40FFFFFF);
            graphics.fill(x, top, x + 3, top + thumb, EDGE);
        }
    }

    static void checkbox(GuiGraphics graphics, int x, int y, boolean ticked) {
        graphics.renderOutline(x, y, 9, 9, FAINT);
        if (ticked) {
            graphics.fill(x + 2, y + 2, x + 7, y + 7, GOLD);
        }
    }

    /** A small triangle, or a square when it's playing. */
    static void playIcon(GuiGraphics graphics, int x, int y, boolean playing, int colour) {
        if (playing) {
            graphics.fill(x, y, x + 7, y + 7, colour);
            return;
        }
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + i * 2, y + i, x + i * 2 + 2, y + 7 - i, colour);
        }
    }

    /** For the main menu. */
    static void house(GuiGraphics graphics, int x, int y, int colour) {
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + 4 - i, y + i, x + 5 + i, y + i + 1, colour);
        }
        graphics.fill(x + 1, y + 4, x + 3, y + 9, colour);
        graphics.fill(x + 3, y + 4, x + 6, y + 5, colour);
        graphics.fill(x + 6, y + 4, x + 8, y + 9, colour);
    }

    static String time(int seconds) {
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    static Component place(String place) {
        if (place.equals(Groups.MENU) || Groups.SPECIAL.contains(place) || Groups.BIOMES.contains(place)) {
            return Component.translatable("place.rhys_music." + place);
        }
        ResourceLocation id = ResourceLocation.tryParse(place);
        return id == null ? Component.literal(place) : Component.translatable(Util.makeDescriptionId("biome", id));
    }

    static Component places(List<String> all) {
        List<String> places = all.stream().filter(place -> !place.equals(Groups.KNOWN)).toList();
        if (Groups.isAnywhere(all)) {
            return Component.translatable("screen.rhys_music.anywhere");
        }
        if (places.isEmpty()) {
            return Component.translatable("screen.rhys_music.nowhere");
        }
        MutableComponent text = Component.empty();
        for (int i = 0; i < places.size(); i++) {
            text.append(i == 0 ? Component.empty() : Component.literal(", ")).append(place(places.get(i)));
        }
        return Component.translatable("screen.rhys_music.plays_in", text);
    }
}
