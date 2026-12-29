package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.sleep.SleepEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class SleepTests {
    @GameTest(template = "empty")
    public static void bedsOnlySetSpawnWhenSneaking(GameTestHelper helper) {
        checkBed(helper, Blocks.RED_BED);
        checkBed(helper, ModBlocks.BEDROLL.get());
        helper.succeed();
    }

    private static void checkBed(GameTestHelper helper, Block bed) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, Blocks.AIR);
        helper.setBlock(BASE.north(), Blocks.AIR);
        helper.setBlock(BASE, bed.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(BASE.north(), bed.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        helper.assertBlockPresent(bed, BASE);
        use(helper, player, BASE);
        helper.assertTrue(player.getRespawnPosition() == null, "just using " + bed + " shouldn't set your spawn point");
        if (player.isSleeping()) {
            player.stopSleepInBed(true, true);
        }
        player.setShiftKeyDown(true);
        use(helper, player, BASE);
        helper.assertTrue(helper.absolutePos(BASE.north()).equals(player.getRespawnPosition()), "sneaking on " + bed + " should set your spawn point");
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    @GameTest(template = "empty")
    public static void cropsCatchUpOnTheNight(GameTestHelper helper) {
        player(helper, Items.AIR);
        for (int x = 1; x < 6; x++) {
            for (int z = 1; z < 6; z++) {
                BlockPos soil = new BlockPos(x, 1, z);
                helper.setBlock(soil, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                helper.setBlock(soil.above(), Blocks.WHEAT);
            }
        }
        helper.setBlock(new BlockPos(3, 4, 3), Blocks.GLOWSTONE);
        // Light needs a moment to spread.
        helper.runAfterDelay(10, () -> {
            // Test servers have growth turned off, and 3 is the normal speed.
            var speed = helper.getLevel().getGameRules().getRule(GameRules.RULE_RANDOMTICKING);
            speed.set(3, helper.getLevel().getServer());
            SleepEvents.growCrops(helper.getLevel(), 12000);
            speed.set(0, helper.getLevel().getServer());
            int grown = 0;
            for (int x = 1; x < 6; x++) {
                for (int z = 1; z < 6; z++) {
                    grown += helper.getBlockState(new BlockPos(x, 2, z)).getValue(CropBlock.AGE);
                }
            }
            helper.assertTrue(grown > 5, "wheat should have grown overnight, total growth " + grown);
            helper.succeed();
        });
    }
}
