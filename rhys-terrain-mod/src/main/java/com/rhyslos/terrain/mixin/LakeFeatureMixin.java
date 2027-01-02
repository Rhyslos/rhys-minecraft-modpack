package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pools of lava in the open are a rare find. */
@Mixin(LakeFeature.class)
abstract class LakeFeatureMixin {
    /** One in this many of those Minecraft wanted to make. */
    private static final int RARE = 10;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$fewer(FeaturePlaceContext<LakeFeature.Configuration> context, CallbackInfoReturnable<Boolean> result) {
        Plan plan = WorldPlan.of(context.level());
        BlockPos pos = context.origin();
        // Deep down they're as common as always. In a mountainside one can be seen from outside even if it's not at the top.
        if (plan != null && pos.getY() > plan.lowest(pos.getX(), pos.getZ()) - 14
                && context.config().fluid().getState(context.random(), pos).getFluidState().is(FluidTags.LAVA) && context.random().nextInt(RARE) > 0) {
            result.setReturnValue(false);
        }
    }
}
