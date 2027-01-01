package com.rhyslos.terrain.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.TreeMap;

/** Checks the plan, and that Minecraft builds what was planned. */
@GameTestHolder(Terrain.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerrainTests {
    private static final long[] SEEDS = {1, 2, 3, 12345, -77};

    private TerrainTests() {
    }

    /** Whichever land is visited first, the rest has to come out the same. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void orderDoesNotMatter(GameTestHelper helper) {
        for (long seed : SEEDS) {
            Plan one = new Plan(seed, Shape.DEFAULT);
            Plan other = new Plan(seed, Shape.DEFAULT);
            for (int i = 0; i < 400; i++) {
                one.height(i % 20 * 64, i / 20 * 64);
            }
            for (int i = 399; i >= 0; i--) {
                int x = i % 20 * 64 + i % 64;
                int z = i / 20 * 64 + i * 7 % 64;
                helper.assertTrue(one.height(x, z) == other.height(x, z) && one.water(x, z) == other.water(x, z), "Different land at " + x + " " + z);
            }
        }
        helper.succeed();
    }

    /** Water has ground or other water on every side, so it can't run out. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void riversDoNotLeak(GameTestHelper helper) {
        int wet = 0;
        int leaks = 0;
        String first = "";
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            for (int x = -600; x < 600; x++) {
                for (int z = -600; z < 600; z++) {
                    int water = plan.water(x, z);
                    if (water == Tile.DRY) {
                        continue;
                    }
                    wet++;
                    int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] side : sides) {
                        int beside = plan.water(x + side[0], z + side[1]);
                        if (beside == Tile.DRY && plan.ground(x + side[0], z + side[1]) < water && water > Shape.SEA) {
                            leaks++;
                            first = first.isEmpty() ? "seed " + seed + " at " + x + " " + water + " " + z : first;
                        }
                    }
                }
            }
        }
        LogUtils.getLogger().info("{} leaks in {} blocks of river, first {}", leaks, wet, first);
        helper.assertTrue(wet > 2000, "Hardly any rivers");
        helper.assertTrue(leaks == 0, leaks + " leaks, first with " + first);
        helper.succeed();
    }

    /** Asks Minecraft's own generator how high the land is, and compares with the plan. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void minecraftFollowsThePlan(GameTestHelper helper) {
        WorldPlan before = WorldPlan.current();
        WorldPlan world = WorldPlan.make(1, Shape.DEFAULT);
        WorldPlan.use(world);
        try {
            var registries = helper.getLevel().registryAccess();
            var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(WorldPlan.SETTINGS);
            var source = MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
            RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
            var generator = new NoiseBasedChunkGenerator(source, settings);
            LevelHeightAccessor height = LevelHeightAccessor.create(-64, 624);
            int same = 0;
            int all = 0;
            int highest = 0;
            for (int x = -1800; x <= 1800; x += 150) {
                for (int z = -1800; z <= 1800; z += 150) {
                    int real = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, state) - 1;
                    all++;
                    same += Math.abs(real - world.plan().ground(x, z)) <= 1 ? 1 : 0;
                    highest = Math.max(highest, real);
                }
            }
            LogUtils.getLogger().info("{} of {} places are as high as planned, the highest at {}", same, all, highest);
            helper.assertTrue(same > all * 0.93, "Only " + same + " of " + all + " places are as high as planned");

            Map<String, Integer> biomes = new TreeMap<>();
            for (int x = -6000; x < 6000; x += 64) {
                for (int z = -6000; z < 6000; z += 64) {
                    Holder<Biome> biome = source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(world.plan().ground(x, z)), QuartPos.fromBlock(z), state.sampler());
                    biomes.merge(biome.unwrapKey().orElseThrow().location().getPath(), 1, Integer::sum);
                }
            }
            LogUtils.getLogger().info("Biomes: {}", biomes);
            helper.assertTrue(biomes.size() > 20, "Only these biomes: " + biomes);
        } finally {
            WorldPlan.use(before);
        }
        helper.succeed();
    }

    /** Mountains stay under the sky limit, and trees stop on their way up. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void mountainsHaveLimits(GameTestHelper helper) {
        int highest = 0;
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            for (int x = -9000; x < 9000; x += 100) {
                for (int z = -9000; z < 9000; z += 100) {
                    highest = Math.max(highest, plan.groundQuick(x, z));
                }
            }
            for (int x = -3000; x < 3000; x += 90) {
                for (int z = -3000; z < 3000; z += 90) {
                    helper.assertTrue(plan.above(x, z) < Shape.DEFAULT.treeline() + 10 || plan.trees(x, z) == 0, "Trees too high up");
                }
            }
        }
        LogUtils.getLogger().info("The highest mountain in {} worlds is at {}", SEEDS.length, highest);
        helper.assertTrue(highest > 300 && highest < 545, "The highest mountain is at " + highest);
        helper.succeed();
    }
}
