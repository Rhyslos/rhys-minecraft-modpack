package com.rhyslos.rhylib.shared;

import net.minecraft.world.level.Level;

import java.util.Locale;
import java.util.function.IntSupplier;

/** Four months that follow the day count. It only runs when a mod that uses it is installed. */
public final class Calendar {
    private static final int DAY = 24000;
    private static IntSupplier daysPerMonth;

    public enum Month {
        SPRING, SUMMER, FALL, WINTER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private Calendar() {
    }

    public static void start(IntSupplier daysInAMonth) {
        daysPerMonth = daysInAMonth;
    }

    public static boolean isRunning() {
        return daysPerMonth != null;
    }

    public static Month month(Level level) {
        return month(level.getDayTime());
    }

    public static Month month(long dayTime) {
        return isRunning() ? Month.values()[(int) (Math.max(dayTime, 0) / DAY / daysPerMonth.getAsInt() % 4)] : Month.SPRING;
    }

    /** Which day of the month it is, starting at 1. */
    public static int dayOfMonth(Level level) {
        return (int) (Math.max(level.getDayTime(), 0) / DAY % daysPerMonth.getAsInt()) + 1;
    }

    public static boolean isWinter(Level level) {
        return isRunning() && month(level) == Month.WINTER;
    }
}
