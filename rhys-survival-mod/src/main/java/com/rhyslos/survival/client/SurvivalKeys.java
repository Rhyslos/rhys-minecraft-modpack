package com.rhyslos.survival.client;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.Bags;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/** B opens the bags, both while playing and from the inventory. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class SurvivalKeys {
    public static final KeyMapping BAGS = new KeyMapping("key.rhys_survival.bags", GLFW.GLFW_KEY_B, "key.categories.inventory");

    private SurvivalKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(BAGS);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        while (BAGS.consumeClick()) {
            if (Minecraft.getInstance().player != null && Minecraft.getInstance().screen == null) {
                PlayerActions.send(Bags.OPEN, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Post event) {
        // Not while typing in the recipe book.
        if (event.getScreen() instanceof InventoryScreen inventory && !inventory.getRecipeBookComponent().isVisible() && BAGS.matches(event.getKeyCode(), event.getScanCode())) {
            PlayerActions.send(Bags.OPEN, 0);
            event.setCanceled(true);
        }
    }
}
