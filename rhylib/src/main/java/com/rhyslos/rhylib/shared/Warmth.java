package com.rhyslos.rhylib.shared;

import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Warmth from the inside, like from a drink. It does nothing unless a mod with temperature is installed. */
public final class Warmth {
    private record Glow(float degrees, long until) {
    }

    private static final Map<UUID, Glow> GLOWING = new ConcurrentHashMap<>();

    private Warmth() {
    }

    public static void give(Player player, float degrees, int ticks) {
        GLOWING.put(player.getUUID(), new Glow(Math.max(degrees, of(player)), player.level().getGameTime() + ticks));
    }

    public static float of(Player player) {
        Glow glow = GLOWING.get(player.getUUID());
        return glow == null || player.level().getGameTime() > glow.until ? 0 : glow.degrees;
    }
}
