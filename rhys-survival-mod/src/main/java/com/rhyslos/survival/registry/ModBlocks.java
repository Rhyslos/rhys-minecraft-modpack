package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.light.ResinTorch;
import com.rhyslos.survival.sleep.BedrollBlock;
import com.rhyslos.survival.stone.LooseRockBlock;
import com.rhyslos.survival.wood.SplittingLogBlock;
import com.rhyslos.survival.crafting.WoodworkingBenchBlock;
import com.rhyslos.survival.food.RackBlock;
import com.rhyslos.survival.wood.SawmillBlock;
import com.rhyslos.survival.wood.WaterWheelBlock;
import com.rhyslos.survival.storage.StorageBlock;
import com.rhyslos.survival.water.ClayPotBlock;
import com.rhyslos.survival.wood.WoodcuttingLogBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Survival.MOD_ID);

    public static final DeferredBlock<Block> CRUDE_PLANKS = BLOCKS.registerSimpleBlock("crude_planks", wood().strength(1.5F, 2.5F));
    public static final DeferredBlock<WoodcuttingLogBlock> WOODCUTTING_LOG = BLOCKS.registerBlock("woodcutting_log", WoodcuttingLogBlock::new, wood().strength(2.0F));
    /** A log standing on the woodcutting log. */
    public static final DeferredBlock<SplittingLogBlock> SPLITTING_LOG = BLOCKS.registerBlock("splitting_log", SplittingLogBlock::new,
            wood().strength(0.5F).noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<LooseRockBlock> LOOSE_STONE = BLOCKS.registerBlock("loose_stone", LooseRockBlock::new, rock());
    public static final DeferredBlock<LooseRockBlock> LOOSE_FLINT = BLOCKS.registerBlock("loose_flint", LooseRockBlock::new, rock());

    public static final DeferredBlock<ResinTorch.Standing> RESIN_TORCH = BLOCKS.registerBlock("resin_torch", ResinTorch.Standing::new, torch());
    public static final DeferredBlock<ResinTorch.Wall> RESIN_WALL_TORCH = BLOCKS.registerBlock("resin_wall_torch", ResinTorch.Wall::new, torch());
    public static final DeferredBlock<BedrollBlock> BEDROLL = BLOCKS.registerBlock("bedroll", BedrollBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).sound(SoundType.WOOL).strength(0.2F).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<ClayPotBlock> CLAY_POT = BLOCKS.registerBlock("clay_pot", properties -> new ClayPotBlock(properties, 1),
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.DECORATED_POT).strength(0.5F).noOcclusion().pushReaction(PushReaction.DESTROY));

    /** Boils twice as fast. */
    public static final DeferredBlock<ClayPotBlock> COPPER_POT = BLOCKS.registerBlock("copper_pot", properties -> new ClayPotBlock(properties, 2),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).strength(1.5F, 6).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<RackBlock> FOOD_DRYING_RACK = BLOCKS.registerBlock("food_drying_rack", properties -> new RackBlock(properties, false), wood().strength(1.0F).noOcclusion());
    public static final DeferredBlock<RackBlock> PELT_DRYING_RACK = BLOCKS.registerBlock("pelt_drying_rack", properties -> new RackBlock(properties, true), wood().strength(1.0F).noOcclusion());
    public static final DeferredBlock<StorageBlock> CRUDE_CRATE = BLOCKS.registerBlock("crude_crate", properties -> new StorageBlock(properties, 2, false), wood().strength(1.5F));
    public static final DeferredBlock<StorageBlock> SALTED_BARREL = BLOCKS.registerBlock("salted_barrel", properties -> new StorageBlock(properties, 3, true), wood().strength(2.5F));
    public static final DeferredBlock<Block> ROCK_SALT = BLOCKS.registerSimpleBlock("rock_salt",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.CALCITE).strength(1.5F, 3.0F).requiresCorrectToolForDrops());

    public static final DeferredBlock<WoodworkingBenchBlock> WOODWORKING_BENCH = BLOCKS.registerBlock("woodworking_bench", WoodworkingBenchBlock::new, wood().strength(2.5F));
    public static final DeferredBlock<SawmillBlock> SAWMILL = BLOCKS.registerBlock("sawmill", SawmillBlock::new, wood().strength(2.5F).noOcclusion());
    public static final DeferredBlock<WaterWheelBlock> WATER_WHEEL = BLOCKS.registerBlock("water_wheel", WaterWheelBlock::new, wood().strength(2.0F).noOcclusion());

    private ModBlocks() {
    }

    private static BlockBehaviour.Properties torch() {
        return BlockBehaviour.Properties.of()
                .noCollission()
                .instabreak()
                .sound(SoundType.WOOD)
                .lightLevel(state -> state.getValue(ResinTorch.LIT) ? 14 : 0)
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties rock() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .sound(SoundType.STONE)
                .noCollission()
                .instabreak()
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .sound(SoundType.WOOD)
                .ignitedByLava();
    }
}
