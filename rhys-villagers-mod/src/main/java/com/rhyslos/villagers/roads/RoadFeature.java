package com.rhyslos.villagers.roads;

import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.village.Buildings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays dirt paths and wooden bridges in new land, one chunk at a time. */
public class RoadFeature extends Feature<NoneFeatureConfiguration> {
    /** The road begins this many points from the middle of a village. */
    private static final int START = 30;
    private static final int SIGN = 48;

    public RoadFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (!VillagersConfig.ROADS.get() || !VillageMap.isOverworld(level.getLevel())) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        boolean placed = false;
        VillageMap map = VillageMap.of(level.getLevel());
        for (VillageMap.Road road : map.roadsNear(chunk)) {
            if (road.maxX() < chunk.getMinBlockX() - 2 || road.minX() > chunk.getMaxBlockX() + 2 || road.maxZ() < chunk.getMinBlockZ() - 2 || road.minZ() > chunk.getMaxBlockZ() + 2) {
                continue;
            }
            boolean[] open = map.open(road);
            for (int i = START; i < road.length() - START; i++) {
                int x = road.x()[i];
                int z = road.z()[i];
                if (open[i] && x >= chunk.getMinBlockX() - 1 && x <= chunk.getMaxBlockX() + 1 && z >= chunk.getMinBlockZ() - 1 && z <= chunk.getMaxBlockZ() + 1 && !isTooSteep(level, road, i)) {
                    pave(level, chunk, x, z, i);
                    placed = true;
                }
            }
            int end = road.length() - 1 - SIGN;
            if (road.length() > SIGN * 3 && open[SIGN]) {
                signpost(level, chunk, road, SIGN, SIGN - 6, road.to(), road.from());
            }
            if (road.length() > SIGN * 3 && open[end]) {
                signpost(level, chunk, road, end, end + 6, road.from(), road.to());
            }
        }
        return placed;
    }

    private static int surface(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    /** Leaves cliffs alone. */
    private static boolean isTooSteep(WorldGenLevel level, VillageMap.Road road, int i) {
        return Math.abs(surface(level, road.x()[i + 3], road.z()[i + 3]) - surface(level, road.x()[i - 3], road.z()[i - 3])) > 5;
    }

    private static void pave(WorldGenLevel level, ChunkPos chunk, int centerX, int centerZ, int i) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = centerX + dx;
                int z = centerZ + dz;
                if (x < chunk.getMinBlockX() || x > chunk.getMaxBlockX() || z < chunk.getMinBlockZ() || z > chunk.getMaxBlockZ()) {
                    continue;
                }
                BlockPos ground = new BlockPos(x, surface(level, x, z), z);
                BlockState state = level.getBlockState(ground);
                if (state.getFluidState().is(FluidTags.WATER) || state.is(BlockTags.ICE)) {
                    bridge(level, ground, dx != 0 && dz != 0 && i % 7 == 0);
                } else if (Buildings.isNatural(state)) {
                    level.setBlock(ground, Blocks.DIRT_PATH.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static void bridge(WorldGenLevel level, BlockPos water, boolean post) {
        int deep = water.getY() - level.getHeight(Heightmap.Types.OCEAN_FLOOR, water.getX(), water.getZ()) + 1;
        if (level.getBiome(water).is(BiomeTags.IS_OCEAN) || deep > 14) {
            return;
        }
        level.setBlock(water.above(), Blocks.OAK_SLAB.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int y = 0; y < deep && post; y++) {
            level.setBlock(water.below(y), Blocks.OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
        }
    }

    /** Beside the road just outside a village. The front tells where it leads, and the back where it comes to. */
    private static void signpost(WorldGenLevel level, ChunkPos chunk, VillageMap.Road road, int i, int towardsVillage, VillageMap.Spot to, VillageMap.Spot here) {
        int x = road.x()[i];
        int z = road.z()[i];
        double dx = road.x()[towardsVillage] - x;
        double dz = road.z()[towardsVillage] - z;
        double length = Math.max(Math.hypot(dx, dz), 0.1);
        x += (int) Math.round(-dz / length * 3);
        z += (int) Math.round(dx / length * 3);
        if (x < chunk.getMinBlockX() || x > chunk.getMaxBlockX() || z < chunk.getMinBlockZ() || z > chunk.getMaxBlockZ()) {
            return;
        }
        BlockPos ground = new BlockPos(x, surface(level, x, z), z);
        if (!Buildings.isNatural(level.getBlockState(ground))) {
            return;
        }
        level.setBlock(ground.above(), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
        int turn = RotationSegment.convertToSegment((float) Math.toDegrees(Math.atan2(-dx, dz)));
        level.setBlock(ground.above(2), Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, turn), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(ground.above(2)) instanceof SignBlockEntity sign) {
            CompoundTag tag = new CompoundTag();
            tag.put("front_text", text(level, to.name(), road.length() - SIGN));
            tag.put("back_text", text(level, here.name(), SIGN));
            sign.loadWithComponents(tag, level.registryAccess());
        }
    }

    private static CompoundTag text(WorldGenLevel level, String name, int distance) {
        ListTag messages = new ListTag();
        for (String line : new String[]{"", name, distance + " m", ""}) {
            messages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(line), level.registryAccess())));
        }
        CompoundTag tag = new CompoundTag();
        tag.put("messages", messages);
        return tag;
    }
}
