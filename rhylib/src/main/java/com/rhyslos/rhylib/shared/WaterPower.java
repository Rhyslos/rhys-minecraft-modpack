package com.rhyslos.rhylib.shared;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/** Lets machines from one mod run on water wheels from another. */
public final class WaterPower {
    private static final List<BiPredicate<Level, BlockPos>> WHEELS = new CopyOnWriteArrayList<>();

    private WaterPower() {
    }

    /** Adds a kind of wheel. It says whether there's a turning one at a position. */
    public static void addWheel(BiPredicate<Level, BlockPos> isTurningAt) {
        WHEELS.add(isTurningAt);
    }

    /** Whether a turning wheel touches this. */
    public static boolean hasWheelBeside(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos beside = pos.relative(direction);
            if (WHEELS.stream().anyMatch(wheel -> wheel.test(level, beside))) {
                return true;
            }
        }
        return false;
    }

    /** Whether a turning wheel stands right next to this. Without any mod that adds wheels, flowing water is enough. */
    public static boolean isPowered(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos beside = pos.relative(direction);
            FluidState fluid = level.getFluidState(beside);
            if (WHEELS.isEmpty() ? fluid.is(FluidTags.WATER) && !fluid.isSource() : WHEELS.stream().anyMatch(wheel -> wheel.test(level, beside))) {
                return true;
            }
        }
        return false;
    }
}
