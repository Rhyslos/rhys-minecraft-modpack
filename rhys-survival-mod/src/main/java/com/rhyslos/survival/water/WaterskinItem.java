package com.rhyslos.survival.water;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** Carries a few drinks. Use it on water to fill it, and anywhere else to drink. */
public class WaterskinItem extends Item {
    private final int size;

    public WaterskinItem(int size) {
        super(new Properties().stacksTo(1));
        this.size = size;
    }

    public int size() {
        return size;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        WaterContents inside = WaterContents.get(stack);
        Optional<BlockPos> source = Water.lookedAt(player);
        if (source.isPresent() || Water.canCatchRain(player)) {
            Water water = source.map(pos -> Water.in(level.getBiome(pos))).orElse(Water.SAFE);
            // Old water is poured out first, so a refill is always as good as where it came from.
            if (inside.drinks() < size || inside.water() != water) {
                if (!level.isClientSide) {
                    WaterContents.set(stack, WaterContents.of(water, size));
                    level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
        }
        return inside.drinks() > 0 && Drinking.canDrink(player) ? ItemUtils.startUsingInstantly(level, player, hand) : InteractionResultHolder.pass(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        WaterContents inside = WaterContents.get(stack);
        if (inside.drinks() > 0 && entity instanceof ServerPlayer player) {
            Drinking.drink(player, inside.water(), Drinking.WATER_PER_DRINK);
            if (!player.hasInfiniteMaterials()) {
                WaterContents.set(stack, inside.withDrinks(inside.drinks() - 1));
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        int drinks = WaterContents.get(stack).drinks();
        return drinks > 0 && drinks < size;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * WaterContents.get(stack).drinks() / size);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return WaterContents.get(stack).water().color;
    }
}
