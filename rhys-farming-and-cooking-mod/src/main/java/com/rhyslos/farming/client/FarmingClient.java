package com.rhyslos.farming.client;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.brewing.Drunk;
import com.rhyslos.farming.crops.Grade;
import com.rhyslos.farming.crops.WateringCanItem;
import com.rhyslos.farming.registry.ModComponents;
import com.rhyslos.farming.registry.ModParticles;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = Farming.MOD_ID, value = Dist.CLIENT)
public final class FarmingClient {
    private FarmingClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRecipes.OVEN_MENU.get(), OvenScreen::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SNOWFLAKE.get(), SnowflakeParticle::provider);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Grade grade = event.getItemStack().get(ModComponents.GRADE);
        if (grade != null) {
            event.getToolTip().add(1, Component.translatable("grade.rhys_farming." + grade.getSerializedName()).withStyle(grade == Grade.FINE ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        if (event.getItemStack().getItem() instanceof WateringCanItem) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_farming.water", WateringCanItem.water(event.getItemStack()), WateringCanItem.SIZE).withStyle(ChatFormatting.GRAY));
        }
    }

    /** The world tilts slowly from side to side when you've had too much. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        float drunk = PlayerStats.received(Drunk.STAT, 0) - Drunk.FINE;
        if (minecraft.player == null || drunk <= 0) {
            return;
        }
        double time = minecraft.player.tickCount + event.getPartialTick();
        double strength = Math.min(drunk, 4) * minecraft.options.screenEffectScale().get();
        event.setRoll((float) (event.getRoll() + Math.sin(time * 0.05) * 3 * strength));
        event.setYaw((float) (event.getYaw() + Math.sin(time * 0.037) * 1.5 * strength));
        event.setPitch((float) (event.getPitch() + Math.sin(time * 0.043 + 1) * strength));
    }
}
