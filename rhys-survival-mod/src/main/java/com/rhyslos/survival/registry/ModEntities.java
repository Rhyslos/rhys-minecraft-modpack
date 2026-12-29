package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.wood.FallingTree;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Survival.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<FallingTree>> FALLING_TREE = ENTITIES.register("falling_tree",
            () -> EntityType.Builder.<FallingTree>of(FallingTree::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSummon()
                    .build("falling_tree"));

    private ModEntities() {
    }
}
