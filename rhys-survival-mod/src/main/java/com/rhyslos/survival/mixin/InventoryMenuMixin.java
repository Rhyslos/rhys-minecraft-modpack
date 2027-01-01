package com.rhyslos.survival.mixin;

import com.rhyslos.survival.bags.BagItem;
import com.rhyslos.survival.bags.BagSlot;
import com.rhyslos.survival.bags.Bags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the slots for a backpack and a pouch to the normal inventory. */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    private InventoryMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void addBagSlots(Inventory inventory, boolean active, Player owner, CallbackInfo info) {
        for (Bags.Kind kind : Bags.Kind.values()) {
            addSlot(new BagSlot(owner, kind));
        }
    }

    /** Shift-clicking a bag puts it on. Taking it off works like any other slot. */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void wearBag(Player player, int index, CallbackInfoReturnable<ItemStack> info) {
        Slot from = slots.get(index);
        if (from instanceof BagSlot || !(from.getItem().getItem() instanceof BagItem bag)) {
            return;
        }
        for (Slot slot : slots) {
            if (slot instanceof BagSlot worn && worn.kind == bag.kind && worn.isActive() && !worn.hasItem()) {
                worn.setByPlayer(from.remove(1));
                from.setChanged();
                info.setReturnValue(ItemStack.EMPTY);
                return;
            }
        }
    }
}
