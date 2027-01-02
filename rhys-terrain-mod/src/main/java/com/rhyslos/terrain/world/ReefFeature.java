package com.rhyslos.terrain.world;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.terrain.plan.Noise;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.TrenchOre;
import com.rhyslos.terrain.registry.GiantClamBlock;
import com.rhyslos.terrain.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseCoralWallFanBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Everything in a reef trench: corals on the floor, the ledges and the walls, lights, ore that shows, and giant clams at the bottom. The sea floor around it has corals too. */
public class ReefFeature extends Feature<NoneFeatureConfiguration> {
    private static final Block[][] CORALS = {
            {Blocks.TUBE_CORAL_BLOCK, Blocks.TUBE_CORAL, Blocks.TUBE_CORAL_FAN, Blocks.TUBE_CORAL_WALL_FAN},
            {Blocks.BRAIN_CORAL_BLOCK, Blocks.BRAIN_CORAL, Blocks.BRAIN_CORAL_FAN, Blocks.BRAIN_CORAL_WALL_FAN},
            {Blocks.BUBBLE_CORAL_BLOCK, Blocks.BUBBLE_CORAL, Blocks.BUBBLE_CORAL_FAN, Blocks.BUBBLE_CORAL_WALL_FAN},
            {Blocks.FIRE_CORAL_BLOCK, Blocks.FIRE_CORAL, Blocks.FIRE_CORAL_FAN, Blocks.FIRE_CORAL_WALL_FAN},
            {Blocks.HORN_CORAL_BLOCK, Blocks.HORN_CORAL, Blocks.HORN_CORAL_FAN, Blocks.HORN_CORAL_WALL_FAN}};
    /** Blocks out from the edge that still have corals. */
    private static final double GARDEN = 40;
    private volatile Map<TrenchOre, BlockState[]> ores;

