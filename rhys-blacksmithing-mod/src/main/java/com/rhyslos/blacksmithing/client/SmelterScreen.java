package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.smelting.SmelterMenu;
import com.rhyslos.rhylib.client.Panel;
import com.rhyslos.rhylib.network.PlayerActions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

public class SmelterScreen extends AbstractContainerScreen<SmelterMenu> {
    private Button shape;

    public SmelterScreen(SmelterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 180;
        inventoryLabelY = 88;
    }

    @Override
    protected void init() {
        super.init();
        shape = addRenderableWidget(Button.builder(Component.empty(), button -> PlayerActions.send(SmelterMenu.NEXT_SHAPE, 0)).bounds(leftPos + 104, topPos + 59, 64, 18).build());
    }

    @Override
    protected void containerTick() {
        shape.visible = menu.picksShape();
        shape.setMessage(Component.translatable("shape.rhys_blacksmithing." + menu.shape().id()));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panel.draw(graphics, menu, leftPos, topPos, imageHeight);
        Panel.bar(graphics, leftPos + 72, topPos + 32, 42, 6, menu.progress() / 100F, 0xFFFFFFFF);
        Panel.bar(graphics, leftPos + 56, topPos + 61, 4, 14, 1, 0xFF555555);
        int flame = Math.round(14 * menu.burning() / 100F);
        graphics.fill(leftPos + 56, topPos + 75 - flame, leftPos + 60, topPos + 75, 0xFFFF9020);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        String status = menu.status().name().toLowerCase(Locale.ROOT);
        graphics.drawString(font, Component.translatable("status.rhys_blacksmithing." + status), 66, 46, menu.status().ordinal() < 2 ? 0x404040 : 0xA02010, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
