package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Trees thin out up the mountains and stop at the treeline. Works for trees from any mod, and not for saplings. */
@Mixin(TreeFeature.class)
abstract class TreeFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$treeline(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> result) {
        if (context.level() instanceof WorldGenRegion) {
            Plan plan = WorldPlan.of(context.level());
            BlockPos pos = context.origin();
            if (plan != null && context.random().nextDouble() >= plan.trees(pos.getX(), pos.getZ())) {
                result.setReturnValue(false);
            }
        }
    }
}
