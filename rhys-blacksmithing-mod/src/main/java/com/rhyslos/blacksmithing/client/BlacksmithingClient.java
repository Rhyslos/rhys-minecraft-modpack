package com.rhyslos.blacksmithing.client;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModEntities;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.registry.ModMenus;
import com.rhyslos.blacksmithing.registry.ModParticles;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity;
import com.rhyslos.blacksmithing.smithing.FailedWorkItem;
import com.rhyslos.rhylib.shared.Fuel;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.Arrays;

@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class BlacksmithingClient {
    private BlacksmithingClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SMELTER.get(), SmelterScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WORKPIECE.get(), WorkpieceRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.HEARTH_ENTITY.get(), HearthRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.QUENCHING_TUB_ENTITY.get(), QuenchingTubRenderer::new);
        event.registerEntityRenderer(ModEntities.EXPLOSIVE_ARROW.get(), ExplosiveArrowRenderer::new);
        event.registerEntityRenderer(ModEntities.SILVER_ARROW.get(), SilverArrowRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SPARK.get(), SparkParticle::provider);
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.TONGS.get(), Blacksmithing.id("carrying"), (stack, level, holder, seed) -> stack.has(ModComponents.CARRYING) ? 1 : 0));
    }

    /** What iron armour is tinted with when you wear it. A bit lighter than the icons, because the picture has its own shadows. */
    private static int tint(Metal metal) {
        return switch (metal) {
            case COPPER -> 0xFFF0875C;
            case BRONZE -> 0xFFE8B04A;
            case STEEL -> 0xFF93A3B8;
            case MITHRIL -> 0xFFA9DAFC;
            case SINANITE -> 0xFF6CC096;
            case NETHERITE -> 0xFF7A6A6C;
            case SILVER -> 0xFFDCE2EA;
            case DARK_SILVER -> 0xFF8A8A90;
            case BLACK_STEEL -> 0xFF4A4D57;
            default -> 0xFFFFFFFF;
        };
    }

    /** The picture is in iron colours. */
    @SubscribeEvent
    public static void tintFailedWork(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> tint(FailedWorkItem.metal(stack)), ModItems.FAILED_METALWORK.get());
    }

    @SubscribeEvent
    public static void tintWater(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, index) -> level == null || pos == null ? 0x3F76E4 : BiomeColors.getAverageWaterColor(level, pos), ModBlocks.QUENCHING_TUB.get());
    }

    @SubscribeEvent
    public static void tintArmour(RegisterClientExtensionsEvent event) {
        for (Metal metal : Metal.values()) {
            int tint = tint(metal);
            for (var item : ModItems.ITEMS.getEntries()) {
                if (item.get() instanceof ArmorItem && Metal.ofGear(item.get().getDefaultInstance()) == metal) {
                    event.registerItem(new IClientItemExtensions() {
                        @Override
                        public int getArmorLayerTintColor(ItemStack stack, LivingEntity wearer, ArmorMaterial.Layer layer, int index, int dye) {
                            return tint;
                        }
                    }, item.get());
                }
            }
        }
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
        // Fades as it cools.
        Level level = Minecraft.getInstance().level;
        int strength = level == null ? 0x60 : (int) (0x18 + 0x58 * Hot.warmth(stack, level));
        graphics.fill(x, y, x + 16, y + 16, strength << 24 | 0xFF6010);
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
        Metal gear = Metal.ofGear(stack);
        if (stack.is(ModItems.SILVER_ARROW) || stack.is(ModItems.SILVER_ARROWHEAD) || gear == Metal.SILVER && !(stack.getItem() instanceof ArmorItem)) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_blacksmithing.silver").withStyle(ChatFormatting.DARK_AQUA));
        }
        Shape shape = Shape.of(stack);
        if (gear == Metal.BLACK_STEEL && stack.getItem() instanceof ArmorItem || shape != null && shape.armour() != null && Metal.of(stack) == Metal.BLACK_STEEL) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_blacksmithing.black_steel").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (shape != null && shape.armour() != null) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_blacksmithing." + shape.armour().getName() + (Metal.of(stack).needsAnvil ? "_piece_stand" : "_piece")).withStyle(ChatFormatting.GRAY));
        }
        if (Hot.isHot(stack)) {
            event.getToolTip().add(Component.translatable(Metal.ofIngot(stack) == null && !stack.has(ModComponents.WORK) ? "tooltip.rhys_blacksmithing.quench" : "tooltip.rhys_blacksmithing.hot").withStyle(ChatFormatting.GOLD));
        }
    }
}
