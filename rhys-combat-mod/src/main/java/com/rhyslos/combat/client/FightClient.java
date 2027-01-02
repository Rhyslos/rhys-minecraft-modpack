package com.rhyslos.combat.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatClientConfig;
import com.rhyslos.combat.NoExperience;
import com.rhyslos.combat.fight.Fight;
import com.rhyslos.combat.fight.Fighter;
import com.rhyslos.combat.fight.Move;
import com.rhyslos.combat.fight.Moves;
import com.rhyslos.combat.fight.Style;
import com.rhyslos.combat.fight.Weapons;
import com.rhyslos.combat.shield.CombatShield;
import com.rhyslos.combat.shield.ShieldKind;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.lwjgl.glfw.GLFW;

/** Your own hands on the sword: the buttons, the camera and the stamina bar. */
@EventBusSubscriber(modid = Combat.MOD_ID, value = Dist.CLIENT)
public final class FightClient {
    public static final KeyMapping DODGE = new KeyMapping("key.rhys_combat.dodge", GLFW.GLFW_KEY_LEFT_ALT, "key.categories.gameplay");
    public static final KeyMapping THROW = new KeyMapping("key.rhys_combat.throw", GLFW.GLFW_KEY_G, "key.categories.gameplay");
    /** Aim further up or down than this, and you stab. */
    private static final float STAB_ANGLE = 32;
    private static final ResourceLocation BAR = Combat.id("hud/stamina_bar_background");
    private static final ResourceLocation PROGRESS = Combat.id("hud/stamina_bar_progress");

    private static boolean wasDown;
    private static boolean clicked;
    /** A click during a cut counts as the next one. */
    private static int wanted;
    /** Whether the button has been down since this cut started. */
    private static boolean held;
    /** Whether this click is for breaking a block. */
    private static boolean digging;

