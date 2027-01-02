package com.rhyslos.terrain.world;

import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.TerrainConfig;
import com.rhyslos.terrain.plan.Climate;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.plan.Way;
import com.rhyslos.terrain.plan.Ways;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.util.List;

/** The plan of the world that's running right now. */
public record WorldPlan(Plan plan, Climate climate) {
    public static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, Terrain.id("overworld"));
    /** Blocks from the bottom of the world to the sky limit, in data/rhys_terrain/dimension_type/overworld.json. */
    public static final int TALL = 688;
    public static final int BOTTOM = -128;
    private static volatile WorldPlan current;

    public static WorldPlan make(long seed, Shape shape) {
        Plan plan = new Plan(seed, shape);
        return new WorldPlan(plan, new Climate(plan, seed));
    }

    /** Comes before any land is made, and after the settings are read. */
    public static void start(MinecraftServer server) {
        LevelStem overworld = server.registries().compositeAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        current = overworld != null && isOurs(overworld.generator()) ? make(server.getWorldData().worldGenOptions().seed(), TerrainConfig.shape()) : null;
        Landscape.setLand(current == null ? null : new ForRoads(current.plan));
        if (current != null && Landscape.roads() != null) {
            current.plan.setWays(new FromRoads(Landscape.roads()));
        }
    }

    public static boolean isOurs(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(SETTINGS);
    }

    public static void clear() {
        current = null;
        Landscape.setLand(null);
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

    /** Some mountains have no gentle spot at all. Then there's no village, and no road to it either. */
    public boolean allowsVillage(int x, int z) {
        return plan.allowsVillage(x, z);
    }

    /** How the land is, for mods that make roads. */
    private record ForRoads(Plan plan) implements Landscape.Land {
        @Override
        public int ground(int x, int z) {
            return plan.ground(x, z);
        }

        @Override
        public int water(int x, int z) {
            int water = plan.water(x, z);
            return water != Tile.DRY ? water : plan.ground(x, z) < Shape.SEA ? Shape.SEA : Landscape.DRY;
        }

        @Override
        public int roughGround(int x, int z) {
            return plan.groundQuick(x, z);
        }

        @Override
        public int roughWater(int x, int z) {
            int water = plan.waterQuick(x, z);
            return water == Tile.DRY ? Landscape.DRY : water;
        }

        @Override
        public boolean allowsVillage(int x, int z) {
            return plan.allowsVillage(x, z);
        }
    }

    /** The roads from other mods, for the plan. */
    private record FromRoads(Landscape.Roads roads) implements Ways {
        @Override
        public List<Way> near(int minX, int minZ, int maxX, int maxZ) {
            return roads.near(minX, minZ, maxX, maxZ).stream()
                    .map(way -> new Way(way.x(), way.z(), way.y(), way.open(), way.shape(), way.minX(), way.minZ(), way.maxX(), way.maxZ())).toList();
        }

        @Override
        public boolean isReady() {
            return roads.isReady();
        }
    }
}
