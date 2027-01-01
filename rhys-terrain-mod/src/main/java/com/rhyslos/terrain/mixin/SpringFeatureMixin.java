package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Springs need bare rock beside open air, and our mountains have a lot of that. Without this, water and lava run down every side of them. */
@Mixin(SpringFeature.class)
abstract class SpringFeatureMixin {
    /** One in this many of the water springs above ground stays. */
    private static final int RARE = 25;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$fewer(FeaturePlaceContext<SpringConfiguration> context, CallbackInfoReturnable<Boolean> result) {
        BlockPos pos = context.origin();
        // Down in the caves they're as common as always.
        if (pos.getY() > 56 && WorldPlan.of(context.level()) != null && (context.config().state.is(FluidTags.LAVA) || context.random().nextInt(RARE) > 0)) {
            result.setReturnValue(false);
        }
    }
}
