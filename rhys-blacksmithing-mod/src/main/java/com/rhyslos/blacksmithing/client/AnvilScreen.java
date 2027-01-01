package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.blacksmithing.smithing.Forging.Choice;
import com.rhyslos.rhylib.client.ArmourPreview;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.shared.ArmourPieces;
import com.rhyslos.rhylib.skills.SkillBox;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Pick what to make from the hot metal you're holding. The rest happens on the anvil. */
public class AnvilScreen extends Screen {
    private static final int WIDTH = 244;
    private static final int HEIGHT = 172;
    private static final int LIST_WIDTH = 122;
    private static final int ROW = 18;
    private static final int ROWS = 8;

    private List<Choice> choices = List.of();
    private Choice picked;
    /** The names of the shapes the picked piece can have, and which one is chosen. */
    private List<Component> shapes = List.of();
    private int shape;
    private int scroll;
    private int left;
    private int top;
    private Button make;
    private Button before;
    private Button after;

    public AnvilScreen() {
        super(Component.translatable("gui.rhys_blacksmithing.make"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        make = addRenderableWidget(Button.builder(Component.translatable("gui.rhys_blacksmithing.lay_on_anvil"), button -> make()).bounds(left + LIST_WIDTH + 14, top + HEIGHT - 28, WIDTH - LIST_WIDTH - 22, 20).build());
        int side = left + LIST_WIDTH + 12;
        before = addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1)).bounds(side, top + 24, 14, 20).build());
        after = addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1)).bounds(left + WIDTH - 20, top + 24, 14, 20).build());
        refresh();
    }

    /** The next shape, or the one before. */
    public void turn(int steps) {
        shape = shapes.isEmpty() ? 0 : Math.floorMod(shape + steps, shapes.size());
    }

    private void refresh() {
        Metal metal = Forging.hotMetal(minecraft.player);
        if (metal == null) {
            onClose();
            return;
        }
        choices = Forging.choices(minecraft.player, metal);
        int number = picked == null ? -1 : picked.number();
        picked = choices.stream().filter(choice -> choice.number() == number).findFirst()
                .orElse(choices.stream().filter(choice -> Forging.canMake(minecraft.player, choice)).findFirst().orElse(choices.isEmpty() ? null : choices.getFirst()));
        make.active = picked != null && Forging.canMake(minecraft.player, picked);
        shapes = picked == null || picked.repair() || ArmourPieces.maker() == null ? List.of() : ArmourPieces.maker().shapes(minecraft.player, picked.made());
        shape = Math.min(shape, Math.max(shapes.size() - 1, 0));
        before.visible = after.visible = shapes.size() > 1;
    }

    @Override
    public void tick() {
        refresh();
    }

    public void make() {
        if (make.active) {
            PlayerActions.send(Forging.BEGIN, Forging.number(picked, shape));
            onClose();
        }
    }

    /** For picking by name. */
    public boolean pick(ItemStack made) {
        for (Choice choice : choices) {
            if (choice.made().is(made.getItem())) {
                picked = choice;
                shape = 0;
                refresh();
                return true;
            }
        }
        return false;
    }

    private static Component name(Choice choice) {
        Component name = choice.made().getHoverName();
        return choice.repair() ? Component.translatable("gui.rhys_blacksmithing.repair_this", name)
                : choice.made().getCount() > 1 ? Component.translatable("gui.rhys_blacksmithing.several", choice.made().getCount(), name) : name;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, 0xFF000000);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFFFFFFFF);
        graphics.fill(left + 2, top + 2, left + WIDTH, top + HEIGHT, 0xFF555555);
        graphics.fill(left + 2, top + 2, left + WIDTH - 2, top + HEIGHT - 2, 0xFFC6C6C6);
        graphics.fill(left + 7, top + 19, left + 9 + LIST_WIDTH, top + 21 + ROWS * ROW, 0xFF373737);
        graphics.fill(left + 8, top + 20, left + 8 + LIST_WIDTH, top + 20 + ROWS * ROW, 0xFF8B8B8B);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + 8, top + 7, 0x404040, false);
        Choice over = at(mouseX, mouseY);
        for (int i = 0; i < ROWS && i + scroll < choices.size(); i++) {
            Choice choice = choices.get(i + scroll);
            int y = top + 20 + i * ROW;
            boolean can = Forging.canMake(minecraft.player, choice);
            graphics.fill(left + 8, y, left + 4 + LIST_WIDTH, y + ROW - 1, choice == picked ? 0xFFF2DFA0 : choice == over ? 0xFFDADADA : can ? 0xFFBEBEBE : 0xFF9C9C9C);
            graphics.renderItem(choice.made(), left + 10, y);
            graphics.drawString(font, font.plainSubstrByWidth(name(choice).getString(), LIST_WIDTH - 26), left + 29, y + 5, can ? 0x303030 : 0x6A6A6A, false);
        }
        if (choices.size() > ROWS) {
            int length = ROWS * ROW * ROWS / choices.size();
            int y = top + 20 + (ROWS * ROW - length) * scroll / (choices.size() - ROWS);
            graphics.fill(left + 5 + LIST_WIDTH, y, left + 8 + LIST_WIDTH, y + length, 0xFFE0E0E0);
        }
        if (picked != null) {
            drawPicked(graphics);
        }
    }

    private void drawPicked(GuiGraphics graphics) {
        int x = left + LIST_WIDTH + 14;
        int middle = x + (WIDTH - LIST_WIDTH - 22) / 2;
        ItemStack shown = picked.made();
        if (!shapes.isEmpty()) {
            shown = shown.copy();
            ArmourPieces.maker().shape(minecraft.player, shown, shape);
        }
        if (!ArmourPreview.drawing.draw(graphics, shown, middle, top + 34, 32)) {
            graphics.pose().pushPose();
            graphics.pose().translate(middle - 16, top + 18, 0);
            graphics.pose().scale(2, 2, 1);
            graphics.renderItem(picked.made(), 0, 0);
            graphics.pose().popPose();
        }
        int y = top + 54;
        for (var line : font.split(name(picked), WIDTH - LIST_WIDTH - 22)) {
            graphics.drawString(font, line, middle - font.width(line) / 2, y, 0x303030, false);
            y += 10;
        }
        if (shapes.size() > 1) {
            graphics.drawString(font, shapes.get(shape), middle - font.width(shapes.get(shape)) / 2, y, 0x2A4A8A, false);
            y += 10;
        }
        y += 4;
        graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing.you_need"), x, y, 0x404040, false);
        y += 11;
        y = need(graphics, x, y, new ItemStack(picked.metal().ingot()), Forging.count(minecraft.player, Forging.hot(picked.metal())), picked.cost());
        for (Forging.Extra extra : picked.extras()) {
            y = need(graphics, x, y, extra.ingredient().getItems()[0], Forging.count(minecraft.player, extra.ingredient()), extra.count());
        }
        graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing.hits", picked.hits()), x, y + 2, 0x404040, false);
        SkillBox trying = picked.repair() ? null : Skills.trying(minecraft.player, picked.made());
        if (trying != null) {
            y += 10;
            graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing.chance", Skills.received().percent(trying)), x, y + 2, 0xA05A00, false);
        }
        Shape part = Shape.of(picked.made());
        if (part != null && part.armour() != null && shapes.size() <= 1) {
            y += 14;
            for (var line : font.split(Component.translatable("piece.rhys_blacksmithing." + part.armour().getName()), WIDTH - LIST_WIDTH - 22)) {
                graphics.drawString(font, line, x, y, 0x5A5A5A, false);
                y += 9;
            }
        }
    }

    private int need(GuiGraphics graphics, int x, int y, ItemStack stack, int have, int count) {
        graphics.renderItem(stack, x, y);
        graphics.drawString(font, Component.translatable("gui.rhys_blacksmithing.have_of", Math.min(have, count), count), x + 21, y + 5, have >= count ? 0x2E7D32 : 0xA02010, false);
        return y + 18;
    }

    private Choice at(double mouseX, double mouseY) {
        int row = Mth.floor((mouseY - top - 20) / ROW);
        return mouseX >= left + 8 && mouseX < left + 4 + LIST_WIDTH && row >= 0 && row < ROWS && row + scroll < choices.size() ? choices.get(row + scroll) : null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Choice clicked = at(mouseX, mouseY);
        if (clicked == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        if (clicked == picked) {
            // Clicking it twice is enough.
            make();
        } else {
            picked = clicked;
            shape = 0;
            refresh();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double sideways, double up) {
        scroll = Mth.clamp(scroll - (int) Math.signum(up), 0, Math.max(choices.size() - ROWS, 0));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
