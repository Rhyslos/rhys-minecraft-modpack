package com.rhyslos.terrain.plan;

/**
 * A road, with one point for about every block.
 *
 * @param y     how high up it is, which can be half a block
 * @param shape how much the land follows the road, from 0 to 1
 */
public record Way(int[] x, int[] z, float[] y, boolean[] open, float[] shape, int minX, int minZ, int maxX, int maxZ) {
}
