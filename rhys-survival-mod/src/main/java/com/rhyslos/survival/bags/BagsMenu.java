package com.rhyslos.survival.bags;

import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import com.mojang.datafixers.util.Pair;
import com.rhyslos.survival.registry.ModMenus;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Your inventory on the left, and the backpack above the pouch on the right, each in its own grid. */
public class BagsMenu extends AbstractContainerMenu {
    /** Where the right side starts. */
    public static final int RIGHT = 180;
    public static final int POUCH_TOP = 100;
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final ResourceLocation[] ARMOUR_ICONS = {InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS};

    private static final int FIRST_ARMOUR = 0;
    private static final int OFFHAND = 4;
    private static final int FIRST_INVENTORY = 5;
    private static final int FIRST_WORN = FIRST_INVENTORY + 36;
    private static final int FIRST_IN_BACKPACK = FIRST_WORN + 2;
    private static final int FIRST_IN_POUCH = FIRST_IN_BACKPACK + 36;
    private static final int END = FIRST_IN_POUCH + 18;

    private final Container worn;

    /** For the player's own game, which gets the contents from the server. */
    public BagsMenu(int id, Inventory inventory) {
        this(id, inventory, new Bags(ItemStack.EMPTY, ItemStack.EMPTY));
    }

    public BagsMenu(int id, Inventory inventory, Bags bags) {
        super(ModMenus.BAGS.get(), id);
        BagContents backpack = new BagContents(Bags.Kind.BACKPACK);
        BagContents pouch = new BagContents(Bags.Kind.POUCH);
        backpack.load(bags.get(Bags.Kind.BACKPACK));
        pouch.load(bags.get(Bags.Kind.POUCH));
        SimpleContainer wornBags = new SimpleContainer(bags.get(Bags.Kind.BACKPACK), bags.get(Bags.Kind.POUCH)) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                // Putting on another bag shows what's in that one.
                bags.set(Bags.Kind.BACKPACK, getItem(0));
                bags.set(Bags.Kind.POUCH, getItem(1));
                backpack.load(getItem(0));
                pouch.load(getItem(1));
                if (inventory.player instanceof ServerPlayer player) {
                    Bags.changed(player);
                }
            }
        };
        worn = wornBags;

        Player player = inventory.player;
        for (int i = 0; i < 4; i++) {
            addSlot(new ArmourSlot(inventory, 39 - i, 8, 8 + i * 18, player, ARMOUR[i], ARMOUR_ICONS[i]));
        }
        addSlot(new Slot(inventory, 40, 77, 62) {
            @Override
            public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                return Pair.of(InventoryMenu.BLOCK_ATLAS, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + (row + 1) * 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addSlot(new WornSlot(worn, 0, 98, 18, Bags.Kind.BACKPACK));
        addSlot(new WornSlot(worn, 1, 98, 44, Bags.Kind.POUCH));
        addBag(backpack, 18, 0);
        addBag(pouch, POUCH_TOP + 18, 1);
    }

    private void addBag(BagContents contents, int top, int wornSlot) {
        for (int i = 0; i < contents.getContainerSize(); i++) {
            addSlot(new Slot(contents, i, RIGHT + 8 + i % 9 * 18, top + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isActive() && stack.getItem().canFitInsideContainerItems();
                }

                @Override
                public boolean isActive() {
                    return !worn.getItem(wornSlot).isEmpty();
                }
            });
        }
    }

    public boolean wears(Bags.Kind kind) {
        return !worn.getItem(kind.ordinal()).isEmpty();
    }

    /** What's in a bag. Every change is saved in the bag itself. */
    private static class BagContents extends SimpleContainer {
        private ItemStack bag = ItemStack.EMPTY;
        private boolean loading;

        BagContents(Bags.Kind kind) {
            super(kind.rows * 9);
        }

        void load(ItemStack newBag) {
            if (newBag == bag) {
                return;
            }
            loading = true;
            bag = newBag;
            NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
            for (int i = 0; i < items.size(); i++) {
                setItem(i, items.get(i));
            }
            loading = false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!loading && !bag.isEmpty()) {
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
            }
        }
    }

    private static class WornSlot extends Slot {
        private final Bags.Kind kind;

        WornSlot(Container container, int index, int x, int y, Bags.Kind kind) {
            super(container, index, x, y);
            this.kind = kind;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof BagItem bag && bag.kind == kind;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private static class ArmourSlot extends Slot {
        private final Player player;
        private final EquipmentSlot worn;
        private final ResourceLocation icon;

        ArmourSlot(Container container, int index, int x, int y, Player player, EquipmentSlot worn, ResourceLocation icon) {
            super(container, index, x, y);
            this.player = player;
            this.worn = worn;
            this.icon = icon;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.canEquip(worn, player);
        }

        @Override
        public boolean mayPickup(Player player) {
            // Cursed armour stays on, just like in the normal inventory.
            return (getItem().isEmpty() || player.isCreative() || !EnchantmentHelper.has(getItem(), EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) && super.mayPickup(player);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setByPlayer(ItemStack stack, ItemStack before) {
            player.onEquipItem(worn, before, stack);
            super.setByPlayer(stack, before);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, icon);
        }
    }

    /** Shift-clicking moves things between your inventory and the bags. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved;
        if (index >= FIRST_INVENTORY && index < FIRST_WORN) {
            moved = moveItemStackTo(stack, FIRST_WORN, FIRST_IN_BACKPACK, false)
                    || moveItemStackTo(stack, FIRST_ARMOUR, OFFHAND, false)
                    || wears(Bags.Kind.BACKPACK) && moveItemStackTo(stack, FIRST_IN_BACKPACK, FIRST_IN_POUCH, false)
                    || wears(Bags.Kind.POUCH) && moveItemStackTo(stack, FIRST_IN_POUCH, END, false);
        } else {
            moved = moveItemStackTo(stack, FIRST_INVENTORY, FIRST_WORN, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return stack.getCount() == before.getCount() ? ItemStack.EMPTY : before;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
