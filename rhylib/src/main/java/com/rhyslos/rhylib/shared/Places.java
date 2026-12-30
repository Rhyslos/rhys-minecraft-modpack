package com.rhyslos.rhylib.shared;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;

/** Special places that a mod knows about and others can react to, like music that changes in a tavern. */
public final class Places {
    /** The later ones are more special than the first. */
    public enum Place {
        NOWHERE, VILLAGE, TAVERN, RAID
    }

    private static final List<BiFunction<ServerLevel, BlockPos, Place>> FINDERS = new CopyOnWriteArrayList<>();

    private Places() {
    }

    public static void add(BiFunction<ServerLevel, BlockPos, Place> finder) {
        FINDERS.add(finder);
    }

    /** The most special place here. */
    public static Place at(ServerLevel level, BlockPos pos) {
        Place best = level.getRaidAt(pos) != null ? Place.RAID : level.isVillage(pos) ? Place.VILLAGE : Place.NOWHERE;
        for (BiFunction<ServerLevel, BlockPos, Place> finder : FINDERS) {
            Place found = finder.apply(level, pos);
            if (found.compareTo(best) > 0) {
                best = found;
            }
        }
        return best;
    }
}
