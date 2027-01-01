package com.rhyslos.terrain.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Fills the gap under village houses on a slope with stone, so none of them float. Comes after the houses. */
public class FoundationFeature extends Feature<NoneFeatureConfiguration> {
    private static final int DEEPEST = 12;

    public FoundationFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!(context.level() instanceof WorldGenRegion level) || WorldPlan.of(level) == null) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        boolean placed = false;
        for (StructureStart start : level.getLevel().structureManager().forWorldGenRegion(level).startsForStructure(chunk, structure -> structures.wrapAsHolder(structure).is(StructureTags.VILLAGE))) {
            for (StructurePiece piece : start.getPieces()) {
                BoundingBox box = piece.getBoundingBox();
                // Streets are only one or two blocks high, and follow the ground already.
                if (box.getYSpan() > 3 && box.intersects(chunk.getMinBlockX(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ())) {
                    placed |= support(level, chunk, box);
                }
            }
        }
        return placed;
    }

    private static boolean support(WorldGenLevel level, ChunkPos chunk, BoundingBox box) {
        boolean placed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), chunk.getMinBlockX()); x <= Math.min(box.maxX(), chunk.getMaxBlockX()); x++) {
            for (int z = Math.max(box.minZ(), chunk.getMinBlockZ()); z <= Math.min(box.maxZ(), chunk.getMaxBlockZ()); z++) {
                BlockState floor = level.getBlockState(pos.set(x, box.minY(), z));
                if (floor.isAir() || floor.canBeReplaced()) {
                    continue;
                }
                BlockState fill = floor.is(BlockTags.DIRT) || floor.is(Blocks.DIRT_PATH) || floor.is(Blocks.FARMLAND) ? Blocks.DIRT.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                int y = box.minY() - 1;
                while (y > box.minY() - DEEPEST && level.getBlockState(pos.set(x, y, z)).canBeReplaced()) {
                    level.setBlock(pos, fill, Block.UPDATE_CLIENTS);
                    placed = true;
                    y--;
                }
            }
        }
        return placed;
    }
}
