package com.rhyslos.villagers.registry;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.people.RhyVillager;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Villagers.MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<RhyVillager>> VILLAGER = ENTITIES.register("villager",
            () -> EntityType.Builder.of(RhyVillager::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10).build("rhys_villagers:villager"));

    private ModEntities() {
    }
}
