package com.rhyslos.survival.grapple;

import com.rhyslos.survival.registry.ModComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Throw it, then use it again to leave the rope hanging, or sneak and use it to pull it back. */
public class GrapplingHookItem extends Item {
    /** How many blocks of rope a new one has, how many another rope adds, and the most it can have. */
    public static final int ROPE = 16;
    public static final int ROPE_PER_PIECE = 8;
    public static final int MOST_ROPE = 48;

    public GrapplingHookItem() {
        super(new Properties().stacksTo(1));
    }

    public static int ropeLength(ItemStack stack) {
        return stack.getOrDefault(ModComponents.ROPE_LENGTH, ROPE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            GrapplingHook thrown = GrapplingHook.of(player);
            if (thrown == null) {
                GrapplingHook.throwFrom(serverPlayer, ropeLength(stack));
                level.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8F, 0.6F);
            } else if (thrown.state() == GrapplingHook.State.ATTACHED && !player.isShiftKeyDown()) {
                thrown.leave(stack.copyWithCount(1));
                stack.shrink(1);
            } else {
                thrown.comeBack(serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
