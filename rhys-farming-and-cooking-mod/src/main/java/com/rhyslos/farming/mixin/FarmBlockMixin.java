package com.rhyslos.farming.mixin;

import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.crops.WeedsBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water next to the soil isn't enough any more. Rain still is. */
@Mixin(FarmBlock.class)
public class FarmBlockMixin {
    @Inject(method = "isNearWater", at = @At("HEAD"), cancellable = true)
    private static void ignoreWater(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> info) {
        info.setReturnValue(false);
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void drySlowly(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
        int moisture = state.getValue(FarmBlock.MOISTURE);
        WeedsBlock.maybeSprout(level, pos, moisture, random);
        if (moisture > 0 && !level.isRainingAt(pos.above()) && random.nextDouble() >= FarmingConfig.SOIL_DRIES.get()) {
            info.cancel();
        }
    }
}
