package com.rhyslos.terrain.world;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.sea.ModSea;
import com.rhyslos.terrain.sea.SeaAnimal;
import com.rhyslos.terrain.sea.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.AquaticFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Everything that grows and stands on the sea floor, in each of the areas. One chunk at a time. */
public class SeaFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<Biome> KELP = biome("kelp_forest");
    public static final ResourceKey<Biome> SEAGRASS = biome("seagrass_meadow");
    public static final ResourceKey<Biome> ROCKS = biome("rocky_reef");
    public static final ResourceKey<Biome> CORAL = biome("coral_garden");
    public static final ResourceKey<Biome> DEEP = biome("the_deep");
    private static final Block[] STONES = {Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.TUFF, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE};

    public SeaFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, Terrain.id(name));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Plan plan = WorldPlan.of(level);
        if (plan == null) {
            return false;
        }
        RandomSource random = context.random();
        ChunkPos chunk = new ChunkPos(context.origin());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int top = plan.top(x, z);
                if (top > Shape.SEA - 4) {
                    continue;
                }
                Holder<Biome> biome = level.getBiome(pos.set(x, top, z));
                // Thick in some places and open in others, like everything else that grows.
                double patch = 0.5 + 0.5 * Math.sin(x / 11.0 + 2 * Math.sin(z / 17.0)) * Math.cos(z / 12.0 + 2 * Math.cos(x / 19.0));
                if (biome.is(KELP)) {
                    kelp(level, pos, x, top, z, 0.05 + 0.3 * patch, random);
                } else if (biome.is(SEAGRASS)) {
                    grass(level, pos, x, top, z, 0.25 + 0.6 * patch, random);
                } else if (biome.is(ROCKS)) {
                    rock(level, plan, pos, x, top, z, random);
                } else if (biome.is(CORAL)) {
                    if (random.nextDouble() < 0.05 + 0.3 * patch) {
                        ReefFeature.coral(level, pos, x, top, z, random, 4);
                    } else if (random.nextInt(14) == 0) {
                        pickle(level, pos, x, top, z, random);
                    } else {
                        grass(level, pos, x, top, z, 0.1, random);
                    }
                } else if (biome.is(DEEP)) {
                    deep(level, pos, x, top, z, random);
                }
            }
        }
        int x = chunk.getMinBlockX() + random.nextInt(16);
        int z = chunk.getMinBlockZ() + random.nextInt(16);
        int top = plan.top(x, z);
        if (top > Shape.SEA - 6) {
            return true;
        }
        Holder<Biome> biome = level.getBiome(pos.set(x, top, z));
        if (biome.is(ROCKS) && random.nextInt(4) == 0) {
            arch(level, plan, x, z, random);
        } else if (biome.is(CORAL)) {
            if (random.nextInt(2) == 0) {
                level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(AquaticFeatures.WARM_OCEAN_VEGETATION).place(level, context.chunkGenerator(), random, new BlockPos(x, top + 1, z));
            }
            if (random.nextInt(3) == 0) {
                anemone(level, x, top, z, random);
            }
        } else if (biome.is(DEEP) && random.nextInt(9) == 0) {
            vent(level, plan, pos, x, z, random);
        }
        return true;
    }

    private static boolean isWater(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.WATER);
    }

    private static void kelp(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, double many, RandomSource random) {
        if (random.nextDouble() > many) {
            grass(level, pos, x, top, z, 0.12, random);
            return;
        }
        // Most of it reaches almost to the surface.
        int tall = Math.min(Shape.SEA - top - 1 - random.nextInt(4), 8 + random.nextInt(20));
        if (tall < 2 || !level.getBlockState(pos.set(x, top, z)).blocksMotion()) {
            return;
        }
        for (int up = 1; up <= tall; up++) {
            if (!isWater(level, pos.set(x, top + up, z)) || !isWater(level, pos.set(x, top + up + 1, z))) {
                return;
            }
            level.setBlock(pos.set(x, top + up, z), up < tall ? Blocks.KELP_PLANT.defaultBlockState() : Blocks.KELP.defaultBlockState().setValue(KelpBlock.AGE, 20 + random.nextInt(5)), Block.UPDATE_CLIENTS);
        }
    }

    private static void grass(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, double many, RandomSource random) {
        if (random.nextDouble() > many || !isWater(level, pos.set(x, top + 1, z)) || !Blocks.SEAGRASS.defaultBlockState().canSurvive(level, pos)) {
            return;
        }
        if (random.nextInt(3) == 0 && isWater(level, pos.set(x, top + 2, z))) {
            BlockState tall = Blocks.TALL_SEAGRASS.defaultBlockState();
            level.setBlock(pos.set(x, top + 1, z), tall.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS);
            level.setBlock(pos.set(x, top + 2, z), tall.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        } else {
            level.setBlock(pos.set(x, top + 1, z), Blocks.SEAGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void pickle(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, RandomSource random) {
        if (isWater(level, pos.set(x, top + 1, z))) {
            level.setBlock(pos, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(4)).setValue(SeaPickleBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
        }
    }

    private static BlockState stone(int x, int y, int z) {
        // The same kind a few blocks at a time.
        return STONES[(int) Math.floorMod(Mth.getSeed(x >> 1, y >> 1, z >> 1) >> 16, (long) STONES.length)].defaultBlockState();
    }

    /** The rocks themselves are a part of the land. This gives them stone on the outside, with weeds on top. */
    private static void rock(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos pos, int x, int top, int z, RandomSource random) {
        int low = Math.min(Math.min(plan.top(x + 2, z), plan.top(x - 2, z)), Math.min(plan.top(x, z + 2), plan.top(x, z - 2)));
        if (top - low < 2) {
            kelp(level, pos, x, top, z, 0.05, random);
            return;
        }
        for (int y = top; y >= Math.max(low, top - 7); y--) {
            level.setBlock(pos.set(x, y, z), stone(x, y, z), Block.UPDATE_CLIENTS);
        }
        int luck = random.nextInt(100);
        if (luck < 7) {
            pickle(level, pos, x, top, z, random);
        } else if (luck < 17) {
            kelp(level, pos, x, top, z, 1, random);
        } else if (luck < 24 && isWater(level, pos.set(x, top + 1, z))) {
            level.setBlock(pos, (luck % 2 == 0 ? Blocks.HORN_CORAL_FAN : Blocks.TUBE_CORAL_FAN).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** A gate of rock that large animals can swim through. Now and then someone has hidden a chest under it. */
    private static void arch(WorldGenLevel level, Plan plan, int x, int z, RandomSource random) {
        double turn = random.nextDouble() * Math.PI;
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        double wide = 5 + random.nextDouble() * 4;
        double high = wide * (0.8 + random.nextDouble() * 0.5);
        int floor = Math.min(plan.top((int) (x + cos * wide), (int) (z + sin * wide)), plan.top((int) (x - cos * wide), (int) (z - sin * wide)));
        if (floor + high > Shape.SEA - 5) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double t = -0.15; t <= Math.PI + 0.15; t += 0.09) {
            double along = Math.cos(t) * wide;
            double up = Math.sin(t) * high;
            // Thick at the feet.
            double thick = 1.5 + 1.2 * Math.abs(Math.cos(t)) + 0.4 * Math.sin(t * 7 + x);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        if (dx * dx + dy * dy + dz * dz > thick * thick) {
                            continue;
                        }
                        pos.set(x + along * cos + dx, floor + up + dy, z + along * sin + dz);
                        if (!level.getFluidState(pos).isEmpty()) {
                            level.setBlock(pos, stone(pos.getX(), pos.getY(), pos.getZ()), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
        if (random.nextInt(7) == 0) {
            pos.set(x, plan.top(x, z) + 1, z);
            if (isWater(level, pos)) {
                level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                RandomizableContainer.setBlockEntityLootTable(level, random, pos, BuiltInLootTables.SHIPWRECK_SUPPLY);
            }
        }
    }

    /** An anemone with a pair of clownfish that always stay there. */
    static boolean anemone(WorldGenLevel level, int x, int top, int z, RandomSource random) {
        BlockPos pos = new BlockPos(x, top + 1, z);
        if (!isWater(level, pos) || !isWater(level, pos.above()) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
        }
        level.setBlock(pos, ModBlocks.SEA_ANEMONE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int i = 0; i < 2; i++) {
            SeaAnimal fish = ModSea.type(Species.CLOWNFISH).create(level.getLevel());
            if (fish != null) {
                fish.moveTo(pos.getX() + 0.3 + 0.4 * i, pos.getY() + 0.8, pos.getZ() + 0.5, random.nextFloat() * 360, 0);
                fish.setPersistenceRequired();
                level.addFreshEntity(fish);
            }
        }
        return true;
    }

    /** Bare and dark, with a bit of light here and there. */
    private static void deep(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, RandomSource random) {
        int patch = (int) Math.floorMod(Mth.getSeed(x >> 3, 43, z >> 3) >> 16, 10L);
        if (patch < 4 && random.nextInt(4) > 0) {
            level.setBlock(pos.set(x, top, z), (patch < 2 ? Blocks.GRAVEL : patch == 2 ? Blocks.CLAY : Blocks.TUFF).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        if (random.nextInt(260) == 0) {
            pickle(level, pos, x, top, z, random);
        }
    }

    /** Warm water from deep down. The bubbles rise all the way to the surface, and they're full of air for anyone who needs it. */
    private static void vent(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos pos, int x, int z, RandomSource random) {
        int top = plan.top(x, z);
        int tall = 3 + random.nextInt(5);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double out = Math.hypot(dx, dz);
                if (out > 3.3) {
                    continue;
                }
                int floor = plan.top(x + dx, z + dz);
                int high = top + (int) Math.round(tall * (1 - out / 3.2) + random.nextDouble() - 0.3);
                for (int y = floor - 1; y <= high; y++) {
                    int luck = random.nextInt(10);
                    level.setBlock(pos.set(x + dx, y, z + dz), (luck < 5 ? Blocks.BASALT : luck < 8 ? Blocks.BLACKSTONE : luck < 9 && out < 2.4 ? Blocks.MAGMA_BLOCK : Blocks.TUFF).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (out > 1 && random.nextInt(3) == 0 && isWater(level, pos.set(x + dx, Math.max(high, floor) + 1, z + dz))) {
                    level.setBlock(pos, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true).setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                }
            }
        }
        int mouth = top + tall + 1;
        level.setBlock(pos.set(x, mouth, z), Blocks.SOUL_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int y = mouth + 1; y <= Shape.SEA && isWater(level, pos.set(x, y, z)); y++) {
            level.setBlock(pos, Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false), Block.UPDATE_CLIENTS);
        }
    }
}
