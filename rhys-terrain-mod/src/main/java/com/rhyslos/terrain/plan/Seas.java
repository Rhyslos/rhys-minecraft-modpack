package com.rhyslos.terrain.plan;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.rhyslos.terrain.plan.Noise.ease;

/** The different kinds of sea floor. They come in patches 150 to 400 blocks wide, and each kind only where the sea has the right depth for it. */
public final class Seas {
    public enum Area {
        /** Open sand, which is most of what's between the others, and everything close to land. */
        SAND, SEAGRASS, CORAL, ROCKS, KELP, DEEP
    }

    /** What's in one place, and how many blocks it is to the next patch. */
    record Patch(Area area, double inside) {
    }

    private static final Patch OPEN = new Patch(Area.SAND, 99);
    private static final int WIDE = 290;
    private final Noise noise;
    private final Land land;
    private final Map<Long, Area> known = new ConcurrentHashMap<>();

    Seas(long seed, Land land) {
        noise = new Noise(seed, 47);
        this.land = land;
    }

    Patch at(double x, double z, double inland, double abyss) {
        if (abyss > 0.5) {
            return new Patch(Area.DEEP, 99);
        }
        if (inland > -0.03) {
            return OPEN;
        }
        double bentX = x + 34 * noise.at(x / 90, z / 90) + 9 * noise.at(x / 23, z / 23);
        double bentZ = z + 34 * noise.at(x / 90 + 50, z / 90) + 9 * noise.at(x / 23 + 50, z / 23);
        int cellX = (int) Math.floor(bentX / WIDE);
        int cellZ = (int) Math.floor(bentZ / WIDE);
        double nearest = 1e9;
        double second = 1e9;
        int bestX = 0;
        int bestZ = 0;
        for (int i = cellX - 1; i <= cellX + 1; i++) {
            for (int j = cellZ - 1; j <= cellZ + 1; j++) {
                double far = Math.hypot(middle(i, j, 0) - bentX, middle(j, i, 1) - bentZ);
                if (far < nearest) {
                    second = nearest;
                    nearest = far;
                    bestX = i;
                    bestZ = j;
                } else {
                    second = Math.min(second, far);
                }
            }
        }
        return new Patch(area(bestX, bestZ), (second - nearest) / 2);
    }

    private double middle(int along, int across, int side) {
        return (along + 0.15 + 0.7 * noise.random(along * 3 + side * 7000, across * 3 + side)) * WIDE;
    }

    private Area area(int cellX, int cellZ) {
        return known.computeIfAbsent((long) cellX << 32 | cellZ & 0xffffffffL, key -> {
            double x = middle(cellX, cellZ, 0);
            double z = middle(cellZ, cellX, 1);
            double deep = Shape.SEA - land.seaFloorHere(x, z);
            double grass = deep < 22 ? 4 : 0;
            double coral = deep < 26 ? 3 : 0;
            double rocks = deep > 13 && deep < 47 ? 2.6 : 0;
            double kelp = deep > 16 && deep < 43 ? 3 : 0;
            double sand = deep < 24 ? 1.2 : deep < 43 ? 1.5 : 2;
            double luck = noise.random(cellX * 5 + 3, cellZ * 5 + 1) * (grass + coral + rocks + kelp + sand);
            return (luck -= grass) < 0 ? Area.SEAGRASS : (luck -= coral) < 0 ? Area.CORAL : (luck -= rocks) < 0 ? Area.ROCKS : luck - kelp < 0 ? Area.KELP : Area.SAND;
        });
    }

    /** Rocks that stand up from the floor of a rocky reef, a few blocks high and with gaps to swim through. */
    double rocks(Patch patch, double x, double z) {
        if (patch.area != Area.ROCKS) {
            return 0;
        }
        double high = ease(0.02, 0.34, noise.at(x / 19, z / 19) + 0.35 * noise.at(x / 7, z / 7));
        return high * (5 + 7 * ease(-0.2, 0.5, noise.at(x / 60 + 30, z / 60))) * ease(2, 18, patch.inside);
    }
}
