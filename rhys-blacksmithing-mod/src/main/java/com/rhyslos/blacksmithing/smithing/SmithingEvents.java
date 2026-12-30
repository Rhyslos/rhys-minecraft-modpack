package com.rhyslos.blacksmithing.smithing;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Normal anvils become iron anvils for smithing. Sneaking still opens the old screen, for naming things. */
public final class SmithingEvents {
    private SmithingEvents() {
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().getBlockState(event.getPos()).is(BlockTags.ANVIL) || event.isCanceled()) {
            return;
        }
        if (event.getEntity().isShiftKeyDown()) {
            // Sneaking with something in the hand would otherwise try to place it.
            if (event.getHand() == InteractionHand.MAIN_HAND && !event.getLevel().isClientSide) {
                event.getEntity().openMenu(event.getLevel().getBlockState(event.getPos()).getMenuProvider(event.getLevel(), event.getPos()));
            }
        } else if (event.getHand() == InteractionHand.MAIN_HAND && !event.getLevel().isClientSide) {
            SmithingMenu.open(event.getEntity(), event.getLevel(), event.getPos(), SmithingMenu.Station.IRON_ANVIL);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }
}
