package com.rhyslos.farming.brewing;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.rhyslos.farming.Farming;
import com.rhyslos.farming.registry.ModAttachments;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** One or two drinks are fine. After that the screen starts to sway, and it wears off by itself. */
public final class Drunk {
    public static final ResourceLocation STAT = Farming.id("drunk");
    /** How much you can drink before it shows. */
    public static final float FINE = 2;
    private static final float WEARS_OFF_PER_SECOND = 1 / 75F;

    private Drunk() {
    }

    public static void drink(ServerPlayer player) {
        float drunk = player.getData(ModAttachments.DRUNK) + 1;
        player.setData(ModAttachments.DRUNK, drunk);
        if (drunk > FINE && drunk - 1 <= FINE) {
            player.displayClientMessage(Component.translatable("message.rhys_farming.drunk"), true);
        }
        if (drunk > 5) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
        }
        PlayerStats.send(player, STAT, drunk);
    }

    /** Dying sobers you up, and the screen has to know. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        tell(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        tell(event.getEntity());
    }

    private static void tell(Player someone) {
        if (someone instanceof ServerPlayer player) {
            PlayerStats.send(player, STAT, player.getData(ModAttachments.DRUNK));
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            float drunk = player.getData(ModAttachments.DRUNK);
            if (drunk > 0) {
                drunk = Math.max(drunk - WEARS_OFF_PER_SECOND, 0);
                player.setData(ModAttachments.DRUNK, drunk);
                PlayerStats.send(player, STAT, drunk);
            }
        }
    }
}
