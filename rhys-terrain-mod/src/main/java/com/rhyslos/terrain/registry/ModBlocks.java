package com.rhyslos.terrain.registry;

import com.rhyslos.terrain.Terrain;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Terrain.MOD_ID);

    private static TreeGrower grower(String name) {
        return new TreeGrower(Terrain.MOD_ID + ":" + name, Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Terrain.id(name))), Optional.empty());
    }

    // Yew

    public static final DeferredBlock<RotatedPillarBlock> YEW_LOG = BLOCKS.registerBlock("yew_log", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_LOG));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_YEW_LOG = BLOCKS.registerBlock("stripped_yew_log", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_SPRUCE_LOG));
    public static final DeferredBlock<RotatedPillarBlock> YEW_WOOD = BLOCKS.registerBlock("yew_wood", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_WOOD));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_YEW_WOOD = BLOCKS.registerBlock("stripped_yew_wood", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_SPRUCE_WOOD));
    public static final DeferredBlock<Block> YEW_PLANKS = BLOCKS.registerSimpleBlock("yew_planks", Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    public static final DeferredBlock<StairBlock> YEW_STAIRS = BLOCKS.registerBlock("yew_stairs", properties -> new StairBlock(YEW_PLANKS.get().defaultBlockState(), properties), Properties.ofFullCopy(Blocks.SPRUCE_STAIRS));
    public static final DeferredBlock<SlabBlock> YEW_SLAB = BLOCKS.registerBlock("yew_slab", SlabBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_SLAB));
    public static final DeferredBlock<FenceBlock> YEW_FENCE = BLOCKS.registerBlock("yew_fence", FenceBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_FENCE));
    public static final DeferredBlock<FenceGateBlock> YEW_FENCE_GATE = BLOCKS.registerBlock("yew_fence_gate", properties -> new FenceGateBlock(WoodType.SPRUCE, properties), Properties.ofFullCopy(Blocks.SPRUCE_FENCE_GATE));
    public static final DeferredBlock<DoorBlock> YEW_DOOR = BLOCKS.registerBlock("yew_door", properties -> new DoorBlock(BlockSetType.SPRUCE, properties), Properties.ofFullCopy(Blocks.SPRUCE_DOOR));
    public static final DeferredBlock<TrapDoorBlock> YEW_TRAPDOOR = BLOCKS.registerBlock("yew_trapdoor", properties -> new TrapDoorBlock(BlockSetType.SPRUCE, properties), Properties.ofFullCopy(Blocks.SPRUCE_TRAPDOOR));
    public static final DeferredBlock<ButtonBlock> YEW_BUTTON = BLOCKS.registerBlock("yew_button", properties -> new ButtonBlock(BlockSetType.SPRUCE, 30, properties), Properties.ofFullCopy(Blocks.SPRUCE_BUTTON));
    public static final DeferredBlock<PressurePlateBlock> YEW_PRESSURE_PLATE = BLOCKS.registerBlock("yew_pressure_plate", properties -> new PressurePlateBlock(BlockSetType.SPRUCE, properties), Properties.ofFullCopy(Blocks.SPRUCE_PRESSURE_PLATE));
    public static final DeferredBlock<LeavesBlock> YEW_LEAVES = BLOCKS.registerBlock("yew_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_LEAVES));
    public static final DeferredBlock<SaplingBlock> YEW_SAPLING = BLOCKS.registerBlock("yew_sapling", properties -> new SaplingBlock(grower("yew"), properties), Properties.ofFullCopy(Blocks.SPRUCE_SAPLING));

    // Maple

    public static final DeferredBlock<RotatedPillarBlock> MAPLE_LOG = BLOCKS.registerBlock("maple_log", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_MAPLE_LOG = BLOCKS.registerBlock("stripped_maple_log", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG));
    public static final DeferredBlock<RotatedPillarBlock> MAPLE_WOOD = BLOCKS.registerBlock("maple_wood", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.OAK_WOOD));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_MAPLE_WOOD = BLOCKS.registerBlock("stripped_maple_wood", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD));
    public static final DeferredBlock<Block> MAPLE_PLANKS = BLOCKS.registerSimpleBlock("maple_planks", Properties.ofFullCopy(Blocks.OAK_PLANKS));
    public static final DeferredBlock<StairBlock> MAPLE_STAIRS = BLOCKS.registerBlock("maple_stairs", properties -> new StairBlock(MAPLE_PLANKS.get().defaultBlockState(), properties), Properties.ofFullCopy(Blocks.OAK_STAIRS));
    public static final DeferredBlock<SlabBlock> MAPLE_SLAB = BLOCKS.registerBlock("maple_slab", SlabBlock::new, Properties.ofFullCopy(Blocks.OAK_SLAB));
    public static final DeferredBlock<FenceBlock> MAPLE_FENCE = BLOCKS.registerBlock("maple_fence", FenceBlock::new, Properties.ofFullCopy(Blocks.OAK_FENCE));
    public static final DeferredBlock<FenceGateBlock> MAPLE_FENCE_GATE = BLOCKS.registerBlock("maple_fence_gate", properties -> new FenceGateBlock(WoodType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_FENCE_GATE));
    public static final DeferredBlock<DoorBlock> MAPLE_DOOR = BLOCKS.registerBlock("maple_door", properties -> new DoorBlock(BlockSetType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_DOOR));
    public static final DeferredBlock<TrapDoorBlock> MAPLE_TRAPDOOR = BLOCKS.registerBlock("maple_trapdoor", properties -> new TrapDoorBlock(BlockSetType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_TRAPDOOR));
    public static final DeferredBlock<ButtonBlock> MAPLE_BUTTON = BLOCKS.registerBlock("maple_button", properties -> new ButtonBlock(BlockSetType.OAK, 30, properties), Properties.ofFullCopy(Blocks.OAK_BUTTON));
    public static final DeferredBlock<PressurePlateBlock> MAPLE_PRESSURE_PLATE = BLOCKS.registerBlock("maple_pressure_plate", properties -> new PressurePlateBlock(BlockSetType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE));
    /** One colour for each tree. */
    public static final DeferredBlock<LeavesBlock> MAPLE_LEAVES = BLOCKS.registerBlock("maple_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final DeferredBlock<LeavesBlock> ORANGE_MAPLE_LEAVES = BLOCKS.registerBlock("orange_maple_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final DeferredBlock<LeavesBlock> GOLDEN_MAPLE_LEAVES = BLOCKS.registerBlock("golden_maple_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final DeferredBlock<FallenLeavesBlock> FALLEN_MAPLE_LEAVES = BLOCKS.registerBlock("fallen_maple_leaves", FallenLeavesBlock::new, Properties.ofFullCopy(Blocks.PINK_PETALS));
    public static final DeferredBlock<SaplingBlock> MAPLE_SAPLING = BLOCKS.registerBlock("maple_sapling", properties -> new SaplingBlock(grower("maple"), properties), Properties.ofFullCopy(Blocks.OAK_SAPLING));

    // Willow

    public static final DeferredBlock<RotatedPillarBlock> WILLOW_LOG = BLOCKS.registerBlock("willow_log", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WILLOW_LOG = BLOCKS.registerBlock("stripped_willow_log", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG));
    public static final DeferredBlock<RotatedPillarBlock> WILLOW_WOOD = BLOCKS.registerBlock("willow_wood", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.OAK_WOOD));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WILLOW_WOOD = BLOCKS.registerBlock("stripped_willow_wood", RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD));
    public static final DeferredBlock<Block> WILLOW_PLANKS = BLOCKS.registerSimpleBlock("willow_planks", Properties.ofFullCopy(Blocks.OAK_PLANKS));
    public static final DeferredBlock<StairBlock> WILLOW_STAIRS = BLOCKS.registerBlock("willow_stairs", properties -> new StairBlock(WILLOW_PLANKS.get().defaultBlockState(), properties), Properties.ofFullCopy(Blocks.OAK_STAIRS));
    public static final DeferredBlock<SlabBlock> WILLOW_SLAB = BLOCKS.registerBlock("willow_slab", SlabBlock::new, Properties.ofFullCopy(Blocks.OAK_SLAB));
    public static final DeferredBlock<FenceBlock> WILLOW_FENCE = BLOCKS.registerBlock("willow_fence", FenceBlock::new, Properties.ofFullCopy(Blocks.OAK_FENCE));
    public static final DeferredBlock<FenceGateBlock> WILLOW_FENCE_GATE = BLOCKS.registerBlock("willow_fence_gate", properties -> new FenceGateBlock(WoodType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_FENCE_GATE));
    public static final DeferredBlock<DoorBlock> WILLOW_DOOR = BLOCKS.registerBlock("willow_door", properties -> new DoorBlock(BlockSetType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_DOOR));
    public static final DeferredBlock<TrapDoorBlock> WILLOW_TRAPDOOR = BLOCKS.registerBlock("willow_trapdoor", properties -> new TrapDoorBlock(BlockSetType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_TRAPDOOR));
    public static final DeferredBlock<ButtonBlock> WILLOW_BUTTON = BLOCKS.registerBlock("willow_button", properties -> new ButtonBlock(BlockSetType.OAK, 30, properties), Properties.ofFullCopy(Blocks.OAK_BUTTON));
    public static final DeferredBlock<PressurePlateBlock> WILLOW_PRESSURE_PLATE = BLOCKS.registerBlock("willow_pressure_plate", properties -> new PressurePlateBlock(BlockSetType.OAK, properties), Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE));
    public static final DeferredBlock<LeavesBlock> WILLOW_LEAVES = BLOCKS.registerBlock("willow_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final DeferredBlock<SaplingBlock> WILLOW_SAPLING = BLOCKS.registerBlock("willow_sapling", properties -> new SaplingBlock(grower("willow"), properties), Properties.ofFullCopy(Blocks.OAK_SAPLING));

    /** Dry grass that stays golden, in tufts between the green. */
    public static final DeferredBlock<TallGrassBlock> GOLDEN_GRASS = BLOCKS.registerBlock("golden_grass", TallGrassBlock::new, Properties.ofFullCopy(Blocks.SHORT_GRASS));

    /** Grows a pearl about every ten days. Found at the bottom of reef trenches. */
    public static final DeferredBlock<GiantClamBlock> GIANT_CLAM = BLOCKS.registerBlock("giant_clam", GiantClamBlock::new,
            Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F, 3).sound(SoundType.CALCITE).noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> state.getValue(GiantClamBlock.SHELL) == GiantClamBlock.Shell.OPEN ? 7 : state.getValue(GiantClamBlock.SHELL) == GiantClamBlock.Shell.DROWSY ? 3 : 0));

    public static final DeferredBlock<SeaAnemoneBlock> SEA_ANEMONE = BLOCKS.registerBlock("sea_anemone", SeaAnemoneBlock::new,
            Properties.of().mapColor(MapColor.COLOR_PINK).instabreak().sound(SoundType.WET_GRASS).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY).lightLevel(state -> 4));

    public static final List<DeferredBlock<LeavesBlock>> MAPLE_COLOURS = List.of(MAPLE_LEAVES, ORANGE_MAPLE_LEAVES, GOLDEN_MAPLE_LEAVES);

    private ModBlocks() {
    }

    /** What an axe makes of a log, or null. */
    public static Block stripped(Block block) {
        return Map.<Block, Block>ofEntries(Map.entry(YEW_LOG.get(), STRIPPED_YEW_LOG.get()), Map.entry(YEW_WOOD.get(), STRIPPED_YEW_WOOD.get()), Map.entry(MAPLE_LOG.get(), STRIPPED_MAPLE_LOG.get()), Map.entry(MAPLE_WOOD.get(), STRIPPED_MAPLE_WOOD.get()), Map.entry(WILLOW_LOG.get(), STRIPPED_WILLOW_LOG.get()), Map.entry(WILLOW_WOOD.get(), STRIPPED_WILLOW_WOOD.get())).get(block);
    }
}
