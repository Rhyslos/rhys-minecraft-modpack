package com.rhyslos.terrain.wild;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.function.Predicate;

/** The animals that live on land, how large they are, and what they like to eat. The models are made by another Claude together with Rhy. */
public enum WildSpecies {
    STAG(1.1F, 1.9F, 16, 0.24F, true, false, WildSpecies::grazes),
    DOE(0.9F, 1.5F, 12, 0.24F, true, false, WildSpecies::grazes),
    BEAVER(0.7F, 0.6F, 10, 0.17F, true, false, stack -> stack.is(ItemTags.SAPLINGS) || stack.is(Items.APPLE)),
    OTTER(0.6F, 0.6F, 8, 0.24F, true, false, stack -> stack.is(ItemTags.FISHES)),
    SQUIRREL(0.45F, 0.7F, 3, 0.3F, true, false, stack -> stack.is(ItemTags.CHICKEN_FOOD) || stack.is(Items.BROWN_MUSHROOM)),
    HEDGEHOG(0.45F, 0.4F, 4, 0.14F, false, true, stack -> stack.is(Items.SWEET_BERRIES) || stack.is(Items.APPLE)),
    BADGER(0.8F, 0.6F, 12, 0.2F, true, true, stack -> stack.is(Items.SWEET_BERRIES) || stack.is(Items.APPLE)),
    RACCOON(0.6F, 0.7F, 8, 0.24F, true, true, stack -> stack.is(Items.BREAD) || stack.is(Items.APPLE) || stack.is(ItemTags.FISHES)),
    WILD_BOAR(0.9F, 1, 18, 0.22F, false, false, stack -> stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(Items.BEETROOT) || stack.is(Items.BROWN_MUSHROOM)),
    OWL(0.5F, 0.8F, 6, 0.2F, true, true, stack -> stack.is(Items.RABBIT) || stack.is(Items.CHICKEN)),
    SEAGULL(0.45F, 0.6F, 4, 0.2F, true, false, stack -> stack.is(ItemTags.FISHES) || stack.is(Items.BREAD)),
    CROW(0.4F, 0.5F, 4, 0.2F, true, false, stack -> stack.is(ItemTags.CHICKEN_FOOD) || stack.is(Items.BREAD)),
    RAVEN(0.5F, 0.65F, 6, 0.2F, true, false, stack -> stack.is(ItemTags.CHICKEN_FOOD) || stack.is(Items.BREAD)),
    CRANE(0.6F, 1.5F, 8, 0.2F, true, false, stack -> stack.is(ItemTags.CHICKEN_FOOD) || stack.is(ItemTags.FISHES));

    public final float wide;
    public final float tall;
    public final int health;
    public final float speed;
    /** Runs or flies away from anyone who doesn't sneak. */
    public final boolean shy;
    /** Stays mostly where it is in the daytime. */
    public final boolean nightly;
    public final Predicate<ItemStack> food;

    WildSpecies(float wide, float tall, int health, float speed, boolean shy, boolean nightly, Predicate<ItemStack> food) {
        this.wide = wide;
        this.tall = tall;
        this.health = health;
        this.speed = speed;
        this.shy = shy;
        this.nightly = nightly;
        this.food = food;
    }

    private static boolean grazes(ItemStack stack) {
        return stack.is(Items.WHEAT) || stack.is(Items.APPLE) || stack.is(Items.CARROT);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isDeer() {
        return this == STAG || this == DOE;
    }

    public boolean isBird() {
        return ordinal() >= OWL.ordinal();
    }

    public boolean swims() {
        return this == BEAVER || this == OTTER;
    }

    /** Whether they keep together. */
    public boolean isSocial() {
        return isDeer() || this == WILD_BOAR || this == CROW || this == SEAGULL || this == CRANE;
    }
}
