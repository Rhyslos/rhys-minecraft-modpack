package com.rhyslos.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.combat.Combat;
import com.rhyslos.combat.archery.BowKind;
import com.rhyslos.combat.archery.CombatArrow;
import com.rhyslos.combat.archery.CombatBow;
import com.rhyslos.combat.archery.CombatCrossbow;
import com.rhyslos.combat.archery.CrossbowKind;
import com.rhyslos.combat.archery.Fletching;
import com.rhyslos.combat.archery.Quiver;
import com.rhyslos.combat.archery.QuiverSlot;
import com.rhyslos.combat.registry.ModEntities;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** How bows feel to draw, and everything you see of the quiver. */
@EventBusSubscriber(modid = Combat.MOD_ID, value = Dist.CLIENT)
public final class ArcheryClient {
    public static final KeyMapping SWITCH = new KeyMapping("key.rhys_combat.switch_arrows", GLFW.GLFW_KEY_R, "key.categories.gameplay");
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    /** Minecraft slows you down to this while you use something. */
    private static final float NORMAL_WALK = 0.2F;

    private ArcheryClient() {
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (BowKind kind : BowKind.values()) {
                CombatBow bow = ModItems.BOWS.get(kind).get();
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1 : 0);
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pull"), (stack, level, holder, seed) -> holder == null || holder.getUseItem() != stack ? 0 : (float) holder.getTicksUsingItem() / kind.draw);
            }
            for (CrossbowKind kind : CrossbowKind.values()) {
                CombatCrossbow crossbow = ModItems.CROSSBOWS.get(kind).get();
                ItemProperties.register(crossbow, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack && !CrossbowItem.isCharged(stack) ? 1 : 0);
                ItemProperties.register(crossbow, ResourceLocation.withDefaultNamespace("pull"), (stack, level, holder, seed) -> holder == null || holder.getUseItem() != stack || CrossbowItem.isCharged(stack) ? 0 : (float) holder.getTicksUsingItem() / CrossbowItem.getChargeDuration(stack, holder));
                ItemProperties.register(crossbow, ResourceLocation.withDefaultNamespace("charged"), (stack, level, holder, seed) -> CrossbowItem.isCharged(stack) ? 1 : 0);
            }
        });
    }

    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent event) {
        event.register(SWITCH);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.THROWN_SPEAR.get(), ThrownSpearRenderer::new);
        ModEntities.ARROWS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new Renderer(context, kind.id())));
        ModEntities.BOLTS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new Renderer(context, kind.bolt())));
    }

    private static class Renderer extends ArrowRenderer<CombatArrow> {
        private final ResourceLocation texture;

        Renderer(EntityRendererProvider.Context context, String name) {
            super(context);
            texture = Combat.id("textures/entity/projectiles/" + name + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(CombatArrow arrow) {
            return texture;
        }
    }

    // Drawing a bow

    private static BowKind drawing(LivingEntity archer) {
        return archer.isUsingItem() && archer.getUseItem().getItem() instanceof CombatBow bow ? bow.kind : null;
    }

    @SubscribeEvent
    public static void zoom(ComputeFovModifierEvent event) {
        BowKind kind = drawing(event.getPlayer());
        if (kind != null) {
            float drawn = Math.min((float) event.getPlayer().getTicksUsingItem() / kind.draw, 1);
            event.setNewFovModifier(event.getNewFovModifier() * (1 - drawn * drawn * kind.zoom));
        }
    }

    /** The game makes everyone equally slow afterwards, so this only changes how much. */
    @SubscribeEvent
    public static void walk(MovementInputUpdateEvent event) {
        Player shooter = event.getEntity();
        if (shooter.isUsingItem() && shooter.getUseItem().getItem() instanceof CombatCrossbow crossbow && crossbow.kind == CrossbowKind.HEAVY && !CrossbowItem.isCharged(shooter.getUseItem())) {
            // It takes both hands, a foot and all your weight.
            event.getInput().leftImpulse = 0;
            event.getInput().forwardImpulse = 0;
            event.getInput().jumping = false;
            return;
        }
        BowKind kind = drawing(event.getEntity());
        if (kind != null && !event.getEntity().isPassenger()) {
            event.getInput().leftImpulse *= kind.walk / NORMAL_WALK;
            event.getInput().forwardImpulse *= kind.walk / NORMAL_WALK;
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        while (SWITCH.consumeClick()) {
            PlayerActions.send(player.isShiftKeyDown() ? Quiver.FILL : Quiver.SWITCH, 0);
        }
        BowKind kind = drawing(player);
        float shaking = kind == null ? 0 : kind.shaking(player.getTicksUsingItem());
        if (shaking > 0) {
            // Your arm gets tired, so the aim wanders around.
            float time = player.tickCount;
            player.turn(Mth.sin(time * 1.3F) * shaking * 2.2, Mth.cos(time * 1.7F) * shaking * 2.2);
        }
    }

    // The quiver

    @SubscribeEvent
    public static void onLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Combat.id("quiver"), ArcheryClient::drawSelected);
    }

    /** The arrow that's used next, to the right of the hotbar. */
    private static void drawSelected(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator() || !player.isHolding(stack -> stack.getItem() instanceof ProjectileWeaponItem)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem().getItem() instanceof ProjectileWeaponItem ? player.getMainHandItem() : player.getOffhandItem();
        ItemStack arrow = Quiver.next(Quiver.worn(player), ((ProjectileWeaponItem) weapon.getItem()).getAllSupportedProjectiles(weapon));
        if (!arrow.isEmpty()) {
            int x = graphics.guiWidth() / 2 + 120;
            int y = graphics.guiHeight() - 20;
            graphics.renderItem(arrow, x, y);
            graphics.renderItemDecorations(minecraft.font, arrow, x, y, String.valueOf(arrow.getCount()));
        }
    }

    @SubscribeEvent
    public static void drawSlot(ContainerScreenEvent.Render.Background event) {
        if (event.getContainerScreen() instanceof InventoryScreen screen) {
            event.getGuiGraphics().blit(CHEST, screen.getGuiLeft() + QuiverSlot.LEFT - 1, screen.getGuiTop() + QuiverSlot.TOP - 1, 7, 17, 18, 18);
        }
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getScreen() instanceof InventoryScreen screen && screen.getSlotUnderMouse() instanceof QuiverSlot slot && !slot.hasItem() && screen.getMenu().getCarried().isEmpty()) {
            List<Component> lines = Arrays.stream(Component.translatable("tooltip.rhys_combat.empty_quiver").getString().split("\n")).map(line -> (Component) Component.literal(line).withStyle(ChatFormatting.GRAY)).toList();
            event.getGuiGraphics().renderTooltip(minecraft.font, lines, Optional.empty(), event.getMouseX(), event.getMouseY());
        }
        if ((event.getScreen() instanceof CraftingScreen || event.getScreen() instanceof InventoryScreen) && event.getScreen() instanceof AbstractContainerScreen<?> screen && PlayerStats.received(Fletching.HINT, 0) == 1) {
            event.getGuiGraphics().drawCenteredString(minecraft.font, Component.translatable("message.rhys_combat.needs_fletching_table"), screen.getGuiLeft() + screen.getXSize() / 2, screen.getGuiTop() - 12, 0xFFD060);
        }
    }

    /** It hangs at the right hip, where a backpack and a cape aren't in the way. */
    static void drawWorn(PoseStack pose, MultiBufferSource buffers, LivingEntity wearer, HumanoidModel<?> model, int light) {
        int look = wearer instanceof Player player ? PlayerLooks.received(player, Quiver.LOOK) : 0;
        if (look == 0) {
            return;
        }
        String size = look > 2 ? "large" : "small";
        pose.pushPose();
        model.rightLeg.translateAndRotate(pose);
        pose.translate(0, 6 / 16F, 0);
        draw(size, pose, buffers, light);
        if (look % 2 == 0) {
            draw(size + "_arrows", pose, buffers, light);
        }
        pose.popPose();
    }

    private static void draw(String name, PoseStack pose, MultiBufferSource buffers, int light) {
        ArmourShapes.Shape shape = ArmourShapes.get("quiver", name);
        if (shape != null) {
            shape.draw(true, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(shape.texture())), light, new ArmourShapes.Colours(-1, -1, 0));
        }
    }
}
