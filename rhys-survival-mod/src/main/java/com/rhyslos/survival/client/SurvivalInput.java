package com.rhyslos.survival.client;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.ground.GroundItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/** Right-clicking a dropped block picks it up. */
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
        double reach = player.entityInteractionRange();
        HitResult hit = minecraft.hitResult;
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            // Not through walls. The extra bit is for blocks lying right on the surface you look at.
            reach = Math.min(reach, hit.getLocation().distanceTo(player.getEyePosition()) + 0.4);
        }
        GroundItems.lookedAt(player, reach).ifPresent(item -> {
            PlayerActions.send(GroundItems.PICK_UP, item.getId());
            event.setCanceled(true);
            event.setSwingHand(true);
        });
    }
}
