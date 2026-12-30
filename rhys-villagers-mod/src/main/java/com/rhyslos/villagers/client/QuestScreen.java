package com.rhyslos.villagers.client;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.quests.QuestBookItem.Entry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** The quest book: your quests first, and then every village you've been to. */
public class QuestScreen extends Screen {
    private static final ResourceLocation BACKGROUND = Villagers.id("textures/gui/quest_screen.png");
    private static final ResourceLocation MARKER = Villagers.id("textures/gui/sprites/quest_marker.png");
    private static final ResourceLocation REPUTATION = Villagers.id("textures/gui/sprites/reputation.png");
    private static final int WIDTH = 220;
    private static final int HEIGHT = 200;

    private final List<Entry> entries;
    private int left;
    private int top;
    private int scroll;
    private int full;

    public QuestScreen(List<Entry> entries) {
        super(Component.translatable("screen.rhys_villagers.quest_book"));
        this.entries = entries;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + (WIDTH - font.width(title)) / 2, top + 8, Parchment.INK, false);
        graphics.enableScissor(left + 6, top + 22, left + WIDTH - 6, top + HEIGHT - 6);
        int y = top + 24 - scroll;
        if (entries.stream().noneMatch(Entry::quest)) {
            for (FormattedCharSequence line : font.split(Component.translatable("screen.rhys_villagers.no_quests"), WIDTH - 24)) {
                graphics.drawString(font, line, left + 12, y, Parchment.FAINT, false);
                y += 10;
            }
            y += 6;
        }
        for (Entry entry : entries) {
            graphics.blit(entry.quest() ? MARKER : REPUTATION, left + 8, y - 2, 0, 0, 16, 16, 16, 16);
            y = write(graphics, entry.title(), y, Parchment.INK);
            y = write(graphics, entry.detail(), y, entry.ready() ? Parchment.GOOD : Parchment.FAINT) + 6;
        }
        graphics.disableScissor();
        full = y + scroll - top - 24;
    }

    private int write(GuiGraphics graphics, Component text, int y, int color) {
        for (FormattedCharSequence line : font.split(text, WIDTH - 40)) {
            graphics.drawString(font, line, left + 28, y, color, false);
            y += 10;
        }
        return y;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        Parchment.draw(graphics, BACKGROUND, left, top, WIDTH, HEIGHT);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) (scrollY * 12), 0, Math.max(full - HEIGHT + 32, 0));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
