package com.rhyslos.survival.light;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What counts as burning, and how fire is passed on. */
public final class Fire {
    private Fire() {
    }

    public static boolean isBurning(BlockState state) {
        return state.is(ModTags.FIRE_SOURCES) && isOn(state);
    }

    public static boolean warmsPlayers(BlockState state) {
        return state.is(ModTags.WARMS_PLAYERS) && isOn(state);
    }

    private static boolean isOn(BlockState state) {
        return !state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT);
    }

    public static boolean canLight(ItemStack stack) {
        return stack.is(ModTags.LIGHTS_TORCHES);
    }

    public static InteractionHand other(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    /** Wears down a flint and steel. A burning torch can light as many others as you like. */
    public static void useLighter(Player player, InteractionHand hand) {
        ItemStack lighter = player.getItemInHand(hand);
        if (lighter.isDamageableItem()) {
            lighter.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
    }

    /** Lights one torch from the stack in this hand. The burning one stays in a hand, and the rest are put away if needed. */
    public static void lightHeldTorch(Level level, Player player, InteractionHand hand) {
        level.playSound(player, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0F, 0.9F);
        if (level.isClientSide) {
            return;
        }
        ItemStack burning = new ItemStack(ModItems.RESIN_TORCH.get());
        ItemStack rest = player.getItemInHand(hand).copy();
        rest.shrink(1);
        if (!rest.isEmpty() && player.getItemInHand(other(hand)).isEmpty()) {
            player.setItemInHand(hand, rest);
            player.setItemInHand(other(hand), burning);
            return;
        }
        player.setItemInHand(hand, burning);
        if (!rest.isEmpty() && !player.getInventory().add(rest)) {
            player.drop(rest, false);
        }
    }
}
