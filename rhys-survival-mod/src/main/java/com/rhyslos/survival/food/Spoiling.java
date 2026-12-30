package com.rhyslos.survival.food;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.food.Freshness.Stage;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/** Makes food and raw hides go from fresh to stale to rotten, unless they're preserved. */
public final class Spoiling {
    private static final int DAY = 24000;
    private static final float STALE_NUTRITION = 0.6F;
    private static final float ROTTEN_NUTRITION = 0.25F;
    private static final float PRESERVED_NUTRITION = 0.75F;

    private Spoiling() {
    }

    /** Uses the time of day, so skipping the night also ages food. */
    public static long now(ServerLevel level) {
        return level.getServer().overworld().getDayTime();
    }

    /** How many days until it's rotten, or 0 if it never rots. */
    public static float shelfLife(ItemStack stack) {
        if (stack.isEmpty() || stack.is(ModTags.NEVER_ROTS)) {
            return 0;
        }
        Float days = stack.getItemHolder().getData(ModDataMaps.SHELF_LIFE);
        // Food from other mods gets something in the middle.
        return days != null ? days : stack.getItem().components().has(DataComponents.FOOD) ? 6 : 0;
    }

    public static boolean spoils(ItemStack stack) {
        return SurvivalConfig.ROTTING.get() && shelfLife(stack) > 0 && !Freshness.stageOf(stack).isPreserved();
    }

    /**
     * Brings it up to date.
     *
     * @param stop whether it's in a place where it keeps
     */
    public static void update(ItemStack stack, long now, boolean stop) {
        if (!spoils(stack)) {
            return;
        }
        Freshness before = stack.get(ModComponents.FRESHNESS);
        if (before == null) {
            before = new Freshness(Stage.FRESH, now, false);
            stack.set(ModComponents.FRESHNESS, before);
        }
        if (before.stopped() && stop) {
            return;
        }
        // Nothing gets older while it's stopped, and the clock can be set back.
        long age = before.stopped() ? before.time() : Math.max(now - before.time(), 0);
        long half = (long) (shelfLife(stack) * SurvivalConfig.SHELF_LIFE.get() * DAY / 2);
        Stage stage = before.stage();
        while (!before.stopped() && stage != Stage.ROTTEN && age >= half) {
            age -= half;
            stage = stage == Stage.FRESH ? Stage.STALE : Stage.ROTTEN;
        }
        if (stage == before.stage() && stop == before.stopped()) {
            return;
        }
        stack.set(ModComponents.FRESHNESS, new Freshness(stage, stop ? age : now - age, stop));
        if (stage != before.stage()) {
            // Goes by what it was worth until now, so well-grown vegetables stay better than poor ones.
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null) {
                float left = before.stage() == Stage.STALE ? ROTTEN_NUTRITION / STALE_NUTRITION : ROTTEN_NUTRITION;
                stack.set(DataComponents.FOOD, stage == Stage.STALE ? scaled(food, STALE_NUTRITION, food.effects()) : scaled(food, left, List.of(
                        new FoodProperties.PossibleEffect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.8F),
                        new FoodProperties.PossibleEffect(() -> new MobEffectInstance(MobEffects.POISON, 100), 0.3F))));
            }
        }
    }

    /** Salted, smoked and dried things keep forever. */
    public static ItemStack preserve(ItemStack stack, Stage how, Level level) {
        ItemStack preserved = stack.copy();
        preserved.set(ModComponents.FRESHNESS, new Freshness(how, 0, true));
        FoodProperties food = stack.getItem().components().get(DataComponents.FOOD);
        if (food != null) {
            if (how != Stage.SALTED) {
                // Smoked and dried meat is ready to eat, so it's worth about as much as cooked meat.
                FoodProperties cooked = level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(new ItemStack(stack.getItem())), level)
                        .map(recipe -> recipe.value().getResultItem(level.registryAccess()).get(DataComponents.FOOD)).orElse(null);
                food = scaled(cooked != null ? cooked : food, PRESERVED_NUTRITION, List.of());
            } else {
                food = scaled(food, PRESERVED_NUTRITION, food.effects());
            }
            preserved.set(DataComponents.FOOD, food);
        }
        return preserved;
    }

    private static FoodProperties scaled(FoodProperties food, float by, List<FoodProperties.PossibleEffect> effects) {
        return new FoodProperties(Math.max(Math.round(food.nutrition() * by), 1), food.saturation() * by, food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), effects);
    }

    /** A dark room underground keeps food just as well as salt does. */
    public static boolean isCellar(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBrightness(LightLayer.SKY, above) == 0
                && level.getBrightness(LightLayer.BLOCK, above) <= SurvivalConfig.CELLAR_LIGHT.get()
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - pos.getY() >= 3;
    }
}
