package com.rhyslos.survival.light;

import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The torch in your hand, burning or not. */
public class ResinTorchItem extends StandingAndWallBlockItem {
    private final boolean burning;

    public ResinTorchItem(boolean burning) {
        super(ModBlocks.RESIN_TORCH.get(), ModBlocks.RESIN_WALL_TORCH.get(), new Item.Properties(), Direction.DOWN);
        this.burning = burning;
    }

    @Override
    public String getDescriptionId() {
        // The burning and unlit torch are the same block, but need their own names.
        return getOrCreateDescriptionId();
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(ResinTorch.LIT, burning);
    }

    /** Clicking a fire with an unlit torch lights everything in your hand. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (!burning && player != null && Fire.isBurning(level.getBlockState(context.getClickedPos()))) {
            Fire.lightHeldTorches(level, player, context.getHand());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(context);
    }

    /** So does using it while the other hand holds a burning torch or a flint and steel. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack lighter = player.getItemInHand(other);
        if (burning || !Fire.canLight(lighter)) {
            return super.use(level, player, hand);
        }
        Fire.lightHeldTorches(level, player, hand);
        if (!level.isClientSide) {
            Fire.useLighter(lighter, player, other);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
