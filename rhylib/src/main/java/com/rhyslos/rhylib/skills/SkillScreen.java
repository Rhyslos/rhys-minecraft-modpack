package com.rhyslos.rhylib.skills;

import com.rhyslos.rhylib.skills.SkillBox.Thing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** One craft at a time, from novice on the left to master on the right. Drag to look around. */
public class SkillScreen extends Screen {
    private static final int BOX_WIDTH = 124;
    private static final int BOX_HEIGHT = 42;
    private static final int ACROSS = BOX_WIDTH + 20;
    private static final int DOWN = BOX_HEIGHT + 3;
    private static final int TOP = 38;
    private static final int ICONS = 5;
    private static final int MOST_NAMES = 8;

    private static final int PAPER = 0xFFDEC896;
    private static final int PAPER_EDGE = 0xFF8A6238;
    private static final int INK = 0xFF3A2A18;
    private static final int FAINT = 0xFF8A7450;
    private static final int GOLD = 0xFFD8A020;
    private static final int GREEN = 0xFF5E7F34;
    private static final int RED = 0xFF9A2A1E;

    /** Which page you looked at last, and where. */
    private static int page;
    private static float scrollX;
    private static float scrollY;

    private SkillBox pressed;
    private double moved;

    public SkillScreen() {
        super(Component.translatable("screen.rhylib.skills"));
    }

    /** Opens the page with this box on it. */
    public static void show(SkillBox box) {
        for (int i = 0; i < Skills.pages().size(); i++) {
            if (Skills.pages().get(i).boxes().contains(box)) {
                page = i;
                scrollX = box.column() * ACROSS - ACROSS;
                scrollY = 0;
            }
        }
    }

    public static void show(int number) {
        page = number;
        scrollX = 0;
        scrollY = 0;
    }

    public static int showing() {
        return page;
    }

    @Override
    protected void init() {
        List<SkillPage> pages = Skills.pages();
        page = Mth.clamp(page, 0, Math.max(pages.size() - 1, 0));
        int wide = Math.min((width - 20) / Math.max(pages.size(), 1), 130);
        int x = (width - wide * pages.size()) / 2;
        for (int i = 0; i < pages.size(); i++) {
            int number = i;
            Button tab = addRenderableWidget(Button.builder(Component.literal(pages.get(i).name()), button -> {
                show(number);
                rebuildWidgets();
            }).bounds(x + i * wide, 6, wide - 4, 16).build());
            tab.active = i != page;
        }
        clampScroll();
    }

    private SkillPage shown() {
        return Skills.pages().isEmpty() ? null : Skills.pages().get(page);
    }

    private void clampScroll() {
        SkillPage shown = shown();
        int columns = shown == null ? 0 : shown.boxes().stream().mapToInt(SkillBox::column).max().orElse(0) + 1;
        int rows = shown == null ? 0 : shown.boxes().stream().mapToInt(SkillBox::row).max().orElse(0) + 1;
        scrollX = Mth.clamp(scrollX, 0, Math.max(columns * ACROSS + 8 - (width - 16), 0));
        scrollY = Mth.clamp(scrollY, 0, Math.max(rows * DOWN + 2 - (height - TOP - 8), 0));
    }

    private int x(SkillBox box) {
        return 18 + box.column() * ACROSS - Math.round(scrollX);
    }

    private int y(SkillBox box) {
        return TOP + 2 + box.row() * DOWN - Math.round(scrollY);
    }

