package com.rhyslos.villagers.village;

import com.rhyslos.villagers.registry.ModFeatures;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Buildings.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One of our buildings as a part of a village, so Minecraft puts it up together with the houses. */
public class BuildingPiece extends StructurePiece {
    private final Kind kind;
    private final BlockPos origin;
    private final Style style;

    public BuildingPiece(Kind kind, BlockPos origin, Style style) {
        super(ModFeatures.BUILDING.get(), 0, room(kind, origin));
        this.kind = kind;
        this.origin = origin;
        this.style = style;
    }

    public BuildingPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModFeatures.BUILDING.get(), tag);
        kind = Kind.valueOf(tag.getString("Kind"));
        origin = BlockPos.of(tag.getLong("Origin"));
        style = Style.valueOf(tag.getString("Style"));
    }

    /** With the doorstep and the sign in front. Minecraft levels the land around a piece so it ends right below it, and that has to be the floor. */
    private static BoundingBox room(Kind kind, BlockPos origin) {
        BoundingBox box = Buildings.box(kind, origin);
        return new BoundingBox(box.minX(), origin.getY() + 1, box.minZ(), box.maxX(), box.maxY(), box.maxZ() + 1);
    }

    public Kind kind() {
        return kind;
    }

    public BlockPos origin() {
        return origin;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putLong("Origin", origin.asLong());
        tag.putString("Style", style.name());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox part, ChunkPos chunk, BlockPos pos) {
        Buildings.buildPart(level, part, kind, origin, style);
    }
}
