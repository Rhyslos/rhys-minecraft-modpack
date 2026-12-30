package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.food.RackBlockEntity;
import com.rhyslos.survival.storage.StorageBlock;
import com.rhyslos.survival.wood.SawmillBlock;
import com.rhyslos.survival.wood.SplittingLogBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Survival.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SplittingLogBlock.Entity>> SPLITTING_LOG = BLOCK_ENTITIES.register("splitting_log",
            () -> BlockEntityType.Builder.of(SplittingLogBlock.Entity::new, ModBlocks.SPLITTING_LOG.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RackBlockEntity>> RACK = BLOCK_ENTITIES.register("drying_rack",
            () -> BlockEntityType.Builder.of(RackBlockEntity::new, ModBlocks.FOOD_DRYING_RACK.get(), ModBlocks.PELT_DRYING_RACK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageBlock.Storage>> STORAGE = BLOCK_ENTITIES.register("storage",
            () -> BlockEntityType.Builder.of(StorageBlock.Storage::new, ModBlocks.CRUDE_CRATE.get(), ModBlocks.SALTED_BARREL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SawmillBlock.Entity>> SAWMILL = BLOCK_ENTITIES.register("sawmill",
            () -> BlockEntityType.Builder.of(SawmillBlock.Entity::new, ModBlocks.SAWMILL.get()).build(null));

    private ModBlockEntities() {
    }
}
