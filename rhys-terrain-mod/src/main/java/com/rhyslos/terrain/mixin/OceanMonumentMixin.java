package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.List;

/** Minecraft builds every ocean monument at the same height. Our seas are deeper, so there it would stand on long stilts. */
@Mixin(OceanMonumentPieces.MonumentBuilding.class)
abstract class OceanMonumentMixin extends StructurePiece {
    private static final int WIDE = 58;

    @Shadow
    @Final
    private List<?> childPieces;

    private OceanMonumentMixin(StructurePieceType type, int depth, BoundingBox box) {
        super(type, depth, box);
    }

    /** It's made again from the seed when a world is opened, and has to end up in the same place then. */
    @Inject(method = "<init>(Lnet/minecraft/util/RandomSource;IILnet/minecraft/core/Direction;)V", at = @At("RETURN"))
    private void rhys_terrain$onTheSeaFloor(RandomSource random, int x, int z, Direction direction, CallbackInfo info) {
        WorldPlan world = WorldPlan.current();
        if (world == null) {
            return;
        }
        Plan plan = world.plan();
        int[] floor = new int[49];
        for (int i = 0; i < floor.length; i++) {
            floor[i] = plan.groundQuick(x + i % 7 * WIDE / 6, z + i / 7 * WIDE / 6);
        }
        Arrays.sort(floor);
        // A bit above the middle, so it isn't buried on the high side.
        int down = Math.min(0, Math.max(-100, floor[31] + 1) - boundingBox.minY());
        move(0, down, 0);
        for (Object child : childPieces) {
            ((StructurePiece) child).move(0, down, 0);
        }
    }
}
