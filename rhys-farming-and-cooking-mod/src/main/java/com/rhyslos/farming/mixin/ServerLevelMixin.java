package com.rhyslos.farming.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.rhyslos.farming.seasons.Winter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freezes water on winter nights, and fills cauldrons and pots with snow instead of rain. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tickPrecipitation", at = @At("TAIL"))
    private void freeze(BlockPos pos, CallbackInfo info) {
        Winter.freezeAround((ServerLevel) (Object) this, pos);
    }

    @WrapOperation(method = "tickPrecipitation", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation snowInWinter(Biome biome, BlockPos pos, Operation<Biome.Precipitation> usual) {
        return Winter.weather((ServerLevel) (Object) this, biome, usual.call(biome, pos));
    }
}
