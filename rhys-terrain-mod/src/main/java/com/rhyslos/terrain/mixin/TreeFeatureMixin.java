package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Noise;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.trees.BigTrees;
import com.rhyslos.terrain.world.MountainBiomes;
import com.rhyslos.terrain.world.TreeCover;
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
            boolean spruce = context.config().trunkProvider.getState(context.random(), pos).is(BlockTags.SPRUCE_LOGS);
            double likely = plan.trees(pos.getX(), pos.getZ(), spruce);
            if (spruce && likely > 0) {
                var biome = context.level().getBiome(pos);
                // In a mixed forest there are few at the bottom, and then more and more up the mountain.
                likely *= biome.is(MountainBiomes.MIXED) ? Noise.ease(-8, 34, plan.above(pos.getX(), pos.getZ()))
                        // And a few stand in the other forests close by, so one goes over into the other.
                        : biome.is(MountainBiomes.BELOW_MOUNTAINS) ? Noise.ease(3, 30, plan.mountainsNear(pos.getX(), pos.getZ())) : 1;
            }
            likely *= likely > 0 ? TreeCover.at(context.level(), plan, pos) : 0;
            BigTrees.Result grown = context.random().nextDouble() >= likely ? BigTrees.Result.NONE : BigTrees.grow(context.level(), plan, pos, context.config(), context.random());
            if (grown != BigTrees.Result.ORDINARY) {
                result.setReturnValue(grown == BigTrees.Result.GROWN);
            }
        }
    }
}
