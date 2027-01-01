package com.rhyslos.combat.client;

import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.armour.Numbers;
import com.rhyslos.combat.armour.Part;
import com.rhyslos.combat.armour.Piece;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Shows what each piece on the armour stand you look at is good for, and what the one in your hand would add. */
final class StandNumbers {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Arrows and magic always have the same number, so they share one. */
    private static final List<List<ItemStack>> ICONS = List.of(List.of(new ItemStack(Items.IRON_CHESTPLATE)), List.of(new ItemStack(Items.IRON_SWORD)), List.of(new ItemStack(Items.SPLASH_POTION), new ItemStack(Items.ARROW)), List.of(new ItemStack(Items.TNT)), List.of(new ItemStack(Items.FEATHER)));
    private static final int COLUMN = 29;
    private static final int LINE = 11;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREY = 0xFF7C7C84;
    private static final int GREEN = 0xFF8EE07A;
    private static final int RED = 0xFFE88070;

    private StandNumbers() {
    }

    static void draw(GuiGraphics graphics, DeltaTracker time) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.screen != null || minecraft.player == null || !(minecraft.crosshairPickEntity instanceof ArmorStand stand)) {
            return;
        }
        List<Part> parts = new ArrayList<>();
        for (EquipmentSlot slot : SLOTS) {
            parts.addAll(WornArmour.parts(stand.getItemBySlot(slot)));
        }
        // It only fits when there's nothing like it, and nothing finished in its place.
        Part held = heldPart(minecraft.player.getMainHandItem());
        if (held != null && (parts.stream().anyMatch(part -> part.piece() == held.piece()) || !Armour.parts(stand.getItemBySlot(held.piece().armour.getSlot())).isEmpty())) {
            draw(graphics, minecraft.font, parts, null);
        } else if (held != null || !parts.isEmpty()) {
            draw(graphics, minecraft.font, parts, held);
        }
    }

    private static Part heldPart(ItemStack held) {
        Part piece = Armour.piece(held);
        List<Part> ready = piece == null ? Armour.parts(held) : List.of(piece);
        // Hoods, coifs and boots are ready to wear, and are one piece too.
        return ready.size() == 1 ? ready.getFirst() : null;
    }

    private static void draw(GuiGraphics graphics, Font font, List<Part> parts, Part held) {
        Component total = Component.translatable("stand.rhys_combat.total");
        Component inHand = held == null ? total : Component.translatable("stand.rhys_combat.in_hand", name(held));
        int names = Math.max(font.width(total), font.width(inHand));
        for (Part part : parts) {
            names = Math.max(names, font.width(name(part)) + 10);
        }
        int width = names + 8 + ICONS.size() * COLUMN + 4;
        int height = 24 + (parts.size() + (held == null ? 1 : 2)) * LINE + 8;
        int left = 6;
        int top = Math.max((graphics.guiHeight() - 60 - height) / 2, 4);
        graphics.fill(left, top, left + width, top + height, 0xC8101014);
        graphics.renderOutline(left, top, width, height, 0xFF5A4A34);
        for (int i = 0; i < ICONS.size(); i++) {
            for (int j = 0; j < ICONS.get(i).size(); j++) {
                graphics.renderItem(ICONS.get(i).get(j), left + names + 8 + i * COLUMN + COLUMN - 17 - j * 12, top + 4);
            }
        }
        int y = top + 24;
        Numbers sum = Numbers.NONE;
        for (Part part : parts) {
            // The colour of its metal.
            graphics.fill(left + 6, y, left + 12, y + 6, part.metal().colour);
            graphics.drawString(font, name(part), left + 16, y, 0xFFD8D4CC);
            line(graphics, font, Numbers.of(part), left + names + 8, y, false);
            sum = sum.plus(Numbers.of(part));
            y += LINE;
        }
        graphics.fill(left + 6, y, left + width - 6, y + 1, 0xFF5A4A34);
        y += 4;
        graphics.drawString(font, total, left + 6, y, 0xFFF0C860);
        line(graphics, font, sum, left + names + 8, y, false);
        if (held != null) {
            y += LINE;
            graphics.drawString(font, inHand, left + 6, y, GREEN);
            line(graphics, font, Numbers.of(held), left + names + 8, y, true);
        }
    }

    private static Component name(Part part) {
        return part.piece() == Piece.VISOR ? Component.translatable("shape.rhys_combat.visor.visor") : Part.shapeName(part.piece(), part.shape());
    }

    private static void line(GuiGraphics graphics, Font font, Numbers numbers, int left, int y, boolean added) {
        double[] values = {numbers.armour(), numbers.closeCombat() * 100, numbers.arrowsAndMagic() * 100, numbers.explosions() * 100, numbers.speed() * 100};
        for (int i = 0; i < values.length; i++) {
            // One decimal, but only when it's needed.
            double value = Math.round(values[i] * 10) / 10.0;
            String number = value == Math.rint(value) ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", value);
            String text = value == 0 ? "-" : (added && value > 0 || i == 4 && value > 0 ? "+" : "") + number + (i == 0 ? "" : "%");
            graphics.drawString(font, text, left + (i + 1) * COLUMN - 2 - font.width(text), y, value == 0 ? GREY : value < 0 ? RED : added ? GREEN : WHITE);
        }
    }
}
