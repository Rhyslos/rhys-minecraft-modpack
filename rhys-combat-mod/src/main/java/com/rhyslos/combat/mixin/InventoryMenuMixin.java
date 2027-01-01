package com.rhyslos.combat.mixin;

import com.rhyslos.combat.archery.QuiverItem;
import com.rhyslos.combat.archery.QuiverSlot;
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

/** Adds the slot for a quiver to the normal inventory. */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    private InventoryMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void addQuiverSlot(Inventory inventory, boolean active, Player owner, CallbackInfo info) {
        addSlot(new QuiverSlot(owner));
    }

    /** Shift-clicking a quiver puts it on. */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void wearQuiver(Player player, int index, CallbackInfoReturnable<ItemStack> info) {
        Slot from = slots.get(index);
        if (from instanceof QuiverSlot || !(from.getItem().getItem() instanceof QuiverItem)) {
            return;
        }
        for (Slot slot : slots) {
            if (slot instanceof QuiverSlot worn && worn.isActive() && !worn.hasItem()) {
                worn.setByPlayer(from.remove(1));
                from.setChanged();
                info.setReturnValue(ItemStack.EMPTY);
                return;
            }
        }
    }
}
