package com.rhyslos.survival.bags;

import com.mojang.datafixers.util.Pair;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Where you wear a backpack or a pouch. */
public class BagSlot extends Slot {
    /** In the normal inventory, under the result of the little crafting grid. */
    public static final int LEFT = 134;
    public static final int TOP = 62;

    public final Bags.Kind kind;
    private final Player owner;

    /** For the normal inventory. */
    public BagSlot(Player owner, Bags.Kind kind) {
        this(new Worn(owner), kind, LEFT + kind.ordinal() * 18, TOP, owner);
    }

    BagSlot(Container container, Bags.Kind kind, int x, int y, Player owner) {
        super(container, kind.ordinal(), x, y);
        this.kind = kind;
        this.owner = owner;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.getItem() instanceof BagItem bag && bag.kind == kind;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /** The creative inventory has no room for it. */
    @Override
    public boolean isActive() {
        return !(container instanceof Worn) || !owner.hasInfiniteMaterials();
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        return Pair.of(InventoryMenu.BLOCK_ATLAS, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, kind == Bags.Kind.BACKPACK ? "item/empty_slot_backpack" : "item/empty_slot_pouch"));
    }

    /** What a player wears, always looked up fresh because several screens can change it. */
    private record Worn(Player owner) implements Container {
        private Bags bags() {
            return owner.getData(ModAttachments.BAGS);
        }

        @Override
        public int getContainerSize() {
            return Bags.Kind.values().length;
        }

        @Override
        public boolean isEmpty() {
            return getItem(0).isEmpty() && getItem(1).isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return bags().get(Bags.Kind.values()[slot]);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack taken = getItem(slot).split(amount);
            if (!taken.isEmpty()) {
                setChanged();
            }
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack taken = getItem(slot);
            bags().set(Bags.Kind.values()[slot], ItemStack.EMPTY);
            return taken;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            bags().set(Bags.Kind.values()[slot], stack);
            setChanged();
        }

        @Override
        public void setChanged() {
            if (owner instanceof ServerPlayer player) {
                Bags.changed(player);
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (Bags.Kind kind : Bags.Kind.values()) {
                bags().set(kind, ItemStack.EMPTY);
            }
            setChanged();
        }
    }
}
