package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class BlacksmithingClient {
    private BlacksmithingClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SMELTER.get(), SmelterScreen::new);
        event.register(ModMenus.SMITHING.get(), SmithingScreen::new);
    }

    /** Hot metal glows. */
    @SubscribeEvent
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Metal metal : Metal.values()) {
            event.register(metal.ingot(), BlacksmithingClient::drawGlow);
        }
        for (Item item : BuiltInRegistries.ITEM) {
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Blacksmithing.MOD_ID) && (path.endsWith("_head") || path.endsWith("_blade") || path.endsWith("_plate"))) {
                event.register(item, BlacksmithingClient::drawGlow);
            }
        }
    }

    private static boolean drawGlow(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        if (!Hot.isHot(stack)) {
            return false;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 160);
        graphics.fill(x, y, x + 16, y + 16, 0x60FF6010);
        graphics.pose().popPose();
        return true;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Quality quality = stack.get(ModComponents.QUALITY);
        if (quality != null && quality != Quality.PLAIN) {
            event.getToolTip().add(1, Component.translatable("quality.rhys_blacksmithing." + quality.getSerializedName()).withStyle(switch (quality) {
                case CRUDE -> ChatFormatting.DARK_GRAY;
                case FINE -> ChatFormatting.GREEN;
                default -> ChatFormatting.GOLD;
            }));
        }
        if (Hot.isHot(stack)) {
            event.getToolTip().add(Component.translatable(quality != null ? "tooltip.rhys_blacksmithing.quench" : "tooltip.rhys_blacksmithing.hot").withStyle(ChatFormatting.GOLD));
        }
    }
}
