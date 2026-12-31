package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModEntities;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.registry.ModMenus;
import com.rhyslos.blacksmithing.registry.ModParticles;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity;
import com.rhyslos.rhylib.shared.Fuel;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.Arrays;

@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class BlacksmithingClient {
    private BlacksmithingClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SMELTER.get(), SmelterScreen::new);
        event.register(ModMenus.SMITHING.get(), SmithingScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WORKPIECE.get(), WorkpieceRenderer::new);
        event.registerEntityRenderer(ModEntities.EXPLOSIVE_ARROW.get(), ExplosiveArrowRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SPARK.get(), SparkParticle::provider);
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.TONGS.get(), Blacksmithing.id("carrying"), (stack, level, holder, seed) -> stack.has(ModComponents.CARRYING) ? 1 : 0));
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MetalShape.forget());
    }

    /** Hot metal glows. */
    @SubscribeEvent
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            boolean smithed = Arrays.stream(Metal.values()).anyMatch(metal -> item == metal.ingot()) || Metal.ofGear(item.getDefaultInstance()) != null;
            if (smithed || BuiltInRegistries.ITEM.getKey(item).getNamespace().startsWith("rhys_")) {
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
        if (stack.is(SmelterBlockEntity.HOT_FUEL)) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_blacksmithing.hot_fuel").withStyle(ChatFormatting.GOLD));
        }
        if (Fuel.speed(stack) > 1) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_blacksmithing.fast_fuel").withStyle(ChatFormatting.GOLD));
        }
        Shape shape = Shape.of(stack);
        if (shape != null && shape.armour() != null) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_blacksmithing." + shape.armour().getName() + "_piece").withStyle(ChatFormatting.GRAY));
        }
        if (Hot.isHot(stack)) {
            event.getToolTip().add(Component.translatable(Metal.ofIngot(stack) == null && !stack.has(ModComponents.WORK) ? "tooltip.rhys_blacksmithing.quench" : "tooltip.rhys_blacksmithing.hot").withStyle(ChatFormatting.GOLD));
        }
    }
}
