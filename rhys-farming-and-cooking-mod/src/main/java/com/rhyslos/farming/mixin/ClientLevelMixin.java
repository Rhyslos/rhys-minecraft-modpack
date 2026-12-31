package com.rhyslos.farming.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.rhyslos.farming.client.WinterWeather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Makes the sky grey in winter. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3 overcast(Vec3 color, Vec3 pos, float partialTick) {
        return WinterWeather.sky(color, partialTick);
    }
}
