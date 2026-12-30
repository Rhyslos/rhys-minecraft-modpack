package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModDataMaps;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.water.ClayPotBlock;
import com.rhyslos.survival.water.Drinking;
import com.rhyslos.survival.water.Thirst;
import com.rhyslos.survival.water.Water;
import com.rhyslos.survival.water.WaterContents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.breakBlock;
import static com.rhyslos.survival.gametest.TestHelp.count;
import static com.rhyslos.survival.gametest.TestHelp.hasRecipe;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class WaterTests {
    @GameTest(template = "empty")
    public static void placesDecideWhatWaterIsLike(GameTestHelper helper) {
        checkBiome(helper, Biomes.RIVER, Water.SAFE);
        checkBiome(helper, Biomes.FOREST, Water.STILL);
        checkBiome(helper, Biomes.MANGROVE_SWAMP, Water.SWAMPY);
        checkBiome(helper, Biomes.WARM_OCEAN, Water.SEA);
        checkBiome(helper, Biomes.BEACH, Water.SEA);
        helper.succeed();
    }

    private static void checkBiome(GameTestHelper helper, ResourceKey<Biome> biome, Water expected) {
        Water water = Water.in(helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome));
        helper.assertTrue(water == expected, biome.location() + " should have " + expected + " water, not " + water);
    }

    @GameTest(template = "empty")
    public static void drinkingDependsOnTheWater(GameTestHelper helper) {
        ServerPlayer player = thirstyPlayer(helper);
        Drinking.drink(player, Water.SAFE, 5);
        assertWater(helper, player, 15);
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER), "clean water shouldn't make you sick");
        Drinking.drink(player, Water.SEA, 5);
        assertWater(helper, player, 13);
        Drinking.drink(player, Water.SWAMPY, 5);
        assertWater(helper, player, 18);
        helper.assertTrue(player.hasEffect(MobEffects.HUNGER) && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "swampy water should make you sick");
        helper.succeed();
    }

    /** About half should get sick, and drinking more at the same stop shouldn't add more risk. */
    @GameTest(template = "empty")
    public static void stillWaterIsACoinFlip(GameTestHelper helper) {
        int sick = 0;
        for (int i = 0; i < 100; i++) {
            ServerPlayer player = thirstyPlayer(helper);
            Drinking.drink(player, Water.STILL, 2);
            boolean first = player.hasEffect(MobEffects.HUNGER);
            for (int j = 0; j < 4; j++) {
                Drinking.drink(player, Water.STILL, 2);
            }
            helper.assertTrue(first == player.hasEffect(MobEffects.HUNGER), "the risk should only be taken once");
            sick += first ? 1 : 0;
            player.discard();
        }
        helper.assertTrue(sick > 25 && sick < 75, sick + " of 100 got sick");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void handsCanScoopWater(GameTestHelper helper) {
        ServerPlayer player = thirstyPlayer(helper);
        helper.setBlock(BASE.north(2).below(), Blocks.WATER);
        player.setXRot(0);
        Drinking.drinkFromHands(player);
        assertWater(helper, player, 10);
        player.setXRot(90);
        Drinking.drinkFromHands(player);
        Drinking.drinkFromHands(player);
        assertWater(helper, player, 12);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void workMakesYouThirsty(GameTestHelper helper) {
        Thirst thirst = new Thirst(20, 0);
        thirst.exhaust(3);
        helper.assertTrue(thirst.water == 20, "too early");
        thirst.exhaust(9);
        helper.assertTrue(thirst.water == 17 && thirst.exhaustion == 0, "expected 17, got " + thirst.water);
        thirst.exhaust(1000);
        helper.assertTrue(thirst.water == 0, "it should stop at empty");
        Integer melon = Items.MELON_SLICE.builtInRegistryHolder().getData(ModDataMaps.WATER);
        helper.assertTrue(melon != null && melon == 3, "melon should give water, got " + melon);
        helper.succeed();
    }

    /** Waits for the real boiling time. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void fireBoilsThePot(GameTestHelper helper) {
        placePot(helper, Water.SWAMPY, 4);
        helper.setBlock(BASE.east(2).below(), Blocks.STONE);
        helper.setBlock(BASE.east(2), ClayPotBlock.filled(ModBlocks.CLAY_POT.get().defaultBlockState(), Water.SWAMPY, 4));
        helper.runAfterDelay(380, () -> helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SWAMPY));
        helper.runAfterDelay(420, () -> {
            helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SAFE);
            helper.assertBlockProperty(BASE, ClayPotBlock.DRINKS, 4);
            helper.assertBlockProperty(BASE, ClayPotBlock.LEGS, true);
            helper.assertBlockProperty(BASE.east(2), ClayPotBlock.CONTENTS, Water.SWAMPY);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void seaWaterLeavesSalt(GameTestHelper helper) {
        ServerPlayer player = thirstyPlayer(helper);
        placePot(helper, Water.SEA, 3);
        boil(helper);
        helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SALT);
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getInventory().countItem(ModItems.SALT.get()) == 3, "expected 3 salt");
        helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.NONE);
        assertWater(helper, player, 10);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void snowMeltsAndRainFills(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.SNOWBALL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 16));
        placePot(helper, Water.NONE, 0);
        for (int i = 0; i < 6; i++) {
            helper.useBlock(BASE, player);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 12, "a pot takes 4 snowballs");
        boil(helper);
        helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SAFE);

        placePot(helper, Water.NONE, 0);
        rain(helper);
        rain(helper);
        helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SAFE);
        helper.assertBlockProperty(BASE, ClayPotBlock.DRINKS, 2);
        placePot(helper, Water.SWAMPY, 1);
        rain(helper);
        helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SWAMPY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterskinCarriesWater(GameTestHelper helper) {
        ServerPlayer player = thirstyPlayer(helper);
        ItemStack skin = new ItemStack(ModItems.SMALL_WATERSKIN.get());
        WaterContents.set(skin, WaterContents.of(Water.SWAMPY, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, skin);
        placePot(helper, Water.SAFE, 1);
        helper.useBlock(BASE, player);
        helper.assertBlockProperty(BASE, ClayPotBlock.CONTENTS, Water.SAFE);

        placePot(helper, Water.NONE, 0);
        helper.useBlock(BASE, player);
        helper.assertTrue(WaterContents.get(skin).drinks() == 0, "the swampy water should be poured into the pot");
        helper.assertBlockProperty(BASE, ClayPotBlock.DRINKS, 2);
        boil(helper);
        helper.useBlock(BASE, player);
        helper.assertTrue(WaterContents.get(skin).equals(new WaterContents(Water.SAFE, 2)), "the clean water should go back into the waterskin");

        skin.getItem().finishUsingItem(skin, helper.getLevel(), player);
        helper.assertTrue(WaterContents.get(skin).drinks() == 1, "one drink should be left");
        assertWater(helper, player, 15);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterRecipes(GameTestHelper helper) {
        for (String id : new String[]{"clay_pot", "small_waterskin"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, id)), "missing recipe " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void potKeepsItsWater(GameTestHelper helper) {
        ServerPlayer player = thirstyPlayer(helper);
        placePot(helper, Water.STILL, 3);
        breakBlock(helper, player, BASE);
        helper.assertTrue(count(helper, ModItems.CLAY_POT.get()) == 1, "the pot should drop");
        ItemEntity pot = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(3), item -> item.getItem().is(ModItems.CLAY_POT)).getFirst();
        helper.assertTrue(WaterContents.get(pot.getItem()).equals(new WaterContents(Water.STILL, 3)), "with the water still in it");
        helper.succeed();
    }

    private static ServerPlayer thirstyPlayer(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.getData(ModAttachments.THIRST).water = 10;
        return player;
    }

    private static void assertWater(GameTestHelper helper, ServerPlayer player, int expected) {
        int water = player.getData(ModAttachments.THIRST).water;
        helper.assertTrue(water == expected, "expected " + expected + " water, got " + water);
    }

    private static void placePot(GameTestHelper helper, Water water, int drinks) {
        helper.setBlock(BASE, Blocks.AIR);
        helper.setBlock(BASE.below(), Blocks.CAMPFIRE);
        helper.setBlock(BASE, ClayPotBlock.filled(ModBlocks.CLAY_POT.get().defaultBlockState(), water, drinks).setValue(ClayPotBlock.LEGS, true));
    }

    private static void boil(GameTestHelper helper) {
        helper.getBlockState(BASE).tick(helper.getLevel(), helper.absolutePos(BASE), helper.getLevel().random);
    }

    private static void rain(GameTestHelper helper) {
        var state = helper.getBlockState(BASE);
        state.getBlock().handlePrecipitation(state, helper.getLevel(), helper.absolutePos(BASE), Biome.Precipitation.RAIN);
    }
}
