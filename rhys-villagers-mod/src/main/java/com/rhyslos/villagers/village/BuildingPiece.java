package com.rhyslos.villagers.village;

import com.rhyslos.villagers.registry.ModFeatures;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Buildings.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One of our buildings as a part of a village, so Minecraft puts it up together with the houses. */
public class BuildingPiece extends StructurePiece {
    private final Kind kind;
    private final BlockPos origin;
    private final Style style;
    private final Rotation turn;

    public BuildingPiece(Kind kind, BlockPos origin, Style style) {
        this(kind, origin, style, Rotation.NONE);
    }

    public BuildingPiece(Kind kind, BlockPos origin, Style style, Rotation turn) {
        super(ModFeatures.BUILDING.get(), 0, room(kind, origin, turn));
        this.turn = turn;
        this.kind = kind;
        this.origin = origin;
        this.style = style;
    }

    public BuildingPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModFeatures.BUILDING.get(), tag);
        kind = Kind.valueOf(tag.getString("Kind"));
        origin = BlockPos.of(tag.getLong("Origin"));
        style = Style.valueOf(tag.getString("Style"));
        turn = Rotation.values()[tag.getInt("Turn") & 3];
    }

    /** With the doorstep and the sign in front. Minecraft levels the land around a piece so it ends right below it, and that has to be the floor. */
    private static BoundingBox room(Kind kind, BlockPos origin, Rotation turn) {
        BoundingBox box = Buildings.box(kind, origin, turn);
        Direction door = turn.rotate(Direction.SOUTH);
        return new BoundingBox(box.minX() + Math.min(0, door.getStepX()), origin.getY() + 1, box.minZ() + Math.min(0, door.getStepZ()), box.maxX() + Math.max(0, door.getStepX()), box.maxY(), box.maxZ() + Math.max(0, door.getStepZ()));
    }

    public Kind kind() {
        return kind;
    }

    public BlockPos origin() {
        return origin;
    }

    public Rotation turn() {
        return turn;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putLong("Origin", origin.asLong());
        tag.putString("Style", style.name());
        tag.putInt("Turn", turn.ordinal());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox part, ChunkPos chunk, BlockPos pos) {
        Buildings.buildPart(level, part, kind, origin, style, turn);
    }
}
