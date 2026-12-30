package com.rhyslos.survival.wood;

import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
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

    public static void fell(ServerLevel level, TreeFinder.Tree tree, BlockPos cut, Player player) {
        ItemStack axe = player.getMainHandItem();
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        tree.logs().forEach(pos -> blocks.put(pos, level.getBlockState(pos)));
        tree.leaves().forEach(pos -> blocks.put(pos, level.getBlockState(pos)));
        BlockPos base = tree.logs().stream().min(Comparator.<BlockPos>comparingInt(pos -> pos.getY())
                .thenComparingDouble(pos -> pos.distSqr(cut))).orElse(cut);

        // What each part of the tree leaves behind, so it can land where that part lands.
        List<FallingTree.Drop> drops = new ArrayList<>();
        if (!player.hasInfiniteMaterials()) {
            blocks.forEach((pos, state) -> Block.getDrops(state, level, pos, null, player, axe).stream()
                    .filter(stack -> !stack.isEmpty())
                    .forEach(stack -> drops.add(new FallingTree.Drop(pos.subtract(base), stack))));
            tree.logs().stream().filter(pos -> level.random.nextDouble() < SurvivalConfig.RESIN_CHANCE.get())
                    .forEach(pos -> drops.add(new FallingTree.Drop(pos.subtract(base), new ItemStack(ModItems.RESIN.get()))));
        }

        // Take the leaves first, so they don't start decaying.
        tree.leaves().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
        tree.logs().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));

        level.addFreshEntity(FallingTree.create(level, base, player.getDirection(), blocks, drops));
        level.playSound(null, base, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 2.0F, 0.6F);
        player.causeFoodExhaustion(0.005F * tree.logs().size());
        if (!player.hasInfiniteMaterials()) {
            axe.hurtAndBreak(tree.logs().size(), player, EquipmentSlot.MAINHAND);
        }
    }
}
