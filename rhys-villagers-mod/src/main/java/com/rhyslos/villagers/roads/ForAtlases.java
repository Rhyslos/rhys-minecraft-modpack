package com.rhyslos.villagers.roads;

import com.rhyslos.rhylib.shared.Cartography;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tells atlases about villages and roads. */
public final class ForAtlases implements Cartography.Source {
    /** The road begins this far from the middle of a village, like in the world itself. */
    private static final int START = 30;

    @Override
    public List<Cartography.Landmark> landmarks(ServerLevel level, BlockPos near) {
        Village village = VillageMap.isOverworld(level) ? Villages.of(level).at(near, Village.RADIUS) : null;
        return village == null ? List.of() : List.of(landmark(village));
    }

    private static Cartography.Landmark landmark(Village village) {
        return landmark(village.center(), village.isAbandoned() ? "ruin" : village.isHamlet() ? "inn" : "village", village.name());
    }

    private static Cartography.Landmark landmark(BlockPos center, String kind, String name) {
        // The same place gets the same key, also when it was sketched before anyone had been there.
        return new Cartography.Landmark("village " + name + " " + Math.floorDiv(center.getX(), 512) + " " + Math.floorDiv(center.getZ(), 512), kind, name, center);
    }

    @Override
    public int[] roads(ServerLevel level, ChunkPos chunk) {
        if (!VillageMap.isOverworld(level)) {
            return new int[0];
        }
        VillageMap map = VillageMap.of(level);
        List<Integer> pieces = new ArrayList<>();
        for (VillageMap.Road road : map.roadsNear(chunk)) {
            if (road.maxX() < chunk.getMinBlockX() || road.minX() > chunk.getMaxBlockX() || road.maxZ() < chunk.getMinBlockZ() || road.minZ() > chunk.getMaxBlockZ()) {
                continue;
            }
            boolean[] open = map.open(road);
            int first = -1;
            for (int i = START; i <= road.length() - START; i++) {
                boolean inside = i < road.length() - START && open[i] && road.x()[i] >> 4 == chunk.x && road.z()[i] >> 4 == chunk.z;
                if (inside && first < 0) {
                    first = i;
                } else if (!inside && first >= 0) {
                    // Land from before the mod doesn't have any roads in it.
                    if (isPaved(level, road, (first + i - 1) / 2)) {
                        pieces.add(Cartography.piece(road.x()[first], road.z()[first], road.x()[i - 1], road.z()[i - 1]));
                    }
                    first = -1;
                }
            }
        }
        return pieces.stream().mapToInt(Integer::intValue).toArray();
    }

    private static boolean isPaved(ServerLevel level, VillageMap.Road road, int middle) {
        for (int i = middle - 3; i <= middle + 3; i++) {
            BlockPos pos = new BlockPos(road.x()[i], 0, road.z()[i]);
            if (level.isLoaded(pos)) {
                BlockState top = level.getBlockState(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).below());
                if (top.is(Blocks.DIRT_PATH) || top.is(BlockTags.WOODEN_SLABS)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** One of the roads that start in this village, or null. */
    public static VillageMap.Road roadOut(ServerLevel level, BlockPos center, RandomSource random) {
        VillageMap map = VillageMap.of(level);
        VillageMap.Spot spot = map.at(center, 260);
        if (spot == null) {
            return null;
        }
        List<VillageMap.Road> roads = map.roadsNear(spot.chunk()).stream().filter(road -> road.from().equals(spot) || road.to().equals(spot)).toList();
        return roads.isEmpty() ? null : roads.get(random.nextInt(roads.size()));
    }

    /** Draws a road the whole way, and the village at the other end. */
    public static void draw(ServerPlayer player, ServerLevel level, BlockPos from, VillageMap.Road road) {
        Map<ChunkPos, int[]> way = new LinkedHashMap<>();
        int first = 0;
        for (int i = 1; i <= road.length(); i++) {
            if (i == road.length() || road.x()[i] >> 4 != road.x()[first] >> 4 || road.z()[i] >> 4 != road.z()[first] >> 4) {
                int piece = Cartography.piece(road.x()[first], road.z()[first], road.x()[i - 1], road.z()[i - 1]);
                way.merge(new ChunkPos(road.x()[first] >> 4, road.z()[first] >> 4), new int[]{piece}, (a, b) -> {
                    int[] both = Arrays.copyOf(a, a.length + 1);
                    both[a.length] = b[0];
                    return both;
                });
                first = i;
            }
        }
        VillageMap.Spot end = Villages.flatDistance(road.from().center(), from) < Villages.flatDistance(road.to().center(), from) ? road.to() : road.from();
        Village known = Villages.of(level).at(end.center(), 120);
        Cartography.atlases().sketch(player, level, way, List.of(known != null ? landmark(known) : landmark(end.center(), "village", end.name())));
    }
}
