package com.rhyslos.combat.registry;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.archery.ArrowKind;
import com.rhyslos.combat.archery.CombatArrow;
import com.rhyslos.combat.fight.ThrownSpear;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Combat.MOD_ID);
    public static final Map<ArrowKind, DeferredHolder<EntityType<?>, EntityType<CombatArrow>>> ARROWS = new EnumMap<>(ArrowKind.class);

    public static final Map<ArrowKind, DeferredHolder<EntityType<?>, EntityType<CombatArrow>>> BOLTS = new EnumMap<>(ArrowKind.class);

    static {
        ArrowKind.ARROWS.forEach(kind -> ARROWS.put(kind, arrow(kind.id(), kind, false)));
        for (ArrowKind kind : ArrowKind.values()) {
            BOLTS.put(kind, arrow(kind.bolt(), kind, true));
        }
    }

    private static DeferredHolder<EntityType<?>, EntityType<CombatArrow>> arrow(String id, ArrowKind kind, boolean bolt) {
        return ENTITIES.register(id, () -> EntityType.Builder.<CombatArrow>of((type, level) -> new CombatArrow(type, level, kind, bolt), MobCategory.MISC)
                .sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20).build(id));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownSpear>> THROWN_SPEAR = ENTITIES.register("thrown_spear", () -> EntityType.Builder.<ThrownSpear>of(ThrownSpear::new, MobCategory.MISC)
            .sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20).build("thrown_spear"));

    private ModEntities() {
    }
}
