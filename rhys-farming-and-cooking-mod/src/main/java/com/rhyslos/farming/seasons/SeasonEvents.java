package com.rhyslos.farming.seasons;

import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Calendar.Month;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Tells players which month it is, and makes winter nights long. */
public final class SeasonEvents {
    /** A winter day passes faster and a winter night slower, so a whole day still takes about as long. */
    private static final float WINTER_DAY = 1.5F;
    private static final float WINTER_NIGHT = 0.75F;

    private static final int WINTER_DUSK = 12500;

    private static Month last;

    private SeasonEvents() {
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) {
            return;
        }
        Month month = Calendar.month(level);
        if (last != null && month != last) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("month.rhys_farming." + month.id() + ".begins").withStyle(ChatFormatting.GOLD), false);
        }
        last = month;
        long time = level.getDayTime() % 24000;
        level.setDayTimePerTick(month != Month.WINTER || !FarmingConfig.LONG_WINTER_NIGHTS.get() ? -1 : time < WINTER_DUSK ? WINTER_DAY : WINTER_NIGHT);
    }

    /** What time it is after this many real ticks of winter. */
    static float later(float time, float ticks) {
        if (!FarmingConfig.LONG_WINTER_NIGHTS.get()) {
            return time + ticks;
        }
        while (true) {
            float ofDay = time % 24000;
            boolean day = ofDay < WINTER_DUSK;
            float speed = day ? WINTER_DAY : WINTER_NIGHT;
            float left = (day ? WINTER_DUSK : 24000) - ofDay;
            if (ticks * speed <= left) {
                return time + ticks * speed;
            }
            time += left;
            ticks -= left / speed;
        }
    }

    /** The speed of the day is saved with the world, and shouldn't stay if the mod is taken out. */
    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        event.getServer().overworld().setDayTimePerTick(-1);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        last = null;
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        Level level = event.getEntity().level();
        event.getEntity().sendSystemMessage(Component.translatable("month.rhys_farming.today", Component.translatable("month.rhys_farming." + Calendar.month(level).id()),
                Calendar.dayOfMonth(level), FarmingConfig.DAYS_PER_MONTH.get()).withStyle(ChatFormatting.GRAY));
    }
}
