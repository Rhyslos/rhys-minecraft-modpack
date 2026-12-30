package com.rhyslos.blacksmithing.smelting;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.registry.ModMenus;
import com.rhyslos.rhylib.network.PlayerActions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SmelterMenu extends AbstractContainerMenu {
    public static final int DATA = 5;
    public static final ResourceLocation NEXT_SHAPE = Blacksmithing.id("next_shape");

    private final Container smelter;
    private final ContainerData data;

    public SmelterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SmelterBlockEntity.SIZE), new SimpleContainerData(DATA));
    }

    public SmelterMenu(int id, Inventory inventory, Container smelter, ContainerData data) {
        super(ModMenus.SMELTER.get(), id);
        this.smelter = smelter;
        this.data = data;
        for (int i = 0; i < SmelterBlockEntity.INPUTS; i++) {
            addSlot(new Slot(smelter, i, 26 + i % 2 * 18, 18 + i / 2 * 18));
        }
        addSlot(new Slot(smelter, SmelterBlockEntity.FUEL, 35, 60) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return smelter.canPlaceItem(SmelterBlockEntity.FUEL, stack) && stack.is(ItemTags.COALS);
            }
        });
        addSlot(new Slot(smelter, SmelterBlockEntity.MOULD, 80, 60) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SmelterBlockEntity.isMould(stack);
            }

            @Override
            public boolean isActive() {
                return kind() == SmelterBlock.Kind.FOUNDRY;
            }
        });
        addSlot(new Slot(smelter, SmelterBlockEntity.OUTPUT, 125, 27) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 98 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 156));
        }
        addDataSlots(data);
    }

    public static void init() {
        PlayerActions.handle(NEXT_SHAPE, (player, nothing) -> {
            if (player.containerMenu instanceof SmelterMenu menu && menu.smelter instanceof SmelterBlockEntity smelter && menu.stillValid(player)) {
                smelter.nextShape();
            }
        });
    }

    public int progress() {
        return data.get(0);
    }

    public int burning() {
        return data.get(1);
    }

    public SmelterBlockEntity.Status status() {
        return SmelterBlockEntity.Status.values()[Math.clamp(data.get(2), 0, SmelterBlockEntity.Status.values().length - 1)];
    }

    public Shape shape() {
        return Shape.values()[Math.clamp(data.get(3), 0, Shape.values().length - 1)];
    }

    public SmelterBlock.Kind kind() {
        return SmelterBlock.Kind.values()[Math.clamp(data.get(4), 0, 2)];
    }

    /** Whether the button that picks a part should show. */
    public boolean picksShape() {
        return kind() == SmelterBlock.Kind.FOUNDRY && smelter.getItem(SmelterBlockEntity.MOULD).is(ModItems.TOOL_MOULD);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SmelterBlockEntity.SIZE ? moveItemStackTo(stack, SmelterBlockEntity.SIZE, slots.size(), true)
                : kind() == SmelterBlock.Kind.FOUNDRY && moveItemStackTo(stack, SmelterBlockEntity.MOULD, SmelterBlockEntity.MOULD + 1, false)
                || moveItemStackTo(stack, SmelterBlockEntity.FUEL, SmelterBlockEntity.FUEL + 1, false)
                || moveItemStackTo(stack, 0, SmelterBlockEntity.INPUTS, false);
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
        return smelter.stillValid(player);
    }
}
