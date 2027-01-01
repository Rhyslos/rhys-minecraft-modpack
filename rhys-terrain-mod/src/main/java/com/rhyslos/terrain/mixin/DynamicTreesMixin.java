package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Trees from Dynamic Trees follow the same rules as ours on mountains and by roads. Does nothing without that mod. */
@Pseudo
@Mixin(targets = "com.dtteam.dynamictrees.worldgen.OverworldGroundFinder", remap = false)
abstract class DynamicTreesMixin {
    @Inject(method = "findGround", at = @At("RETURN"), cancellable = true, remap = false)
    private void rhys_terrain$wildTrees(LevelAccessor level, BlockPos start, Heightmap.Types heightmap, CallbackInfoReturnable<List<BlockPos>> result) {
        Plan plan = level instanceof WorldGenLevel wild ? WorldPlan.of(wild) : null;
        if (plan != null && !plan.hasTree(start.getX(), start.getZ())) {
            // Trees in caves far below can stay.
            int surface = plan.top(start.getX(), start.getZ()) - 8;
            result.setReturnValue(result.getReturnValue().stream().filter(ground -> ground.getY() < surface).toList());
        }
    }
}
