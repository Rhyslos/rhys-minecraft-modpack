package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.world.PlanFunction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Minecraft looks for underground water in every block of the sky, which takes long in a world this tall. */
@Mixin(targets = "net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer")
abstract class AquiferMixin {
    @Inject(method = "computeSubstance", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$sky(DensityFunction.FunctionContext at, double density, CallbackInfoReturnable<BlockState> result) {
        if (density == PlanFunction.SKY && at.blockY() > 63) {
            result.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
