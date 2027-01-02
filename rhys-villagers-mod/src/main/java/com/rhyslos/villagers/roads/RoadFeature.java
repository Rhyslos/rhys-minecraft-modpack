package com.rhyslos.villagers.roads;

import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.registry.ModBlocks;
import com.rhyslos.villagers.village.Buildings;
import com.rhyslos.villagers.village.Ruins;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Lays dirt paths and wooden bridges in new land, one chunk at a time. */
public class RoadFeature extends Feature<NoneFeatureConfiguration> {
    /** Everything a road is made of, in data/rhys_villagers/tags/block/road.json. */
    public static final TagKey<Block> ROADS = TagKey.create(Registries.BLOCK, Villagers.id("road"));
    private static final int SIGN = 48;

    public RoadFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (!VillageMap.isOverworld(level.getLevel())) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        boolean placed = Ruins.make(level, chunk) | harbours(level, chunk);
        if (!VillagersConfig.ROADS.get()) {
            return placed;
        }
        // Main roads first, so a smaller one never covers them.
        List<VillageMap.Road> near = VillageMap.of(level.getLevel()).roadsNear(chunk).stream().filter(road -> road.isBuilt()
                && road.maxX() >= chunk.getMinBlockX() - 4 && road.minX() <= chunk.getMaxBlockX() + 4 && road.maxZ() >= chunk.getMinBlockZ() - 4 && road.minZ() <= chunk.getMaxBlockZ() + 4)
                .sorted(Comparator.comparing(road -> !road.main())).toList();
        boolean[] done = new boolean[256];
        boolean[] walked = walked(chunk, near);
        for (VillageMap.Road road : near) {
            placed |= build(level, chunk, road, done, walked);
        }
        placed |= VillageMap.of(level.getLevel()).buildInns(level, chunk);
        for (VillageMap.Road road : near) {
            int end = road.length() - 1 - SIGN;
            if (road.length() > SIGN * 3) {
                signpost(level, chunk, road, SIGN, SIGN - 6, road.to(), road.from());
                signpost(level, chunk, road, end, end + 6, road.from(), road.to());
            }
            if (road.fork() >= 0) {
                signpost(level, chunk, road, road.fork(), road.fork() - 6, road.to(), road.from());
            }
            lamps(level, chunk, road);
        }
        return placed;
    }

    /** The harbours, and a street down to each of them from the middle of the village, where the roads come in. */
    private static boolean harbours(WorldGenLevel level, ChunkPos chunk) {
        VillageMap map = VillageMap.of(level.getLevel());
        boolean placed = map.buildHarbours(level, chunk);
        for (VillageMap.Spot spot : map.harboursNear(chunk)) {
            HarbourPlan plan = map.harbour(spot);
            Shore shore = plan.shore();
            BlockPos from = spot.center();
            int toX = shore.worldX(0, plan.edgeAt(0) - 8);
            int toZ = shore.worldZ(0, plan.edgeAt(0) - 8);
            double length = Math.hypot(toX - from.getX(), toZ - from.getZ());
            double dx = (toX - from.getX()) / length;
            double dz = (toZ - from.getZ()) / length;
            for (int i = 10; i <= length; i++) {
                // It bends a little on the way, and ends straight in front of the pier.
                double bend = 5 * Math.sin(i / length * Math.PI * 2) * Math.min(1, (length - i) / 12);
                int x = (int) Math.round(from.getX() + dx * i - dz * bend);
                int z = (int) Math.round(from.getZ() + dz * i + dx * bend);
                for (int sideX = -1; sideX <= 1; sideX++) {
                    for (int sideZ = -1; sideZ <= 1; sideZ++) {
                        if (x + sideX >= chunk.getMinBlockX() && x + sideX <= chunk.getMaxBlockX() && z + sideZ >= chunk.getMinBlockZ() && z + sideZ <= chunk.getMaxBlockZ()) {
                            placed |= paint(level, x + sideX, z + sideZ, Math.floorMod(Mth.getSeed(x + sideX, 0, z + sideZ) >> 18, 100L));
                        }
                    }
                }
            }
        }
        return placed;
    }

    private static int surface(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    /** Where people walk, on any of these roads. A railing can't stand there. */
    private static boolean[] walked(ChunkPos chunk, List<VillageMap.Road> roads) {
        boolean[] walked = new boolean[256];
        for (VillageMap.Road road : roads) {
            for (int i = 0; i < road.length(); i++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int x = road.x()[i] + dx - chunk.getMinBlockX();
                        int z = road.z()[i] + dz - chunk.getMinBlockZ();
                        if (x >= 0 && z >= 0 && x < 16 && z < 16) {
                            walked[z * 16 + x] = true;
                        }
                    }
                }
            }
        }
        return walked;
    }

    /** Whether this is a river, a lake or the sea, and not only a hole that filled up. Without the terrain mod nobody knows. */
    private static boolean isRealWater(int x, int z) {
        Landscape.Land land = Landscape.land();
        if (land == null) {
            return true;
        }
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) {
                if (land.water(x + dx, z + dz) != Landscape.DRY) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Finds the nearest point of the road for every column, and builds that bit of it. */
    private static boolean build(WorldGenLevel level, ChunkPos chunk, VillageMap.Road road, boolean[] done, boolean[] walked) {
        int[] point = new int[256];
        int[] distance = new int[256];
        Arrays.fill(distance, Integer.MAX_VALUE);
        for (int i = VillageMap.START; i < road.length() - VillageMap.START; i++) {
            int x = road.x()[i] - chunk.getMinBlockX();
            int z = road.z()[i] - chunk.getMinBlockZ();
            for (int dx = Math.max(0, x - 3); dx <= Math.min(15, x + 3); dx++) {
                for (int dz = Math.max(0, z - 3); dz <= Math.min(15, z + 3); dz++) {
                    int far = (dx - x) * (dx - x) + (dz - z) * (dz - z);
                    if (far < distance[dz * 16 + dx]) {
                        distance[dz * 16 + dx] = far;
                        point[dz * 16 + dx] = i;
                    }
                }
            }
        }
        boolean placed = false;
        for (int column = 0; column < 256; column++) {
            if (distance[column] > 8 || done[column]) {
                continue;
            }
            int x = chunk.getMinBlockX() + column % 16;
            int z = chunk.getMinBlockZ() + column / 16;
            int i = point[column];
            // Three blocks wide, and the smaller roads a little narrower.
            boolean middle = distance[column] <= (road.main() ? 2 : 1);
            long luck = Math.floorMod(Mth.getSeed(x, 0, z) >> 18, 100L);
            if (road.fromEnd(i) < VillageMap.VILLAGE) {
                if (middle) {
                    done[column] = true;
                    placed |= paint(level, x, z, luck);
                }
                continue;
            }
            int y = (int) Math.floor(road.y()[i]);
            boolean half = road.y()[i] - y > 0.25;
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
            boolean overWater = !level.getBlockState(new BlockPos(x, floor + 1, z)).getFluidState().isEmpty() && isRealWater(x, z);
            if (overWater && y > floor) {
                // Bridges are always the same width, with a railing outside.
                if (distance[column] <= 2 || !walked[column]) {
                    done[column] = distance[column] <= 2;
                    bridge(level, x, y, z, floor, distance[column], i, half);
                    placed = true;
                }
            } else if (middle || distance[column] <= 4 && luck < 30) {
                done[column] = true;
                ground(level, x, y, z, floor, luck, half);
                placed = true;
            }
        }
        return placed;
    }

    /** Between the houses the road only colours the ground that's there. */
    private static boolean paint(WorldGenLevel level, int x, int z, long luck) {
        BlockPos ground = new BlockPos(x, surface(level, x, z), z);
        BlockState state = level.getBlockState(ground);
        if (!Buildings.isNatural(state)) {
            return false;
        }
        level.setBlock(ground, paving(state, luck), Block.UPDATE_CLIENTS);
        return true;
    }

    /** Packed earth on grass, sandstone in the desert, and cobbles on rock and in snow. */
    private static BlockState paving(BlockState ground, long luck) {
        if (ground.is(BlockTags.SAND)) {
            return (luck < 55 ? Blocks.SANDSTONE : luck < 80 ? Blocks.SMOOTH_SANDSTONE : Blocks.CUT_SANDSTONE).defaultBlockState();
        }
        if (ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.SNOW_BLOCK) || ground.is(BlockTags.TERRACOTTA)) {
            return (luck < 60 ? Blocks.COBBLESTONE : luck < 85 ? Blocks.GRAVEL : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
        }
        return (luck < 72 ? Blocks.DIRT_PATH : luck < 88 ? Blocks.COARSE_DIRT : Blocks.GRAVEL).defaultBlockState();
    }

    /** The half steps, in the same colours as the rest. */
    private static BlockState step(BlockState ground, BlockState paving) {
        if (ground.is(BlockTags.SAND)) {
            return Blocks.SANDSTONE_SLAB.defaultBlockState();
        }
        return (!ground.is(BlockTags.DIRT) ? Blocks.COBBLESTONE_SLAB : paving.is(Blocks.DIRT_PATH) ? ModBlocks.DIRT_PATH_SLAB.get() : ModBlocks.DIRT_SLAB.get()).defaultBlockState();
    }

    /** Cuts through bumps and fills dips, so it's never steeper than you can walk. */
    private static void ground(WorldGenLevel level, int x, int y, int z, int floor, long luck, boolean half) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, Math.min(y, floor), z);
        // Where there's a hole, the road looks the same as beside it.
        BlockState natural = y - floor > 3 ? Blocks.GRASS_BLOCK.defaultBlockState() : level.getBlockState(pos);
        if (!Buildings.isNatural(level.getBlockState(pos.setY(floor))) && floor >= y) {
            // Someone has built here.
            return;
        }
        // A short tunnel where the hill is too high to cut all the way.
        int ceiling = floor - y > 9 ? y + 4 : Math.max(floor, y) + 1;
        for (int up = y + 1; up <= ceiling; up++) {
            level.setBlock(pos.setY(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int down = y - 1; down > floor && down > y - 14; down--) {
            level.setBlock(pos.setY(down), (y - floor > 3 ? Blocks.COBBLESTONE : Blocks.DIRT).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState paving = paving(natural, luck);
        level.setBlock(pos.setY(y), half && paving.is(Blocks.DIRT_PATH) ? Blocks.DIRT.defaultBlockState() : paving, Block.UPDATE_CLIENTS);
        if (half) {
            level.setBlock(pos.setY(y + 1), step(natural, paving), Block.UPDATE_CLIENTS);
        }
    }

    /** Planks to walk on, a railing, and legs down to the bottom. */
    private static void bridge(WorldGenLevel level, int x, int y, int z, int floor, int distance, int i, boolean half) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        if (distance <= 2) {
            level.setBlock(pos, Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (half) {
                level.setBlock(pos.setY(y + 1), Blocks.SPRUCE_SLAB.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            return;
        }
        if (distance > 5) {
            return;
        }
        level.setBlock(pos, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pos.setY(y + 1), Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.getChunk(pos).markPosForPostprocessing(pos);
        if (i % 7 < 2) {
            for (int down = y - 1; down > floor && down > y - 24; down--) {
                level.setBlock(pos.setY(down), Blocks.SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** A lantern on a post here and there, and closer together near the villages. */
    private static void lamps(WorldGenLevel level, ChunkPos chunk, VillageMap.Road road) {
        for (int i = SIGN + 14; i < road.length() - SIGN - 14; i += 14) {
            int x = road.x()[i];
            int z = road.z()[i];
            boolean close = road.fromEnd(i) < 130 || road.fork() >= 0 && Math.abs(road.fork() - i) < 12;
            long luck = Math.floorMod(Mth.getSeed(x, 11, z) >> 18, 100L);
            if (road.shared()[i] || luck >= (close ? 30 : 10) || road.y()[i] != road.y()[i - 4]) {
                continue;
            }
            double dx = road.x()[i + 5] - road.x()[i - 5];
            double dz = road.z()[i + 5] - road.z()[i - 5];
            double length = Math.max(Math.hypot(dx, dz), 0.1);
            int side = luck % 2 == 0 ? 1 : -1;
            int sideX = (int) Math.round(-dz / length * 3) * side;
            int sideZ = (int) Math.round(dx / length * 3) * side;
            int postX = x + sideX;
            int postZ = z + sideZ;
            if (postX < chunk.getMinBlockX() || postX > chunk.getMaxBlockX() || postZ < chunk.getMinBlockZ() || postZ > chunk.getMaxBlockZ()) {
                continue;
            }
            BlockPos ground = new BlockPos(postX, surface(level, postX, postZ), postZ);
            if (!Buildings.isNatural(level.getBlockState(ground)) || Math.abs(ground.getY() - road.y()[i]) > 2) {
                continue;
            }
            BlockState fence = Buildings.Style.of(level.getBiome(ground)).fence().defaultBlockState();
            BlockPos arm = Math.abs(sideX) > Math.abs(sideZ) ? ground.offset(-Integer.signum(sideX), 4, 0) : ground.offset(0, 4, -Integer.signum(sideZ));
            if (!level.getBlockState(arm).isAir() || !level.getBlockState(arm.below()).isAir()) {
                continue;
            }
            for (int y = 1; y <= 4; y++) {
                level.setBlock(ground.above(y), fence, Block.UPDATE_CLIENTS);
            }
            level.setBlock(arm, fence, Block.UPDATE_CLIENTS);
            level.getChunk(ground).markPosForPostprocessing(ground.above(4));
            level.getChunk(arm).markPosForPostprocessing(arm);
            level.setBlock(arm.below(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), Block.UPDATE_CLIENTS);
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
        // Where roads leave a village together, they have their signs on the same post.
        int signs = 0;
        while (signs < 4 && level.getBlockState(ground.below(signs)).getBlock() instanceof StandingSignBlock) {
            signs++;
        }
        if (signs == 0 && !Buildings.isNatural(level.getBlockState(ground))) {
            return;
        }
        BlockPos place = signs == 0 ? ground.above(2) : ground.above();
        if (signs == 0) {
            level.setBlock(ground.above(), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int turn = RotationSegment.convertToSegment((float) Math.toDegrees(Math.atan2(-dx, dz)));
        level.setBlock(place, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, turn), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(place) instanceof SignBlockEntity sign) {
            CompoundTag tag = new CompoundTag();
            tag.put("front_text", text(level, to.name(), to == road.to() ? road.length() - i : i));
            tag.put("back_text", text(level, here.name(), here == road.to() ? road.length() - i : i));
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
