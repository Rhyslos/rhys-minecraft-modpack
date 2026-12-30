package com.rhyslos.atlas.map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;

/** What a chunk looks like on the map. New ones go last, because atlases remember the number. */
public enum MapTile {
    EMPTY(null, 0, 0),
    PLAINS(Drawing.GRASS, 0xB9BE7C, 45), FLOWERS(Drawing.FLOWER, 0xBFC480, 70), FOREST(Drawing.TREE, 0x8FA266, 92), BIRCH(Drawing.BIRCH, 0xA9B476, 90), DARK_FOREST(Drawing.DARK_TREE, 0x6F7F52, 100),
    TAIGA(Drawing.PINE, 0x85997A, 90), JUNGLE(Drawing.JUNGLE, 0x7FA354, 95), SAVANNA(Drawing.ACACIA, 0xC4B463, 55), DESERT(Drawing.DUNE, 0xE3CB8A, 45), DESERT_CACTUS(Drawing.CACTUS, 0xE3CB8A, 60),
    BADLANDS(Drawing.MESA, 0xD08E5C, 70), SWAMP(Drawing.REEDS, 0x8C9468, 80), MOUNTAINS(Drawing.MOUNTAIN, 0xB3A486, 88), SNOWY_PEAKS(Drawing.SNOWY_PEAK, 0xE4E2DA, 88), HILLS(Drawing.HILL, 0xACB074, 75),
    SNOW(Drawing.SNOW, 0xECECE6, 45), SNOWY_TAIGA(Drawing.SNOWY_PINE, 0xDCE0DA, 85), CHERRY(Drawing.CHERRY, 0xE0B4B4, 88), MUSHROOM(Drawing.MUSHROOM, 0xB49AA0, 75), BEACH(null, 0xEBD9A4, 0),
    WATER(Drawing.WAVES, 0, 14), DEEP_WATER(Drawing.WAVES, 0, 9), ICE(Drawing.ICE, 0xD4E4E8, 40),
    NETHER(Drawing.SPIKE, 0xA8604E, 55), CRIMSON(Drawing.CRIMSON, 0xA04A40, 85), WARPED(Drawing.WARPED, 0x5E9088, 85), SOUL(Drawing.SOUL, 0x94806A, 50), BASALT(Drawing.BASALT, 0x8A8482, 80), LAVA(Drawing.LAVA, 0xE08A3C, 40),
    END(Drawing.END, 0xDCD8A8, 45), VOID(null, 0, 0);

    /** The rows of gui/map/drawings.png. */
    public enum Drawing {
        GRASS, TREE, PINE, BIRCH, DARK_TREE, JUNGLE, ACACIA, CACTUS, DUNE, MOUNTAIN, SNOWY_PEAK, HILL, MESA, REEDS, MUSHROOM, CHERRY, FLOWER, SNOWY_PINE, SNOW, WAVES, ICE, SPIKE, CRIMSON, WARPED, SOUL, BASALT, END, LAVA
    }

    private static final MapTile[] ALL = values();

    public final Drawing drawing;
    /** The colour of the land, or 0 for none. */
    public final int color;
    /** How many percent of the places have a drawing on them. */
    public final int often;

    MapTile(Drawing drawing, int color, int often) {
        this.drawing = drawing;
        this.color = color;
        this.often = often;
    }

    public static MapTile of(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : EMPTY;
    }

    public boolean isWater() {
        return this == WATER || this == DEEP_WATER || this == ICE;
    }

    // Looking at the world

