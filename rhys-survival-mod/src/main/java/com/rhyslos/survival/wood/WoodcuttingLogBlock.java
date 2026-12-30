package com.rhyslos.survival.wood;

import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Right-click it with an axe to stand a log from your inventory on it, or with the log itself. */
public class WoodcuttingLogBlock extends Block {
    public WoodcuttingLogBlock(Properties properties) {
        super(properties);
    }

    private static boolean isLog(ItemStack stack) {
        return stack.is(ItemTags.LOGS) && stack.getItem() instanceof BlockItem;
    }

    private static ItemStack findLog(Player player, ItemStack held) {
        if (isLog(held)) {
            return held;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (isLog(inventory.getItem(i))) {
                return inventory.getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!WoodEvents.isAxe(held) && !isLog(held)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos above = pos.above();
        if (level.getBlockState(above).is(ModBlocks.SPLITTING_LOG)) {
            // There's one there already. Don't place the log somewhere else instead.
            return ItemInteractionResult.CONSUME;
        }
        ItemStack log = findLog(player, held);
        BlockState standing = ModBlocks.SPLITTING_LOG.get().defaultBlockState();
        if (log.isEmpty() || !level.getBlockState(above).canBeReplaced() || !level.isUnobstructed(standing, above, CollisionContext.of(player))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(above, standing, Block.UPDATE_ALL);
            if (level.getBlockEntity(above) instanceof SplittingLogBlock.Entity entity) {
                entity.setLog(log.copyWithCount(1));
            }
            log.consume(1, player);
            level.playSound(null, above, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
