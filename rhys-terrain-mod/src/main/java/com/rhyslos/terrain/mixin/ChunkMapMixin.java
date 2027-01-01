package com.rhyslos.terrain.mixin;

import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.BooleanSupplier;

/**
 * Closing a world can get stuck on "Saving world" forever in Minecraft itself, if land is still being made. It keeps asking
 * whether the land is finished without taking a break, and the land can't be finished until it does. A break now and then is enough.
 */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    @ModifyVariable(method = "processUnloads", at = @At("HEAD"), argsOnly = true)
    private BooleanSupplier rhys_terrain$takeBreaks(BooleanSupplier hasTime) {
        long end = System.nanoTime() + 200_000_000L;
        return () -> hasTime.getAsBoolean() && System.nanoTime() < end;
    }
}
