package com.rhyslos.farming.client;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.registry.ModParticles;
import com.rhyslos.farming.seasons.Blizzard;
import com.rhyslos.farming.seasons.Winter;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Light snow and fog around you in winter. */
@EventBusSubscriber(modid = Farming.MOD_ID, value = Dist.CLIENT)
public final class WinterWeather {
    private static final int AROUND = 18;
    private static final int FLAKES_PER_TICK = 40;
    /** In blocks. */
    private static final float FOG_STARTS = 0;
    private static final float FOG_ENDS = 80;
    private static final float BLIZZARD_FOG_ENDS = 28;

    /** How much winter there is right here, from 0 to 1. It changes slowly when you walk between warm and cold places. */
    private static float winter;
    private static float before;
    /** The same for a blizzard. */
    private static float storm;
    private static float stormBefore;

    private WinterWeather() {
    }

    /** The snow comes and goes, but never stops completely. */
    private static float heaviness(ClientLevel level) {
        double time = level.getGameTime();
        return (float) (0.6 + 0.25 * Math.sin(time / 1700) + 0.15 * Math.sin(time / 610));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            return;
        }
        Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
        BlockPos here = BlockPos.containing(eye);
        // Deep underground there's no weather.
        boolean outside = here.getY() > level.getHeight(Heightmap.Types.MOTION_BLOCKING, here.getX(), here.getZ()) - 16;
        float goal = outside && Winter.snows(level, level.getBiome(here).value()) ? 1 : 0;
        before = winter;
        winter += Mth.clamp(goal - winter, -0.01F, 0.01F);
        stormBefore = storm;
        storm += Mth.clamp((goal > 0 ? PlayerStats.received(Blizzard.STAT, 0) : 0) - storm, -0.005F, 0.005F);
        if (winter <= 0) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        float flakes = FLAKES_PER_TICK * winter * Mth.lerp(storm, heaviness(level), 3) * (status == ParticleStatus.ALL ? 1 : status == ParticleStatus.DECREASED ? 0.5F : 0.15F);
        RandomSource random = level.random;
        double wind = Math.sin(level.getGameTime() / 900.0) * 0.025 + storm * (0.3 + 0.08 * Math.sin(level.getGameTime() / 45.0));
        for (float left = flakes; left > 0; left--) {
            if (left < 1 && random.nextFloat() > left) {
                break;
            }
            // In a strong wind they have to start further away to get here.
            double x = eye.x - storm * 8 + (random.nextDouble() * 2 - 1) * AROUND;
            double z = eye.z + (random.nextDouble() * 2 - 1) * AROUND;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            // Not inside houses, and not so high up that you never see it.
            double lowest = Math.max(eye.y - 6, ground + 0.5);
            double highest = Math.max(eye.y + 12, ground + 3);
            if (lowest < eye.y + 14 && level.hasChunkAt(Mth.floor(x), Mth.floor(z))) {
                level.addParticle(ModParticles.SNOWFLAKE.get(), x, Mth.lerp(random.nextDouble(), lowest, highest), z, wind + 0.01, 0, wind * 0.6);
            }
        }
    }

    private static float fog(Camera camera, double partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        boolean cannotSee = camera.getEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
        if (level == null || camera.getFluidInCamera() != FogType.NONE || cannotSee || !FarmingConfig.SPEC.isLoaded()) {
            return 0;
        }
        return Mth.lerp((float) partialTick, before, winter) * Mth.lerp(storm, 0.7F + 0.3F * heaviness(level), 1) * FarmingConfig.WINTER_FOG.get().floatValue();
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float fog = Math.min(fog(event.getCamera(), event.getPartialTick()), 1.6F);
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || fog <= 0) {
            return;
        }
        float amount = Math.min(fog, 1);
        // Past 1 it only gets closer.
        float ends = Mth.lerp(Mth.lerp((float) event.getPartialTick(), stormBefore, storm), FOG_ENDS, BLIZZARD_FOG_ENDS) / Math.max(fog, 1);
        event.setNearPlaneDistance(Mth.lerp(amount, event.getNearPlaneDistance(), Math.min(event.getNearPlaneDistance(), FOG_STARTS)));
        event.setFarPlaneDistance(Mth.lerp(amount, event.getFarPlaneDistance(), Math.min(event.getFarPlaneDistance(), ends)));
        // Only counts when it's cancelled.
        event.setCanceled(true);
    }

    /** An overcast sky, or the fog would stop in the middle of a blue one. */
    public static Vec3 sky(Vec3 color, float partialTick) {
        float amount = Math.min(fog(Minecraft.getInstance().gameRenderer.getMainCamera(), partialTick), 1) * 0.85F;
        double grey = color.x * 0.3 + color.y * 0.5 + color.z * 0.2;
        return amount <= 0 ? color : color.lerp(new Vec3(grey, grey * 1.01, Math.min(grey * 1.05, 1)), amount);
    }

    /** Grey instead of blue. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float amount = Math.min(fog(event.getCamera(), event.getPartialTick()), 1) * 0.75F;
        if (amount <= 0) {
            return;
        }
        float grey = event.getRed() * 0.3F + event.getGreen() * 0.5F + event.getBlue() * 0.2F;
        event.setRed(Mth.lerp(amount, event.getRed(), grey));
        event.setGreen(Mth.lerp(amount, event.getGreen(), grey * 1.01F));
        event.setBlue(Mth.lerp(amount, event.getBlue(), Math.min(grey * 1.04F, 1)));
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        winter = 0;
        before = 0;
        storm = 0;
        stormBefore = 0;
    }
}
