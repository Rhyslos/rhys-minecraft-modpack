package com.rhyslos.atlas.client;

import com.rhyslos.atlas.party.PartyMessages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What this player's game knows about the party. */
public final class PartyClient {
    public static final KeyMapping OPEN = new KeyMapping("key.rhys_atlas.party", GLFW.GLFW_KEY_P, "key.categories.multiplayer");
    private static final PartyMessages.Overview NOTHING = new PartyMessages.Overview(List.of(), List.of(), List.of(), false);

    /** Slides from the last place to the next one, since news only comes four times a second. */
    private static final class Moving {
        double x;
        double z;
    }

    private static PartyMessages.Overview overview = NOTHING;
    private static List<PartyMessages.Mate> mates = List.of();
    private static final Map<UUID, Moving> MOVING = new HashMap<>();

    private PartyClient() {
    }

    public static PartyMessages.Overview overview() {
        return overview;
    }

    public static void onOverview(PartyMessages.Overview message) {
        overview = message;
    }

    public static List<PartyMessages.Mate> mates() {
        return mates;
    }

    public static void onMates(PartyMessages.Mates message) {
        mates = message.mates();
        MOVING.keySet().removeIf(id -> mates.stream().noneMatch(mate -> mate.id().equals(id)));
    }

    public static void forgetMates() {
        mates = List.of();
        MOVING.clear();
    }

    public static void leave() {
        overview = NOTHING;
        forgetMates();
    }

    /** Where to draw someone right now. */
    static double[] position(PartyMessages.Mate mate) {
        Moving moving = MOVING.get(mate.id());
        return moving == null ? new double[]{mate.x() + 0.5, mate.z() + 0.5} : new double[]{moving.x, moving.z};
    }

    static void tick() {
        for (PartyMessages.Mate mate : mates) {
            Moving moving = MOVING.computeIfAbsent(mate.id(), id -> {
                Moving start = new Moving();
                start.x = mate.x() + 0.5;
                start.z = mate.z() + 0.5;
                return start;
            });
            boolean far = Math.hypot(mate.x() - moving.x, mate.z() - moving.z) > 60;
            moving.x += (mate.x() + 0.5 - moving.x) * (far ? 1 : 0.25);
            moving.z += (mate.z() + 0.5 - moving.z) * (far ? 1 : 0.25);
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean pressed = false;
        while (OPEN.consumeClick()) {
            pressed = true;
        }
        if (pressed) {
            // Minecraft's own social screen has the same key, and would open on top.
            KeyMapping social = minecraft.options.keySocialInteractions;
            while (social.same(OPEN) && social.consumeClick()) {
                pressed = true;
            }
            if (minecraft.screen == null && minecraft.player != null) {
                minecraft.setScreen(new PartyScreen());
            }
        }
    }

    /** The face from someone's skin, with their hat. */
    static void head(GuiGraphics graphics, UUID id, int x, int y, int size) {
        Minecraft minecraft = Minecraft.getInstance();
        PlayerInfo info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
        PlayerSkin skin = info == null ? DefaultPlayerSkin.get(id) : info.getSkin();
        PlayerFaceRenderer.draw(graphics, skin, x, y, size);
    }
}
