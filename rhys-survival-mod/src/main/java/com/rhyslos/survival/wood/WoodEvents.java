package com.rhyslos.survival.wood;

import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** The rules for cutting and chopping wood. */
public final class WoodEvents {
    private WoodEvents() {
    }

    private static boolean isAxe(ItemStack stack) {
        return stack.canPerformAction(ItemAbilities.AXE_DIG);
    }

    /** Logs can't be punched down. */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getState().is(BlockTags.LOGS) && !isAxe(event.getEntity().getMainHandItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START
                && event.getLevel().isClientSide
                && !player.getAbilities().instabuild
                && event.getLevel().getBlockState(event.getPos()).is(BlockTags.LOGS)
                && !isAxe(player.getMainHandItem())) {
            player.displayClientMessage(Component.translatable("message.rhys_survival.need_axe"), true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            if (event.getPlacedBlock().is(BlockTags.LOGS)) {
                PlacedLogs.add(level, event.getPos());
            } else {
                PlacedLogs.remove(level, event.getPos());
            }
        }
    }

    /** Runs last, so nothing falls if another mod, like a land claim, stops the block from breaking. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getState().is(BlockTags.LOGS)) {
            return;
        }
        Player player = event.getPlayer();
        BlockPos pos = event.getPos();
        if (SurvivalConfig.TREES_FALL.get() && !player.isShiftKeyDown() && isAxe(player.getMainHandItem())) {
            TreeFinder.find(level, pos).ifPresent(tree -> {
                // The feller takes the whole tree, including this block, so it isn't broken on its own.
                event.setCanceled(true);
                TreeFeller.fell(level, tree, pos, player);
            });
        }
        PlacedLogs.remove(level, pos);
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player)) {
            return;
        }
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        // Chopping a log that stands on a woodcutting log. Sneaking takes the log back instead.
        if (state.is(BlockTags.LOGS) && isAxe(event.getTool()) && !player.isShiftKeyDown()
                && level.getBlockState(pos.below()).is(ModBlocks.WOODCUTTING_LOG)) {
            event.getDrops().clear();
            event.getDrops().add(drop(level, pos, new ItemStack(ModItems.CRUDE_PLANKS.get(), SurvivalConfig.CRUDE_PLANKS_PER_LOG.get())));
        }

        if (state.is(BlockTags.LEAVES) && !event.getTool().is(Items.SHEARS) && level.random.nextDouble() < SurvivalConfig.STICK_CHANCE.get()) {
            event.getDrops().add(drop(level, pos, new ItemStack(Items.STICK)));
        }
    }

    private static ItemEntity drop(Level level, BlockPos pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        item.setDefaultPickUpDelay();
        return item;
    }
}