    /** Looks at a chunk that's loaded. */
    public static MapTile look(ServerLevel level, LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
        if (level.dimensionType().hasCeiling()) {
            int lava = 0;
            for (int i = 0; i < 16; i++) {
                spot.set(pos.getMinBlockX() + i % 4 * 4 + 2, level.getSeaLevel() - 1, pos.getMinBlockZ() + i / 4 * 4 + 2);
                if (chunk.getBlockState(spot).getFluidState().is(FluidTags.LAVA) && chunk.getBlockState(spot.above()).isAir()) {
                    lava++;
                }
            }
            return lava >= 9 ? LAVA : of(level.getBiome(spot.set(pos.getMiddleBlockX(), 45, pos.getMiddleBlockZ())));
        }
        int water = 0;
        int ice = 0;
        int empty = 0;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < 16; i++) {
            int x = pos.getMinBlockX() + i % 4 * 4 + 2;
            int z = pos.getMinBlockZ() + i / 4 * 4 + 2;
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y < level.getMinBuildHeight()) {
                empty++;
                continue;
            }
            BlockState top = chunk.getBlockState(spot.set(x, y, z));
            if (top.getFluidState().is(FluidTags.WATER)) {
                water++;
            } else if (top.is(BlockTags.ICE)) {
                ice++;
            }
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        if (empty >= 12) {
            return VOID;
        }
        Holder<Biome> biome = level.getBiome(spot.set(pos.getMiddleBlockX(), high, pos.getMiddleBlockZ()));
        if (water + ice >= 8) {
            return ice > water ? ICE : biome.is(BiomeTags.IS_DEEP_OCEAN) ? DEEP_WATER : WATER;
        }
        MapTile tile = of(biome);
        if (tile.isWater()) {
            // An island, or the bank of a river.
            tile = BEACH;
        }
        boolean open = tile == PLAINS || tile == FLOWERS || tile == BEACH || tile == SAVANNA;
        return high - low >= 13 && open ? HILLS : tile;
    }

    /** Guesses from the seed, for land that isn't made yet. */
    public static MapTile guess(ServerLevel level, ChunkPos pos) {
        return of(level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getMiddleBlockX()), QuartPos.fromBlock(level.getSeaLevel() + 8), QuartPos.fromBlock(pos.getMiddleBlockZ()),
                level.getChunkSource().randomState().sampler()));
    }

    /** What a biome looks like. Works for biomes from other mods too, as long as they say what they are. */
    public static MapTile of(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_NETHER)) {
            return biome.is(Biomes.CRIMSON_FOREST) ? CRIMSON : biome.is(Biomes.WARPED_FOREST) ? WARPED : biome.is(Biomes.SOUL_SAND_VALLEY) ? SOUL : biome.is(Biomes.BASALT_DELTAS) ? BASALT : NETHER;
        }
        if (biome.is(BiomeTags.IS_END)) {
            return END;
        }
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
            return biome.is(Tags.Biomes.IS_ICY) || biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.FROZEN_RIVER) ? ICE : biome.is(BiomeTags.IS_DEEP_OCEAN) ? DEEP_WATER : WATER;
        }
        if (biome.is(Tags.Biomes.IS_MUSHROOM)) {
            return MUSHROOM;
        }
        if (biome.is(Biomes.CHERRY_GROVE)) {
            return CHERRY;
        }
        if (biome.is(BiomeTags.IS_BEACH)) {
            return BEACH;
        }
        if (biome.is(Tags.Biomes.IS_SWAMP)) {
            return SWAMP;
        }
        if (biome.is(BiomeTags.IS_BADLANDS)) {
            return BADLANDS;
        }
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return JUNGLE;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return SAVANNA;
        }
        if (biome.is(Tags.Biomes.IS_DESERT)) {
            return DESERT;
        }
        boolean snowy = biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Tags.Biomes.IS_ICY) || biome.value().coldEnoughToSnow(BlockPos.ZERO.above(70));
        if (biome.is(Tags.Biomes.IS_MOUNTAIN_PEAK)) {
            return biome.is(Biomes.STONY_PEAKS) ? MOUNTAINS : SNOWY_PEAKS;
        }
        if (biome.is(Biomes.MEADOW)) {
            return FLOWERS;
        }
        if (biome.is(BiomeTags.IS_TAIGA) || biome.is(Biomes.GROVE)) {
            return snowy ? SNOWY_TAIGA : TAIGA;
        }
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)) {
            return snowy ? SNOWY_PEAKS : MOUNTAINS;
        }
        if (snowy) {
            return SNOW;
        }
        if (biome.is(Biomes.DARK_FOREST)) {
            return DARK_FOREST;
        }
        if (biome.is(Biomes.BIRCH_FOREST) || biome.is(Biomes.OLD_GROWTH_BIRCH_FOREST)) {
            return BIRCH;
        }
        if (biome.is(BiomeTags.IS_FOREST)) {
            return biome.is(Biomes.FLOWER_FOREST) ? FLOWERS : FOREST;
        }
        return biome.is(Biomes.SUNFLOWER_PLAINS) ? FLOWERS : PLAINS;
    }
}
