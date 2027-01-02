package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.crafting.WoodworkingMenu;
import com.rhyslos.survival.grapple.GrapplingHook;
import com.rhyslos.survival.grapple.RopePhysics;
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
import net.minecraft.world.phys.Vec3;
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

    /** Swings for ten seconds the way Minecraft moves a player, and checks that it's smooth. */
    @GameTest(template = "empty")
    public static void swingingIsSmooth(GameTestHelper helper) {
        double length = 10;
        Vec3 at = new Vec3(7, -Math.sqrt(length * length - 49), 0);
        Vec3 movement = Vec3.ZERO;
        double before = 0;
        double furthest = 0;
        double jolt = 0;
        double lastSwing = 0;
        for (int tick = 0; tick < 200; tick++) {
            Vec3 step = RopePhysics.swing(at, movement, length, true);
            at = at.add(step);
            helper.assertTrue(at.length() < length + 0.01, "the rope stretched to " + at.length() + " after " + tick + " ticks");
            if (tick > 5) {
                jolt = Math.max(jolt, Math.abs(step.length() - before));
                furthest = Math.max(furthest, -at.x);
            }
            if (tick > 140) {
                lastSwing = Math.max(lastSwing, Math.abs(at.x));
            }
            before = step.length();
            movement = new Vec3(step.x * 0.91, (step.y - 0.08) * 0.98, step.z * 0.91);
        }
        helper.assertTrue(jolt < 0.08, "the speed jumped by " + jolt + " in one tick");
        helper.assertTrue(furthest > 4.5, "a swing from 7 blocks out only reached " + furthest + " on the other side");
        helper.assertTrue(lastSwing > 1 && lastSwing < 7, "it should die out slowly, but it was " + lastSwing + " after ten seconds");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ropeCanBeLeftAndTakenDown(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.GRAPPLING_HOOK.get());
        for (int y = 0; y < 4; y++) {
            helper.setBlock(BASE.above(y).south(), Blocks.STONE);
        }
        player.setYRot(0);
        player.setXRot(-30);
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

    /** Shot with a bow or a crossbow it gets stuck in the middle of a wall. */
    @GameTest(template = "empty")
    public static void hookCanBeShot(GameTestHelper helper) {
        for (int y = 0; y < 5; y++) {
            helper.setBlock(BASE.above(y).south(2), Blocks.STONE);
        }
        ServerPlayer player = player(helper, Items.CROSSBOW);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.GRAPPLING_HOOK.get()));
        player.setYRot(0);
        player.setXRot(0);
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(GrapplingHook.of(player) != null, "the crossbow should shoot the hook");
        helper.runAfterDelay(10, () -> {
            GrapplingHook hook = GrapplingHook.of(player);
            helper.assertTrue(hook != null && hook.state() == GrapplingHook.State.ATTACHED && GrapplingHook.isOut(player), "it should be stuck in the wall");
            hook.comeBack(player);
            ItemStack bow = new ItemStack(Items.BOW);
            player.setItemInHand(InteractionHand.MAIN_HAND, bow);
            helper.assertTrue(player.getProjectile(bow).is(ModItems.GRAPPLING_HOOK), "a bow can be drawn for it");
            bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration(player) - 20);
            helper.assertTrue(GrapplingHook.of(player) != null && player.getOffhandItem().is(ModItems.GRAPPLING_HOOK), "the bow should shoot the hook, and you keep the other end");
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(GrapplingHook.of(player) != null && GrapplingHook.of(player).state() == GrapplingHook.State.ATTACHED, "it should be stuck in the wall again");
            helper.succeed();
        });
    }
}
