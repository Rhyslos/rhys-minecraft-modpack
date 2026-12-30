package com.rhyslos.farming.cooking;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.rhylib.network.PlayerActions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

public class OvenMenu extends AbstractContainerMenu {
    public static final int DATA = 3;
    public static final ResourceLocation COOK = Farming.id("cook");

    private final Container oven;
    private final ContainerData data;

    public OvenMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(OvenBlockEntity.SIZE), new SimpleContainerData(DATA));
    }

    public OvenMenu(int id, Inventory inventory, Container oven, ContainerData data) {
        super(ModRecipes.OVEN_MENU.get(), id);
        this.oven = oven;
        this.data = data;
        for (int i = 0; i < OvenBlockEntity.INGREDIENTS; i++) {
            addSlot(new Slot(oven, i, 17 + i * 18, 20));
        }
        addSlot(new Slot(oven, OvenBlockEntity.BASE, 17, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return OvenBlockEntity.isBase(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(oven, OvenBlockEntity.FUEL, 17, 68) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getBurnTime(RecipeType.SMELTING) > 0;
            }
        });
        addSlot(new Slot(oven, OvenBlockEntity.OUTPUT, 142, 20) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 104 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 162));
        }
        addDataSlots(data);
    }

    public static void init() {
        PlayerActions.handle(COOK, (player, nothing) -> {
            if (player.containerMenu instanceof OvenMenu menu && menu.oven instanceof OvenBlockEntity oven && menu.stillValid(player)) {
                oven.cook(player);
            }
        });
    }

    public int progress() {
        return data.get(0);
    }

    public int burning() {
        return data.get(1);
    }

    public boolean isCooking() {
        return data.get(2) == 1;
    }

    public boolean hasFuel() {
        return burning() > 0 || !oven.getItem(OvenBlockEntity.FUEL).isEmpty();
    }

    public boolean hasIngredients() {
        for (int i = 0; i < OvenBlockEntity.INGREDIENTS; i++) {
            if (!oven.getItem(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        // Logs and coal go to the fire, everything else in the oven.
        boolean moved = index < OvenBlockEntity.SIZE ? moveItemStackTo(stack, OvenBlockEntity.SIZE, slots.size(), true)
                : moveItemStackTo(stack, OvenBlockEntity.BASE, OvenBlockEntity.FUEL + 1, false) || moveItemStackTo(stack, 0, OvenBlockEntity.INGREDIENTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return oven.stillValid(player);
    }
}
