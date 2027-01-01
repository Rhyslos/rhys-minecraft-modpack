package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.smithing.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The outline of a piece of metal, as a grid of pixels. It starts as a bar and turns into the outline of the
 * finished thing, which is read from its own picture. So new pictures work by themselves.
 */
final class MetalShape {
    static final int SIZE = 16;

    private record Key(Item look, int step, int steps) {
    }

    private static final Map<Key, MetalShape> KNOWN = new HashMap<>();

    private final boolean[] filled;
    private final int[] colors;
    private final List<Integer> middle = new ArrayList<>();

    private MetalShape(boolean[] filled, int[] colors) {
        this.filled = filled;
        this.colors = colors;
        // The spot stays away from the edges when there's room.
        for (int inside = 4; inside >= 0 && middle.size() < 3; inside--) {
            middle.clear();
            for (int i = 0; i < filled.length; i++) {
                int x = i % SIZE;
                int y = i / SIZE;
                int around = (has(x - 1, y) ? 1 : 0) + (has(x + 1, y) ? 1 : 0) + (has(x, y - 1) ? 1 : 0) + (has(x, y + 1) ? 1 : 0);
                if (filled[i] && around >= inside) {
                    middle.add(i);
                }
            }
        }
    }

    static MetalShape of(Work work) {
        int steps = work.needed();
        return KNOWN.computeIfAbsent(new Key(work.look(), work.repair() ? steps : Math.min(work.hits(), steps), steps), MetalShape::make);
    }

    /** Anything smithed: a bar for ingots, and its own outline for what's done. */
    static MetalShape of(ItemStack stack) {
        Work work = stack.get(ModComponents.WORK);
        return work != null ? of(work) : KNOWN.computeIfAbsent(new Key(stack.getItem(), Metal.ofIngot(stack) == null ? 1 : 0, 1), MetalShape::make);
    }

    /** Pictures can change when resource packs do. */
    static void forget() {
        KNOWN.clear();
    }

    boolean has(int x, int y) {
        return x >= 0 && y >= 0 && x < SIZE && y < SIZE && filled[x + y * SIZE];
    }

    int color(int x, int y) {
        return colors[x + y * SIZE];
    }

    /** One of the pixels where the spot can be. */
    int pick(int seed) {
        return middle.isEmpty() ? SIZE * SIZE / 2 + SIZE / 2 : middle.get(Math.floorMod(seed * 0x9E3779B1 >>> 8, middle.size()));
    }

    private static MetalShape make(Key key) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(key.look).getParticleIcon();
        int width = sprite.contents().width();
        int height = sprite.contents().height();
        boolean[] goal = new boolean[SIZE * SIZE];
        int[] colors = new int[SIZE * SIZE];
        for (int i = 0; i < goal.length; i++) {
            int x = (i % SIZE * 2 + 1) * width / (SIZE * 2);
            int y = (i / SIZE * 2 + 1) * height / (SIZE * 2);
            int abgr = sprite.getPixelRGBA(0, x, y);
            goal[i] = abgr >>> 24 > 128;
            colors[i] = (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF;
        }
        dropSpecks(goal);
        float done = key.step / (float) key.steps;
        if (done >= 1) {
            return new MetalShape(goal, colors);
        }
        boolean[] bar = new boolean[SIZE * SIZE];
        for (int i = 0; i < bar.length; i++) {
            bar[i] = i % SIZE >= 3 && i % SIZE <= 12 && i / SIZE >= 6 && i / SIZE <= 10;
        }
        float[] fromBar = distances(bar);
        float[] fromGoal = distances(goal);
        boolean[] filled = new boolean[SIZE * SIZE];
        for (int i = 0; i < filled.length; i++) {
            filled[i] = fromBar[i] * (1 - done) + fromGoal[i] * done > -0.35F;
        }
        return new MetalShape(filled, colors);
    }

    /** Tiny loose bits, like the corner mark on a placeholder picture, aren't part of the shape. */
    private static void dropSpecks(boolean[] shape) {
        boolean[] seen = new boolean[shape.length];
        for (int start = 0; start < shape.length; start++) {
            if (!shape[start] || seen[start]) {
                continue;
            }
            List<Integer> group = new ArrayList<>(List.of(start));
            seen[start] = true;
            for (int i = 0; i < group.size(); i++) {
                int at = group.get(i);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int x = at % SIZE + dx;
                        int y = at / SIZE + dy;
                        int next = x + y * SIZE;
                        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE && shape[next] && !seen[next]) {
                            seen[next] = true;
                            group.add(next);
                        }
                    }
                }
            }
            if (group.size() <= 4) {
                group.forEach(at -> shape[at] = false);
            }
        }
    }

    /** How far each pixel is from the edge. Positive inside, negative outside. */
    private static float[] distances(boolean[] shape) {
        float[] distances = new float[shape.length];
        for (int i = 0; i < shape.length; i++) {
            float nearest = SIZE;
            for (int j = 0; j < shape.length; j++) {
                if (shape[i] != shape[j]) {
                    nearest = Math.min(nearest, (float) Math.hypot(i % SIZE - j % SIZE, i / SIZE - j / SIZE));
                }
            }
            distances[i] = shape[i] ? nearest : -nearest;
        }
        return distances;
    }
}
