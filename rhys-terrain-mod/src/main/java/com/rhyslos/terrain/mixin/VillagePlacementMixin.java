package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Villages look for gentle ground instead of landing anywhere. Everything that asks where villages are gets the same answer. */
@Mixin(RandomSpreadStructurePlacement.class)
abstract class VillagePlacementMixin extends StructurePlacement {
    /** The number that only villages have, in data/minecraft/worldgen/structure_set/villages.json. */
    private static final int VILLAGES = 10387312;

    @Shadow
    @Final
    private int spacing;
    @Shadow
    @Final
    private int separation;

    private VillagePlacementMixin(Vec3i offset, FrequencyReductionMethod reduction, float frequency, int salt, Optional<ExclusionZone> exclusion) {
        super(offset, reduction, frequency, salt, exclusion);
    }

    @Inject(method = "getPotentialStructureChunk", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$gentleGround(long seed, int x, int z, CallbackInfoReturnable<ChunkPos> result) {
        WorldPlan world = WorldPlan.current();
        // Datapacks can move villages further apart. Then Minecraft picks the spots itself.
        if (salt() == VILLAGES && world != null && spacing == 34 && separation == 8) {
            int[] middle = world.plan().village(Math.floorDiv(x, spacing), Math.floorDiv(z, spacing));
            result.setReturnValue(new ChunkPos(middle[0] >> 4, middle[1] >> 4));
        }
    }
}
