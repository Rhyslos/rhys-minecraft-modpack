package com.rhyslos.farming.crops;

import com.rhyslos.farming.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Waters nine blocks at a time, twelve times before it's empty. */
public class WateringCanItem extends Item {
    public static final int SIZE = 12;

    public WateringCanItem() {
        super(new Properties().stacksTo(1));
    }

    public static int water(ItemStack stack) {
        return stack.getOrDefault(ModComponents.WATER, 0);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos farmland = WateringEvents.farmland(context.getLevel(), context.getClickedPos());
        ItemStack can = context.getItemInHand();
        if (farmland == null || water(can) == 0) {
            return InteractionResult.PASS;
        }
        if (WateringEvents.water(context.getLevel(), farmland, 1) && !context.getLevel().isClientSide) {
            can.set(ModComponents.WATER, water(can) - 1);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack can = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER) || water(can) == SIZE) {
            return InteractionResultHolder.pass(can);
        }
        player.playSound(SoundEvents.BUCKET_FILL, 1.0F, 1.2F);
        can.set(ModComponents.WATER, SIZE);
        return InteractionResultHolder.sidedSuccess(can, level.isClientSide);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return water(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * water(stack) / SIZE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3F76E4;
    }
}
