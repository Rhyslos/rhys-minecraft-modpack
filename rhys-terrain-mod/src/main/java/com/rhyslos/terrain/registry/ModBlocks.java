package com.rhyslos.terrain.registry;

import com.rhyslos.terrain.Terrain;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Terrain.MOD_ID);
    private static final TreeGrower YEW = new TreeGrower(Terrain.MOD_ID + ":yew", Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Terrain.id("yew"))), Optional.empty());

    public static final DeferredBlock<RotatedPillarBlock> YEW_LOG = BLOCKS.registerBlock("yew_log", RotatedPillarBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LOG));
    public static final DeferredBlock<LeavesBlock> YEW_LEAVES = BLOCKS.registerBlock("yew_leaves", LeavesBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES));
    public static final DeferredBlock<Block> YEW_PLANKS = BLOCKS.registerSimpleBlock("yew_planks", BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    public static final DeferredBlock<SaplingBlock> YEW_SAPLING = BLOCKS.registerBlock("yew_sapling", properties -> new SaplingBlock(YEW, properties), BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_SAPLING));

    private ModBlocks() {
    }
}
