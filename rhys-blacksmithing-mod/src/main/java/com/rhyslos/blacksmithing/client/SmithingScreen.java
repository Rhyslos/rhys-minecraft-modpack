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
import org.lwjgl.glfw.GLFW;

/** Pick a shape, then hit when the marker is in the green. */
public class SmithingScreen extends AbstractContainerScreen<SmithingMenu> {
    private static final int GRID_X = 44;
    private static final int GRID_Y = 22;
    private static final int BAR_X = 46;
    private static final int BAR_Y = 34;
    private static final int BAR_WIDTH = 120;
    /** How far from the middle of the green a hit still counts for something. */
    private static final float WIDTH_OF_GREEN = 0.22F;

    private Button repair;
    private float target = 0.5F;
    private long started;
    private int lastHits;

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
        repair.visible = cost > 0 && menu.shape() == null;
        repair.setMessage(Component.translatable("gui.rhys_blacksmithing.repair", cost));
        if (menu.shape() != null && menu.hitsLeft() != lastHits) {
            // The green moves after every hit, and the marker gets a little faster.
            lastHits = menu.hitsLeft();
            target = 0.2F + minecraft.level.random.nextFloat() * 0.6F;
            started = System.nanoTime();
        } else if (menu.shape() == null) {
            lastHits = 0;
        }
    }

    /** Where the marker is, from 0 to 1 and back again. */
    private float marker() {
        double seconds = (System.nanoTime() - started) / 1e9;
        return (float) (1 - Math.cos(seconds * 3.2)) / 2;
    }

    public void hit() {
        float close = 1 - Mth.clamp(Math.abs(marker() - target) / WIDTH_OF_GREEN, 0, 1);
        // Close to the middle is as good as perfect.
        PlayerActions.send(SmithingMenu.HIT, Math.round(Math.min(close * 1.25F, 1) * 100));
    }

    private Shape shapeAt(double mouseX, double mouseY) {
        int column = Mth.floor((mouseX - leftPos - GRID_X) / 24);
        int row = Mth.floor((mouseY - topPos - GRID_Y) / 20);
        int index = column + row * 5;
        return column >= 0 && column < 5 && row >= 0 && row < 2 ? Shape.values()[index] : null;
    }

    private ItemStack icon(Shape shape) {
        Metal metal = menu.metal() == null ? Metal.BRONZE : menu.metal();
        ItemStack icon = shape.made(metal);
        return icon.isEmpty() ? shape.made(Metal.IRON) : icon;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panel.draw(graphics, menu, leftPos, topPos, imageHeight);
        if (menu.shape() != null) {
            int x = leftPos + BAR_X;
            int y = topPos + BAR_Y;
            Panel.bar(graphics, x, y, BAR_WIDTH, 14, 0, 0);
            for (int i = 0; i < BAR_WIDTH; i++) {
                float close = 1 - Math.abs(i / (float) BAR_WIDTH - target) / WIDTH_OF_GREEN;
                if (close > 0) {
                    graphics.fill(x + i, y, x + i + 1, y + 14, close > 0.8F ? 0xFF40E040 : close > 0.4F ? 0xFFB0D040 : 0xFFE0A030);
                }
            }
            int at = x + Math.round(marker() * BAR_WIDTH);
            graphics.fill(at - 1, y - 3, at + 1, y + 17, 0xFFFFFFFF);
            Panel.bar(graphics, x, y + 24, BAR_WIDTH, 4, menu.timeLeft() / 100F, 0xFFFF7020);
            graphics.renderItem(icon(menu.shape()), leftPos + 98, topPos + 12);
            return;
        }
        for (Shape shape : Shape.values()) {
            ItemStack icon = icon(shape);
            if (icon.isEmpty()) {
                continue;
            }
            int x = leftPos + GRID_X + shape.ordinal() % 5 * 24;
            int y = topPos + GRID_Y + shape.ordinal() / 5 * 20;
            boolean can = menu.canMake(shape);
            boolean over = can && shapeAt(mouseX, mouseY) == shape;
            graphics.fill(x, y, x + 22, y + 18, over ? 0xFFE8E8A0 : can ? 0xFFDADADA : 0xFF9A9A9A);
            graphics.renderItem(icon, x + 3, y + 1);
            if (!can) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + 22, y + 18, 0xA0909090);
                graphics.pose().popPose();
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (menu.shape() != null) {
            graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing.hits_left", menu.hitsLeft()), BAR_X, 72, 0x404040, false);
        } else if (menu.problem() != null && !repair.visible) {
            graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing." + menu.problem()), GRID_X - 2, 70, 0xA02010, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Shape over = menu.shape() == null ? shapeAt(mouseX, mouseY) : null;
        if (over != null && !icon(over).isEmpty()) {
            graphics.renderTooltip(font, Component.translatable("gui.rhys_blacksmithing.cost", Component.translatable("shape.rhys_blacksmithing." + over.id()), over.cost), mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu.shape() != null) {
            if (mouseX > leftPos + GRID_X && mouseX < leftPos + 172 && mouseY > topPos + 8 && mouseY < topPos + 86) {
                hit();
                return true;
            }
        } else {
            Shape shape = shapeAt(mouseX, mouseY);
            if (shape != null && menu.canMake(shape)) {
                PlayerActions.send(SmithingMenu.START, shape.ordinal());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (menu.shape() != null && key == GLFW.GLFW_KEY_SPACE) {
            hit();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
}
