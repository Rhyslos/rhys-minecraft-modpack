package com.rhyslos.villagers.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.villagers.registry.ModAttachments;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.village.Buildings.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What a village without people looks like, and how it's mended again. Every block that falls down is remembered together with
 * the land it's in. When people are back it's put in its place again, but only where nobody has built something else.
 */
public final class Ruins {
    /** One block: what was there, and what's there now. */
    private record Broken(BlockPos pos, BlockState before, BlockState now) {
        private static final Codec<Broken> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Broken::pos), BlockState.CODEC.fieldOf("before").forGetter(Broken::before), BlockState.CODEC.fieldOf("now").forGetter(Broken::now)).apply(instance, Broken::new));
    }

    /** Everything that has fallen down in one chunk, the lowest first, and how much there was at the start. */
    public record Damage(List<Broken> blocks, int all) {
        public static final Codec<Damage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Broken.CODEC.listOf().fieldOf("blocks").forGetter(Damage::blocks), Codec.INT.fieldOf("all").forGetter(Damage::all)).apply(instance, Damage::new));
    }

    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private Ruins() {
    }

    // Falling apart

    /** In land that's being made. The villages nobody has lived in for a long time are ruins from the start. */
    public static boolean make(WorldGenLevel level, ChunkPos chunk) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
        boolean placed = false;
        for (StructureStart start : villages(structures, chunk)) {
            VillageMap.Spot spot = VillageMap.of(region.getLevel()).at(start.getChunkPos());
            if (spot != null && spot.isAbandoned()) {
                placed |= decay(level, level.getChunk(chunk.x, chunk.z), start);
            }
        }
        return placed;
    }

    /** In a village where everyone has died. Never while someone can see it. */
    static void decay(ServerLevel level, LevelChunk chunk) {
        for (StructureStart start : villages(level.structureManager(), chunk.getPos())) {
            decay(level, chunk, start);
        }
    }

    private static List<StructureStart> villages(StructureManager structures, ChunkPos chunk) {
        var names = structures.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return structures.startsForStructure(chunk, structure -> names.wrapAsHolder(structure).is(StructureTags.VILLAGE)).stream().filter(StructureStart::isValid).toList();
    }

    private static boolean decay(WorldGenLevel level, ChunkAccess chunk, StructureStart start) {
        List<BoundingBox> buildings = start.getPieces().stream().map(StructurePiece::getBoundingBox).filter(box -> box.getYSpan() >= 3).toList();
        boolean placed = decay(level, chunk, buildings);
        // Something has moved into two of the houses.
        List<BuildingPiece> large = VillageBuildings.of(start).stream().filter(piece -> piece.kind() == Kind.CHURCH || piece.kind() == Kind.TAVERN || piece.kind() == Kind.BANK || piece.kind() == Kind.FORGE).limit(2).toList();
        for (BuildingPiece piece : large) {
            BlockPos inside = piece.kind().workplace(piece.origin(), piece.turn());
            if (new ChunkPos(inside).equals(chunk.getPos())) {
                spawner(level, chunk, inside);
                placed = true;
            }
        }
        return placed;
    }

    /** Takes down a part of everything in these boxes that's in this chunk. */
    public static boolean decay(WorldGenLevel level, ChunkAccess chunk, List<BoundingBox> buildings) {
        List<Broken> broken = new ArrayList<>();
        ChunkPos at = chunk.getPos();
        for (BoundingBox box : buildings) {
            for (int x = Math.max(at.getMinBlockX(), box.minX()); x <= Math.min(at.getMaxBlockX(), box.maxX()); x++) {
                for (int z = Math.max(at.getMinBlockZ(), box.minZ()); z <= Math.min(at.getMaxBlockZ(), box.maxZ()); z++) {
                    for (int y = box.minY() - 1; y <= box.maxY() + 3; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState before = level.getBlockState(pos);
                        BlockState now = worn(level, pos, before);
                        if (now != before && broken.stream().noneMatch(other -> other.pos.equals(pos))) {
                            level.setBlock(pos, now, QUIETLY);
                            broken.add(new Broken(pos, before, now));
                        }
                    }
                }
            }
        }
        remember(chunk, broken);
        return !broken.isEmpty();
    }

    private static void spawner(WorldGenLevel level, ChunkAccess chunk, BlockPos pos) {
        BlockState before = level.getBlockState(pos);
        if (!before.isAir() && !before.canBeReplaced() && !before.is(Blocks.COBWEB)) {
            return;
        }
        BlockState cage = Blocks.SPAWNER.defaultBlockState();
        level.setBlock(pos, cage, QUIETLY);
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(EntityType.SKELETON, RandomSource.create(pos.asLong()));
        }
    }

    private static void remember(ChunkAccess chunk, List<Broken> broken) {
        if (broken.isEmpty()) {
            return;
        }
        List<Broken> all = new ArrayList<>(broken);
        if (chunk.hasData(ModAttachments.DAMAGE)) {
            all.addAll(chunk.getData(ModAttachments.DAMAGE).blocks);
        }
        all.sort(Comparator.comparingInt(block -> block.pos.getY()));
        chunk.setData(ModAttachments.DAMAGE, new Damage(List.copyOf(all), all.size()));
        chunk.setUnsaved(true);
    }

    private static int luck(int x, int y, int z, int kind) {
        return (int) Math.floorMod(Mth.getSeed(x, y * 31 + kind, z) >> 16, 100L);
    }

    /** What a block has become after many years. The same one if nothing has happened to it. */
    private static BlockState worn(LevelReader level, BlockPos pos, BlockState state) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        int luck = luck(x, y, z, 1);
        if (state.isAir()) {
            // Cobwebs under the roofs.
            return luck < 3 && !level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isAir() ? Blocks.COBWEB.defaultBlockState() : state;
        }
        if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.LANTERN)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.is(Blocks.COBBLESTONE)) {
            return luck < 45 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : state;
        }
        if (state.is(Blocks.STONE_BRICKS)) {
            return luck < 30 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : luck < 50 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : state;
        }
        if (state.getBlock() instanceof CropBlock) {
            return luck < 50 ? Blocks.AIR.defaultBlockState() : Blocks.SHORT_GRASS.defaultBlockState();
        }
        if (state.is(Blocks.FARMLAND)) {
            return (luck < 30 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
        }
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof BedBlock || state.hasBlockEntity()) {
            return state;
        }
        boolean weak = state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_SLABS) || state.is(BlockTags.WOOL) || state.is(BlockTags.WOODEN_FENCES) || state.is(Blocks.GLASS_PANE)
                || state.is(Blocks.HAY_BLOCK) || state.is(BlockTags.TERRACOTTA);
        boolean strong = state.is(BlockTags.LOGS) || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS) || state.is(BlockTags.WALLS) || state.is(Blocks.SMOOTH_SANDSTONE) || state.is(Blocks.CUT_SANDSTONE) || state.is(Blocks.SANDSTONE);
        if (!weak && !strong) {
            return state;
        }
        // Whole pieces of a roof or a wall at a time, and then a few loose blocks.
        boolean hole = luck(x >> 2, y >> 2, z >> 2, 2) < (weak ? 34 : 14);
        // A floor is only broken here and there, so you can still walk in.
        boolean floor = level.getBlockState(pos.below()).is(BlockTags.DIRT);
        return luck < (floor ? 6 : hole ? 82 : weak ? 9 : 3) ? Blocks.AIR.defaultBlockState() : state;
    }

    // Mending

    /** How many blocks there still are to mend in this chunk. */
    public static int left(ChunkAccess chunk) {
        return chunk.hasData(ModAttachments.DAMAGE) ? chunk.getData(ModAttachments.DAMAGE).blocks.size() : 0;
    }

    /**
     * Puts blocks back, the lowest first.
     *
     * @param share how much of everything should be mended now, from 0 to 1
     * @param most  no more blocks than this
     */
    public static int mend(ServerLevel level, LevelChunk chunk, double share, int most) {
        if (!chunk.hasData(ModAttachments.DAMAGE)) {
            return 0;
        }
        Damage damage = chunk.getData(ModAttachments.DAMAGE);
        int count = Math.min(most, damage.blocks.size() - (int) Math.round(damage.all * (1 - share)));
        if (count <= 0) {
            return 0;
        }
        for (Broken block : damage.blocks.subList(0, count)) {
            // If someone has changed it, it's theirs now.
            if (level.getBlockState(block.pos) != block.now) {
                continue;
            }
            level.setBlock(block.pos, block.before, QUIETLY);
            for (BlockPos near : new BlockPos[]{block.pos, block.pos.north(), block.pos.south(), block.pos.east(), block.pos.west()}) {
                // Fences and windows join up again.
                if (level.isLoaded(near) && level.getBlockState(near).getBlock() instanceof CrossCollisionBlock) {
                    level.setBlock(near, Block.updateFromNeighbourShapes(level.getBlockState(near), level, near), QUIETLY);
                }
            }
        }
        List<Broken> left = List.copyOf(damage.blocks.subList(count, damage.blocks.size()));
        if (left.isEmpty()) {
            chunk.removeData(ModAttachments.DAMAGE);
        } else {
            chunk.setData(ModAttachments.DAMAGE, new Damage(left, damage.all));
        }
        chunk.setUnsaved(true);
        return count;
    }
}
