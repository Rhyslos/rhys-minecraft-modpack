package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModEntities;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.wood.FallingTree;
import com.rhyslos.survival.wood.PlacedLogs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ChunkPos;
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
        // The top lands outside the test area, which might be in a chunk that isn't loaded.
        ChunkPos landing = new ChunkPos(helper.absolutePos(BASE.south(6)));
        helper.getLevel().setChunkForced(landing.x, landing.z, true);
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
            // The test player faces south, so the logs should lie in a line that way.
            var logs = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(8), item -> item.getItem().is(Items.OAK_LOG));
            double nearest = logs.stream().mapToDouble(Entity::getZ).min().orElse(0);
            double farthest = logs.stream().mapToDouble(Entity::getZ).max().orElse(0);
            helper.assertTrue(farthest - nearest > 3, "the logs should be spread out, but are only " + (farthest - nearest) + " apart");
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
    public static void choppingGivesCrudePlanks(GameTestHelper helper) {
        helper.setBlock(BASE, ModBlocks.WOODCUTTING_LOG.get());
        helper.setBlock(BASE.above(), Blocks.BIRCH_LOG);
        PlacedLogs.add(helper.getLevel(), helper.absolutePos(BASE.above()));
        breakBlock(helper, player(helper, ModItems.FLINT_AXE.get()), BASE.above());
        helper.assertTrue(count(helper, ModItems.CRUDE_PLANKS.get()) == 2, "expected 2 crude planks");
        helper.assertTrue(count(helper, Items.BIRCH_LOG) == 0, "the log should be used up");
        helper.assertBlockPresent(ModBlocks.WOODCUTTING_LOG.get(), BASE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void logsNeedAnAxe(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.OAK_LOG);
        BlockPos pos = helper.absolutePos(BASE);
        float fist = player(helper, Items.AIR).getDigSpeed(Blocks.OAK_LOG.defaultBlockState(), pos);
        float axe = player(helper, ModItems.FLINT_AXE.get()).getDigSpeed(Blocks.OAK_LOG.defaultBlockState(), pos);
        helper.assertTrue(fist <= 0, "logs can be punched, speed " + fist);
        helper.assertTrue(axe > 1, "the flint axe is too slow, speed " + axe);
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
