package com.rhyslos.survival.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.food.Freshness;
import com.rhyslos.survival.food.Freshness.Stage;
import com.rhyslos.survival.grapple.GrapplingHookItem;
import com.rhyslos.survival.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Shows how fresh food is, with spots on the icon and a line in the tooltip. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class FoodLooks {
    private static final ResourceLocation STALE = texture("stale");
    private static final ResourceLocation ROTTEN = texture("rotten");

    private FoodLooks() {
    }

    private static ResourceLocation texture(String stage) {
        return ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "textures/item/overlay_" + stage + ".png");
    }

    @SubscribeEvent
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item.components().has(DataComponents.FOOD) || BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("raw_")) {
                event.register(item, FoodLooks::drawSpots);
            }
        }
    }

    private static boolean drawSpots(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        Stage stage = Freshness.stageOf(stack);
        if (stage != Stage.STALE && stage != Stage.ROTTEN) {
            return false;
        }
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 170);
        graphics.blit(stage == Stage.STALE ? STALE : ROTTEN, x, y, 0, 0, 16, 16, 16, 16);
        graphics.pose().popPose();
        return true;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.has(ModComponents.SCRAPED)) {
            event.getToolTip().add(line("scraped", ChatFormatting.GRAY));
        }
        if (stack.is(ModTags.SUITS_ANY_WEATHER)) {
            event.getToolTip().add(line("any_weather", ChatFormatting.LIGHT_PURPLE));
        }
        if (stack.has(ModComponents.LINING)) {
            event.getToolTip().add(line("lined", ChatFormatting.GOLD));
        }
        if (stack.has(ModComponents.COOLING)) {
            event.getToolTip().add(line("cooled", ChatFormatting.AQUA));
        }
        if (stack.getItem() instanceof GrapplingHookItem) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_survival.rope", GrapplingHookItem.ropeLength(stack)).withStyle(ChatFormatting.GRAY));
        }
        Freshness freshness = stack.get(ModComponents.FRESHNESS);
        if (freshness == null) {
            return;
        }
        event.getToolTip().add(line(freshness.stage().getSerializedName(), switch (freshness.stage()) {
            case FRESH -> ChatFormatting.GREEN;
            case STALE -> ChatFormatting.YELLOW;
            case ROTTEN -> ChatFormatting.RED;
            default -> ChatFormatting.AQUA;
        }));
        if (freshness.stopped() && !freshness.stage().isPreserved()) {
            event.getToolTip().add(line("keeps_here", ChatFormatting.AQUA));
        }
    }

    private static Component line(String key, ChatFormatting color) {
        return Component.translatable("tooltip.rhys_survival." + key).withStyle(color);
    }
}
