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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The plan of the world that's running right now. */
public record WorldPlan(Plan plan, Climate climate, Map<Long, ChunkPos> villages) {
    public static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, Terrain.id("overworld"));
    private static final int ROUGHEST = 18;
    private static volatile WorldPlan current;

    public static WorldPlan make(long seed, Shape shape) {
        Plan plan = new Plan(seed, shape);
        return new WorldPlan(plan, new Climate(plan, seed), new ConcurrentHashMap<>());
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

    /** The gentlest of many possible spots for a village in this square of the world, and the same one every time. */
    public ChunkPos village(int squareX, int squareZ, int spacing, int room, long salt) {
        return villages.computeIfAbsent(ChunkPos.asLong(squareX, squareZ), key -> {
            RandomSource random = RandomSource.create(Mth.getSeed(squareX, 11, squareZ) ^ salt * 0x9E3779B97F4A7C15L);
            record Spot(ChunkPos chunk, int uneven) {
            }
            List<Spot> spots = new ArrayList<>();
            for (int i = 0; i < 24; i++) {
                ChunkPos chunk = new ChunkPos(squareX * spacing + random.nextInt(room), squareZ * spacing + random.nextInt(room));
                spots.add(new Spot(chunk, plan.uneven(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())));
            }
            spots.sort(Comparator.comparingInt(Spot::uneven));
            return spots.stream().limit(6).filter(spot -> !plan.isWet(spot.chunk.getMiddleBlockX(), spot.chunk.getMiddleBlockZ(), 40)).findFirst().orElse(spots.getFirst()).chunk;
        });
    }

    /** Some mountains have no gentle spot at all. Then there's no village, and no road to it either. */
    public boolean allowsVillage(int x, int z) {
        return plan.uneven(x, z) <= ROUGHEST;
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
        public boolean allowsVillage(int x, int z) {
            return plan.uneven(x, z) <= ROUGHEST;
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