    private SkillBox at(double mouseX, double mouseY) {
        if (shown() == null || mouseY < TOP || mouseY > height - 10 || mouseX < 8 || mouseX > width - 8) {
            return null;
        }
        return shown().boxes().stream().filter(box -> mouseX >= x(box) && mouseX < x(box) + BOX_WIDTH && mouseY >= y(box) && mouseY < y(box) + BOX_HEIGHT).findFirst().orElse(null);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.fill(6, 24, width - 6, height - 6, PAPER_EDGE);
        graphics.fillGradient(8, 26, width - 8, height - 8, PAPER, 0xFFCDB280);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        SkillPage shown = shown();
        if (shown == null) {
            return;
        }
        Skills.State state = Skills.received();
        // Ranks, which move sideways together with the boxes.
        graphics.enableScissor(8, 26, width - 8, height - 8);
        for (int rank = 0; rank < 5; rank++) {
            int wanted = rank;
            int first = shown.boxes().stream().filter(box -> box.rank() == wanted).mapToInt(SkillBox::column).min().orElse(-1);
            int last = shown.boxes().stream().filter(box -> box.rank() == wanted).mapToInt(SkillBox::column).max().orElse(-1);
            if (first < 0) {
                continue;
            }
            int from = 18 + first * ACROSS - Math.round(scrollX);
            int to = 18 + last * ACROSS + BOX_WIDTH - Math.round(scrollX);
            Component name = Component.translatable("rank.rhylib." + rank);
            graphics.drawString(font, name, (from + to - font.width(name)) / 2, 28, INK, false);
            if (rank > 0) {
                graphics.fill(from - 10, 28, from - 9, height - 8, 0x40705030);
            }
        }
        graphics.disableScissor();
        graphics.enableScissor(8, TOP, width - 8, height - 8);
        for (SkillBox box : shown.boxes()) {
            for (SkillBox before : Skills.before(box)) {
                line(graphics, before, box, state.isDone(before) ? RED : FAINT);
            }
        }
        for (SkillBox box : shown.boxes()) {
            if (x(box) < width && x(box) > -BOX_WIDTH && y(box) < height && y(box) > -BOX_HEIGHT) {
                draw(graphics, box, state, shown);
            }
        }
        graphics.disableScissor();
        SkillBox over = at(mouseX, mouseY);
        if (over != null) {
            tooltip(graphics, over, state, mouseX, mouseY);
        }
    }

    private void line(GuiGraphics graphics, SkillBox from, SkillBox to, int colour) {
        int x1 = x(from) + BOX_WIDTH;
        int y1 = y(from) + BOX_HEIGHT / 2;
        int x2 = x(to);
        int y2 = y(to) + BOX_HEIGHT / 2;
        int turn = y1 == y2 ? x2 : x2 - 9;
        graphics.fill(x1, y1, turn + 1, y1 + 2, colour);
        graphics.fill(turn, Math.min(y1, y2), turn + 2, Math.max(y1, y2) + 2, colour);
        graphics.fill(turn, y2, x2, y2 + 2, colour);
        for (int i = 0; i < 4; i++) {
            graphics.fill(x2 - 4 + i, y2 - 3 + i, x2 - 3 + i, y2 + 5 - i, colour);
        }
    }

