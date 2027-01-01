package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.temperature.Climate;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Set;

/** Only signs that tell how you're doing. What the temperature does to you is in TemperatureEvents. */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Survival.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> COLD = sign("cold", 0x4F8FE0);
    public static final DeferredHolder<MobEffect, MobEffect> FREEZING = sign("freezing", 0x7FD0FF);
    public static final DeferredHolder<MobEffect, MobEffect> HOT = sign("hot", 0xF0A030);
    public static final DeferredHolder<MobEffect, MobEffect> BURNING = sign("burning", 0xE04828);
    public static final List<DeferredHolder<MobEffect, MobEffect>> TEMPERATURE = List.of(COLD, FREEZING, HOT, BURNING);

    private ModEffects() {
    }

    private static DeferredHolder<MobEffect, MobEffect> sign(String name, int colour) {
        return EFFECTS.register(name, () -> new Sign(colour));
    }

    /** The one that belongs to a temperature, or null when it's comfortable. */
    public static DeferredHolder<MobEffect, MobEffect> of(float temperature) {
        return temperature < Climate.FREEZING ? FREEZING : temperature < Climate.COLD ? COLD : temperature > Climate.BURNING ? BURNING : temperature > Climate.HOT ? HOT : null;
    }

    private static class Sign extends MobEffect {
        Sign(int colour) {
            super(MobEffectCategory.HARMFUL, colour);
        }

        /** Milk doesn't make you warm. */
        @Override
        public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
        }
    }
}
