package com.rhyslos.rhylib.shared;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;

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

        /** The names of the shapes this player can make a piece in. Empty when there's nothing to choose. */
        List<Component> shapes(Player player, ItemStack piece);

        /** Gives a piece one of those shapes. */
        void shape(Player player, ItemStack piece, int shape);
    }

    private static Maker maker;

    private ArmourPieces() {
    }

    public static void setMaker(Maker maker) {
        ArmourPieces.maker = maker;
    }

    /** Null without the Combat mod. */
    public static Maker maker() {
        return maker;
    }
}
