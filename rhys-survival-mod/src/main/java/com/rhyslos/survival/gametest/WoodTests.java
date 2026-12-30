package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModEntities;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.wood.FallingTree;
import com.rhyslos.survival.wood.PlacedLogs;
import com.rhyslos.survival.wood.SplittingLogBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.breakBlock;
import static com.rhyslos.survival.gametest.TestHelp.count;
import static com.rhyslos.survival.gametest.TestHelp.hasRecipe;
import static com.rhyslos.survival.gametest.TestHelp.player;

/** Played by a test server on every push. */
@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class WoodTests {
    @GameTest(template = "empty")
    public static void treeFallsOver(GameTestHelper helper) {
        buildTree(helper);
        breakBlock(helper, player(helper, ModItems.FLINT_AXE.get()), BASE);
        for (int y = 0; y < 5; y++) {
            helper.assertBlockPresent(Blocks.AIR, BASE.above(y));
        }
        helper.assertBlockPresent(Blocks.AIR, BASE.above(4).north());
        helper.assertEntityPresent(ModEntities.FALLING_TREE.get());
        FallingTree tree = helper.getEntities(ModEntities.FALLING_TREE.get()).getFirst();
        helper.assertTrue(tree.parts().stream().anyMatch(part -> part.offset().equals(BlockPos.ZERO)), "the bottom block should fall with the tree");
        helper.succeedWhen(() -> {
            helper.assertEntityNotPresent(ModEntities.FALLING_TREE.get());
            helper.assertTrue(count(helper, Items.OAK_LOG) == 5, "expected 5 logs, got " + count(helper, Items.OAK_LOG));
            // The test player faces south, so the logs should lie in a line that way,
            // up to the wall around the test area.
            var logs = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(8), item -> item.getItem().is(Items.OAK_LOG));
            double nearest = logs.stream().mapToDouble(Entity::getZ).min().orElse(0);
            double farthest = logs.stream().mapToDouble(Entity::getZ).max().orElse(0);
            helper.assertTrue(farthest - nearest > 1.5, "the logs should be spread out, but are only " + (farthest - nearest) + " apart");
        });
    }

    @GameTest(template = "empty")
    public static void placedLogsStayUp(GameTestHelper helper) {
        buildTree(helper);
        for (int y = 0; y < 5; y++) {
            PlacedLogs.add(helper.getLevel(), helper.absolutePos(BASE.above(y)));
        }
        breakBlock(helper, player(helper, ModItems.FLINT_AXE.get()), BASE);
        helper.assertBlockPresent(Blocks.AIR, BASE);
        helper.assertBlockPresent(Blocks.OAK_LOG, BASE.above(1));
        helper.assertBlockPresent(Blocks.OAK_LOG, BASE.above(4));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void splittingGivesCrudePlanks(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.FLINT_AXE.get());
        player.getInventory().setItem(20, new ItemStack(Items.BIRCH_LOG, 3));
        helper.setBlock(BASE, ModBlocks.WOODCUTTING_LOG.get());
        helper.useBlock(BASE, player);
        helper.assertBlockPresent(ModBlocks.SPLITTING_LOG.get(), BASE.above());
        helper.assertTrue(player.getInventory().getItem(20).getCount() == 2, "it should take one log from the inventory");
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getInventory().getItem(20).getCount() == 2, "there's only room for one log");

        hit(helper, player);
        helper.assertBlockPresent(Blocks.AIR, BASE.above());
        helper.assertTrue(count(helper, ModItems.CRUDE_PLANKS.get()) == 2, "expected 2 crude planks");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "the axe should wear down");

        // The next log can be put up right away, but not split until a second has passed.
        helper.useBlock(BASE, player);
        hit(helper, player);
        helper.assertBlockPresent(ModBlocks.SPLITTING_LOG.get(), BASE.above());
        for (int i = 0; i < SplittingLogBlock.COOLDOWN_TICKS; i++) {
            player.getCooldowns().tick();
        }
        hit(helper, player);
        helper.assertTrue(count(helper, ModItems.CRUDE_PLANKS.get()) == 4, "expected 4 crude planks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void standingLogCanBeTakenBack(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.BIRCH_LOG);
        helper.setBlock(BASE, ModBlocks.WOODCUTTING_LOG.get());
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the log in the hand should be used");
        breakBlock(helper, player, BASE.above());
        helper.assertTrue(count(helper, Items.BIRCH_LOG) == 1, "an empty hand should give the birch log back");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPRUCE_LOG));
        helper.useBlock(BASE, player);
        helper.setBlock(BASE, Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, BASE.above());
        helper.assertTrue(count(helper, Items.SPRUCE_LOG) == 1, "the log should drop when the woodcutting log is gone");
        helper.succeed();
    }

    private static void hit(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(BASE.above());
        helper.getLevel().getBlockState(pos).attack(helper.getLevel(), pos, player);
    }

    @GameTest(template = "empty")
    public static void logsCanBePunched(GameTestHelper helper) {
        buildTree(helper);
        ServerPlayer player = player(helper, Items.AIR);
        float fist = player.getDigSpeed(Blocks.OAK_LOG.defaultBlockState(), helper.absolutePos(BASE));
        float axe = player(helper, ModItems.FLINT_AXE.get()).getDigSpeed(Blocks.OAK_LOG.defaultBlockState(), helper.absolutePos(BASE));
        helper.assertTrue(fist == 1, "punching should be as fast as normal, but the speed is " + fist);
        helper.assertTrue(axe > 1, "the flint axe is too slow, speed " + axe);
        breakBlock(helper, player, BASE);
        helper.assertTrue(count(helper, Items.OAK_LOG) == 1, "a punched log should drop");
        helper.assertBlockPresent(Blocks.OAK_LOG, BASE.above());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipes(GameTestHelper helper) {
        for (String id : new String[]{"flint_axe", "woodcutting_log", "crafting_table_from_crude_planks", "sticks_from_crude_planks"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, id)), "missing recipe " + id);
        }
        helper.assertFalse(hasRecipe(helper, ResourceLocation.withDefaultNamespace("oak_planks")), "logs can still be crafted into planks by hand");
        ItemStack axe = new ItemStack(ModItems.FLINT_AXE.get());
        helper.assertTrue(axe.getCraftingRemainingItem().getDamageValue() == 1, "the axe should stay in the grid with 1 damage");
        helper.succeed();
    }

    private static void buildTree(GameTestHelper helper) {
        for (int y = 0; y < 5; y++) {
            helper.setBlock(BASE.above(y), Blocks.OAK_LOG);
        }
        var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1).setValue(LeavesBlock.PERSISTENT, false);
        for (int y = 3; y < 5; y++) {
            BlockPos log = BASE.above(y);
            helper.setBlock(log.north(), leaves);
            helper.setBlock(log.south(), leaves);
            helper.setBlock(log.east(), leaves);
            helper.setBlock(log.west(), leaves);
        }
    }
}
