package com.rhyslos.terrain.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.registry.GiantClamBlock;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.sea.ModSea;
import com.rhyslos.terrain.sea.SeaAnimal;
import com.rhyslos.terrain.sea.Species;
import com.rhyslos.terrain.trees.TreeShape;
import com.rhyslos.terrain.wild.ModWild;
import com.rhyslos.terrain.wild.WildAnimal;
import com.rhyslos.terrain.wild.WildSpecies;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import java.util.concurrent.atomic.LongAdder;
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

    /** Every stream that starts in the hills gets all the way down to a large river, a lake or the sea. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void streamsArrive(GameTestHelper helper) {
        int wide = 1000;
        int arrived = 0;
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            boolean[] seen = new boolean[wide * wide];
            for (int i = 0; i < seen.length; i++) {
                if (seen[i] || plan.water(i % wide, i / wide) <= Shape.SEA) {
                    continue;
                }
                ArrayDeque<Integer> next = new ArrayDeque<>(List.of(i));
                seen[i] = true;
                boolean arrives = false;
                while (!next.isEmpty()) {
                    int here = next.poll();
                    for (int side = 0; side < 9; side++) {
                        int x = here % wide + side % 3 - 1;
                        int z = here / wide + side / 3 - 1;
                        // What goes on outside the square could arrive there.
                        if (x < 0 || z < 0 || x >= wide || z >= wide || plan.water(x, z) == Shape.SEA || plan.inland(x, z) < 0) {
                            arrives = true;
                        } else if (plan.water(x, z) > Shape.SEA && !seen[z * wide + x]) {
                            seen[z * wide + x] = true;
                            next.add(z * wide + x);
                        }
                    }
                }
                helper.assertTrue(arrives, "A stream in " + seed + " stops in the middle of nowhere, near " + i % wide + " " + i / wide);
                arrived++;
            }
        }
        LogUtils.getLogger().info("{} streams arrive", arrived);
        helper.assertTrue(arrived > 1, "Hardly any streams");
        helper.succeed();
    }

    /** There has to be enough open land to live on, and mountains to look at. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void thereIsRoomToLive(GameTestHelper helper) {
        int land = 0;
        int gentle = 0;
        int high = 0;
        int lakes = 0;
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            for (int x = -3000; x < 3000; x += 75) {
                for (int z = -3000; z < 3000; z += 75) {
                    int low = 999;
                    int top = 0;
                    for (int side = 0; side < 9; side++) {
                        int y = plan.groundQuick(x + side % 3 * 20 - 20, z + side / 3 * 20 - 20);
                        low = Math.min(low, y);
                        top = Math.max(top, y);
                    }
                    if (plan.waterQuick(x, z) != Tile.DRY) {
                        lakes += plan.lake(x, z) < -20 ? 1 : 0;
                    } else {
                        land++;
                        gentle += top - low <= 12 ? 1 : 0;
                        high += top > 130 ? 1 : 0;
                    }
                }
            }
        }
        LogUtils.getLogger().info("Of {} places on land {} are gentle and {} are in the mountains, and {} are in a lake", land, gentle, high, lakes);
        helper.assertTrue(gentle > land * 0.38 && gentle < land * 0.75, "Gentle land is " + gentle + " of " + land);
        helper.assertTrue(high > land * 0.03, "Mountains are only " + high + " of " + land);
        helper.assertTrue(lakes > 10, "Hardly any lakes");
        helper.succeed();
    }

    /** The plains and the Riverlands cover about as much of the land as they should, and the plains are gentle. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void thereAreOpenPlains(GameTestHelper helper) {
        int land = 0;
        int plains = 0;
        int rivers = 0;
        int rough = 0;
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            for (int x = -5000; x < 5000; x += 100) {
                for (int z = -5000; z < 5000; z += 100) {
                    if (plan.groundQuick(x, z) < Shape.SEA) {
                        continue;
                    }
                    land++;
                    rivers += plan.riverlands(x, z) > 0.5 ? 1 : 0;
                    if (plan.plains(x, z) > 0.9) {
                        plains++;
                        rough += Math.abs(plan.groundQuick(x + 10, z) - plan.groundQuick(x - 10, z)) > 9 ? 1 : 0;
                    }
                }
            }
        }
        LogUtils.getLogger().info("Of {} places {} are plains, {} of those are rough, and {} are in the Riverlands", land, plains, rough, rivers);
        helper.assertTrue(plains > land * 0.05 && plains < land * 0.18, "Plains are " + plains + " of " + land);
        helper.assertTrue(rivers > land * 0.03 && rivers < land * 0.12, "Riverlands are " + rivers + " of " + land);
        helper.assertTrue(rough < plains * 0.05, rough + " of " + plains + " places on the plains are steep");
        helper.succeed();
    }

    /** There are dwarven cities to find, they're large enough, and none of them is under the lava. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void dwarvenCitiesExist(GameTestHelper helper) {
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            int[] middle = plan.nearestCity(0, 0, 10);
            helper.assertTrue(middle != null, "No dwarven city in " + seed);
            Plan.Dwarven hall = plan.dwarves(middle[0], middle[2]).stream().filter(Plan.Dwarven::city).findFirst().orElse(null);
            helper.assertTrue(hall != null && hall.longest() >= 78 && hall.wide() >= 44 && hall.floor() >= -115, "A dwarven city in " + seed + " is wrong: " + hall);
            for (int along = -50; along <= 50; along += 5) {
                int x = hall.x() + (hall.alongX() ? along : 0);
                int z = hall.z() + (hall.alongX() ? 0 : along);
                helper.assertTrue(plan.hall(plan.tile(x, z), x, hall.floor() + 5, z) < 0, "The street in a dwarven city in " + seed + " goes into the rock");
            }
        }
        helper.succeed();
    }

    /** Every trench is deep and wide enough, and lies where the sea around it is the right depth. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void trenchesAreDeep(GameTestHelper helper) {
        int found = 0;
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            for (int x = -6000; x < 6000; x += 1450) {
                for (int z = -6000; z < 6000; z += 1450) {
                    int[] middle = plan.reefIn(x, z);
                    if (middle == null) {
                        continue;
                    }
                    found++;
                    int deepest = 99;
                    int rim = 0;
                    int around = 0;
                    int inside = 0;
                    for (int dx = -510; dx <= 510; dx += 5) {
                        for (int dz = -510; dz <= 510; dz += 5) {
                            double out = plan.reef(middle[0] + dx, middle[1] + dz);
                            int ground = plan.groundQuick(middle[0] + dx, middle[1] + dz);
                            deepest = Math.min(deepest, out < 0 ? ground : 99);
                            inside += out < 0 ? 1 : 0;
                            if (out > 2 && out < 12) {
                                rim++;
                                around += ground;
                            }
                        }
                    }
                    String where = " in " + seed + " at " + middle[0] + " " + middle[1];
                    helper.assertTrue(deepest < -94 && deepest > -106, "A trench is only down to " + deepest + where);
                    helper.assertTrue(inside * 25 > 9000, "A trench covers only " + inside * 25 + " blocks" + where);
                    helper.assertTrue(around / rim > 2 && around / rim < 30, "The sea around a trench is at " + around / rim + where);
                }
            }
        }
        LogUtils.getLogger().info("{} trenches", found);
        helper.assertTrue(found > 3, "Only " + found + " trenches");
        helper.succeed();
    }

    /** A clam that's open a little gives its pearl, and then it's closed. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void clamsGivePearls(GameTestHelper helper) {
        BlockPos spot = new BlockPos(1, 2, 1);
        helper.setBlock(spot.below(), Blocks.SAND);
        helper.setBlock(spot, ModBlocks.GIANT_CLAM.get().defaultBlockState().setValue(GiantClamBlock.SHELL, GiantClamBlock.Shell.DROWSY));
        helper.useBlock(spot);
        helper.assertBlockProperty(spot, GiantClamBlock.SHELL, GiantClamBlock.Shell.OPEN);
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(spot, GiantClamBlock.SHELL, GiantClamBlock.Shell.CLOSED);
            helper.assertItemEntityPresent(Items.ENDER_PEARL, spot, 3);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    /** Every animal swims around in a tank without getting out of it, hurt or stuck in the wall. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void seaAnimalsLive(GameTestHelper helper) {
        var level = helper.getLevel();
        // High up, where nothing from the other tests is in the way.
        // Inside one chunk, since the ones around it may be standing still.
        BlockPos corner = new ChunkPos(helper.absolutePos(new BlockPos(3, 0, 3))).getBlockAt(0, helper.absolutePos(new BlockPos(0, 90, 0)).getY(), 0);
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(15, 9, 15))) {
            boolean wall = pos.getX() == corner.getX() || pos.getX() == corner.getX() + 15 || pos.getZ() == corner.getZ() || pos.getZ() == corner.getZ() + 15 || pos.getY() == corner.getY();
            level.setBlock(pos, (wall ? Blocks.GLASS : pos.getY() == corner.getY() + 9 ? Blocks.AIR : Blocks.WATER).defaultBlockState(), 2 | 16);
        }
        List<SeaAnimal> animals = Arrays.stream(Species.values()).map(species -> {
            SeaAnimal animal = ModSea.type(species).create(level);
            animal.moveTo(corner.getX() + 4 + species.ordinal() % 5 * 2, corner.getY() + 3, corner.getZ() + 4 + species.ordinal() / 5 * 2, 0, 0);
            animal.setPersistenceRequired();
            level.addFreshEntity(animal);
            return animal;
        }).toList();
        Map<SeaAnimal, net.minecraft.world.phys.Vec3> starts = new java.util.HashMap<>();
        animals.forEach(animal -> starts.put(animal, animal.position()));
        helper.runAfterDelay(300, () -> {
            for (SeaAnimal animal : animals) {
                String name = animal.species().id();
                helper.assertTrue(animal.isAlive() && animal.getHealth() == animal.getMaxHealth(), name + " was hurt");
                helper.assertTrue(animal.isInWater(), name + " got out of the water, to " + animal.position().subtract(corner.getCenter()));
            }
            long still = animals.stream().filter(animal -> animal.position().distanceTo(starts.get(animal)) < 0.3).count();
            helper.assertTrue(still < 7, still + " of them never moved");
            animals.forEach(SeaAnimal::discard);
            BlockPos.betweenClosedStream(corner, corner.offset(15, 9, 15)).map(BlockPos::immutable).toList().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
            helper.succeed();
        });
    }

    /** Beavers want both water and trees, and otters just water. */
    @GameTest(template = "empty")
    public static void beaversLiveByTreesAndWater(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 150, 0));
        helper.assertTrue(!WildAnimal.isByWater(level, pos) && !WildAnimal.isByTrees(level, pos), "There's nothing here yet");
        BlockPos water = pos.offset(5, -1, 2);
        level.setBlock(water, Blocks.WATER.defaultBlockState(), 2 | 16);
        helper.assertTrue(WildAnimal.isByWater(level, pos), "The water wasn't found");
        List<BlockPos> leaves = BlockPos.betweenClosedStream(pos.offset(-12, 4, -6), pos.offset(-4, 4, 6)).map(BlockPos::immutable).toList();
        leaves.forEach(leaf -> level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState(), 2 | 16));
        helper.assertTrue(WildAnimal.isByTrees(level, pos), "The trees weren't found");
        leaves.forEach(leaf -> level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 2 | 16));
        level.setBlock(water, Blocks.AIR.defaultBlockState(), 2 | 16);
        helper.succeed();
    }

    /** Wild animals live, birds come down again, and a stag and a doe have a fawn. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void wildAnimalsLive(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos corner = new ChunkPos(helper.absolutePos(new BlockPos(3, 0, 3))).getBlockAt(0, helper.absolutePos(new BlockPos(0, 120, 0)).getY(), 0);
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(15, 7, 15))) {
            boolean wall = pos.getX() == corner.getX() || pos.getX() == corner.getX() + 15 || pos.getZ() == corner.getZ() || pos.getZ() == corner.getZ() + 15 || pos.getY() == corner.getY() + 7;
            level.setBlock(pos, (pos.getY() == corner.getY() ? Blocks.GRASS_BLOCK : wall ? Blocks.GLASS : Blocks.AIR).defaultBlockState(), 2 | 16);
        }
        List<WildAnimal> animals = Arrays.stream(WildSpecies.values()).map(species -> {
            WildAnimal animal = ModWild.type(species).create(level);
            animal.moveTo(corner.getX() + 3 + species.ordinal() % 5 * 2.4, corner.getY() + 1, corner.getZ() + 3 + species.ordinal() / 5 * 3, 0, 0);
            level.addFreshEntity(animal);
            return animal;
        }).toList();
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        animals.get(0).setInLove(player);
        animals.get(1).setInLove(player);
        helper.runAfterDelay(300, () -> {
            for (WildAnimal animal : animals) {
                helper.assertTrue(animal.isAlive() && animal.getHealth() == animal.getMaxHealth(), animal.species().id() + " was hurt");
            }
            var all = level.getEntitiesOfClass(WildAnimal.class, new net.minecraft.world.phys.AABB(corner).inflate(20));
            helper.assertTrue(all.stream().anyMatch(animal -> animal.isBaby() && animal.species().isDeer()), "The deer had no fawn");
            all.forEach(WildAnimal::discard);
            BlockPos.betweenClosedStream(corner, corner.offset(15, 7, 15)).map(BlockPos::immutable).toList().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
            helper.succeed();
        });
    }

    /** Monuments stand on the sea floor, also when they're put together again after a world is opened. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void monumentsStandOnTheSeaFloor(GameTestHelper helper) {
        WorldPlan before = WorldPlan.current();
        WorldPlan world = WorldPlan.make(1, Shape.DEFAULT);
        WorldPlan.use(world);
        try {
            int looked = 0;
            for (int x = -4000; x < 4000 && looked < 12; x += 160) {
                for (int z = -4000; z < 4000 && looked < 12; z += 160) {
                    int floor = world.plan().groundQuick(x + 29, z + 29);
                    if (world.plan().inland(x + 29, z + 29) > -0.3 || floor > 32 || !world.plan().isLevelSeaFloor(x + 29, z + 29)) {
                        continue;
                    }
                    looked++;
                    var monument = new OceanMonumentPieces.MonumentBuilding(RandomSource.create(5), x, z, Direction.NORTH);
                    int bottom = monument.getBoundingBox().minY();
                    helper.assertTrue(bottom < 39 && Math.abs(bottom - floor) < 22, "A monument starts at " + bottom + " and the sea floor is at " + floor);
                }
            }
            helper.assertTrue(looked > 3, "Found hardly any deep sea");
        } finally {
            WorldPlan.use(before);
        }
        helper.succeed();
    }

    /** The ground is whole where the land is gentle, and caves aren't wetter than in Minecraft's own worlds. */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void cavesAreDryAndTheGroundIsWhole(GameTestHelper helper) {
        WorldPlan before = WorldPlan.current();
        WorldPlan.use(WorldPlan.make(1, Shape.DEFAULT));
        try {
            double[] ours = caves(helper, WorldPlan.SETTINGS, WorldPlan.TALL);
            double[] normal = caves(helper, NoiseGeneratorSettings.OVERWORLD, 384);
            LogUtils.getLogger().info("Holes in 1000 blocks of gentle land: {} here, {} in Minecraft's own. Flooded caves: {}% here, {}% in Minecraft's own", String.format("%.1f", ours[0]), String.format("%.1f", normal[0]),
                    String.format("%.1f", ours[1]), String.format("%.1f", normal[1]));
            helper.assertTrue(ours[0] < normal[0] * 0.7, "There are " + ours[0] + " holes in the ground, and Minecraft has " + normal[0]);
            helper.assertTrue(ours[1] < normal[1] * 1.5 + 6, ours[1] + "% of the caves are flooded, and in Minecraft it's " + normal[1]);
        } finally {
            WorldPlan.use(before);
        }
        helper.succeed();
    }

    /** Holes at least 2 deep in 1000 blocks of gentle land, and how many percent of the open space down to 50 blocks under land is water. */
    private static double[] caves(GameTestHelper helper, ResourceKey<NoiseGeneratorSettings> key, int tall) {
        var registries = helper.getLevel().registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(key);
        var source = MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
        var generator = new NoiseBasedChunkGenerator(source, settings);
        LevelHeightAccessor height = LevelHeightAccessor.create(tall == WorldPlan.TALL ? WorldPlan.BOTTOM : -64, tall);
        LongAdder holes = new LongAdder();
        LongAdder all = new LongAdder();
        LongAdder wet = new LongAdder();
        LongAdder open = new LongAdder();
        // Many places spread out, since caves come in groups, so a few places say more about luck than about the land.
        IntStream.range(0, 4800).parallel().forEach(i -> {
            int x = (i % 80 - 40) * 161;
            int z = (i / 80 - 30) * 157;
            int[] around = new int[9];
            for (int side = 0; side < 9; side++) {
                var column = generator.getBaseColumn(x + side % 3 * 9 - 9, z + side / 3 * 9 - 9, height, state);
                int y = height.getMaxBuildHeight() - 1;
                while (y > -60 && !column.getBlock(y).blocksMotion()) {
                    y--;
                }
                around[side] = y + 1;
            }
            int[] sorted = around.clone();
            Arrays.sort(sorted);
            if (sorted[4] < 65) {
                return;
            }
            var column = generator.getBaseColumn(x, z, height, state);
            for (int y = around[4] - 6; y > sorted[4] - 50; y--) {
                var block = column.getBlock(y);
                open.add(block.isAir() || !block.getFluidState().isEmpty() ? 1 : 0);
                wet.add(block.getFluidState().isEmpty() ? 0 : 1);
            }
            // The ground is gentle if most of it is at about the same height.
            if (sorted[8] - sorted[4] > 6 || sorted[4] - sorted[3] > 2) {
                return;
            }
            for (int y : around) {
                all.increment();
                holes.add(sorted[4] - y > 6 ? 1 : 0);
            }
        });
        return new double[]{holes.sum() * 1000.0 / Math.max(1, all.sum()), wet.sum() * 100.0 / Math.max(1, open.sum())};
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
            var source = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(Terrain.WORLD).overworld().orElseThrow().generator().getBiomeSource();
            RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
            var generator = new NoiseBasedChunkGenerator(source, settings);
            LevelHeightAccessor height = LevelHeightAccessor.create(WorldPlan.BOTTOM, WorldPlan.TALL);
            int same = 0;
            int all = 0;
            int highest = 0;
            var structures = new StructureManager(helper.getLevel(), new WorldOptions(1, false, false), null) {
                @Override
                public List<StructureStart> startsForStructure(ChunkPos chunk, Predicate<Structure> wanted) {
                    return List.of();
                }
            };
            for (int x = -1800; x <= 1800; x += 150) {
                for (int z = -1800; z <= 1800; z += 150) {
                    // Real chunks, since the generator asks the plan when it's only about the height.
                    var chunk = new ProtoChunk(new ChunkPos(x >> 4, z >> 4), UpgradeData.EMPTY, height, registries.registryOrThrow(Registries.BIOME), null);
                    generator.fillFromNoise(Blender.empty(), state, structures, chunk).join();
                    int real = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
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
            helper.assertTrue(biomes.containsKey("mixed_forest") && biomes.containsKey("stony_shore"), "Something is missing in " + biomes);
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
            long ours = time(helper, WorldPlan.SETTINGS, WorldPlan.TALL);
            long normal = time(helper, NoiseGeneratorSettings.OVERWORLD, 384);
            LogUtils.getLogger().info("{} microseconds for each chunk of our land, and {} for Minecraft's own", ours, normal);
            helper.assertTrue(ours < normal * 1.5, "Our land takes " + ours + " and Minecraft's own only " + normal);
            long biomes = timeBiomes(helper, WorldPlan.SETTINGS, WorldPlan.TALL);
            long normalBiomes = timeBiomes(helper, NoiseGeneratorSettings.OVERWORLD, 384);
            LogUtils.getLogger().info("{} microseconds for the biomes in each chunk, and {} for Minecraft's own", biomes, normalBiomes);
            helper.assertTrue(biomes < normalBiomes * 2, "Our biomes take " + biomes + " and Minecraft's own only " + normalBiomes);
        } finally {
            WorldPlan.use(before);
        }
        helper.succeed();
    }

    private static long timeBiomes(GameTestHelper helper, ResourceKey<NoiseGeneratorSettings> key, int tall) {
        var registries = helper.getLevel().registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(key);
        var preset = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(Terrain.WORLD).overworld().orElseThrow().generator().getBiomeSource();
        var source = key == WorldPlan.SETTINGS ? preset : MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
        var generator = new NoiseBasedChunkGenerator(source, settings);
        LevelHeightAccessor height = LevelHeightAccessor.create(tall == WorldPlan.TALL ? WorldPlan.BOTTOM : -64, tall);
        var structures = new StructureManager(helper.getLevel(), new WorldOptions(1, false, false), null) {
            @Override
            public List<StructureStart> startsForStructure(ChunkPos chunk, Predicate<Structure> wanted) {
                return List.of();
            }
        };
        long start = 0;
        for (int i = 0; i < 180; i++) {
            if (i == 60) {
                start = System.nanoTime();
            }
            var chunk = new ProtoChunk(new ChunkPos(-40 + i % 15, 60 + i / 15), UpgradeData.EMPTY, height, registries.registryOrThrow(Registries.BIOME), null);
            generator.createBiomes(state, Blender.empty(), structures, chunk).join();
        }
        return (System.nanoTime() - start) / 1000 / 120;
    }

    private static long time(GameTestHelper helper, ResourceKey<NoiseGeneratorSettings> key, int tall) {
        var registries = helper.getLevel().registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(key);
        var source = MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
        var generator = new NoiseBasedChunkGenerator(source, settings);
        LevelHeightAccessor height = LevelHeightAccessor.create(tall == WorldPlan.TALL ? WorldPlan.BOTTOM : -64, tall);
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
        helper.assertTrue(highest > 215 && highest <= Shape.DEFAULT.highest(), "The highest mountain is at " + highest);
        helper.succeed();
    }

    /** Mega mountains are high, never higher than they should be, and wide for their height. And there are few of them. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void megaMountainsAreWide(GameTestHelper helper) {
        int found = 0;
        int squares = 0;
        int apart = Shape.DEFAULT.megaApart();
        for (long seed : SEEDS) {
            Plan plan = new Plan(seed, Shape.DEFAULT);
            for (int i = -2; i < 2; i++) {
                for (int j = -2; j < 2; j++) {
                    squares++;
                    int[] middle = plan.megaMountain(i * apart + apart / 2, j * apart + apart / 2);
                    if (middle == null) {
                        continue;
                    }
                    found++;
                    int top = 0;
                    int high = 0;
                    for (int x = -900; x <= 900; x += 20) {
                        for (int z = -900; z <= 900; z += 20) {
                            int y = plan.groundQuick(middle[0] + x, middle[1] + z);
                            top = Math.max(top, y);
                            high += y > 180 ? 1 : 0;
                        }
                    }
                    double across = Math.sqrt(high * 400 / Math.PI) * 2;
                    helper.assertTrue(top > 265 && top <= Shape.DEFAULT.highest(), "A mega mountain in " + seed + " is at " + top);
                    helper.assertTrue(across > 380, "A mega mountain in " + seed + " is only " + across + " blocks across at 180");
                }
            }
        }
        LogUtils.getLogger().info("{} of {} large squares have a mega mountain", found, squares);
        helper.assertTrue(found > 0, "There are no mega mountains");
        helper.succeed();
    }
}
