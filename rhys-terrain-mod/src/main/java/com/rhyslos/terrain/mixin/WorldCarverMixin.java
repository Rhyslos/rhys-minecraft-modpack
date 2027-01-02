package com.rhyslos.terrain.mixin;

import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/** Minecraft makes caves in two ways. The ones it digs afterwards also have to stay away from roads, houses, riverbanks and whole ground. */
@Mixin(WorldCarver.class)
abstract class WorldCarverMixin {
    @Inject(method = "carveBlock", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$holds(CarvingContext context, CarverConfiguration config, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biome, CarvingMask mask,
                                    BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos check, Aquifer aquifer, MutableBoolean surface, CallbackInfoReturnable<Boolean> result) {
        WorldPlan world = WorldPlan.current();
        // Only our overworld is this tall.
        if (world == null || chunk.getHeight() != WorldPlan.TALL) {
            return;
        }
        Plan plan = world.plan();
        if (plan.holds(pos.getX(), pos.getZ(), plan.finished(pos.getX(), pos.getZ()).height(pos.getX(), pos.getZ()) + 0.5 - pos.getY(), !Landscape.isBeforeRoads())) {
            result.setReturnValue(false);
        }
    }
}
