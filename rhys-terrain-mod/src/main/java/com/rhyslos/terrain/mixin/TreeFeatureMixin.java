package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.trees.BigTrees;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wild trees are big, thin out up the mountains and stop at the treeline. Saplings grow like they always have. */
@Mixin(TreeFeature.class)
abstract class TreeFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$wildTrees(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> result) {
        if (context.level() instanceof WorldGenRegion) {
            Plan plan = WorldPlan.of(context.level());
            BlockPos pos = context.origin();
            if (plan == null) {
                return;
            }
            BigTrees.Result grown = context.random().nextDouble() >= plan.trees(pos.getX(), pos.getZ(), context.config().trunkProvider.getState(context.random(), pos).is(BlockTags.SPRUCE_LOGS)) ? BigTrees.Result.NONE : BigTrees.grow(context.level(), plan, pos, context.config(), context.random());
            if (grown != BigTrees.Result.ORDINARY) {
                result.setReturnValue(grown == BigTrees.Result.GROWN);
            }
        }
    }
}
