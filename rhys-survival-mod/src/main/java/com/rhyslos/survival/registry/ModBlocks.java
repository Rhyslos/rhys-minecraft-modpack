package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Survival.MOD_ID);

    public static final DeferredBlock<Block> CRUDE_PLANKS = BLOCKS.registerSimpleBlock("crude_planks", wood().strength(1.5F, 2.5F));
    public static final DeferredBlock<Block> WOODCUTTING_LOG = BLOCKS.registerSimpleBlock("woodcutting_log", wood().strength(2.0F));

    private ModBlocks() {
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .sound(SoundType.WOOD)
                .ignitedByLava();
    }
}
