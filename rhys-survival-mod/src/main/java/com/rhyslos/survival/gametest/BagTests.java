package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.Bags;
import com.rhyslos.survival.bags.BagsMenu;
import com.rhyslos.survival.clothing.Clothing;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.rhyslos.survival.gametest.TestHelp.hasRecipe;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagTests {
    private static final int BACKPACK_SLOT = 41;
    private static final int FIRST_IN_BACKPACK = 43;
    private static final int FIRST_IN_POUCH = 79;

    @GameTest(template = "empty")
    public static void backpackKeepsItsThings(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.BACKPACK.get());
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        Bags bags = player.getData(ModAttachments.BAGS);
        helper.assertTrue(bags.get(Bags.Kind.BACKPACK).is(ModItems.BACKPACK) && player.getMainHandItem().isEmpty(), "using a backpack should put it on");

        player.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 30));
        BagsMenu menu = new BagsMenu(1, player.getInventory(), bags);
        // The first slot of the main inventory comes after the armour and offhand.
        menu.clicked(5, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(menu.getSlot(FIRST_IN_BACKPACK).getItem().getCount() == 30, "shift-click should move the iron to the backpack");
        helper.assertTrue(inside(bags.get(Bags.Kind.BACKPACK)) == 30, "and it should be saved in the backpack");

        // Taking the backpack off takes everything with it, and nothing is left behind or copied.
        menu.clicked(BACKPACK_SLOT, 0, ClickType.PICKUP, player);
        helper.assertTrue(inside(menu.getCarried()) == 30 && menu.getSlot(FIRST_IN_BACKPACK).getItem().isEmpty(), "the iron should follow the backpack");
        helper.assertTrue(bags.get(Bags.Kind.BACKPACK).isEmpty(), "the slot should be empty");
        menu.clicked(BACKPACK_SLOT, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getSlot(FIRST_IN_BACKPACK).getItem().getCount() == 30, "and come back when it's put on again");
        menu.clicked(FIRST_IN_BACKPACK, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(player.getInventory().countItem(Items.IRON_INGOT) == 30 && inside(bags.get(Bags.Kind.BACKPACK)) == 0, "it should move back to the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bagsHaveSlotsInTheInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        Bags bags = player.getData(ModAttachments.BAGS);
        ItemStack full = new ItemStack(ModItems.BACKPACK.get());
        full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.IRON_INGOT, 30))));
        player.getInventory().setItem(9, full);
        player.getInventory().setItem(10, new ItemStack(ModItems.SMALL_POUCH.get()));
        player.getInventory().setItem(11, new ItemStack(ModItems.BACKPACK.get()));
        var menu = player.inventoryMenu;
        int backpack = menu.slots.size() - 2;
        menu.clicked(9, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(inside(bags.get(Bags.Kind.BACKPACK)) == 30 && player.getInventory().getItem(9).isEmpty(), "shift-click should put the backpack on, with everything in it");
        menu.clicked(11, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(inside(bags.get(Bags.Kind.BACKPACK)) == 30 && player.getInventory().countItem(ModItems.BACKPACK.get()) == 1, "a second backpack should stay in the inventory");
        menu.clicked(10, 0, ClickType.PICKUP, player);
        menu.clicked(backpack, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(ModItems.SMALL_POUCH), "a pouch doesn't go in the backpack slot");
        menu.clicked(backpack + 1, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty() && bags.get(Bags.Kind.POUCH).is(ModItems.SMALL_POUCH), "but it does go in its own");
        menu.clicked(backpack, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(bags.get(Bags.Kind.BACKPACK).isEmpty() && player.getInventory().countItem(ModItems.BACKPACK.get()) == 2, "shift-click should take it off again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bagsDontGoInBags(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        Bags bags = player.getData(ModAttachments.BAGS);
        BagsMenu without = new BagsMenu(1, player.getInventory(), bags);
        helper.assertFalse(without.getSlot(FIRST_IN_POUCH).mayPlace(new ItemStack(Items.STONE)), "without a pouch there's nowhere to put it");
        bags.set(Bags.Kind.POUCH, new ItemStack(ModItems.SMALL_POUCH.get()));
        BagsMenu menu = new BagsMenu(1, player.getInventory(), bags);
        helper.assertTrue(menu.getSlot(FIRST_IN_POUCH).mayPlace(new ItemStack(Items.STONE)), "a pouch should hold stone");
        helper.assertFalse(menu.getSlot(FIRST_IN_POUCH).mayPlace(new ItemStack(ModItems.BACKPACK.get())), "a pouch shouldn't hold a backpack");
        helper.assertFalse(menu.getSlot(BACKPACK_SLOT).mayPlace(new ItemStack(ModItems.SMALL_POUCH.get())), "a pouch doesn't go in the backpack slot");
        helper.succeed();
    }

    private static int inside(ItemStack bag) {
        return bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty")
    public static void clothesAreWarm(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_CHESTPLATE);
        helper.assertTrue(Clothing.isBareMetal(iron) && Clothing.warmth(iron) == 0, "iron is cold");
        iron.set(ModComponents.LINING, Unit.INSTANCE);
        helper.assertTrue(!Clothing.isBareMetal(iron) && Clothing.warmth(iron) == 2, "but not with a lining");
        helper.assertTrue(Clothing.warmth(new ItemStack(ModItems.BEAR_FUR_COAT.get())) > Clothing.warmth(new ItemStack(ModItems.FUR_CLOAK.get())), "bear fur is the warmest");
        for (String id : new String[]{"rabbit_fur_hood", "rabbit_fur_wraps", "fur_hood", "fur_cloak", "bear_fur_hood", "bear_fur_coat", "goat_boots", "fur_lined_boots", "small_pouch", "backpack"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, id)), "missing recipe " + id);
        }
        helper.succeed();
    }
}
