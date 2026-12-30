package com.rhyslos.survival.food;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/** What a player has eaten lately. */
public class Diet {
    private static final int REMEMBERED = 10;
    public static final Codec<Diet> CODEC = BuiltInRegistries.ITEM.byNameCodec().listOf().xmap(Diet::new, diet -> diet.recent);

    private final List<Item> recent;

    // Only needed for a moment, so these aren't saved.
    int foodBefore = 20;
    float saturationBefore = 5;
    BlockPos lastClicked = BlockPos.ZERO;

    public Diet(List<Item> recent) {
        this.recent = new ArrayList<>(recent);
    }

    /** Something you haven't had for a while fills you a little more, and the same thing again and again a little less. */
    public float worth(Item food) {
        long times = recent.stream().filter(food::equals).count();
        return times == 0 ? 1.15F : times <= 2 ? 1 : Math.max(1 - 0.05F * (times - 2), 0.7F);
    }

    public void eat(Item food) {
        recent.add(food);
        if (recent.size() > REMEMBERED) {
            recent.removeFirst();
        }
    }
}
