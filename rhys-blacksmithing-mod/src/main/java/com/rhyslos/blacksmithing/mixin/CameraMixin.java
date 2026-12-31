package com.rhyslos.blacksmithing.mixin;

import com.rhyslos.blacksmithing.client.Hammering;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the camera from behind you to over your shoulder while you work. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void move(float forwards, float up, float sideways);

    @Inject(method = "setup", at = @At("TAIL"))
    private void overShoulder(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo info) {
        if (detached && Hammering.overShoulder()) {
            move(0, 0.45F, -1.1F);
        }
    }
}