    private FightClient() {
    }

    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent event) {
        event.register(DODGE);
        event.register(THROW);
    }

    private static boolean isStab(LocalPlayer player) {
        return Math.abs(player.getXRot()) > STAB_ANGLE;
    }

    /** A normal sword still cuts grass and breaks blocks, as long as there's nobody to fight. */
    private static boolean isDigging(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (Weapons.style(player).isTwoHanded() || minecraft.hitResult == null || minecraft.hitResult.getType() != HitResult.Type.BLOCK || Fighter.of(player).isSwinging()) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6), other -> other != player && other.isAlive() && other.isPickable() && other != player.getVehicle()).stream()
                .noneMatch(other -> other.getBoundingBox().inflate(0.3).clip(eye, eye.add(look.scale(4))).isPresent()
                        || other instanceof Enemy && look.dot(other.getEyePosition().subtract(eye).normalize()) > 0.3 && player.hasLineOfSight(other));
    }

    /** With this sword a click is a cut, and never a punch or digging. */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isAttack() && player != null && Weapons.isHeldBy(player)) {
            if (!wasDown) {
                digging = isDigging(player);
            }
            if (digging) {
                return;
            }
            event.setCanceled(true);
            event.setSwingHand(false);
            clicked |= !wasDown;
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        Fighter fighter = Fighter.of(player);
        boolean down = minecraft.options.keyAttack.isDown() && minecraft.screen == null;
        if (!Weapons.isHeldBy(player) || player.isSpectator()) {
            wanted = 0;
            held = false;
        } else {
            digging &= down;
            if (clicked || down && !wasDown && !digging) {
                wanted = 9;
                held = true;
            }
            held &= down;
            if (wanted > 0) {
                wanted--;
                if (!fighter.isBusy()) {
                    boolean stab = isStab(player);
                    player.stopUsingItem();
                    Fight.cut(player, stab);
                    PlayerActions.send(Fight.CUT, stab ? 1 : 0);
                    held = down;
                    wanted = 0;
                }
            }
            if (held && fighter.move().isSwing() && fighter.move() != Move.HEAVY && fighter.move() != Move.THROW && fighter.move() != Move.DASH && !fighter.weak && fighter.isWindingUp() && fighter.time() >= fighter.style().heavyFrom()) {
                held = false;
                Fight.heavy(player);
                PlayerActions.send(Fight.HEAVY, 0);
            }
        }
        wasDown = down;
        clicked = false;
        while (THROW.consumeClick()) {
            if (Fight.canThrow(player)) {
                player.stopUsingItem();
                Fight.wind(player);
                PlayerActions.send(Fight.THROW, 0);
            }
        }
        while (DODGE.consumeClick()) {
            if (Fight.canDodge(player, fighter)) {
                int direction = (int) (Mth.atan2(-player.input.leftImpulse, player.input.forwardImpulse) * Mth.RAD_TO_DEG);
                if (player.input.leftImpulse == 0) {
                    direction = 180;
                }
                player.stopUsingItem();
                Fight.dodge(player, direction);
                PlayerActions.send(Fight.DODGE, direction);
            }
        }
    }

    /** During a move your feet follow the move. */
    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        Fighter fighter = Fighter.known(event.getEntity());
        if (fighter == null) {
            return;
        }
        if (fighter.isBusy()) {
            event.getInput().leftImpulse = 0;
            event.getInput().forwardImpulse = 0;
            event.getInput().jumping = false;
            event.getEntity().setSprinting(false);
        } else if (fighter.move() == Move.BLOCK) {
            // Minecraft makes it a fifth, and this makes it half.
            ShieldKind shield = CombatShield.held(event.getEntity());
            float walk = (shield == null ? 0.5F : shield.walk) / 0.2F;
            event.getInput().leftImpulse *= walk;
            event.getInput().forwardImpulse *= walk;
        }
    }

    // The picture

    @SubscribeEvent
    public static void onHands(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !Weapons.isHeldBy(player)) {
            return;
        }
        if (event.getHand() == InteractionHand.OFF_HAND && Weapons.style(player) == Style.ONE_HANDED && !Weapons.isMirrored(player) && Fighter.of(player).move() != Move.CUT3) {
            // A torch, or anything else, the normal way.
            return;
        }
        event.setCanceled(true);
        if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible() && minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            PlayerModel<?> model = renderer.getModel();
            FightModel.drawHands(event.getPoseStack(), event.getMultiBufferSource(), player, model, Fighter.of(player), event.getPartialTick(), event.getPackedLight());
        }
    }

    /** The head moves a little with each cut, and shakes when it hits. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !minecraft.options.getCameraType().isFirstPerson() || !Weapons.isHeldBy(player) || !CombatClientConfig.CAMERA_MOVES.get()) {
            return;
        }
        Fighter fighter = Fighter.of(player);
        float partialTick = (float) event.getPartialTick();
        Moves.Pose pose = fighter.pose(true, partialTick);
        float left = Math.max(fighter.shake - partialTick, 0) / 5;
        float shake = left * left * Mth.sin((5 - fighter.shake + partialTick) * 3.7F);
        event.setPitch(event.getPitch() + pose.look.x * 0.5F + shake * 1.3F);
        event.setRoll(event.getRoll() + (fighter.mirrored ? -0.7F : 0.7F) * pose.look.z + shake * 0.7F);
    }

    /** Enchanting only costs lapis, so it shouldn't say that it takes levels. */
    @SubscribeEvent
    public static void onEnchantTooltip(RenderTooltipEvent.GatherComponents event) {
        if (Minecraft.getInstance().screen instanceof EnchantmentScreen && NoExperience.isOn()) {
            event.getTooltipElements().removeIf(line -> line.left().orElse(null) instanceof Component text && text.getContents() instanceof TranslatableContents words && words.getKey().startsWith("container.enchant.level."));
        }
    }

    /** Stamina is where the experience bar was. */
    @SubscribeEvent
    public static void onBar(RenderGuiLayerEvent.Pre event) {
        boolean experience = event.getName().equals(VanillaGuiLayers.EXPERIENCE_BAR);
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!experience && !event.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL) || player == null || !Weapons.isHeldBy(player) && !NoExperience.isOn() || player.hasInfiniteMaterials() || player.isSpectator()) {
            return;
        }
        event.setCanceled(true);
        if (experience && !minecraft.options.hideGui) {
            drawBar(event.getGuiGraphics(), PlayerStats.received(Fight.STAMINA, Fighter.FULL));
        }
    }

    private static void drawBar(GuiGraphics graphics, float stamina) {
        int x = graphics.guiWidth() / 2 - 91;
        int y = graphics.guiHeight() - 29;
        boolean exhausted = stamina < 0;
        int width = Math.round((exhausted ? -1 - stamina : stamina) / Fighter.FULL * 182);
        RenderSystem.enableBlend();
        graphics.blitSprite(BAR, x, y, 182, 5);
        if (exhausted) {
            // Red until half of it is back.
            graphics.setColor(1, 0.35F, 0.3F, 1);
        }
        if (width > 0) {
            graphics.blitSprite(PROGRESS, 182, 5, 0, 0, x, y, width, 5);
        }
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
