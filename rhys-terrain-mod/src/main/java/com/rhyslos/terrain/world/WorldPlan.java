package com.rhyslos.terrain.world;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.TerrainConfig;
import com.rhyslos.terrain.plan.Climate;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/** The plan of the world that's running right now. */
public record WorldPlan(Plan plan, Climate climate) {
    public static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, Terrain.id("overworld"));
    private static volatile WorldPlan current;

    public static WorldPlan make(long seed, Shape shape) {
        Plan plan = new Plan(seed, shape);
        return new WorldPlan(plan, new Climate(plan, seed));
    }

    /** Comes before any land is made, and after the settings are read. */
    public static void start(MinecraftServer server) {
        LevelStem overworld = server.registries().compositeAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        current = overworld != null && isOurs(overworld.generator()) ? make(server.getWorldData().worldGenOptions().seed(), TerrainConfig.shape()) : null;
    }

    public static boolean isOurs(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(SETTINGS);
    }

    public static void clear() {
        current = null;
    }

    /** Only for tests, which run in a flat world. */
    public static void use(WorldPlan plan) {
        current = plan;
    }

    /** Null in worlds that don't use this mod's world type. */
    public static WorldPlan current() {
        return current;
    }

    /** The plan for land that's being made, or null if this isn't our overworld. */
    public static Plan of(WorldGenLevel level) {
        WorldPlan plan = current;
        return plan != null && level.getLevel().dimension() == Level.OVERWORLD && isOurs(level.getLevel().getChunkSource().getGenerator()) ? plan.plan : null;
    }
}
