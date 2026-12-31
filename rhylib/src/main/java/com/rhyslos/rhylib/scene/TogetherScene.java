package com.rhyslos.rhylib.scene;

import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.network.PlayerLooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

import java.util.Map;
import java.util.TreeMap;

/**
 * Two players on a real server, for test_together.sh. They only use keys and clicks, like real players do.
 * The server sets the time to 1000 when both are there, and both go by that clock.
 */
@EventBusSubscriber(modid = "rhylib", value = Dist.CLIENT)
public final class TogetherScene {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ME = System.getProperty("rhys.together", "");
    private static final TreeMap<Long, Runnable> STEPS = new TreeMap<>();
    private static boolean started;
    private static int swingsSeen;
    private static int lastSwing;

    private TogetherScene() {
    }

    private static Minecraft game() {
        return Minecraft.getInstance();
    }

    private static void at(long time, Runnable step) {
        STEPS.put(time, step);
    }

    private static void say(String what) {
        LOGGER.info("TOGETHER {} {}", ME, what);
    }

    private static void click(KeyMapping key) {
        KeyMapping.click(key.getKey());
    }

    private static void look(double x, double y, double z) {
        game().player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x, y, z));
    }

    private static KeyMapping key(String name) {
        for (KeyMapping key : game().options.keyMappings) {
            if (key.getName().equals(name)) {
                return key;
            }
        }
        throw new IllegalStateException("There's no key called " + name);
    }

    /** Presses the last button on the screen. */
    private static void pressButton() {
        for (GuiEventListener listener : game().screen == null ? java.util.List.<GuiEventListener>of() : game().screen.children()) {
            if (listener instanceof AbstractButton button && button.active) {
                button.onPress();
                return;
            }
        }
        say("FAILED: no button on " + game().screen);
    }

    private static void clickAt(int fromMiddleX, int fromMiddleY) {
        if (game().screen == null) {
            say("FAILED: no screen to click on");
            return;
        }
        game().screen.mouseClicked(game().screen.width / 2.0 + fromMiddleX, game().screen.height / 2.0 + fromMiddleY, 0);
    }

    private static void close() {
        if (game().screen != null) {
            game().screen.onClose();
        }
    }

    private static void ola() {
        // The anvil
        at(100, () -> look(0.5, -59.3, 2.2));
        at(110, () -> click(game().options.keyUse));
        at(130, () -> Scene.picture("o1-list"));
        at(135, TogetherScene::pressButton);
        at(150, () -> look(0.5, -58.92, 2.5));
        for (int hit = 0; hit < 8; hit++) {
            at(170 + hit * 40, () -> {
                KeyMapping.set(game().options.keyAttack.getKey(), true);
                click(game().options.keyAttack);
            });
            at(184 + hit * 40, () -> KeyMapping.set(game().options.keyAttack.getKey(), false));
        }
        at(500, () -> Scene.picture("o2-finished"));
        at(505, () -> click(game().options.keyUse));
        // A party
        at(560, () -> click(key("key.rhys_atlas.party")));
        at(575, () -> clickAt(150 - 138 + 40, -95 + 40));
        at(600, () -> Scene.picture("o3-invited"));
        at(605, TogetherScene::close);
        at(760, () -> game().player.getInventory().selected = 1);
        at(770, () -> look(0.5, -40, 10));
        at(775, () -> click(game().options.keyUse));
        at(840, () -> Scene.picture("o4-friend-on-the-map"));
        at(845, TogetherScene::close);
        at(1100, () -> game().stop());
    }

    private static void kari() {
        for (int i = 0; i < 6; i++) {
            int number = i;
            at(178 + i * 21, () -> Scene.picture("k1-watching-" + number));
        }
        at(500, () -> {
            say("saw " + swingsSeen + " swings");
            if (swingsSeen < 5) {
                say("FAILED: the other player's hammer didn't move");
            }
        });
        at(640, () -> click(key("key.rhys_atlas.party")));
        at(655, () -> Scene.picture("k2-invitation"));
        at(660, () -> clickAt(-150 + 12 + 21 + 5, -95 + 28 + 12));
        at(690, () -> Scene.picture("k3-party"));
        at(695, TogetherScene::close);
        // The backpack
        at(720, () -> game().player.getInventory().selected = 2);
        at(725, () -> look(3, -40, -10));
        at(730, () -> click(game().options.keyUse));
        at(900, () -> game().stop());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = game().player;
        if (ME.isEmpty() || player == null || game().level == null) {
            return;
        }
        long time = game().level.getDayTime() - 1000;
        if (!started && time >= 0 && time < 1500) {
            started = true;
            if (ME.equals("Ola")) {
                ola();
            } else {
                kari();
            }
            say("started");
        }
        for (AbstractClientPlayer other : game().level.players()) {
            int swing = PlayerLooks.received(other, ResourceLocation.fromNamespaceAndPath("rhys_blacksmithing", "hammering"));
            if (other != player && swing != lastSwing) {
                lastSwing = swing;
                swingsSeen++;
            }
        }
        if (started && !STEPS.isEmpty() && STEPS.firstKey() <= time) {
            Map.Entry<Long, Runnable> step = STEPS.pollFirstEntry();
            step.getValue().run();
        }
    }
}
