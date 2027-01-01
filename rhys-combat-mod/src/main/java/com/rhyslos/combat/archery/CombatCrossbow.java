package com.rhyslos.combat.archery;

import com.rhyslos.combat.Combat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Predicate;

/** How long it takes to load is changed in CrossbowItemMixin. */
public class CombatCrossbow extends CrossbowItem {
    /** Bows can't shoot bolts, and our crossbows can't shoot arrows. */
    public static final TagKey<Item> BOLTS = TagKey.create(Registries.ITEM, Combat.id("bolts"));

    public final CrossbowKind kind;

    public CombatCrossbow(CrossbowKind kind) {
        super(new Properties().durability(kind.life));
        this.kind = kind;
    }

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> stack.is(BOLTS);
    }

    @Override
    public Predicate<ItemStack> getSupportedHeldProjectiles() {
        return getAllSupportedProjectiles();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (kind != CrossbowKind.HAND && player.getVehicle() instanceof LivingEntity && !isCharged(player.getItemInHand(hand))) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.rhys_combat.load_before_riding"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public void performShooting(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float speed, float spread, LivingEntity target) {
        super.performShooting(level, shooter, hand, weapon, speed * kind.speed, spread * kind.spread, target);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack ammo, ItemStack crossbow) {
        arrow.setBaseDamage(arrow.getBaseDamage() * kind.damage);
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.rhys_combat." + kind.id()).withStyle(ChatFormatting.GRAY));
    }
}
