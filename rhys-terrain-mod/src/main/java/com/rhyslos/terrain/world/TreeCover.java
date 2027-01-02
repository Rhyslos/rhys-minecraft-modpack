package com.rhyslos.terrain.world;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Noise;
import com.rhyslos.terrain.plan.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** How close together the trees are. It changes all the time, and doesn't care where one biome ends and the next begins. */
public final class TreeCover {
    /** Open land that gets small groves. In data/rhys_terrain/tags/worldgen/biome/has_groves.json. */
    public static final TagKey<Biome> GROVES = TagKey.create(Registries.BIOME, Terrain.id("has_groves"));
    private static final TagKey<Biome> SNOWY_GROVES = TagKey.create(Registries.BIOME, Terrain.id("has_snowy_groves"));
    private static final int EDGE = 26;

    private TreeCover() {
    }

    /** How likely a tree that wants to grow here gets to, from 0 to 1. */
    public static double at(WorldGenLevel level, Plan plan, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        int x = pos.getX();
        int z = pos.getZ();
        if (biome.is(GROVES) || biome.is(SNOWY_GROVES)) {
            double near = isWooded(level, pos, EDGE, 0) + isWooded(level, pos, -EDGE, 0) + isWooded(level, pos, 0, EDGE) + isWooded(level, pos, 0, -EDGE);
            double bank = plan.shore(x, z) < 12 ? 0.05 : 0;
            return Math.min(1, 0.012 + 0.7 * plan.grove(x, z) + 0.07 * near + bank);
        }
        if (!isWooded(biome)) {
            return 1;
        }
        double thick = plan.thick(x, z);
        if (biome.is(Biomes.DARK_FOREST) || biome.is(BiomeTags.IS_JUNGLE)) {
            return 0.3 + 0.7 * thick;
        }
        // It thins out before it ends.
        double open = 4 - isWooded(level, pos, EDGE, 0) - isWooded(level, pos, -EDGE, 0) - isWooded(level, pos, 0, EDGE) - isWooded(level, pos, 0, -EDGE);
        return thick * (1 - 0.2 * open);
    }

    private static boolean isWooded(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_JUNGLE) || biome.is(Biomes.WINDSWEPT_FOREST);
    }

    private static int isWooded(WorldGenLevel level, BlockPos pos, int dx, int dz) {
        ServerLevel server = level.getLevel();
        // The biome itself is asked for, since that land may not be there yet.
        return isWooded(server.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(pos.getX() + dx >> 2, pos.getY() >> 2, pos.getZ() + dz >> 2, server.getChunkSource().randomState().sampler())) ? 1 : 0;
    }
}
