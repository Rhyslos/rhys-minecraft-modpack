package com.rhyslos.farming.client;

import com.rhyslos.farming.cooking.DishRecipe;
import com.rhyslos.farming.cooking.OvenMenu;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.rhylib.client.Panel;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.shared.Discoveries;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

/** The oven, with the dishes you've discovered in a list next to it. */
public class OvenScreen extends AbstractContainerScreen<OvenMenu> {
    private static final int LIST_X = 180;
    private static final int COLUMNS = 5;
    private static final int LIST_WIDTH = COLUMNS * 20 + 14;

    private Button cook;
    private List<RecipeHolder<DishRecipe>> known = List.of();

    public OvenScreen(OvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = LIST_X + LIST_WIDTH;
        imageHeight = 186;
        inventoryLabelY = 94;
    }

    @Override
    protected void init() {
        super.init();
        cook = addRenderableWidget(Button.builder(Component.translatable("gui.rhys_farming.cook"), button -> PlayerActions.send(OvenMenu.COOK, 0)).bounds(leftPos + 104, topPos + 56, 60, 20).build());
    }

    @Override
    protected void containerTick() {
        cook.active = !menu.isCooking() && menu.hasIngredients() && menu.hasFuel();
        List<RecipeHolder<DishRecipe>> found = new ArrayList<>();
        for (RecipeHolder<DishRecipe> dish : minecraft.level.getRecipeManager().getAllRecipesFor(ModRecipes.DISH.get())) {
            if (Discoveries.received().contains(dish.id())) {
                found.add(dish);
            }
        }
        known = found;
    }

    private RecipeHolder<DishRecipe> dishAt(int mouseX, int mouseY) {
        int column = Math.floorDiv(mouseX - leftPos - LIST_X - 8, 20);
        int row = Math.floorDiv(mouseY - topPos - 20, 20);
        int index = column + row * COLUMNS;
        return column >= 0 && column < COLUMNS && row >= 0 && index < known.size() ? known.get(index) : null;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panel.draw(graphics, menu, leftPos, topPos, imageHeight);
        Panel.bar(graphics, leftPos + 96, topPos + 25, 38, 6, menu.progress() / 100F, 0xFFFFFFFF);
        int flame = Math.round(16 * menu.burning() / 100F);
        graphics.fill(leftPos + 38, topPos + 68, leftPos + 42, topPos + 84, 0xFF555555);
        graphics.fill(leftPos + 38, topPos + 84 - flame, leftPos + 42, topPos + 84, 0xFFFF9020);

        int x = leftPos + LIST_X;
        graphics.fill(x, topPos, x + LIST_WIDTH, topPos + imageHeight, 0xFF373737);
        graphics.fill(x + 1, topPos + 1, x + LIST_WIDTH - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        for (int i = 0; i < known.size(); i++) {
            int left = x + 8 + i % COLUMNS * 20;
            int top = topPos + 20 + i / COLUMNS * 20;
            graphics.fill(left, top, left + 18, top + 18, 0xFF8B8B8B);
            graphics.renderItem(known.get(i).value().result(), left + 1, top + 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("gui.rhys_farming.dishes", known.size()), LIST_X + 8, 7, 0x404040, false);
        if (known.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("gui.rhys_farming.no_dishes"), LIST_X + 8, 22, LIST_WIDTH - 16, 0x606060);
        }
        graphics.drawString(font, Component.translatable("gui.rhys_farming.pan_or_pot"), 46, 50, 0x606060, false);
        if (!menu.hasFuel()) {
            graphics.drawString(font, Component.translatable("gui.rhys_farming.needs_fuel"), 46, 80, 0xA02010, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        RecipeHolder<DishRecipe> dish = dishAt(mouseX, mouseY);
        if (dish != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(dish.value().result().getHoverName());
            lines.add(Component.translatable("base.rhys_farming." + dish.value().base().getSerializedName()).withStyle(ChatFormatting.GOLD));
            for (Ingredient ingredient : dish.value().ingredients()) {
                // Goes through everything that fits, one a second.
                ItemStack[] options = ingredient.getItems();
                if (options.length > 0) {
                    lines.add(Component.literal("- ").append(options[(int) (Util.getMillis() / 1000 % options.length)].getHoverName()).withStyle(ChatFormatting.GRAY));
                }
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }
}
