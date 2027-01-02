package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No villages where even the best spot is too rough, and nothing that would stick out into a trench or a great hall. */
@Mixin(StructurePlacement.class)
abstract class StructurePlacementMixin {
    @Shadow
    protected abstract int salt();

    @Inject(method = "isStructureChunk", at = @At("RETURN"), cancellable = true)
    private void rhys_terrain$tooRough(ChunkGeneratorStructureState state, int x, int z, CallbackInfoReturnable<Boolean> result) {
        WorldPlan world = WorldPlan.current();
        // The number that only villages have.
        if (result.getReturnValue() && salt() == 10387312 && world != null) {
            ChunkPos chunk = new ChunkPos(x, z);
            result.setReturnValue(world.allowsVillage(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()));
        } else if (result.getReturnValue() && world != null && (!world.plan().hasRoomBelow((x << 4) + 8, (z << 4) + 8)
                // The number that only ocean monuments have.
                || salt() == 10387313 && !world.plan().isLevelSeaFloor((x << 4) + 8, (z << 4) + 8))) {
            result.setReturnValue(false);
        }
    }
}
