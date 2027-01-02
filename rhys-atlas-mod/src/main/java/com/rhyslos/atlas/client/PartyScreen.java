package com.rhyslos.atlas.client;

import com.rhyslos.atlas.Atlas;
import com.rhyslos.atlas.AtlasConfig;
import com.rhyslos.atlas.party.PartyMessages;
import com.rhyslos.atlas.party.PartyMessages.Someone;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Your party on the left, and everyone else on the right. A click on a name invites them. */
public class PartyScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 190;
    private static final int COLUMN = 134;
    private static final int ROW = 22;
    private static final int ROWS = 6;
    private static final int INK = 0xFF3A2416;
    private static final int FAINT = 0xFF8A6C48;
    private static final int RED = 0xFF8A2418;
    private static final Style LETTERS = Style.EMPTY.withFont(Atlas.id("old"));
    private static final Style CAPITALS = Style.EMPTY.withFont(Atlas.id("old_capitals"));

    /** A word that can be clicked. */
    private record Spot(int x, int y, int width, int height, int what, UUID who) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private int left;
    private int top;
    private int partyScroll;
    private int otherScroll;
    /** Rebuilt every time it's drawn, so it always fits what's on the screen. */
    private final List<Spot> spots = new ArrayList<>();

    public PartyScreen() {
        super(Component.translatable("screen.rhys_atlas.party"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.fill(left - 3, top - 3, left + WIDTH + 3, top + HEIGHT + 3, 0xFF2A1A0E);
        graphics.fill(left - 2, top - 2, left + WIDTH + 2, top + HEIGHT + 2, 0xFF5A3A22);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFFDCC292);
        graphics.fillGradient(left, top + HEIGHT - 40, left + WIDTH, top + HEIGHT, 0x00A8824C, 0x50A8824C);
        graphics.renderOutline(left + 4, top + 4, WIDTH - 8, HEIGHT - 8, INK);
        graphics.renderOutline(left + 6, top + 6, WIDTH - 12, HEIGHT - 12, 0x803A2416);
        graphics.fill(left + WIDTH / 2, top + 14, left + WIDTH / 2 + 1, top + HEIGHT - 28, 0x603A2416);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        spots.clear();
        PartyMessages.Overview overview = PartyClient.overview();
        UUID me = minecraft.player.getUUID();
        boolean leader = !overview.party().isEmpty() && overview.party().getFirst().id().equals(me);

        int x = left + 12;
        graphics.drawString(font, Component.translatable("screen.rhys_atlas.your_party").withStyle(CAPITALS), x, top + 14, RED, false);
        // Invitations come first, since someone is waiting.
        int rows = overview.invitations().size() + overview.party().size();
        partyScroll = Mth.clamp(partyScroll, 0, Math.max(rows - ROWS, 0));
        for (int i = partyScroll; i < Math.min(rows, partyScroll + ROWS); i++) {
            int y = top + 28 + (i - partyScroll) * ROW;
            if (i < overview.invitations().size()) {
                Someone host = overview.invitations().get(i);
                graphics.fill(x - 2, y - 1, x + COLUMN, y + ROW - 3, 0x308A2418);
                PartyClient.head(graphics, host.id(), x + 1, y + 1, 16);
                write(graphics, Component.translatable("screen.rhys_atlas.wants_you", host.name()), x + 21, y, COLUMN - 22, INK);
                if (overview.party().isEmpty()) {
                    int next = button(graphics, "join", x + 21, y + 9, PartyMessages.ACCEPT, host.id(), mouseX, mouseY);
                    button(graphics, "decline", next + 10, y + 9, PartyMessages.DECLINE, host.id(), mouseX, mouseY);
                } else {
                    button(graphics, "decline", x + 21, y + 9, PartyMessages.DECLINE, host.id(), mouseX, mouseY);
                }
                continue;
            }
            int index = i - overview.invitations().size();
            Someone member = overview.party().get(index);
            boolean online = member.status() == 1;
            PartyClient.head(graphics, member.id(), x + 1, y + 1, 16);
            if (!online) {
                graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xA0DCC292);
            }
            write(graphics, Component.literal(member.name()), x + 21, y, COLUMN - 22, online ? INK : FAINT);
            int after = x + 21;
            if (index == 0 || !online) {
                Component note = Component.translatable(online ? "screen.rhys_atlas.leader" : "screen.rhys_atlas.offline").withStyle(LETTERS);
                graphics.drawString(font, note, after, y + 9, FAINT, false);
                after += font.width(note) + 10;
            }
            if (member.id().equals(me)) {
                button(graphics, "leave", after, y + 9, PartyMessages.LEAVE, me, mouseX, mouseY);
            } else if (leader) {
                button(graphics, "kick", after, y + 9, PartyMessages.REMOVE, member.id(), mouseX, mouseY);
            }
        }
        if (rows == 0) {
            graphics.drawWordWrap(font, Component.translatable("screen.rhys_atlas.no_party").withStyle(LETTERS), x, top + 32, COLUMN - 6, FAINT);
        }
        scrollbar(graphics, left + WIDTH / 2 - 5, partyScroll, rows);

        x = left + WIDTH / 2 + 12;
        graphics.drawString(font, Component.translatable("screen.rhys_atlas.players").withStyle(CAPITALS), x, top + 14, RED, false);
        List<Someone> others = overview.others();
        otherScroll = Mth.clamp(otherScroll, 0, Math.max(others.size() - ROWS, 0));
        for (int i = otherScroll; i < Math.min(others.size(), otherScroll + ROWS); i++) {
            Someone other = others.get(i);
            int y = top + 28 + (i - otherScroll) * ROW;
            Spot spot = new Spot(x - 2, y - 1, COLUMN - 4, ROW - 2, PartyMessages.INVITE, other.id());
            boolean free = other.status() == PartyMessages.FREE;
            if (free) {
                spots.add(spot);
                if (spot.contains(mouseX, mouseY)) {
                    graphics.fill(spot.x, spot.y, spot.x + spot.width, spot.y + spot.height, 0x303A2416);
                }
            }
            PartyClient.head(graphics, other.id(), x + 1, y + 1, 16);
            write(graphics, Component.literal(other.name()), x + 21, y, COLUMN - 28, other.status() == PartyMessages.TAKEN ? FAINT : INK);
            String status = free ? "free" : other.status() == PartyMessages.INVITED ? "invited" : "taken";
            graphics.drawString(font, Component.translatable("screen.rhys_atlas." + status).withStyle(LETTERS), x + 21, y + 9, free ? RED : FAINT, false);
        }
        if (others.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("screen.rhys_atlas.nobody").withStyle(LETTERS), x, top + 32, COLUMN - 8, FAINT);
        }
        scrollbar(graphics, left + WIDTH - 12, otherScroll, others.size());

        sharing(graphics, overview, leader, mouseX, mouseY);
    }

    /** The leader can turn sharing on and off, and the others see what was chosen. */
    private void sharing(GuiGraphics graphics, PartyMessages.Overview overview, boolean leader, int mouseX, int mouseY) {
        boolean possible = AtlasConfig.PARTIES_SHARE.get();
        boolean choice = possible && !overview.party().isEmpty();
        Component text = Component.translatable(!possible ? "screen.rhys_atlas.sharing_off" : choice ? "screen.rhys_atlas.sharing" : "screen.rhys_atlas.sharing_later").withStyle(LETTERS);
        int box = choice ? 14 : 0;
        int x = left + (WIDTH - font.width(text) - box) / 2;
        int y = top + HEIGHT - 20;
        if (!choice) {
            graphics.drawString(font, text, x, y, FAINT, false);
            return;
        }
        Spot spot = new Spot(x - 3, y - 3, font.width(text) + box + 6, 14, overview.shares() ? PartyMessages.STOP_SHARING : PartyMessages.SHARE, minecraft.player.getUUID());
        boolean hovered = spot.contains(mouseX, mouseY);
        if (leader) {
            spots.add(spot);
        }
        int color = !leader ? FAINT : hovered ? RED : INK;
        graphics.renderOutline(x, y - 1, 9, 9, color);
        if (overview.shares()) {
            graphics.fill(x + 2, y + 1, x + 7, y + 6, leader ? RED : FAINT);
        }
        graphics.drawString(font, text, x + box, y, color, false);
        if (hovered) {
            List<Component> about = new ArrayList<>(List.of(Component.translatable("screen.rhys_atlas.sharing_about")));
            if (!leader) {
                about.add(Component.translatable("screen.rhys_atlas.sharing_leader").withStyle(ChatFormatting.GRAY));
            }
            graphics.renderComponentTooltip(font, about, mouseX, mouseY);
        }
    }

    private void write(GuiGraphics graphics, Component text, int x, int y, int most, int color) {
        graphics.drawString(font, Component.literal(font.plainSubstrByWidth(text.getString(), most)).withStyle(LETTERS), x, y, color, false);
    }

    /** Returns where it ends. */
    private int button(GuiGraphics graphics, String name, int x, int y, int what, UUID who, int mouseX, int mouseY) {
        Component text = Component.translatable("screen.rhys_atlas." + name).withStyle(LETTERS);
        Spot spot = new Spot(x - 2, y - 1, font.width(text) + 4, 11, what, who);
        spots.add(spot);
        boolean hovered = spot.contains(mouseX, mouseY);
        graphics.drawString(font, text, x, y, hovered ? INK : RED, false);
        graphics.fill(x, y + 9, x + font.width(text), y + 10, hovered ? INK : 0x808A2418);
        return x + font.width(text);
    }

    private void scrollbar(GuiGraphics graphics, int x, int scroll, int rows) {
        if (rows > ROWS) {
            int height = ROWS * ROW;
            int thumb = height * ROWS / rows;
            graphics.fill(x, top + 28, x + 2, top + 28 + height, 0x303A2416);
            int y = top + 28 + (height - thumb) * scroll / (rows - ROWS);
            graphics.fill(x, y, x + 2, y + thumb, INK);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Spot spot : spots) {
            if (button == 0 && spot.contains(mouseX, mouseY)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                PacketDistributor.sendToServer(new PartyMessages.Act(spot.what, spot.who));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < left + WIDTH / 2.0) {
            partyScroll -= (int) Math.signum(scrollY);
        } else {
            otherScroll -= (int) Math.signum(scrollY);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (PartyClient.OPEN.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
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
