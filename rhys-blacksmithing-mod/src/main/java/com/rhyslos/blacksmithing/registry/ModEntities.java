package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.smithing.WorkpieceEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Blacksmithing.MOD_ID);

    /** Metal lying on an anvil. */
    public static final DeferredHolder<EntityType<?>, EntityType<WorkpieceEntity>> WORKPIECE = ENTITIES.register("workpiece",
            () -> EntityType.Builder.<WorkpieceEntity>of(WorkpieceEntity::new, MobCategory.MISC).sized(0.7F, 0.14F).fireImmune().clientTrackingRange(4).updateInterval(20).build("workpiece"));

    private ModEntities() {
    }
}
