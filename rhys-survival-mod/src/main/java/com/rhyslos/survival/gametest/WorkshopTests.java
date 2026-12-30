package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.crafting.WoodworkingMenu;
import com.rhyslos.survival.grapple.GrapplingHook;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.wood.SawmillBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.hasRecipe;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorkshopTests {
    @GameTest(template = "empty")
    public static void planksNeedTheBench(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ContainerLevelAccess access = ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BASE));
        CraftingMenu table = new CraftingMenu(1, player.getInventory(), access);
        table.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        helper.assertTrue(table.getSlot(0).getItem().isEmpty(), "a crafting table shouldn't make planks");
        table.getSlot(1).set(new ItemStack(ModItems.CRUDE_PLANKS.get()));
        table.getSlot(4).set(new ItemStack(ModItems.CRUDE_PLANKS.get()));
        helper.assertTrue(table.getSlot(0).getItem().is(Items.STICK), "but it should still make sticks, not " + table.getSlot(0).getItem());
        WoodworkingMenu bench = new WoodworkingMenu(2, player.getInventory(), access);
        bench.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        helper.assertTrue(bench.getSlot(0).getItem().is(Items.OAK_PLANKS) && bench.getSlot(0).getItem().getCount() == 4, "the bench should make 4 planks");
        for (String id : new String[]{"woodworking_bench", "sawmill", "water_wheel", "grappling_hook", "lengthening"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, id)), "missing recipe " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sawmillNeedsRunningWater(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, ModBlocks.SAWMILL.get());
        helper.setBlock(BASE.east(), ModBlocks.WATER_WHEEL.get());
        SawmillBlock.Entity sawmill = (SawmillBlock.Entity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPRUCE_LOG, 3));
        helper.useBlock(BASE, player);
        helper.assertTrue(sawmill.getItem(0).getCount() == 3, "the logs should go in the sawmill");
        sawmill.saw(helper.getLevel(), 1000);
        helper.assertTrue(sawmill.getItem(1).isEmpty(), "it shouldn't run without water");
        helper.setBlock(BASE.east().above(), Blocks.WATER.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 2));
        sawmill.saw(helper.getLevel(), 1000);
        helper.assertTrue(sawmill.getItem(1).is(Items.SPRUCE_PLANKS) && sawmill.getItem(1).getCount() == 6, "one log should give 6 spruce planks, got " + sawmill.getItem(1));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getInventory().countItem(Items.SPRUCE_PLANKS) == 6, "an empty hand should take the planks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hookGrabsOnlyEdges(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.STONE);
        helper.setBlock(BASE.above(), Blocks.STONE);
        BlockPos top = helper.absolutePos(BASE.above());
        helper.assertTrue(GrapplingHook.canGrab(helper.getLevel(), top, Direction.NORTH), "the top of a wall is an edge");
        helper.assertTrue(GrapplingHook.canGrab(helper.getLevel(), top, Direction.UP), "so is the top side of it");
        helper.assertFalse(GrapplingHook.canGrab(helper.getLevel(), top.below(), Direction.NORTH), "the middle of a wall isn't");
        helper.assertFalse(GrapplingHook.canGrab(helper.getLevel(), top, Direction.DOWN), "and neither is a ceiling");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ropeCanBeLeftAndTakenDown(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.GRAPPLING_HOOK.get());
        for (int y = 0; y < 4; y++) {
            helper.setBlock(BASE.above(y).south(), Blocks.STONE);
        }
        player.setYRot(0);
        player.setXRot(-20);
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(GrapplingHook.of(player) != null, "the hook should be thrown");
        helper.runAfterDelay(20, () -> {
            GrapplingHook hook = GrapplingHook.of(player);
            helper.assertTrue(hook != null && hook.state() == GrapplingHook.State.ATTACHED, "the hook should have grabbed the top of the wall");
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(hook.state() == GrapplingHook.State.HANGING && player.getMainHandItem().isEmpty(), "using it again should leave the rope hanging");
            helper.succeed();
        });
    }
}
