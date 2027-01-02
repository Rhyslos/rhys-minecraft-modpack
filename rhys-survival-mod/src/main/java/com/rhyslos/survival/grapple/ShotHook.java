package com.rhyslos.survival.grapple;

import com.rhyslos.survival.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** With a bow or a crossbow in one hand and the grappling hook in the other, you shoot the hook. It flies further, and gets stuck in any wall. */
public final class ShotHook {
    private static final float FASTEST = 3;

    private ShotHook() {
    }

    private static boolean hasHook(Player player) {
        return player.getOffhandItem().is(ModItems.GRAPPLING_HOOK);
    }

    private static void shoot(Player player, ItemStack weapon, float speed) {
        if (player instanceof ServerPlayer shooter) {
            GrapplingHook.throwFrom(shooter, GrapplingHookItem.ropeLength(player.getOffhandItem()), speed, true);
            weapon.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            player.level().playSound(null, player.blockPosition(), weapon.getItem() instanceof CrossbowItem ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1, 0.7F);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack weapon = event.getItemStack();
        boolean crossbow = weapon.getItem() instanceof CrossbowItem;
        if (event.getHand() != InteractionHand.MAIN_HAND || !hasHook(player) || !crossbow && !(weapon.getItem() instanceof BowItem)) {
            return;
        }
        if (GrapplingHook.isOut(player)) {
            // The other hand leaves the rope, or pulls it back.
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        } else if (crossbow && !CrossbowItem.isCharged(weapon)) {
            if (!player.getCooldowns().isOnCooldown(weapon.getItem())) {
                shoot(player, weapon, FASTEST);
                player.getCooldowns().addCooldown(weapon.getItem(), CrossbowItem.getChargeDuration(weapon, player));
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
            event.setCanceled(true);
        }
    }

    /** You can draw a bow for it without having any arrows. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDraw(LivingGetProjectileEvent event) {
        if (event.getEntity() instanceof Player player && event.getProjectileWeaponItemStack().getItem() instanceof BowItem && event.getProjectileWeaponItemStack() == player.getMainHandItem() && hasHook(player)) {
            event.setProjectileItemStack(player.getOffhandItem());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLoose(ArrowLooseEvent event) {
        Player player = event.getEntity();
        if (!hasHook(player) || event.getBow() != player.getMainHandItem()) {
            return;
        }
        event.setCanceled(true);
        float power = BowItem.getPowerForTime(event.getCharge());
        if (power > 0.2F && !GrapplingHook.isOut(player)) {
            shoot(player, event.getBow(), FASTEST * power);
        }
    }
}
