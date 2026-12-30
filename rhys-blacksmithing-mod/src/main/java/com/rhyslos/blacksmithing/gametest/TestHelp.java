package com.rhyslos.blacksmithing.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** Shared by the tests. */
final class TestHelp {
    static final BlockPos BASE = new BlockPos(3, 1, 3);

    private TestHelp() {
    }

    static boolean hasRecipe(GameTestHelper helper, ResourceLocation id) {
        return helper.getLevel().getRecipeManager().byKey(id).isPresent();
    }

    @SuppressWarnings("removal")
    static ServerPlayer player(GameTestHelper helper, Item held) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(BASE.getCenter().add(0, 0, -2)));
        // Digging is five times slower in the air.
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
        return player;
    }

    static void breakBlock(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    static int count(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(8), entity -> entity.getItem().is(item))
                .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }
}
