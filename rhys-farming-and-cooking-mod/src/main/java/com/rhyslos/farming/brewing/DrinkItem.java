package com.rhyslos.farming.brewing;

import com.rhyslos.rhylib.shared.Warmth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Gives its own bonus, warms you up and makes you a little drunk. */
public class DrinkItem extends Item {
    private static final float WARMTH = 25;
    private static final int WARM_TICKS = 180 * 20;

    private final Brew brew;

    public DrinkItem(Brew brew) {
        super(new Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE));
        this.brew = brew;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(brew.effect, brew.seconds * 20));
            if (entity instanceof ServerPlayer player) {
                Warmth.give(player, WARMTH, WARM_TICKS);
                Drunk.drink(player);
            }
        }
        return entity instanceof Player player ? ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE), false) : stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
