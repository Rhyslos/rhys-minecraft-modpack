package com.rhyslos.farming.brewing;

import com.rhyslos.farming.registry.ModItems;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Everything you can brew: what goes in, and what it does for you. Each batch also needs water. */
public enum Brew {
    /** Makes you tougher. */
    BEER(MobEffects.DAMAGE_RESISTANCE, 90, new Part(stack -> stack.is(ModItems.BARLEY_TAG), 3), new Part(stack -> stack.is(ModItems.HOPS_TAG), 1)),
    /** Heals you slowly. */
    MEAD(MobEffects.REGENERATION, 25, new Part(stack -> stack.is(Items.HONEY_BOTTLE), 2)),
    /** Ciders make you faster. */
    APPLE_CIDER(MobEffects.MOVEMENT_SPEED, 90, new Part(stack -> stack.is(Items.APPLE), 4)),
    PEAR_CIDER(MobEffects.MOVEMENT_SPEED, 90, new Part(stack -> stack.is(ModItems.PEARS), 4)),
    BERRY_CIDER(MobEffects.MOVEMENT_SPEED, 90, new Part(stack -> stack.is(ModItems.BERRIES), 4));

    public record Part(Predicate<ItemStack> ingredient, int count) {
    }

    public final Holder<MobEffect> effect;
    public final int seconds;
    private final List<Part> parts;

    Brew(Holder<MobEffect> effect, int seconds, Part... parts) {
        this.effect = effect;
        this.seconds = seconds;
        this.parts = List.of(parts);
    }

    public List<Part> parts() {
        return parts;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether these could still become this drink, with more added. */
    private boolean allows(List<ItemStack> ingredients) {
        return ingredients.stream().allMatch(stack -> parts.stream().anyMatch(part -> part.ingredient.test(stack)))
                && parts.stream().allMatch(part -> ingredients.stream().filter(part.ingredient).count() <= part.count);
    }

    private boolean isComplete(List<ItemStack> ingredients) {
        return allows(ingredients) && parts.stream().allMatch(part -> ingredients.stream().filter(part.ingredient).count() == part.count);
    }

    public static boolean canAdd(List<ItemStack> ingredients) {
        for (Brew brew : values()) {
            if (brew.allows(ingredients)) {
                return true;
            }
        }
        return false;
    }

    /** The finished mix, or null. */
    public static Brew of(List<ItemStack> ingredients) {
        for (Brew brew : values()) {
            if (brew.isComplete(ingredients)) {
                return brew;
            }
        }
        return null;
    }
}
