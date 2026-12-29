package com.rhyslos.survival.wood;

import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns a standing tree into a falling one. */
public final class TreeFeller {
    private TreeFeller() {
    }

    /** Fells everything except the block at {@code broken}, which the player is breaking in the normal way. */
    public static void fell(ServerLevel level, TreeFinder.Tree tree, BlockPos broken, Player player) {
        ItemStack axe = player.getMainHandItem();
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        tree.logs().forEach(pos -> blocks.put(pos, level.getBlockState(pos)));
        tree.leaves().forEach(pos -> blocks.put(pos, level.getBlockState(pos)));
        blocks.remove(broken);
        if (blocks.isEmpty()) {
            return;
        }

        List<ItemStack> drops = new ArrayList<>();
        blocks.forEach((pos, state) -> Block.getDrops(state, level, pos, null, player, axe).forEach(stack -> addDrop(drops, stack)));

        for (int i = 0; i < tree.logs().size(); i++) {
            if (level.random.nextDouble() < SurvivalConfig.RESIN_CHANCE.get()) {
                addDrop(drops, new ItemStack(ModItems.RESIN.get()));
            }
        }

        BlockPos base = tree.logs().stream().min(Comparator.<BlockPos>comparingInt(pos -> pos.getY())
                .thenComparingDouble(pos -> pos.distSqr(broken))).orElse(broken);
        int height = tree.logs().stream().mapToInt(BlockPos::getY).max().orElse(base.getY()) - base.getY() + 1;
        Direction direction = player.getDirection();

        // Take the leaves first, so they don't start decaying.
        tree.leaves().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
        tree.logs().stream().filter(pos -> !pos.equals(broken))
                .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));

        level.addFreshEntity(FallingTree.create(level, base, direction, height, blocks, drops));
        level.playSound(null, base, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 2.0F, 0.6F);
        if (!player.hasInfiniteMaterials()) {
            axe.hurtAndBreak(tree.logs().size() - 1, player, EquipmentSlot.MAINHAND);
        }
    }

    private static void addDrop(List<ItemStack> drops, ItemStack stack) {
        for (ItemStack existing : drops) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                stack.shrink(moved);
            }
        }
        if (!stack.isEmpty()) {
            drops.add(stack.copy());
        }
    }
}
