package com.rhyslos.farming.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.rhyslos.farming.seasons.Winter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Snow doesn't make you or the soil wet. */
@Mixin(Level.class)
public abstract class LevelMixin {
    @ModifyReturnValue(method = "isRainingAt", at = @At("RETURN"))
    private boolean notInWinter(boolean rains, BlockPos pos) {
        Level level = (Level) (Object) this;
        return rains && !Winter.snows(level, level.getBiome(pos).value());
    }
}
