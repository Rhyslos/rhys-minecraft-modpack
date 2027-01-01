package com.rhyslos.terrain.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.trees.TreeShape;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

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
            String[] map = new String[SIDE * SIDE];
            for (int i = 0; i < map.length; i++) {
                int x = (i % SIDE - SIDE / 2) * 16;
                int z = (i / SIDE - SIDE / 2) * 16;
                Holder<Biome> biome = source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(world.plan().ground(x, z)), QuartPos.fromBlock(z), state.sampler());
                map[i] = biome.unwrapKey().orElseThrow().location().getPath();
                biomes.merge(map[i], 1, Integer::sum);
            }
            LogUtils.getLogger().info("Biomes: {}", biomes);
            int[] patches = patches(map);
            LogUtils.getLogger().info("{} of {} patches of land are smaller than 64 by 64 blocks, and they cover {} of {} squares", patches[0], patches[1], patches[2], map.length);
            helper.assertTrue(biomes.size() > 15, "Only these biomes: " + biomes);
        } finally {
            WorldPlan.use(before);
        }
        helper.succeed();
    }

    private static final int SIDE = 260;

    /** How many patches of the same biome are tiny, how many there are, and how many squares the tiny ones cover. Water and beaches are narrow on purpose. */
    private static int[] patches(String[] map) {
        boolean[] seen = new boolean[map.length];
        int[] patch = new int[map.length];
        int tiny = 0;
        int all = 0;
        int squares = 0;
        for (int i = 0; i < map.length; i++) {
            if (seen[i] || map[i].matches(".*(river|ocean|beach|shore).*")) {
                continue;
            }
            int size = 0;
            boolean atEdge = false;
            patch[size++] = i;
            seen[i] = true;
            for (int p = 0; p < size; p++) {
                for (int side : new int[]{1, -1, SIDE, -SIDE}) {
                    int next = patch[p] + side;
                    if (next < 0 || next >= map.length || Math.abs(next % SIDE - patch[p] % SIDE) > 1) {
                        atEdge = true;
                    } else if (!seen[next] && map[next].equals(map[i])) {
                        seen[next] = true;
                        patch[size++] = next;
                    }
                }
            }
            all++;
            if (size < 16 && !atEdge) {
                tiny++;
                squares += size;
            }
        }
        return new int[]{tiny, all, squares};
    }

    /** A taller world takes more work, but it shouldn't be much slower than Minecraft's own. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void landIsMadeFast(GameTestHelper helper) {
        WorldPlan before = WorldPlan.current();
        WorldPlan.use(WorldPlan.make(1, Shape.DEFAULT));
        try {
            long ours = time(helper, WorldPlan.SETTINGS, 624);
            long normal = time(helper, NoiseGeneratorSettings.OVERWORLD, 384);
            LogUtils.getLogger().info("{} microseconds for each chunk of our land, and {} for Minecraft's own", ours, normal);
            helper.assertTrue(ours < normal * 3, "Our land takes " + ours + " and Minecraft's own only " + normal);
        } finally {
            WorldPlan.use(before);
        }
        helper.succeed();
    }

    private static long time(GameTestHelper helper, ResourceKey<NoiseGeneratorSettings> key, int tall) {
        var registries = helper.getLevel().registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(key);
        var source = MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
        var generator = new NoiseBasedChunkGenerator(source, settings);
        LevelHeightAccessor height = LevelHeightAccessor.create(-64, tall);
        // Without any structures. Looking for them would need the server, which is busy waiting for this.
        var structures = new StructureManager(helper.getLevel(), new WorldOptions(1, false, false), null) {
            @Override
            public List<StructureStart> startsForStructure(ChunkPos chunk, Predicate<Structure> wanted) {
                return List.of();
            }
        };
        long start = 0;
        int warm = 60;
        int count = 120;
        for (int i = 0; i < warm + count; i++) {
            if (i == warm) {
                start = System.nanoTime();
            }
            var chunk = new ProtoChunk(new ChunkPos(-80 + i % 15, -60 + i / 15), UpgradeData.EMPTY, height, registries.registryOrThrow(Registries.BIOME), null);
            generator.fillFromNoise(Blender.empty(), state, structures, chunk).join();
        }
        return (System.nanoTime() - start) / 1000 / count;
    }

    /** A sapling becomes a yew, with leaves that stay on. */
    @GameTest(template = "empty")
    public static void yewSaplingsGrow(GameTestHelper helper) {
        if (Terrain.DYNAMIC_TREES) {
            // That mod grows saplings in its own way.
            helper.succeed();
            return;
        }
        // High up, where nothing from the other tests is in the way.
        BlockPos ground = helper.absolutePos(new BlockPos(3, 60, 3));
        var level = helper.getLevel();
        level.setBlockAndUpdate(ground, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(ground.above(), ModBlocks.YEW_SAPLING.get().defaultBlockState().setValue(SaplingBlock.STAGE, 1));
        ModBlocks.YEW_SAPLING.get().advanceTree(level, ground.above(), level.getBlockState(ground.above()), level.random);
        helper.assertTrue(level.getBlockState(ground.above()).is(ModBlocks.YEW_LOG), "The sapling didn't grow");
        helper.assertTrue(level.getBlockState(ground.above()).is(BlockTags.LOGS), "A yew log doesn't count as a log");
        long leaves = BlockPos.betweenClosedStream(ground.offset(-9, 0, -9), ground.offset(9, 14, 9)).filter(pos -> level.getBlockState(pos).is(ModBlocks.YEW_LEAVES)).count();
        helper.assertTrue(leaves > 80, "Only " + leaves + " leaves");
        BlockPos.betweenClosedStream(ground.offset(-10, -6, -10), ground.offset(10, 16, 10)).map(BlockPos::immutable).toList().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
        helper.succeed();
    }

    /** Every kind grows tall, keeps its leaves, and is small enough to be cut down with the survival mod. */
    @GameTest(template = "empty")
    public static void treesAreBig(GameTestHelper helper) {
        for (TreeShape.Kind kind : TreeShape.Kind.values()) {
            for (int seed = 0; seed < 300; seed++) {
                TreeShape tree = TreeShape.grow(kind, seed);
                int tall = tree.leaves().keySet().stream().mapToInt(TreeShape.Spot::y).max().orElse(0);
                helper.assertTrue(tall >= 7 && tall <= 20, kind + " is " + tall + " tall");
                helper.assertTrue(kind == TreeShape.Kind.OLD_YEW || tree.logs().keySet().stream().filter(log -> log.y() == 1).count() == 1, kind + " has a thick trunk");
                helper.assertTrue(tree.logs().size() < 400, kind + " has " + tree.logs().size() + " logs");
                helper.assertTrue(tree.leaves().values().stream().allMatch(far -> far >= 1 && far <= 6), kind + " would lose leaves");
            }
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
            for (int x = -1500; x < 1500; x += 90) {
                for (int z = -1500; z < 1500; z += 90) {
                    helper.assertTrue(plan.above(x, z) < Shape.DEFAULT.treeline() + 10 || plan.trees(x, z) == 0, "Trees too high up");
                }
            }
        }
        LogUtils.getLogger().info("The highest mountain in {} worlds is at {}", SEEDS.length, highest);
        helper.assertTrue(highest > 300 && highest < 545, "The highest mountain is at " + highest);
        helper.succeed();
    }
}
