package com.rhyslos.survival.crafting;

import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;

/** Works like a crafting table, but it can make everything of wood too. */
public class WoodworkingMenu extends CraftingMenu {
    private final ContainerLevelAccess bench;

    public WoodworkingMenu(int id, Inventory inventory, ContainerLevelAccess bench) {
        super(id, inventory, bench);
        this.bench = bench;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(bench, player, ModBlocks.WOODWORKING_BENCH.get());
    }
}
