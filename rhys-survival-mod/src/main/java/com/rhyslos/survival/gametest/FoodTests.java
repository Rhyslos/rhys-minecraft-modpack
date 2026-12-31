package com.rhyslos.survival.gametest;

import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.SimpleContainer;
import com.rhyslos.rhylib.shared.WaterCarriers;
import com.rhyslos.survival.water.WaterContents;
import com.rhyslos.survival.water.Water;
import java.util.List;
import java.util.ArrayList;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.minecraft.world.entity.item.ItemEntity;
import com.rhyslos.survival.hides.HideEvents;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.food.FoodEvents;
import com.rhyslos.survival.food.Freshness;
import com.rhyslos.survival.food.Freshness.Stage;
import com.rhyslos.survival.food.RackBlockEntity;
import com.rhyslos.survival.food.Spoiling;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.storage.StorageBlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.count;
import static com.rhyslos.survival.gametest.TestHelp.hasRecipe;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class FoodTests {
    private static final long DAY = 24000;

    @GameTest(template = "empty")
    public static void openingAFurnaceDoesntStopIt(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        SimpleContainer furnace = new SimpleContainer(3);
        furnace.setItem(0, new ItemStack(Items.BEEF, 5));
        furnace.setItem(2, new ItemStack(Items.COOKED_BEEF));
        FoodEvents.onOpen(new PlayerContainerEvent.Open(player, new FurnaceMenu(1, player.getInventory(), furnace, new SimpleContainerData(4))));
        helper.assertTrue(ItemStack.isSameItemSameComponents(furnace.getItem(2), new ItemStack(Items.COOKED_BEEF)), "the next steak has to fit on top of this one, but it's " + furnace.getItem(2).getComponentsPatch());
        helper.assertTrue(furnace.getItem(0).has(ModComponents.FRESHNESS), "raw meat should still get older in there");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wellWaterInBottlesIsSafe(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.WATER));
        WaterCarriers.fillAll(player);
        ItemStack bottle = player.getInventory().items.stream().filter(stack -> stack.is(Items.POTION)).findFirst().orElseThrow();
        helper.assertTrue(WaterContents.get(bottle).water() == Water.SAFE, "water from a well should be safe, not " + WaterContents.get(bottle));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void playersKeepTheirLeather(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemEntity leather = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.LEATHER, 5));
        HideEvents.onDrops(new LivingDropsEvent(player, player.damageSources().generic(), new ArrayList<>(List.of(leather)), false));
        helper.assertTrue(leather.getItem().is(Items.LEATHER), "dying shouldn't turn leather into hides");
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, BASE);
        HideEvents.onDrops(new LivingDropsEvent(cow, cow.damageSources().generic(), new ArrayList<>(List.of(leather)), false));
        helper.assertTrue(leather.getItem().is(ModItems.RAW_COW_HIDE), "a cow should still give raw hides");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meatRotsInThreeDays(GameTestHelper helper) {
        ItemStack beef = new ItemStack(Items.BEEF, 5);
        Spoiling.update(beef, 1000, false);
        assertStage(helper, beef, Stage.FRESH);
        ItemStack newer = new ItemStack(Items.BEEF);
        Spoiling.update(newer, 9000, false);
        helper.assertTrue(ItemStack.isSameItemSameComponents(beef, newer), "food in the same stage should stack");

        Spoiling.update(beef, 1000 + DAY, false);
        assertStage(helper, beef, Stage.FRESH);
        Spoiling.update(beef, 1000 + DAY * 2, false);
        assertStage(helper, beef, Stage.STALE);
        helper.assertTrue(beef.get(DataComponents.FOOD).nutrition() == 2, "stale beef should give 2");
        helper.assertFalse(ItemStack.isSameItemSameComponents(beef, newer), "stale and fresh shouldn't stack");
        Spoiling.update(beef, 1000 + DAY * 3, false);
        assertStage(helper, beef, Stage.ROTTEN);
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(beef), helper.getLevel()).isEmpty(), "rotten meat shouldn't be cookable");
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(newer), helper.getLevel()).isPresent(), "fresh meat should");

        ItemStack honey = new ItemStack(Items.HONEY_BOTTLE);
        Spoiling.update(honey, 0, false);
        helper.assertFalse(honey.has(ModComponents.FRESHNESS), "honey never rots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void preservedFoodKeepsForever(GameTestHelper helper) {
        for (Stage how : new Stage[]{Stage.SALTED, Stage.SMOKED, Stage.DRIED}) {
            ItemStack beef = Spoiling.preserve(new ItemStack(Items.BEEF), how, helper.getLevel());
            Spoiling.update(beef, DAY * 1000, false);
            assertStage(helper, beef, how);
            // Raw beef is 3 and cooked beef is 8.
            int expected = how == Stage.SALTED ? 2 : 6;
            helper.assertTrue(beef.get(DataComponents.FOOD).nutrition() == expected, how + " beef should give " + expected);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barrelsStopTheClock(GameTestHelper helper) {
        helper.setBlock(BASE, ModBlocks.SALTED_BARREL.get());
        StorageBlock.Storage barrel = (StorageBlock.Storage) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        ItemStack beef = new ItemStack(Items.BEEF);
        long now = Spoiling.now(helper.getLevel());
        Spoiling.update(beef, now - DAY, false);
        barrel.setItem(0, beef);
        Spoiling.update(beef, now + DAY * 100, true);
        assertStage(helper, beef, Stage.FRESH);
        // Out again, with the day it already had.
        Spoiling.update(beef, now + DAY * 100, false);
        assertStage(helper, beef, Stage.FRESH);
        Spoiling.update(beef, now + DAY * 101, false);
        assertStage(helper, beef, Stage.STALE);
        helper.assertFalse(Spoiling.isCellar(helper.getLevel(), helper.absolutePos(BASE)), "an open field isn't a cellar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void newFoodJoinsItsStack(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.getInventory().setItem(3, new ItemStack(Items.BEEF, 4));
        FoodEvents.ageInventory(player);
        player.getInventory().setItem(8, new ItemStack(Items.BEEF, 2));
        FoodEvents.ageInventory(player);
        helper.assertTrue(player.getInventory().getItem(3).getCount() == 6 && player.getInventory().getItem(8).isEmpty(), "the new beef should join the old");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sameFoodFillsLess(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        int first = eat(player, Items.COOKED_BEEF);
        for (int i = 0; i < 8; i++) {
            eat(player, Items.COOKED_BEEF);
        }
        int last = eat(player, Items.COOKED_BEEF);
        int other = eat(player, Items.COOKED_PORKCHOP);
        helper.assertTrue(first == 9 && other == 9, "new food should give 9, got " + first + " and " + other);
        helper.assertTrue(last == 6, "the tenth steak in a row should give 6, got " + last);
        helper.succeed();
    }

    private static int eat(ServerPlayer player, Item food) {
        player.getFoodData().setFoodLevel(2);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
        ItemStack stack = new ItemStack(food);
        ItemStack before = stack.copy();
        ItemStack after = stack.finishUsingItem(player.level(), player);
        EventHooks.onItemUseFinish(player, before, 0, after);
        return player.getFoodData().getFoodLevel() - 2;
    }

    @GameTest(template = "empty")
    public static void racksDryAndSmoke(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.COD);
        helper.setBlock(BASE, ModBlocks.FOOD_DRYING_RACK.get());
        helper.useBlock(BASE, player);
        RackBlockEntity rack = (RackBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        helper.assertTrue(rack.item(0).is(Items.COD), "the cod should hang on the rack");
        rack.dry(helper.getLevel(), 0);
        rack.dry(helper.getLevel(), DAY - 200);
        assertStage(helper, rack.item(0), Stage.FRESH);
        rack.dry(helper.getLevel(), DAY + 10);
        assertStage(helper, rack.item(0), Stage.DRIED);
        helper.useBlock(BASE, player);
        assertStage(helper, player.getMainHandItem(), Stage.DRIED);

        // Over a campfire it needs fuel, and takes 4 minutes.
        helper.setBlock(BASE.below(), Blocks.CAMPFIRE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SALMON));
        helper.useBlock(BASE, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 2));
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the rack should take one coal");
        rack.dry(helper.getLevel(), DAY + 10);
        rack.dry(helper.getLevel(), DAY + 10 + 4850);
        assertStage(helper, rack.item(0), Stage.SMOKED);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hidesTakeThreeSteps(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, ModBlocks.PELT_DRYING_RACK.get());
        RackBlockEntity rack = (RackBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        ItemStack hide = new ItemStack(ModItems.RAW_COW_HIDE.get());
        helper.assertFalse(rack.accepts(hide), "it has to be scraped first");
        hide = craft(helper, hide, new ItemStack(Items.FLINT));
        helper.assertTrue(hide.has(ModComponents.SCRAPED), "flint should scrape it");
        helper.assertFalse(rack.accepts(hide), "it needs salt too");
        hide = craft(helper, new ItemStack(ModItems.SALT.get()), hide);
        assertStage(helper, hide, Stage.SALTED);
        player.setItemInHand(InteractionHand.MAIN_HAND, hide);
        helper.useBlock(BASE, player);
        rack.dry(helper.getLevel(), 0);
        rack.dry(helper.getLevel(), DAY + 10);
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getMainHandItem().is(ModItems.THICK_LEATHER), "it should be thick leather, not " + player.getMainHandItem());

        ItemStack pelt = craft(helper, new ItemStack(Items.RABBIT_HIDE), new ItemStack(Items.FLINT));
        helper.assertTrue(rack.accepts(pelt), "rabbit pelts don't need salt");
        ItemStack salted = craft(helper, new ItemStack(ModItems.SALT.get()), new ItemStack(Items.BEEF), new ItemStack(Items.BEEF), new ItemStack(Items.BEEF));
        helper.assertTrue(salted.getCount() == 3 && Freshness.stageOf(salted) == Stage.SALTED, "one salt should do 3 beef, got " + salted);
        ItemStack lined = craft(helper, new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(ModItems.SHEEPSKIN.get()));
        helper.assertTrue(lined.is(Items.IRON_CHESTPLATE) && lined.has(ModComponents.LINING), "sheepskin should line it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void animalsDropRawHides(GameTestHelper helper) {
        for (EntityType<?> animal : new EntityType<?>[]{EntityType.PIG, EntityType.SHEEP, EntityType.GOAT, EntityType.POLAR_BEAR}) {
            var entity = (net.minecraft.world.entity.LivingEntity) helper.spawn(animal, BASE);
            entity.hurt(helper.getLevel().damageSources().playerAttack(player(helper, Items.AIR)), 1000);
        }
        for (Item hide : new Item[]{ModItems.RAW_PIG_HIDE.get(), ModItems.RAW_SHEEP_HIDE.get(), ModItems.RAW_GOAT_HIDE.get(), ModItems.RAW_HEAVY_FUR.get()}) {
            helper.assertTrue(count(helper, hide) == 1, "expected one " + hide);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void foodRecipes(GameTestHelper helper) {
        for (String id : new String[]{"food_drying_rack", "pelt_drying_rack", "crude_crate", "salted_barrel", "large_waterskin", "scraping", "salting", "lining"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, id)), "missing recipe " + id);
        }
        for (String id : new String[]{"leather_boots", "book", "item_frame"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.withDefaultNamespace(id)), "missing recipe " + id);
        }
        helper.assertFalse(hasRecipe(helper, ResourceLocation.withDefaultNamespace("leather")), "rabbit hides shouldn't become leather");
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
        CraftingInput input = CraftingInput.of(items.length, 1, Arrays.asList(items));
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void assertStage(GameTestHelper helper, ItemStack stack, Stage expected) {
        helper.assertTrue(Freshness.stageOf(stack) == expected, stack + " should be " + expected + ", not " + Freshness.stageOf(stack));
    }
}
