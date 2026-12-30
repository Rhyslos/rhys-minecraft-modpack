package com.rhyslos.survival.gametest;

import com.rhyslos.survival.ground.GroundItems;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class GroundTests {
    @GameTest(template = "empty")
    public static void blocksArePickedUpByHand(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemEntity logs = drop(helper, player, new ItemStack(Items.OAK_LOG, 3), 1);
        ItemEntity moreLogs = drop(helper, player, new ItemStack(Items.OAK_LOG, 2), 1.5);
        ItemEntity stone = drop(helper, player, new ItemStack(Items.STONE), 1);
        ItemEntity seeds = drop(helper, player, new ItemStack(Items.WHEAT_SEEDS), 1);

        for (ItemEntity item : new ItemEntity[]{logs, moreLogs, stone, seeds}) {
            item.setNoPickUpDelay();
            item.playerTouch(player);
        }
        helper.assertTrue(player.getInventory().countItem(Items.OAK_LOG) == 0, "walking over logs shouldn't pick them up");
        helper.assertTrue(player.getInventory().countItem(Items.WHEAT_SEEDS) == 1, "seeds should still be picked up by walking");

        GroundItems.pickUp(player, logs);
        helper.assertTrue(player.getInventory().countItem(Items.OAK_LOG) == 5, "a click should take the whole pile of logs");
        helper.assertTrue(player.getInventory().countItem(Items.STONE) == 0 && stone.isAlive(), "but leave other blocks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outOfReachStaysPut(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemEntity far = drop(helper, player, new ItemStack(Items.OAK_LOG), 9);
        GroundItems.pickUp(player, far);
        helper.assertTrue(player.getInventory().countItem(Items.OAK_LOG) == 0 && far.isAlive(), "blocks far away can't be picked up");
        helper.succeed();
    }

    private static ItemEntity drop(GameTestHelper helper, ServerPlayer player, ItemStack stack, double distance) {
        Vec3 pos = player.position().add(distance, 0.2, 0);
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** Tries to place flint many times on different ground. */
    @GameTest(template = "empty")
    public static void flintOnlyLiesOnNaturalGround(GameTestHelper helper) {
        helper.assertTrue(tryFlint(helper, "river_flint", Blocks.GRASS_BLOCK) > 0, "flint should lie on river banks");
        helper.assertTrue(tryFlint(helper, "gravel_flint", Blocks.GRAVEL) > 0, "flint should lie on gravel");
        helper.assertTrue(tryFlint(helper, "gravel_flint", Blocks.GRASS_BLOCK) == 0, "the extra flint for gravel shouldn't lie on grass");
        helper.assertTrue(tryFlint(helper, "river_flint", Blocks.SAND) == 0, "flint shouldn't lie on sand");
        helper.assertTrue(tryFlint(helper, "river_flint", Blocks.OAK_PLANKS) == 0, "flint shouldn't lie on a roof");
        helper.assertTrue(tryFlint(helper, "river_flint", Blocks.OAK_LEAVES) == 0, "flint shouldn't lie on leaves");
        helper.succeed();
    }

    private static int tryFlint(GameTestHelper helper, String feature, Block ground) {
        var level = helper.getLevel();
        ConfiguredFeature<?, ?> flint = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, feature));
        var block = ModBlocks.LOOSE_FLINT.get();
        // Gravel needs something to lie on.
        BlockPos.betweenClosed(0, 0, 0, 6, 0, 6).forEach(pos -> helper.setBlock(pos.immutable(), Blocks.STONE));
        BlockPos.betweenClosed(0, 1, 0, 6, 1, 6).forEach(pos -> helper.setBlock(pos.immutable(), ground));
        int found = 0;
        for (int i = 0; i < 200; i++) {
            flint.place(level, level.getChunkSource().getGenerator(), level.random, helper.absolutePos(BASE.above()));
            for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 6, 2, 6)) {
                if (helper.getBlockState(pos).is(block)) {
                    found++;
                    helper.setBlock(pos.immutable(), Blocks.AIR);
                }
            }
        }
        return found;
    }
}
