package com.rhyslos.villagers.trade;

import com.rhyslos.villagers.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Counting, taking and giving things from a player's pockets. */
public final class Coins {
    private Coins() {
    }

    public static int count(Player player) {
        return count(player, ModItems.GOLD_COIN.get());
    }

    public static int count(Player player, Item item) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            // A worn-out sword isn't worth the same as a new one.
            if (inventory.getItem(i).is(item) && !inventory.getItem(i).isDamaged()) {
                count += inventory.getItem(i).getCount();
            }
        }
        return count;
    }

    /** Takes all of it or nothing. */
    public static boolean take(Player player, Item item, int amount) {
        if (count(player, item) < amount) {
            return false;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item) && !stack.isDamaged()) {
                int taken = Math.min(amount, stack.getCount());
                stack.shrink(taken);
                amount -= taken;
            }
        }
        inventory.setChanged();
        return true;
    }

    public static boolean pay(Player player, int coins) {
        return take(player, ModItems.GOLD_COIN.get(), coins);
    }

    public static void give(Player player, int coins) {
        give(player, ModItems.GOLD_COIN.get(), coins);
    }

    public static void give(Player player, Item item, int amount) {
        while (amount > 0) {
            ItemStack stack = new ItemStack(item, Math.min(amount, item.getDefaultMaxStackSize()));
            amount -= stack.getCount();
            player.getInventory().placeItemBackInInventory(stack);
        }
    }
}
