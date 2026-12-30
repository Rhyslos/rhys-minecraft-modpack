package com.rhyslos.villagers.client;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.dialogue.DialoguePayload;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.people.RhyVillager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** The villager on the left, what they say, and the answers below. */
public class DialogueScreen extends Screen {
    private static final ResourceLocation BACKGROUND = Villagers.id("textures/gui/dialogue_screen.png");
    private static final int PORTRAIT = 62;
    private static final int PADDING = 8;

    private DialoguePayload talk;
    private int shown;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private List<FormattedCharSequence> lines = List.of();
    private final List<List<FormattedCharSequence>> answers = new ArrayList<>();
    private final List<int[]> places = new ArrayList<>();

    public DialogueScreen(DialoguePayload talk) {
        super(Component.translatable("screen.rhys_villagers.dialogue"));
        this.talk = talk;
    }

    public void show(DialoguePayload talk) {
        this.talk = talk;
        this.shown = 0;
        layOut();
    }

    @Override
    protected void init() {
        layOut();
    }

    private void layOut() {
        panelWidth = Math.min(width - 16, 256);
        int inner = panelWidth - PORTRAIT - PADDING * 2;
        lines = font.split(Component.literal(talk.text()), inner);
        int textHeight = Math.max(PADDING + 26 + lines.size() * 10 + 4, 92);
        answers.clear();
        places.clear();
        int y = textHeight;
        for (int i = 0; i < talk.replies().size(); i++) {
            List<FormattedCharSequence> answer = font.split(Component.literal(i + 1 + ". " + talk.replies().get(i)), panelWidth - PADDING * 2 - 8);
            int height = answer.size() * 9 + 4;
            answers.add(answer);
            places.add(new int[]{y, height});
            y += height + 2;
        }
        panelHeight = Math.min(y + PADDING - 2, 256);
        left = (width - panelWidth) / 2;
        top = Math.max(height - panelHeight - 24, 4);
        places.forEach(place -> place[0] += top);
    }

    @Override
    public void tick() {
        shown += 3;
    }

    private int answerAt(double mouseX, double mouseY) {
        for (int i = 0; i < places.size(); i++) {
            int[] place = places.get(i);
            if (mouseX >= left + PADDING && mouseX < left + panelWidth - PADDING && mouseY >= place[0] && mouseY < place[0] + place[1]) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (minecraft == null || minecraft.level == null || !(minecraft.level.getEntity(talk.villager()) instanceof RhyVillager villager)) {
            return;
        }
        // The portrait
        graphics.fill(left + PADDING, top + PADDING, left + PORTRAIT, top + 86, 0x405A3E26);
        graphics.renderOutline(left + PADDING, top + PADDING, PORTRAIT - PADDING, 78, Parchment.FAINT);
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left + PADDING + 1, top + PADDING + 1, left + PORTRAIT - 1, top + 85, villager.isBaby() ? 45 : 32, 0.0625F, mouseX, mouseY, villager);

        int x = left + PORTRAIT + PADDING;
        String[] about = talk.about().split("\\.");
        graphics.drawString(font, villager.getName(), x, top + PADDING, Parchment.INK, false);
        String feeling = about[about.length - 1];
        Component job = villager.isBaby() ? Component.translatable("job.rhys_villagers.child") : Component.translatable("screen.rhys_villagers.job", Component.translatable("job.rhys_villagers." + villager.job().id()));
        graphics.drawString(font, job, x, top + PADDING + 10, Parchment.FAINT, false);
        if (!villager.isBaby() && about[1].length() > 0 && !about[1].equals("none")) {
            graphics.blit(Villagers.id("textures/gui/sprites/tier_" + villager.tier() + ".png"), x + font.width(job) + 4, top + PADDING + 6, 0, 0, 16, 16, 16, 16);
        }
        Component mood = Component.translatable("screen.rhys_villagers.feeling." + feeling);
        graphics.drawString(font, mood, left + panelWidth - PADDING - font.width(mood), top + PADDING, feeling.equals("liked") || feeling.equals("loved") ? Parchment.GOOD : feeling.equals("neutral") ? Parchment.FAINT : Parchment.BAD, false);

        // Words appear as they're spoken.
        int[] budget = {shown + 1};
        int y = top + PADDING + 26;
        for (FormattedCharSequence line : lines) {
            FormattedCharSequence part = sink -> line.accept((index, style, code) -> budget[0]-- > 0 && sink.accept(index, style, code));
            graphics.drawString(font, part, x, y, Parchment.INK, false);
            y += 10;
        }

        int hovered = answerAt(mouseX, mouseY);
        for (int i = 0; i < answers.size(); i++) {
            int[] place = places.get(i);
            Parchment.row(graphics, left + PADDING, place[0], panelWidth - PADDING * 2, place[1], hovered == i);
            int lineY = place[0] + 3;
            for (FormattedCharSequence line : answers.get(i)) {
                graphics.drawString(font, line, left + PADDING + 4, lineY, Parchment.INK, false);
                lineY += 9;
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The world stays visible while you talk.
        Parchment.draw(graphics, BACKGROUND, left, top, panelWidth, panelHeight);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int answer = answerAt(mouseX, mouseY);
        if (button == 0 && answer >= 0) {
            answer(answer);
            return true;
        }
        shown = 10000;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key >= '1' && key <= '9' && key - '1' < answers.size()) {
            answer(key - '1');
            return true;
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    public void answer(int answer) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        PlayerActions.send(Talk.REPLY, talk.step() << 4 | answer);
    }

    public List<String> answers() {
        return talk.replies();
    }

    @Override
    public void onClose() {
        PlayerActions.send(Talk.LEAVE, 0);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
