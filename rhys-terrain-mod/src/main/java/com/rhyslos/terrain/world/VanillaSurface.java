package com.rhyslos.terrain.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.data.worldgen.SurfaceRuleData;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.SurfaceRules;

/** Minecraft's own rules for what the ground is covered with in each biome. */
public enum VanillaSurface implements SurfaceRules.RuleSource {
    INSTANCE;

    public static final MapCodec<VanillaSurface> MAP_CODEC = MapCodec.unit(INSTANCE);
    private static final KeyDispatchDataCodec<VanillaSurface> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);
    private static final SurfaceRules.RuleSource RULES = SurfaceRuleData.overworld();

    @Override
    public KeyDispatchDataCodec<? extends SurfaceRules.RuleSource> codec() {
        return CODEC;
    }

    @Override
    public SurfaceRules.SurfaceRule apply(SurfaceRules.Context context) {
        return RULES.apply(context);
    }
}
