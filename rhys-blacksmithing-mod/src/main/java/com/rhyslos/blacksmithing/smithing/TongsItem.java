package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.registry.ModComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Holds hot metal. One hand for these and the other for the hammer. */
public class TongsItem extends Item {
    public TongsItem(Properties properties) {
        super(properties);
    }

    public static boolean isHeldBy(Player player) {
        return player.isHolding(stack -> stack.getItem() instanceof TongsItem);
    }

    /** Shows a glowing piece in the tongs when there's something hot to carry. */
    public static void update(Player player) {
        boolean hot = player.getInventory().contains(Hot::isHot);
        for (ItemStack stack : player.getHandSlots()) {
            if (stack.getItem() instanceof TongsItem && stack.has(ModComponents.CARRYING) != hot) {
                stack.set(ModComponents.CARRYING, hot ? true : null);
            }
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !after.is(before.getItem());
    }
}
