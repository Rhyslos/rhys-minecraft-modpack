package com.rhyslos.combat.archery;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;

import java.util.List;

public class CombatBow extends BowItem {
    public final BowKind kind;

    public CombatBow(BowKind kind) {
        super(new Properties().durability(kind.life));
        this.kind = kind;
    }

    private static boolean isRiding(LivingEntity archer) {
        return archer.getVehicle() instanceof LivingEntity;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (kind.riding == BowKind.Riding.NEVER && isRiding(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.rhys_combat.too_long_for_riding"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public void releaseUsing(ItemStack bow, Level level, LivingEntity archer, int left) {
        if (!(archer instanceof Player player)) {
            return;
        }
        ItemStack ammo = player.getProjectile(bow);
        int drawn = EventHooks.onArrowLoose(bow, level, player, getUseDuration(bow, archer) - left, !ammo.isEmpty());
        float power = kind.power(drawn);
        if (ammo.isEmpty() || drawn < 0 || power < 0.1F) {
            return;
        }
        List<ItemStack> arrows = draw(bow, ammo, player);
        if (level instanceof ServerLevel server && !arrows.isEmpty()) {
            float spread = kind.spread + kind.shaking(drawn) * 4 + (isRiding(player) && kind.riding == BowKind.Riding.POOR ? 2.5F : 0);
            shoot(server, player, player.getUsedItemHand(), bow, arrows, power * kind.speed, spread, power >= 1, null);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1, 1 / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F - (kind.draw - 20) * 0.01F);
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack ammo, ItemStack bow) {
        arrow.setBaseDamage(arrow.getBaseDamage() * kind.damage);
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.rhys_combat." + kind.id()).withStyle(ChatFormatting.GRAY));
    }
}
