package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModEntities;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.wood.PlacedLogs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Played by a test server on every push. */
@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class WoodTests {
    private static final BlockPos BASE = new BlockPos(3, 1, 3);

    @GameTest(template = "empty")
    public static void treeFallsOver(GameTestHelper helper) {
        buildTree(helper);
        breakBlock(helper, player(helper, ModItems.FLINT_AXE.get()), BASE);
        for (int y = 0; y < 5; y++) {
            helper.assertBlockPresent(Blocks.AIR, BASE.above(y));
        }
        helper.assertBlockPresent(Blocks.AIR, BASE.above(4).north());
        helper.assertEntityPresent(ModEntities.FALLING_TREE.get());
        helper.succeedWhen(() -> {
            helper.assertEntityNotPresent(ModEntities.FALLING_TREE.get());
            helper.assertTrue(count(helper, Items.OAK_LOG) == 5, "expected 5 logs, got " + count(helper, Items.OAK_LOG));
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

    private static boolean hasRecipe(GameTestHelper helper, ResourceLocation id) {
        return helper.getLevel().getRecipeManager().byKey(id).isPresent();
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

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper, Item held) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(BASE.getCenter().add(0, 0, -2)));
        // Digging is five times slower in the air.
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
        return player;
    }

    private static void breakBlock(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    private static int count(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(8), entity -> entity.getItem().is(item))
                .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }
}
