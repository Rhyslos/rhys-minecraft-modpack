package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.smelting.BellowsBlock;
import com.rhyslos.blacksmithing.smelting.CrucibleBlock;
import com.rhyslos.blacksmithing.smelting.HearthBlock;
import com.rhyslos.blacksmithing.smelting.HearthBlockEntity;
import com.rhyslos.blacksmithing.smelting.SmelterBlock;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity;
import com.rhyslos.blacksmithing.smithing.FlatStoneBlock;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlock;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Blacksmithing.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Blacksmithing.MOD_ID);

    public static final DeferredBlock<Block> TIN_ORE = BLOCKS.registerSimpleBlock("tin_ore", ore(3, SoundType.STONE));
    public static final DeferredBlock<Block> DEEPSLATE_TIN_ORE = BLOCKS.registerSimpleBlock("deepslate_tin_ore", ore(4.5F, SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> DEEPSLATE_MITHRIL_ORE = BLOCKS.registerSimpleBlock("deepslate_mithril_ore", ore(6, SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> DEEPSLATE_SINANITE_ORE = BLOCKS.registerSimpleBlock("deepslate_sinanite_ore", ore(6, SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> RHYCORIUM_ORE = BLOCKS.registerSimpleBlock("rhycorium_ore", ore(3, SoundType.STONE).lightLevel(state -> 4));
    public static final DeferredBlock<Block> DEEPSLATE_RHYCORIUM_ORE = BLOCKS.registerSimpleBlock("deepslate_rhycorium_ore", ore(4.5F, SoundType.DEEPSLATE).lightLevel(state -> 4));
    public static final DeferredBlock<Block> SILVER_ORE = BLOCKS.registerSimpleBlock("silver_ore", ore(3, SoundType.STONE));
    public static final DeferredBlock<Block> DEEPSLATE_SILVER_ORE = BLOCKS.registerSimpleBlock("deepslate_silver_ore", ore(4.5F, SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> TIN_BLOCK = BLOCKS.registerSimpleBlock("tin_block", metal(3));
    public static final DeferredBlock<Block> BRONZE_BLOCK = BLOCKS.registerSimpleBlock("bronze_block", metal(4));
    public static final DeferredBlock<Block> STEEL_BLOCK = BLOCKS.registerSimpleBlock("steel_block", metal(6));
    public static final DeferredBlock<Block> MITHRIL_BLOCK = BLOCKS.registerSimpleBlock("mithril_block", metal(8));
    public static final DeferredBlock<Block> SINANITE_BLOCK = BLOCKS.registerSimpleBlock("sinanite_block", metal(10));
    public static final DeferredBlock<Block> SILVER_BLOCK = BLOCKS.registerSimpleBlock("silver_block", metal(4));
    public static final DeferredBlock<Block> DARK_SILVER_BLOCK = BLOCKS.registerSimpleBlock("dark_silver_block", metal(5));
    /** As hard to blow up as obsidian. */
    public static final DeferredBlock<Block> BLACK_STEEL_BLOCK = BLOCKS.registerSimpleBlock("black_steel_block", metal(8).explosionResistance(1200));
    public static final DeferredBlock<Block> RHYCORIUM_BLOCK = BLOCKS.registerSimpleBlock("rhycorium_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.AMETHYST).strength(3, 6).requiresCorrectToolForDrops().lightLevel(state -> 8));

    public static final DeferredBlock<SmelterBlock> CRUDE_FURNACE = BLOCKS.registerBlock("crude_furnace", properties -> new SmelterBlock(properties, SmelterBlock.Kind.CRUDE_FURNACE), furnace());
    public static final DeferredBlock<SmelterBlock> BRICK_FORGE = BLOCKS.registerBlock("brick_forge", properties -> new SmelterBlock(properties, SmelterBlock.Kind.BRICK_FORGE), furnace());
    public static final DeferredBlock<SmelterBlock> FOUNDRY = BLOCKS.registerBlock("foundry", properties -> new SmelterBlock(properties, SmelterBlock.Kind.FOUNDRY), furnace());
    public static final DeferredBlock<BellowsBlock> BELLOWS = BLOCKS.registerBlock("bellows", BellowsBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2).ignitedByLava());
    public static final DeferredBlock<CrucibleBlock> CRUCIBLE = BLOCKS.registerBlock("crucible", CrucibleBlock::new,
            metal(3).noOcclusion().lightLevel(state -> state.getValue(CrucibleBlock.LIT) ? 12 : 0));

    public static final DeferredBlock<FlatStoneBlock> FLAT_STONE_ANVIL = BLOCKS.registerBlock("flat_stone_anvil", FlatStoneBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).strength(2, 6).requiresCorrectToolForDrops().noOcclusion());

    public static final DeferredBlock<HearthBlock> HEARTH = BLOCKS.registerBlock("hearth", HearthBlock::new, furnaceTop());
    public static final DeferredBlock<QuenchingTubBlock> QUENCHING_TUB = BLOCKS.registerBlock("quenching_tub", QuenchingTubBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2).noOcclusion());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HearthBlockEntity>> HEARTH_ENTITY = BLOCK_ENTITIES.register("hearth",
            () -> BlockEntityType.Builder.of(HearthBlockEntity::new, HEARTH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QuenchingTubBlockEntity>> QUENCHING_TUB_ENTITY = BLOCK_ENTITIES.register("quenching_tub",
            () -> BlockEntityType.Builder.of(QuenchingTubBlockEntity::new, QUENCHING_TUB.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmelterBlockEntity>> SMELTER = BLOCK_ENTITIES.register("smelter",
            () -> BlockEntityType.Builder.of(SmelterBlockEntity::new, CRUDE_FURNACE.get(), BRICK_FORGE.get(), FOUNDRY.get()).build(null));

    private ModBlocks() {
    }

    private static BlockBehaviour.Properties ore(float hardness, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(sound).strength(hardness, 3).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).strength(hardness, 6).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties furnaceTop() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).strength(2.5F, 6).requiresCorrectToolForDrops().noOcclusion()
                .lightLevel(state -> state.getValue(HearthBlock.LIT) ? 11 : 0);
    }

    private static BlockBehaviour.Properties furnace() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).strength(2.5F, 6).requiresCorrectToolForDrops()
                .lightLevel(state -> state.getValue(SmelterBlock.LIT) ? 13 : 0);
    }
}
