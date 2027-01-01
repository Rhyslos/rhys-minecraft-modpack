package com.rhyslos.villagers.registry;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.roads.PathSlabBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The half steps in the roads. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Villagers.MOD_ID);

    public static final DeferredBlock<SlabBlock> DIRT_PATH_SLAB = BLOCKS.register("dirt_path_slab", () -> new PathSlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT_PATH)));
    /** Becomes a path with a shovel, like the whole block does. */
    public static final DeferredBlock<SlabBlock> DIRT_SLAB = BLOCKS.register("dirt_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)) {
        @Override
        public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
            BlockPos above = context.getClickedPos().above();
            return ability == ItemAbilities.SHOVEL_FLATTEN && context.getLevel().getBlockState(above).isAir() ? DIRT_PATH_SLAB.get().withPropertiesOf(state) : super.getToolModifiedState(state, context, ability, simulate);
        }
    });

    private ModBlocks() {
    }
}
