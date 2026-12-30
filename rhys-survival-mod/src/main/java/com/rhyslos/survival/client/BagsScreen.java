package com.rhyslos.survival.client;

import com.rhyslos.survival.bags.Bags;
import com.rhyslos.survival.bags.BagsMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The normal inventory with the two bag slots, and the bags next to it. */
public class BagsScreen extends AbstractContainerScreen<BagsMenu> {
    private static final ResourceLocation INVENTORY = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int GREY = 0xFFC6C6C6;
    private static final int TEXT = 0x404040;

    public BagsScreen(BagsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = BagsMenu.RIGHT + 176;
        imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(INVENTORY, leftPos, topPos, 0, 0, 176, 166);
        // The bag slots are where the little crafting grid normally is.
        graphics.fill(leftPos + 96, topPos + 5, leftPos + 172, topPos + 80, GREY);
        for (int y : new int[]{18, 44}) {
            graphics.blit(CHEST, leftPos + 97, topPos + y - 1, 7, 17, 18, 18);
        }
        if (menu.wears(Bags.Kind.BACKPACK)) {
            grid(graphics, 0, Bags.Kind.BACKPACK.rows);
        }
        if (menu.wears(Bags.Kind.POUCH)) {
            grid(graphics, BagsMenu.POUCH_TOP, Bags.Kind.POUCH.rows);
        }
        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 26, topPos + 8, leftPos + 75, topPos + 78, 30, 0.0625F, mouseX, mouseY, minecraft.player);
        }
    }

    private void grid(GuiGraphics graphics, int top, int rows) {
        int x = leftPos + BagsMenu.RIGHT;
        int height = 17 + rows * 18;
        graphics.blit(CHEST, x, topPos + top, 0, 0, 176, height);
        graphics.blit(CHEST, x, topPos + top + height, 0, 215, 176, 7);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component backpack = Component.translatable("item.rhys_survival.backpack");
        Component pouch = Component.translatable("item.rhys_survival.small_pouch");
        graphics.drawString(font, backpack, 118, 22, TEXT, false);
        graphics.drawString(font, Component.translatable("container.rhys_survival.pouch"), 118, 48, TEXT, false);
        if (menu.wears(Bags.Kind.BACKPACK)) {
            graphics.drawString(font, backpack, BagsMenu.RIGHT + 8, 6, TEXT, false);
        }
        if (menu.wears(Bags.Kind.POUCH)) {
            graphics.drawString(font, pouch, BagsMenu.RIGHT + 8, BagsMenu.POUCH_TOP + 6, TEXT, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (SurvivalKeys.BAGS.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
}
