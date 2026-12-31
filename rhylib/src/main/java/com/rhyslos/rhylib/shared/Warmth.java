package com.rhyslos.rhylib.shared;

import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Warmth from the inside, like from a drink. It does nothing unless a mod with temperature is installed. */
public final class Warmth {
    private record Glow(float degrees, long until) {
    }

    private static final Map<UUID, Glow> GLOWING = new ConcurrentHashMap<>();
    private static final Map<UUID, Glow> CHILLED = new ConcurrentHashMap<>();

    private Warmth() {
    }

    public static void give(Player player, float degrees, int ticks) {
        GLOWING.put(player.getUUID(), new Glow(Math.max(degrees, now(GLOWING, player)), player.level().getGameTime() + ticks));
    }

    /** The opposite: a cold wind. */
    public static void chill(Player player, float degrees, int ticks) {
        CHILLED.put(player.getUUID(), new Glow(degrees, player.level().getGameTime() + ticks));
    }

    /** Time starts over in every world, so nobody should stay warm from the last one. */
    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        GLOWING.clear();
        CHILLED.clear();
    }

    /** Below 0 when the wind is stronger. */
    public static float of(Player player) {
        return now(GLOWING, player) - now(CHILLED, player);
    }

    private static float now(Map<UUID, Glow> from, Player player) {
        Glow glow = from.get(player.getUUID());
        return glow == null || player.level().getGameTime() > glow.until ? 0 : glow.degrees;
    }
}
