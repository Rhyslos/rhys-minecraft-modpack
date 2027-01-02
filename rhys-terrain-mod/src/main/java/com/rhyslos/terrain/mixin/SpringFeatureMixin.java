package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Springs need bare rock beside open air, and our mountains have a lot of that. Without this, water and lava run down every side of them and end in the middle of the grass. */
@Mixin(SpringFeature.class)
abstract class SpringFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$fewer(FeaturePlaceContext<SpringConfiguration> context, CallbackInfoReturnable<Boolean> result) {
        BlockPos pos = context.origin();
        Plan plan = WorldPlan.of(context.level());
        // Down in the caves they're as common as always.
        if (plan != null && pos.getY() > plan.lowest(pos.getX(), pos.getZ()) - 6) {
            result.setReturnValue(false);
        }
    }
}
