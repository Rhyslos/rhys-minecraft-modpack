package com.rhyslos.survival.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Servers kick players who float for too long. Hanging in a rope isn't floating. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerConnectionAccessor {
    @Accessor("aboveGroundTickCount")
    void rhys$setAboveGroundTickCount(int ticks);
}
