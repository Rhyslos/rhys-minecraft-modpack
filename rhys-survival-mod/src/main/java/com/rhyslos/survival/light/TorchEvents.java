package com.rhyslos.survival.light;

import com.rhyslos.survival.registry.ModItems;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

/** Burning torches only exist in a hand or in the world. Dropped or stored, they go out. */
public final class TorchEvents {
    private TorchEvents() {
    }

    @SubscribeEvent
    public static void onDrop(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && item.getItem().is(ModItems.RESIN_TORCH.get())) {
            item.setItem(ResinTorchItem.putOut(item.getItem()));
        }
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        for (Slot slot : event.getContainer().slots) {
            if (!(slot.container instanceof Inventory) && slot.getItem().is(ModItems.RESIN_TORCH.get())) {
                slot.set(ResinTorchItem.putOut(slot.getItem()));
            }
        }
    }
}
