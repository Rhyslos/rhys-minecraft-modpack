package com.rhyslos.rhylib.shared;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * Armour in pieces that can be mixed and have different shapes. The Combat mod knows about that, and the Blacksmithing mod
 * has the anvil and the armour stand where it happens. Without the Combat mod there's nothing here, and armour is simple.
 */
public final class ArmourPieces {
    public interface Maker {
        /** Which armour this is a piece of, or null when it isn't a piece. */
        ArmorItem.Type slot(ItemStack piece);

        /** Which piece it is, like "breastplate". There's only room for one of each. */
        String name(ItemStack piece);

        /** What could still be added. */
        List<Component> missing(List<ItemStack> pieces);

        /** Finished armour, or nothing when the most important piece isn't there. */
        ItemStack join(List<ItemStack> pieces);

        /** From 0 to 1, how much of finished armour is made of this metal. */
        float share(ItemStack armour, String metal);

        /** The names of the shapes this player can make a piece in. Empty when there's nothing to choose. */
        List<Component> shapes(Player player, ItemStack piece);

        /** Gives a piece one of those shapes. */
        void shape(Player player, ItemStack piece, int shape);
    }

    /** How much less explosions hurt in a full set of black steel. The Blacksmithing mod sets this from its settings. */
    public static Supplier<Double> blackSteelBonus = () -> 0.0;

    private static Maker maker;

    private ArmourPieces() {
    }

    /** How much each armour counts for, when something depends on how well you're covered. */
    public static float partOfBody(ArmorItem.Type type) {
        return switch (type) {
            case CHESTPLATE -> 0.4F;
            case LEGGINGS -> 0.3F;
            case HELMET, BOOTS -> 0.15F;
            default -> 0;
        };
    }

    public static void setMaker(Maker maker) {
        ArmourPieces.maker = maker;
    }

    /** Null without the Combat mod. */
    public static Maker maker() {
        return maker;
    }
}
