package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.smithing.SmithingMenu;
import com.rhyslos.rhylib.client.Panel;
import com.rhyslos.rhylib.network.PlayerActions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Pick a shape, and the water does the hammering. */
public class SmithingScreen extends AbstractContainerScreen<SmithingMenu> {
    private static final int GRID_X = 44;
    private static final int GRID_Y = 17;
    private static final int COLUMNS = 7;
    private static final int CELL = 18;
    private static final int ROW = 16;
    private Button repair;

    public SmithingScreen(SmithingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 180;
        inventoryLabelY = 88;
    }

    @Override
    protected void init() {
        super.init();
        repair = addRenderableWidget(Button.builder(Component.empty(), button -> PlayerActions.send(SmithingMenu.REPAIR, 0)).bounds(leftPos + 40, topPos + 66, 128, 18).build());
    }

    @Override
    protected void containerTick() {
        int cost = menu.repairCost();
        repair.visible = cost > 0;
        repair.setMessage(Component.translatable("gui.rhys_blacksmithing.repair", cost));
    }

    private Shape shapeAt(double mouseX, double mouseY) {
        int column = Mth.floor((mouseX - leftPos - GRID_X) / CELL);
        int row = Mth.floor((mouseY - topPos - GRID_Y) / ROW);
        int index = column + row * COLUMNS;
        return column >= 0 && column < COLUMNS && row >= 0 && index < Shape.values().length ? Shape.values()[index] : null;
    }

    private ItemStack icon(Shape shape) {
        Metal metal = menu.metal() == null ? Metal.BRONZE : menu.metal();
        ItemStack icon = shape.made(metal);
        return icon.isEmpty() ? shape.made(Metal.IRON) : icon;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panel.draw(graphics, menu, leftPos, topPos, imageHeight);
        for (Shape shape : Shape.values()) {
            ItemStack icon = icon(shape);
            if (icon.isEmpty()) {
                continue;
            }
            int x = leftPos + GRID_X + shape.ordinal() % COLUMNS * CELL;
            int y = topPos + GRID_Y + shape.ordinal() / COLUMNS * ROW;
            boolean can = menu.canMake(shape);
            boolean over = can && shapeAt(mouseX, mouseY) == shape;
            graphics.fill(x, y, x + CELL - 1, y + ROW - 1, over ? 0xFFE8E8A0 : can ? 0xFFDADADA : 0xFF9A9A9A);
            graphics.renderItem(icon, x, y);
            if (!can) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + CELL - 1, y + ROW - 1, 0xA0909090);
                graphics.pose().popPose();
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (menu.problem() != null && !repair.visible) {
            graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing." + menu.problem()), GRID_X - 2, 70, 0xA02010, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Shape over = shapeAt(mouseX, mouseY);
        if (over != null && !icon(over).isEmpty()) {
            graphics.renderTooltip(font, Component.translatable("gui.rhys_blacksmithing.cost", Component.translatable("shape.rhys_blacksmithing." + over.id()), over.cost), mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Shape shape = shapeAt(mouseX, mouseY);
        if (shape != null && menu.canMake(shape)) {
            PlayerActions.send(SmithingMenu.START, shape.ordinal());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
