package com.rhyslos.survival.water;

import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** The pot can be dipped in water and carried back to your fire. */
public class ClayPotItem extends BlockItem {
    public ClayPotItem() {
        super(ModBlocks.CLAY_POT.get(), new Properties().stacksTo(1));
    }

    private static boolean canFill(ItemStack stack) {
        WaterContents inside = WaterContents.get(stack);
        return inside.drinks() == 0 || inside.water().isLiquid() && inside.drinks() < ClayPotBlock.MAX_DRINKS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        // Don't place it on the bottom of the lake you want to fill it from.
        if (context.getPlayer() != null && canFill(context.getItemInHand()) && Water.lookedAt(context.getPlayer()).isPresent()) {
            return InteractionResult.PASS;
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockPos source = Water.lookedAt(player).orElse(null);
        if (source == null || !canFill(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            Water water = Water.in(level.getBiome(source)).mixedWith(WaterContents.get(stack).water());
            WaterContents.set(stack, WaterContents.of(water, ClayPotBlock.MAX_DRINKS));
            level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
