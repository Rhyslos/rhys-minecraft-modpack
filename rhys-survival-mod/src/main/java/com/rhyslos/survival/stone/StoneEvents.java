package com.rhyslos.survival.stone;

import net.minecraft.world.item.Items;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** What you get from stone and gravel before you have a pickaxe. */
public final class StoneEvents {
    /** Natural stone that a mallet smashes. Building blocks like cobblestone aren't in it, so you get those back whole. */
    public static final TagKey<Block> SMASHED_BY_MALLET = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "smashed_by_mallet"));

    private StoneEvents() {
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player)) {
            return;
        }
        ServerLevel level = event.getLevel();
        if (event.getState().is(SMASHED_BY_MALLET) && event.getTool().is(ModItems.STONE_MALLET.get())) {
            int most = Math.max(SurvivalConfig.MIN_STONES.get(), SurvivalConfig.MAX_STONES.get());
            event.getDrops().clear();
            event.getDrops().add(stones(level, event.getPos(), Mth.nextInt(level.random, SurvivalConfig.MIN_STONES.get(), most)));
        } else if (event.getState().is(Blocks.GRAVEL) && level.random.nextDouble() < SurvivalConfig.STONE_FROM_GRAVEL_CHANCE.get()) {
            event.getDrops().removeIf(drop -> drop.getItem().is(Items.GRAVEL));
            event.getDrops().add(stones(level, event.getPos(), 1));
        }
    }

    private static ItemEntity stones(ServerLevel level, BlockPos pos, int count) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(ModItems.LOOSE_STONE.get(), count));
        item.setDefaultPickUpDelay();
        return item;
    }
}
