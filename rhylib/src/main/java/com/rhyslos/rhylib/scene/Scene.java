package com.rhyslos.rhylib.scene;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.io.File;
import java.util.function.Consumer;

/** Helps the build play a short scene in the real game and take pictures of it. Isn't part of any finished mod. */
public final class Scene {
    private static boolean started;
    private static int time;

    private Scene() {
    }

    /** Makes a flat world the first time. Returns how many ticks have passed in it, or -1 before that. */
    public static int tick(String modId) {
        return tick(modId, false);
    }

    /** @param natural a normal world with villages instead of a flat one */
    public static int tick(String modId, boolean natural) {
        return tick(modId, natural ? WorldPresets.NORMAL : WorldPresets.FLAT, natural);
    }

    /** @param preset the world type, for mods that have their own */
    public static int tick(String modId, ResourceKey<WorldPreset> preset, boolean natural) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!modId.equals(System.getProperty("rhys.scene"))) {
            return -1;
        }
        if (!started && minecraft.screen instanceof TitleScreen) {
            started = true;
            minecraft.createWorldOpenFlows().createFreshLevel("scene-" + System.currentTimeMillis(),
                    new LevelSettings("scene", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, natural, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(preset).value().createWorldDimensions(),
                    minecraft.screen);
        }
        return minecraft.player == null || minecraft.getSingleplayerServer() == null ? -1 : ++time;
    }

    public static int time() {
        return time;
    }

    public static void server(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            try {
                server.getPlayerList().getPlayers().forEach(action);
            } catch (RuntimeException e) {
                // The server only writes it in the log and goes on, and then nobody would notice.
                LogUtils.getLogger().error("The scene failed", e);
                Runtime.getRuntime().halt(1);
            }
        });
    }

    public static void run(String... commands) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
        });
    }

    /** A sunny field without any mobs or messages. */
    public static void prepare() {
        run("gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "time set 3000",
                "tp @a 0.5 -60 0.5 0 25", "kill @e[type=!player]");
    }

    public static void picture(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        try (var image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            File folder = new File(minecraft.gameDirectory, "pictures");
            folder.mkdirs();
            image.writeToFile(new File(folder, name + ".png"));
        } catch (Exception e) {
            throw new IllegalStateException("Couldn't take a picture", e);
        }
    }
}