    private void draw(GuiGraphics graphics, SkillBox box, Skills.State state, SkillPage shown) {
        int x = x(box);
        int y = y(box);
        boolean done = state.isDone(box);
        boolean learned = state.isLearned(box);
        boolean learning = state.isLearning(box);
        boolean waiting = !learned && state.isOpen(box) && !state.hasNeeds(box);
        int edge = done ? GREEN : learning || state.canLearn(box) ? GOLD : learned ? RED : waiting ? box.needs().colour() : 0xFFAA9264;
        int fill = done ? 0xFFD3D69A : learning ? 0xFFF6E3A0 : learned || state.canLearn(box) ? 0xFFF5E8C4 : waiting ? 0xFFDCD3C0 : 0xFFD2BC8C;
        graphics.fill(x - 1, y - 1, x + BOX_WIDTH + 1, y + BOX_HEIGHT + 1, edge);
        graphics.fill(x, y, x + BOX_WIDTH, y + BOX_HEIGHT, fill);
        if (learning) {
            int full = Math.round(BOX_WIDTH * (1 - state.ticksLeft(box) / (float) Skills.ticks(box)));
            graphics.fill(x, y + BOX_HEIGHT - 2, x + full, y + BOX_HEIGHT, GOLD);
        }
        boolean reachable = learned || state.isOpen(box);
        graphics.drawString(font, font.plainSubstrByWidth(box.title(), BOX_WIDTH - 8), x + 4, y + 3, reachable ? INK : FAINT, false);
        List<Thing> things = box.things();
        // The key always has a place, also when there are more things than room.
        List<Thing> icons = new ArrayList<>(things.subList(0, Math.min(things.size(), ICONS)));
        for (int i = 0; i < icons.size(); i++) {
            int ix = x + 4 + i * 21;
            Thing thing = icons.get(i);
            boolean key = box.isKey(new ItemStack(thing.icon()));
            graphics.fill(ix, y + 12, ix + 19, y + 31, key ? GOLD : 0x60705030);
            graphics.fill(ix + 1, y + 13, ix + 18, y + 30, reachable ? 0xFFEADCB4 : 0xFFC8B384);
            graphics.renderItem(new ItemStack(thing.icon()), ix + 1, y + 13);
        }
        if (!reachable) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(x, y + 12, x + BOX_WIDTH, y + 31, 0x60D2BC8C);
            graphics.pose().popPose();
        }
        Component status = status(box, state);
        graphics.drawString(font, font.plainSubstrByWidth(status.getString(), BOX_WIDTH - 8), x + 4, y + 32, done ? GREEN : learning ? 0xFF8A5A08 : learned ? RED : waiting ? box.needs().colour() : reachable ? 0xFF8A5A08 : FAINT, false);
    }

    private Component status(SkillBox box, Skills.State state) {
        if (state.isDone(box)) {
            return Component.translatable("skill.rhylib.done");
        }
        if (state.isLearned(box)) {
            return Component.translatable(box.gotten() && box.rank() > 0 ? "skill.rhylib.get" : "skill.rhylib.make", keyName(box));
        }
        if (state.isLearning(box)) {
            return Component.translatable("skill.rhylib.learning", time(state, box));
        }
        if (!state.isOpen(box)) {
            return box.needs() != null && !state.hasNeeds(box) ? needs(box) : Component.translatable("skill.rhylib.locked");
        }
        return state.hasNeeds(box) ? Component.translatable("skill.rhylib.learn", time(state, box)) : needs(box);
    }

    private static Component needs(SkillBox box) {
        return Component.translatable("skill.rhylib.needs", name(box.needs().thing()));
    }

    private static Component keyName(SkillBox box) {
        return name(box.key().getFirst());
    }

    private static Component name(Thing thing) {
        return new ItemStack(thing.icon()).getHoverName();
    }

    private static String time(Skills.State state, SkillBox box) {
        int minutes = Math.max(Math.round(state.ticksLeft(box) / state.speed() / 1200), 1);
        return minutes + " min";
    }

    private void tooltip(GuiGraphics graphics, SkillBox box, Skills.State state, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        int icon = (mouseX - x(box) - 4) / 21;
        if (mouseY >= y(box) + 12 && mouseY < y(box) + 31 && mouseX >= x(box) + 4 && icon < Math.min(box.things().size(), ICONS)) {
            Thing thing = box.things().get(icon);
            add(lines, name(thing), 0xFFFFFF);
            if (thing.group() != null) {
                add(lines, Component.translatable("skill.rhylib.any_wood"), 0xAAAAAA);
            }
            if (box.isKey(new ItemStack(thing.icon()))) {
                add(lines, Component.translatable("skill.rhylib.key"), 0xFFD860);
            }
        } else {
            add(lines, Component.literal(box.title()), 0xFFFFFF);
            if (!box.text().isEmpty()) {
                add(lines, Component.literal(box.text()), 0xAAAAAA);
            }
            add(lines, Component.literal(String.join(", ", box.things().stream().limit(MOST_NAMES).map(thing -> name(thing).getString()).toList())), 0xAAAAAA);
            if (box.things().size() > MOST_NAMES) {
                add(lines, Component.translatable("skill.rhylib.more", box.things().size() - MOST_NAMES), 0xAAAAAA);
            }
            if (!state.isLearned(box) && box.needs() != null && !state.hasNeeds(box)) {
                add(lines, Component.translatable("skill.rhylib.needs_from", name(box.needs().thing()), box.needs().from()), 0xFF9A70);
            }
            if (!state.isLearned(box) && !state.isOpen(box)) {
                for (SkillBox before : Skills.before(box)) {
                    if (!state.isDone(before)) {
                        add(lines, Component.translatable("skill.rhylib.first", before.title()), 0xFF9A70);
                    }
                }
            }
            if (!state.isDone(box)) {
                add(lines, Component.translatable("skill.rhylib.key_is", keyName(box)), 0xFFD860);
            }
            if (state.isLearning(box)) {
                add(lines, Component.translatable("skill.rhylib.click_pause"), 0x80D0FF);
            } else if (state.canLearn(box)) {
                add(lines, Component.translatable("skill.rhylib.click_learn"), 0x80D0FF);
            }
        }
        graphics.renderTooltip(font, lines, mouseX, mouseY);
    }

    private void add(List<FormattedCharSequence> lines, Component text, int colour) {
        lines.addAll(font.split(text.copy().withColor(colour), 190));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        pressed = at(mouseX, mouseY);
        moved = 0;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        scrollX -= (float) dragX;
        scrollY -= (float) dragY;
        moved += Math.abs(dragX) + Math.abs(dragY);
        clampScroll();
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        SkillBox box = at(mouseX, mouseY);
        if (box != null && box == pressed && moved < 4 && Skills.received().canLearn(box)) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1));
            Skills.askToLearn(box);
        }
        pressed = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double sideways, double scroll) {
        // The tree is wider than it's high, so the wheel goes sideways.
        if (hasShiftDown()) {
            scrollY -= (float) scroll * 30;
        } else {
            scrollX -= (float) (scroll + sideways) * 60;
        }
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (SkillClient.OPEN.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
