package com.rhyslos.survival.client;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.grapple.GrapplingHook;
import com.rhyslos.survival.ground.GroundItems;
import com.rhyslos.survival.water.Drinking;
import com.rhyslos.survival.water.Water;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/** Right-clicking a dropped block picks it up, and right-clicking water with an empty hand drinks it. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class SurvivalInput {
    private SurvivalInput() {
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || player == null || player.isSpectator()) {
            return;
        }
        double reach = player.blockInteractionRange();
        HitResult hit = minecraft.hitResult;
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            // Not through walls. The extra bit is for blocks lying right on the surface you look at.
            reach = Math.min(reach, hit.getLocation().distanceTo(player.getEyePosition()) + 0.4);
        }
        var item = GroundItems.lookedAt(player, reach);
        if (item.isPresent()) {
            PlayerActions.send(GroundItems.PICK_UP, item.get().getId());
        } else if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && RopeClimbing.ropeBeside(player) != null) {
            PlayerActions.send(GrapplingHook.TAKE_DOWN, RopeClimbing.ropeBeside(player).getId());
        } else if (wantsToDrink(player, hit)) {
            PlayerActions.send(Drinking.DRINK, 0);
        } else {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(true);
    }

    /** With an empty hand, looking at water or up into the rain. */
    private static boolean wantsToDrink(LocalPlayer player, HitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !Drinking.canDrink(player) || hit != null && hit.getType() == HitResult.Type.ENTITY) {
            return false;
        }
        return Water.lookedAt(player).isPresent() || Water.canCatchRain(player);
    }
}
