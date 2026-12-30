package com.rhyslos.survival.light;

import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The torch in your hand, burning or not. A burning one goes out as soon as it's put away. */
public class ResinTorchItem extends StandingAndWallBlockItem {
    private final boolean burning;

    public ResinTorchItem(boolean burning) {
        super(ModBlocks.RESIN_TORCH.get(), ModBlocks.RESIN_WALL_TORCH.get(), burning ? new Item.Properties().stacksTo(1) : new Item.Properties(), Direction.DOWN);
        this.burning = burning;
    }

    public static ItemStack putOut(ItemStack torch) {
        return torch.transmuteCopy(ModItems.UNLIT_RESIN_TORCH.get(), torch.getCount());
    }

    @Override
    public String getDescriptionId() {
        // The burning and unlit torch are the same block, but need their own names.
        return getOrCreateDescriptionId();
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        if (state == null) {
            return null;
        }
        // With a burning torch in your other hand, you light each one as you place it.
        Player player = context.getPlayer();
        boolean lit = burning || player != null && player.getItemInHand(Fire.other(context.getHand())).is(ModItems.RESIN_TORCH.get());
        return state.setValue(ResinTorch.LIT, lit);
    }

    /** Clicking a fire, or another burning torch, lights the one in your hand. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (!burning && player != null && Fire.isBurning(level.getBlockState(context.getClickedPos()))) {
            Fire.lightHeldTorch(level, player, context.getHand());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(context);
    }

    /** So does using it while the other hand holds a flint and steel. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionHand other = Fire.other(hand);
        ItemStack lighter = player.getItemInHand(other);
        if (burning || !Fire.canLight(lighter) || lighter.is(ModItems.RESIN_TORCH.get())) {
            return super.use(level, player, hand);
        }
        Fire.lightHeldTorch(level, player, hand);
        if (!level.isClientSide) {
            Fire.useLighter(player, other);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!burning || level.isClientSide || !(entity instanceof Player player) || player.getMainHandItem() == stack || player.getOffhandItem() == stack) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == stack) {
                putAway(inventory, i, putOut(stack));
                return;
            }
        }
    }

    /** Joins a stack you already have, so torches don't end up spread all over your inventory. */
    private static void putAway(Inventory inventory, int slot, ItemStack torch) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack other = inventory.getItem(i);
            if (i != slot && ItemStack.isSameItemSameComponents(other, torch) && other.getCount() < other.getMaxStackSize()) {
                other.grow(1);
                inventory.setItem(slot, ItemStack.EMPTY);
                return;
            }
        }
        inventory.setItem(slot, torch);
    }
}
