package com.rhyslos.farming.crops;

import com.rhyslos.rhylib.shared.WaterCarriers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Watering by hand. A waterskin does one block, and a bucket or watering can does nine. */
public final class WateringEvents {
    private WateringEvents() {
    }

    /** The farmland you clicked, or the farmland under the plant you clicked. Null if there isn't any. */
    public static BlockPos farmland(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof FarmBlock ? pos : level.getBlockState(pos.below()).getBlock() instanceof FarmBlock ? pos.below() : null;
    }

    /** Returns whether anything got wetter. */
    public static boolean water(Level level, BlockPos farmland, int around) {
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(farmland.offset(-around, 0, -around), farmland.offset(around, 0, around))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                any = true;
                if (level instanceof ServerLevel server) {
                    server.setBlock(pos, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                    server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0);
                }
            }
        }
        if (any && level instanceof ServerLevel server) {
            server.playSound(null, farmland, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        return any;
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        boolean bucket = stack.is(Items.WATER_BUCKET);
        Player player = event.getEntity();
        if (!bucket && !WaterCarriers.hasWater(stack)) {
            return;
        }
        BlockPos farmland = farmland(event.getLevel(), event.getPos());
        if (farmland == null) {
            return;
        }
        if (water(event.getLevel(), farmland, bucket ? 1 : 0) && !event.getLevel().isClientSide && !player.hasInfiniteMaterials()) {
            if (bucket) {
                player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            } else {
                WaterCarriers.pour(stack);
            }
        }
        // Even when it's wet already, so you don't flood the field with your bucket.
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }
}
