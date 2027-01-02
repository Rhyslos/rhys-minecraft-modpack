package com.rhyslos.villagers.village;

import com.rhyslos.villagers.roads.HarbourPlan;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Buildings.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

import java.util.ArrayList;
import java.util.List;

/** Finds room for the church, the tavern and the rest while a village is being planned, before its land is made. */
public final class VillageBuildings {
    private VillageBuildings() {
    }

    /** The middle of the houses Minecraft made, whatever we've added around them. */
    public static BlockPos middle(StructureStart start) {
        return BoundingBox.encapsulatingBoxes(start.getPieces().stream().filter(piece -> !(piece instanceof BuildingPiece)).map(StructurePiece::getBoundingBox).toList())
                .orElse(start.getBoundingBox()).getCenter();
    }

    public static List<BuildingPiece> of(StructureStart start) {
        return start.getPieces().stream().filter(piece -> piece instanceof BuildingPiece).map(piece -> (BuildingPiece) piece).toList();
    }

    /** The same village with our buildings in it. */
    public static StructureStart add(StructureStart start, ChunkGenerator generator, RandomState state, LevelHeightAccessor height, ChunkPos chunk, int references) {
        List<StructurePiece> pieces = new ArrayList<>(start.getPieces());
        HarbourPlan plan = VillageMap.harbourOf(generator, chunk);
        BoundingBox harbour = plan == null ? null : Harbour.room(plan);
        if (harbour != null) {
            // Minecraft doesn't mind putting houses in the water, but that's where the harbour goes. The first piece is the middle of the village.
            pieces.removeIf(piece -> piece != start.getPieces().getFirst() && piece.getBoundingBox().intersects(harbour.minX() - 2, harbour.minZ() - 2, harbour.maxX() + 2, harbour.maxZ() + 2));
        }
        BlockPos middle = middle(start);
        Style style = Style.of(generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(middle.getX()), QuartPos.fromBlock(middle.getY()), QuartPos.fromBlock(middle.getZ()), state.sampler()));
        List<BoundingBox> taken = new ArrayList<>(pieces.stream().map(StructurePiece::getBoundingBox).toList());
        taken.addAll(VillageMap.roadsThrough(generator, middle, 80));
        if (harbour != null) {
            taken.add(harbour);
            pieces.addAll(Harbour.buildings(plan, style));
        }
        RandomSource random = RandomSource.create(chunk.toLong() * 31 + 7);
        for (Kind kind : Village.START) {
            if (plan != null && kind == Kind.TAVERN) {
                // It's on the quay instead.
                continue;
            }
            BlockPos origin = find(kind, middle, taken, generator, state, height, random);
            if (origin != null) {
                BuildingPiece piece = new BuildingPiece(kind, origin, style);
                pieces.add(piece);
                taken.add(piece.getBoundingBox());
            }
        }
        return new StructureStart(start.getStructure(), chunk, references, new PiecesContainer(pieces));
    }

    private static BlockPos find(Kind kind, BlockPos middle, List<BoundingBox> taken, ChunkGenerator generator, RandomState state, LevelHeightAccessor height, RandomSource random) {
        BlockPos best = null;
        int least = 8;
        int asked = 0;
        for (int i = 0; i < 400 && asked < 40; i++) {
            double turn = random.nextDouble() * Math.PI * 2;
            // Starts close and slowly looks further away.
            double distance = 14 + 54 * Math.min(i / 300.0 + random.nextDouble() * 0.2, 1);
            int x = middle.getX() + (int) (Math.cos(turn) * distance) - kind.width / 2;
            int z = middle.getZ() + (int) (Math.sin(turn) * distance) - kind.depth / 2;
            if (taken.stream().anyMatch(box -> box.maxX() + 2 >= x && box.minX() - 2 <= x + kind.width && box.maxZ() + 2 >= z && box.minZ() - 3 <= z + kind.depth)) {
                continue;
            }
            // Asking how high the land will be takes long, so only about places with room.
            asked++;
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            int sum = 0;
            int[][] corners = {{0, 0}, {kind.width - 1, 0}, {0, kind.depth}, {kind.width - 1, kind.depth}};
            for (int[] corner : corners) {
                int y = generator.getBaseHeight(x + corner[0], z + corner[1], Heightmap.Types.WORLD_SURFACE_WG, height, state) - 1;
                low = Math.min(low, y);
                high = Math.max(high, y);
                sum += y;
            }
            if (high - low < least && generator.getBaseHeight(x + kind.width / 2, z + kind.depth / 2, Heightmap.Types.OCEAN_FLOOR_WG, height, state) >= low - 1 && low > generator.getSeaLevel() - 1) {
                least = high - low;
                best = new BlockPos(x, Math.round(sum / 4f), z);
                if (least <= 2) {
                    return best;
                }
            }
        }
        return best;
    }
}