    public ReefFeature() {
        super(NoneFeatureConfiguration.CODEC);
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
        boolean placed = false;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                double out = plan.reef(x, z);
                if (out > GARDEN) {
                    continue;
                }
                int top = plan.top(x, z);
                if (out > 0) {
                    // Close together at the edge, and then fewer and fewer.
                    double many = 0.34 * (1 - Noise.ease(6, GARDEN, out)) * patch(x, z);
                    if (random.nextDouble() < many) {
                        placed |= coral(level, pos, x, top, z, random, 3);
                    }
                    continue;
                }
                placed = true;
                int low = Math.min(Math.min(plan.top(x + 1, z), plan.top(x - 1, z)), Math.min(plan.top(x, z + 1), plan.top(x, z - 1)));
                wall(level, pos, x, top, low, z, random);
                int slope = Math.max(Math.abs(plan.top(x + 2, z) - plan.top(x - 2, z)), Math.abs(plan.top(x, z + 2) - plan.top(x, z - 2)));
                if (slope > 4) {
                    continue;
                }
                if (level.getBlockState(pos.set(x, top, z)).is(BlockTags.BASE_STONE_OVERWORLD) || level.getBlockState(pos).is(Blocks.GRAVEL)) {
                    level.setBlock(pos, (random.nextInt(6) == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                double luck = random.nextDouble();
                if (luck < 0.42 * patch(x, z)) {
                    coral(level, pos, x, top, z, random, 5);
                } else if (luck < 0.5 && level.getBlockState(pos.set(x, top + 1, z)).is(Blocks.WATER)) {
                    // The only light down here.
                    level.setBlock(pos, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(4)).setValue(SeaPickleBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                } else if (luck < 0.58 && level.getBlockState(pos.set(x, top + 1, z)).is(Blocks.WATER) && Blocks.SEAGRASS.defaultBlockState().canSurvive(level, pos)) {
                    level.setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        if (random.nextInt(3) == 0) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            placed |= plan.reef(x, z) < GARDEN && SeaFeature.anemone(level, x, plan.top(x, z), z, random);
        }
        // A trench has floor in about 40 chunks, and should have 10 to 15 clams.
        if (random.nextInt(3) == 0) {
            for (int tries = 0; tries < 6; tries++) {
                int x = chunk.getMinBlockX() + random.nextInt(16);
                int z = chunk.getMinBlockZ() + random.nextInt(16);
                if (plan.reef(x, z) < -6 && plan.top(x, z) < -93) {
                    placed |= clam(level, pos, x, plan.top(x, z), z, random);
                    break;
                }
            }
        }
        return placed;
    }

    /** Thick with corals in some places, and thinner in others. */
    private static double patch(int x, int z) {
        double wave = Math.sin(x / 7.0 + Math.sin(z / 11.0) * 2) + Math.cos(z / 8.0 + Math.cos(x / 13.0) * 2);
        return wave > -0.3 ? 1.25 : 0.5;
    }

    /** Neighbours are mostly the same kind, so it's gardens of colour and not noise. */
    private static Block[] kind(int x, int z, RandomSource random) {
        return CORALS[random.nextInt(4) == 0 ? random.nextInt(5) : (int) Math.floorMod(Mth.getSeed(x >> 3, 41, z >> 3) >> 16, 5L)];
    }

    static boolean coral(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, RandomSource random, int tallest) {
        if (!level.getBlockState(pos.set(x, top + 1, z)).is(Blocks.WATER) || !level.getBlockState(pos.set(x, top, z)).blocksMotion()) {
            return false;
        }
        Block[] kind = kind(x, z, random);
        int tall = random.nextInt(2) == 0 ? 0 : 1 + random.nextInt(random.nextInt(3) == 0 ? tallest : 2);
        int y = top + 1;
        for (int i = 0; i < tall && level.getBlockState(pos.set(x, y, z)).is(Blocks.WATER) && level.getBlockState(pos.set(x, y + 1, z)).is(Blocks.WATER); i++, y++) {
            level.setBlock(pos.set(x, y, z), kind[0].defaultBlockState(), Block.UPDATE_CLIENTS);
            if (random.nextInt(3) == 0) {
                fan(level, pos, x, y, z, Direction.Plane.HORIZONTAL.getRandomDirection(random), kind[3]);
            }
            // An arm out to the side now and then, like in Minecraft's own reefs.
            if (i > 0 && random.nextInt(3) == 0) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                if (level.getBlockState(pos.set(x + side.getStepX(), y, z + side.getStepZ())).is(Blocks.WATER)) {
                    level.setBlock(pos, kind[0].defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        if (level.getBlockState(pos.set(x, y, z)).is(Blocks.WATER) && random.nextInt(5) > 0) {
            level.setBlock(pos, kind[1 + random.nextInt(2)].defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static void fan(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, Direction side, Block fan) {
        if (level.getBlockState(pos.set(x + side.getStepX(), y, z + side.getStepZ())).is(Blocks.WATER)) {
            level.setBlock(pos, fan.defaultBlockState().setValue(BaseCoralWallFanBlock.FACING, side).setValue(BaseCoralWallFanBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
        }
    }

    /** Everything that shows in one column, from the top and down to where the neighbour starts. */
    private void wall(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int low, int z, RandomSource random) {
        for (int y = top; y >= Math.min(low + 1, top); y--) {
            BlockState there = level.getBlockState(pos.set(x, y, z));
            TrenchOre ore = TrenchOre.at(x, y, z);
            if (ore != null && (there.is(BlockTags.BASE_STONE_OVERWORLD) || there.is(Blocks.GRAVEL) || there.is(Blocks.SAND))) {
                BlockState state = ores().get(ore)[y < 0 ? 1 : 0];
                if (state != null) {
                    level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    continue;
                }
            }
            if (y < top && random.nextInt(7) == 0 && there.blocksMotion()) {
                fan(level, pos, x, y, z, Direction.Plane.HORIZONTAL.getRandomDirection(random), kind(x + y, z, random)[3]);
            }
        }
    }

    private static boolean clam(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, RandomSource random) {
        if (!level.getBlockState(pos.set(x, top, z)).blocksMotion()) {
            return false;
        }
        // Room around it, so it can be seen and reached.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = top + 1; y <= top + 2; y++) {
                    if (!level.getBlockState(pos.set(x + dx, y, z + dz)).getFluidState().isEmpty()) {
                        level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        level.setBlock(pos.set(x, top + 1, z), ModBlocks.GIANT_CLAM.get().defaultBlockState().setValue(GiantClamBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
                .setValue(GiantClamBlock.SHELL, random.nextInt(5) == 0 ? GiantClamBlock.Shell.CLOSED : GiantClamBlock.Shell.DROWSY).setValue(GiantClamBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
        return true;
    }

    /** In stone and in deepslate. Null for the ones that belong to a mod that isn't there. */
    private Map<TrenchOre, BlockState[]> ores() {
        Map<TrenchOre, BlockState[]> found = ores;
        if (found == null) {
            found = new EnumMap<>(TrenchOre.class);
            for (TrenchOre ore : TrenchOre.values()) {
                String mod = ore == TrenchOre.SILVER || ore == TrenchOre.MITHRIL || ore == TrenchOre.SINANITE ? RhyMods.BLACKSMITHING : ResourceLocation.DEFAULT_NAMESPACE;
                String name = ore.name().toLowerCase(Locale.ROOT) + "_ore";
                found.put(ore, new BlockState[]{block(mod, name), block(mod, "deepslate_" + name)});
            }
            ores = found;
        }
        return found;
    }

    private static BlockState block(String mod, String name) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(mod, name)).map(Block::defaultBlockState).orElse(null);
    }
}
