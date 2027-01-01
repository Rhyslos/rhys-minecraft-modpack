package com.rhyslos.terrain.plan;

import java.util.List;

/** Whoever makes the roads that are cut into the land. */
public interface Ways {
    List<Way> near(int minX, int minZ, int maxX, int maxZ);

    /** Land asked about before this is true isn't kept. */
    boolean isReady();
}
