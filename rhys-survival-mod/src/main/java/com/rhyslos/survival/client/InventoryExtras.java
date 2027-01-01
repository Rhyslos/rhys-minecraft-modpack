package com.rhyslos.survival.client;

import com.google.common.collect.Ordering;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.BagItem;
import com.rhyslos.survival.bags.BagSlot;
import com.rhyslos.survival.bags.Bags;
import com.rhyslos.survival.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.GatherEffectScreenTooltipsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The bag slots in the normal inventory, and what to do about being cold or hot. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class InventoryExtras {
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private InventoryExtras() {
    }

    // Bags

    @SubscribeEvent
    public static void drawSlots(ContainerScreenEvent.Render.Background event) {
        if (event.getContainerScreen() instanceof InventoryScreen screen) {
            for (Bags.Kind kind : Bags.Kind.values()) {
                event.getGuiGraphics().blit(CHEST, screen.getGuiLeft() + BagSlot.LEFT - 1 + kind.ordinal() * 18, screen.getGuiTop() + BagSlot.TOP - 1, 7, 17, 18, 18);
            }
        }
    }

    @SubscribeEvent
    public static void explainEmptySlot(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof InventoryScreen screen && screen.getSlotUnderMouse() instanceof BagSlot slot && !slot.hasItem() && screen.getMenu().getCarried().isEmpty()) {
            String text = slot.kind == Bags.Kind.BACKPACK ? "tooltip.rhys_survival.empty_backpack" : "tooltip.rhys_survival.empty_pouch";
            event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, lines(Component.translatable(text)), Optional.empty(), event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void explainBag(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof BagItem)) {
            return;
        }
        boolean worn = Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen && screen.getSlotUnderMouse() instanceof BagSlot slot && slot.getItem() == event.getItemStack();
        event.getToolTip().addAll(lines(worn ? Component.translatable("tooltip.rhys_survival.look_in_bag", Component.keybind("key.rhys_survival.bags")) : Component.translatable("tooltip.rhys_survival.wear_bag")));
    }

    /** Right-clicking a bag you wear looks inside it. */
    @SubscribeEvent
    public static void openBag(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() == 1 && event.getScreen() instanceof InventoryScreen screen && screen.getSlotUnderMouse() instanceof BagSlot slot && slot.hasItem() && screen.getMenu().getCarried().isEmpty()) {
            PlayerActions.send(Bags.OPEN, 0);
            event.setCanceled(true);
        }
    }

    // Temperature

    /** When there's only room for the icons, the game shows a tooltip by itself. */
    @SubscribeEvent
    public static void explainIcon(GatherEffectScreenTooltipsEvent event) {
        event.getTooltip().addAll(help(event.getEffectInstance()));
    }

    /** With room for the names there's no tooltip, so this finds the one under the mouse. */
    @SubscribeEvent
    public static void explainEffect(ScreenEvent.Render.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(event.getScreen() instanceof EffectRenderingInventoryScreen<?> screen) || minecraft.player == null) {
            return;
        }
        int x = screen.getGuiLeft() + screen.getXSize() + 2;
        if (screen.width - x < 120 || event.getMouseX() < x || event.getMouseX() >= x + 120) {
            return;
        }
        List<MobEffectInstance> shown = Ordering.natural().sortedCopy(minecraft.player.getActiveEffects().stream().filter(ClientHooks::shouldRenderEffect).toList());
        int apart = shown.size() > 5 ? 132 / (shown.size() - 1) : 33;
        for (int i = shown.size() - 1; i >= 0; i--) {
            int y = screen.getGuiTop() + i * apart;
            if (event.getMouseY() >= y && event.getMouseY() < y + 32) {
                List<Component> help = help(shown.get(i));
                if (!help.isEmpty()) {
                    help.addFirst(shown.get(i).getEffect().value().getDisplayName());
                    event.getGuiGraphics().renderTooltip(minecraft.font, help, Optional.empty(), event.getMouseX(), event.getMouseY());
                }
                return;
            }
        }
    }

    /** What it does to you, and how to get rid of it. Empty for every other effect. */
    private static List<Component> help(MobEffectInstance effect) {
        if (ModEffects.TEMPERATURE.stream().noneMatch(effect::is)) {
            return new ArrayList<>();
        }
        String id = effect.getEffect().value().getDescriptionId();
        boolean nether = Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimensionType().ultraWarm();
        List<Component> help = lines(Component.translatable(id + ".does"));
        // There's no shade or water in the Nether.
        help.addAll(lines(Component.translatable("tooltip.rhys_survival." + (effect.is(ModEffects.COLD) || effect.is(ModEffects.FREEZING) ? "get_warm" : nether ? "cool_down_nether" : "cool_down"))));
        return help;
    }

    private static List<Component> lines(Component text) {
        return new ArrayList<>(Arrays.stream(text.getString().split("\n")).map(line -> (Component) Component.literal(line).withStyle(ChatFormatting.GRAY)).toList());
    }
}
