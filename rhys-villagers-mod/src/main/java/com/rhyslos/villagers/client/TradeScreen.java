package com.rhyslos.villagers.client;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.registry.ModItems;
import com.rhyslos.villagers.trade.TradePayload;
import com.rhyslos.villagers.trade.TradePayload.Row;
import com.rhyslos.villagers.trade.Trading;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Buying, selling and ordering. Every click asks the server, which sends a fresh list back. */
public class TradeScreen extends Screen {
    private static final ResourceLocation BACKGROUND = Villagers.id("textures/gui/trade_screen.png");
    private static final String[] TABS = {"buy", "sell", "order"};
    private static final int WIDTH = 236;
    private static final int HEIGHT = 200;
    private static final int ROW = 21;
    private static final int ROWS = 7;

    private TradePayload trade;
    private int tab;
    private int scroll;
    private int left;
    private int top;

    public TradeScreen(TradePayload trade) {
        super(trade.title());
        this.trade = trade;
        this.tab = trade.buy().isEmpty() ? trade.sell().isEmpty() ? Trading.ORDER : Trading.SELL : Trading.BUY;
    }

    public void show(TradePayload trade) {
        this.trade = trade;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    private List<Row> rows(int tab) {
        return tab == Trading.BUY ? trade.buy() : tab == Trading.SELL ? trade.sell() : trade.order();
    }

    private int most() {
        return Math.max(rows(tab).size() - ROWS, 0);
    }

    private int rowAt(double mouseX, double mouseY) {
        int row = (int) Math.floor((mouseY - top - 42) / ROW);
        return mouseX >= left + 8 && mouseX < left + WIDTH - 14 && row >= 0 && row < ROWS && row + scroll < rows(tab).size() ? row + scroll : -1;
    }

    private int tabAt(double mouseX, double mouseY) {
        int index = (int) Math.floor((mouseX - left - 8) / 72);
        return mouseY >= top + 22 && mouseY < top + 38 && index >= 0 && index < 3 && mouseX < left + 8 + index * 72 + 70 && !rows(index).isEmpty() ? index : -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, trade.title(), left + 8, top + 8, Parchment.INK, false);
        String coins = String.valueOf(trade.coins());
        graphics.renderItem(new ItemStack(ModItems.GOLD_COIN.get()), left + WIDTH - 26, top + 3);
        graphics.drawString(font, coins, left + WIDTH - 28 - font.width(coins), top + 8, Parchment.INK, false);
        for (int i = 0; i < 3; i++) {
            if (rows(i).isEmpty()) {
                continue;
            }
            int x = left + 8 + i * 72;
            Parchment.row(graphics, x, top + 22, 70, 16, tabAt(mouseX, mouseY) == i || tab == i);
            Component name = Component.translatable("screen.rhys_villagers.tab." + TABS[i]);
            graphics.drawString(font, name, x + 35 - font.width(name) / 2, top + 26, tab == i ? Parchment.INK : Parchment.FAINT, false);
        }

        List<Row> rows = rows(tab);
        int hovered = rowAt(mouseX, mouseY);
        for (int i = scroll; i < Math.min(rows.size(), scroll + ROWS); i++) {
            Row row = rows.get(i);
            int y = top + 42 + (i - scroll) * ROW;
            Parchment.row(graphics, left + 8, y, WIDTH - 22, ROW - 2, hovered == i && row.ready());
            graphics.renderItem(row.item(), left + 11, y + 1);
            graphics.renderItemDecorations(font, row.item(), left + 11, y + 1);
            int ink = row.ready() ? Parchment.INK : Parchment.FAINT;
            graphics.drawString(font, font.plainSubstrByWidth(row.item().getHoverName().getString(), 104), left + 31, y + 5, ink, false);
            Component note = Component.translatable(tab == Trading.ORDER ? "screen.rhys_villagers.days" : row.left() == 0 ? tab == Trading.BUY ? "screen.rhys_villagers.sold_out" : "screen.rhys_villagers.enough" : "screen.rhys_villagers.left", row.left());
            graphics.drawString(font, note, left + WIDTH - 50 - font.width(note), y + 5, Parchment.FAINT, false);
            String price = String.valueOf(row.price());
            graphics.drawString(font, price, left + WIDTH - 32 - font.width(price) + 2, y + 5, ink, false);
            graphics.renderItem(new ItemStack(ModItems.GOLD_COIN.get()), left + WIDTH - 31, y + 1);
        }
        if (most() > 0) {
            int track = ROWS * ROW - 2;
            int thumb = Math.max(track * ROWS / rows.size(), 12);
            int y = top + 42 + (track - thumb) * scroll / most();
            graphics.fill(left + WIDTH - 11, top + 42, left + WIDTH - 7, top + 42 + track, 0x405A3E26);
            graphics.fill(left + WIDTH - 11, y, left + WIDTH - 7, y + thumb, 0xFF8A6236);
        }
        if (hovered >= 0 && (mouseX < left + 30 || tab == Trading.ORDER && mouseX < left + 100)) {
            Row row = rows.get(hovered);
            List<Component> tooltip = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            if (tab == Trading.ORDER) {
                tooltip.add(Component.translatable("screen.rhys_villagers.up_front", Trading.upFront(row.price()), row.price() - Trading.upFront(row.price())));
            }
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        Parchment.draw(graphics, BACKGROUND, left, top, WIDTH, HEIGHT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int newTab = tabAt(mouseX, mouseY);
        if (newTab >= 0) {
            select(newTab);
            return true;
        }
        int row = rowAt(mouseX, mouseY);
        if (row >= 0 && rows(tab).get(row).ready()) {
            // Shift buys or sells several at once, but an order is always just one.
            int times = hasShiftDown() && tab != Trading.ORDER ? Math.min(rows(tab).get(row).left(), 5) : 1;
            for (int i = 0; i < times; i++) {
                PlayerActions.send(Trading.PICK, tab * 1000 + row);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public void select(int tab) {
        this.tab = tab;
        this.scroll = 0;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, most());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Back to the conversation. */
    @Override
    public void onClose() {
        PlayerActions.send(Talk.BACK, 0);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
