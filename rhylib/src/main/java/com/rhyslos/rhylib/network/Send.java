package com.rhyslos.rhylib.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends messages to players. Every mod uses this. */
public final class Send {
    private Send() {
    }

    /** Does nothing for players who can't receive it, like the fake ones in tests or someone who's just leaving. */
    public static void to(ServerPlayer player, CustomPacketPayload message) {
        if (player.connection != null && player.connection.hasChannel(message.type())) {
            PacketDistributor.sendToPlayer(player, message);
        }
    }
}
