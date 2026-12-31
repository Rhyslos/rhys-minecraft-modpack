package com.rhyslos.farming.seasons;

import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.rhyslos.farming.Farming;
import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Warmth;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** One big snowstorm every winter, on a day that only the world's seed knows. */
public final class Blizzard {
    /** Tells players' games to show the storm. */
    public static final ResourceLocation STAT = Farming.id("blizzard");
    public static final int LENGTH = 10000;
    /** How long the drifts take to shrink afterwards. */
    private static final int SETTLES = 48000;
    private static final int WARNING = 1500;
    private static final float CHILL = 10;

    private enum Phase { NONE, COMING, HERE }

    private static Phase last = Phase.NONE;
    /** A blizzard started with the command takes the place of that winter's own. */
    private static long movedYear = -1;
    private static long movedTo;

    private Blizzard() {
    }

    private static long year(Level level) {
        return level.getDayTime() / (24000L * 4 * FarmingConfig.DAYS_PER_MONTH.get());
    }

    /** When this winter's blizzard starts, in ticks since the winter began. */
    static long start(ServerLevel level) {
        long year = year(level);
        if (year == movedYear) {
            return movedTo;
        }
        RandomSource random = RandomSource.create(level.getSeed() * 31 + year * 7919);
        // Some warm-up draws, since the first ones are alike for years next to each other.
        for (int i = 0; i < 5; i++) {
            random.nextInt();
        }
        int days = FarmingConfig.DAYS_PER_MONTH.get();
        // Not right at the start, and early enough to be over before spring.
        int day = days < 5 ? 0 : 2 + random.nextInt(days - 4);
        return day * 24000L + 1000 + random.nextInt(8000);
    }

    private static boolean canCome(Level level) {
        return Calendar.isWinter(level) && FarmingConfig.WINTER_SNOW.get() && FarmingConfig.BLIZZARD.get();
    }

    public static boolean isHere(ServerLevel level) {
        return phase(level) == Phase.HERE;
    }

    private static Phase phase(ServerLevel level) {
        if (!canCome(level)) {
            return Phase.NONE;
        }
        long since = Winter.sinceMonthBegan(level) - start(level);
        return since < -WARNING || since >= LENGTH ? Phase.NONE : since < 0 ? Phase.COMING : Phase.HERE;
    }

    /** How much of the blizzard's snow is on the ground, from 0 to 1. */
    static float depth(ServerLevel level) {
        if (!canCome(level)) {
            return 0;
        }
        float since = Winter.sinceMonthBegan(level) - start(level);
        return since < LENGTH ? Mth.clamp(since / LENGTH, 0, 1) : Mth.clamp(1 - (since - LENGTH) / SETTLES, 0, 1);
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) {
            return;
        }
        Phase now = phase(level);
        if (now != last) {
            boolean ends = last == Phase.HERE;
            last = now;
            if (now != Phase.NONE || ends) {
                String message = now == Phase.COMING ? "coming" : now == Phase.HERE ? "here" : "over";
                level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("blizzard.rhys_farming." + message).withStyle(ChatFormatting.AQUA), false);
            }
            if (ends) {
                level.setWeatherParameters(12000, 0, false, false);
            }
            level.getServer().getPlayerList().getPlayers().forEach(Blizzard::tell);
        }
        if (now != Phase.HERE) {
            return;
        }
        if (!level.isRaining()) {
            level.setWeatherParameters(0, LENGTH, true, false);
        }
        for (ServerPlayer player : level.players()) {
            if (level.canSeeSky(player.blockPosition()) && Winter.snows(level, level.getBiome(player.blockPosition()).value())) {
                Warmth.chill(player, CHILL, 60);
            }
        }
    }

    private static void tell(ServerPlayer player) {
        PlayerStats.send(player, STAT, last == Phase.HERE ? 1 : 0);
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        last = Phase.NONE;
        movedYear = -1;
    }

    /** For operators who don't want to wait for it. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var notNow = new SimpleCommandExceptionType(Component.translatable("blizzard.rhys_farming.not_now"));
        event.getDispatcher().register(Commands.literal("blizzard").requires(source -> source.hasPermission(2)).executes(context -> {
            ServerLevel level = context.getSource().getServer().overworld();
            if (!canCome(level)) {
                throw notNow.create();
            }
            movedYear = year(level);
            movedTo = Winter.sinceMonthBegan(level);
            return 1;
        }));
    }
}
