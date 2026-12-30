package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;
import java.util.function.Consumer;

/**
 * Plays a short scene in the real game and takes pictures of it, so changes in how things look can be checked.
 * Only runs in the build on GitHub, and isn't part of the finished mod.
 */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static boolean started;
    private static int time;
    private static float cold;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("rhys.scene")) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!started && minecraft.screen instanceof TitleScreen) {
            started = true;
            minecraft.createWorldOpenFlows().createFreshLevel("scene-" + System.currentTimeMillis(),
                    new LevelSettings("scene", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                    minecraft.screen);
        }
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null || minecraft.screen != null) {
            return;
        }
        time++;
        if (cold != 0) {
            server(player -> player.getData(ModAttachments.BODY_TEMPERATURE).temperature = cold);
        }
        switch (time) {
            case 40 -> {
                run("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "time set 3000", "tp @a 0.5 -60 0.5 0 25", "kill @e[type=!player]",
                        "place feature minecraft:oak 0 -60 7",
                        "setblock -3 -60 4 rhys_survival:resin_torch[lit=true]", "setblock -4 -60 4 rhys_survival:resin_torch",
                        "setblock 3 -60 4 rhys_survival:bedroll[facing=south,part=foot]", "setblock 3 -60 5 rhys_survival:bedroll[facing=south,part=head]",
                        "setblock 4 -60 7 rhys_survival:woodcutting_log", "setblock -2 -60 3 rhys_survival:loose_stone", "setblock -3 -60 2 rhys_survival:loose_flint",
                        "summon item -1 -60 3 {Item:{id:\"minecraft:oak_log\",count:1}}", "summon item 0 -60 3 {Item:{id:\"minecraft:cobblestone\",count:20}}",
                        "summon item 1 -60 3 {Item:{id:\"rhys_survival:crude_planks\",count:4}}", "summon item 1.8 -60 2.6 {Item:{id:\"rhys_survival:unlit_resin_torch\",count:1}}",
                        "summon item 0 -60 2 {Item:{id:\"minecraft:stick\",count:1}}");
            }
            case 100 -> picture("1-camp");
            case 105 -> server(player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLINT_AXE.get()));
                player.gameMode.destroyBlock(new BlockPos(0, -59, 7));
            });
            case 112 -> picture("2-tree-starts-to-fall");
            case 126 -> picture("3-tree-falling");
            case 140 -> run("tp @a 0.5 -54 5.5 0 45", "effect give @a slow_falling 5 0 true");
            case 146 -> picture("4-tree-down");
            case 185 -> {
                run("tp @a 0.5 -60 0.5 0 0", "clear @a", "fill -30 -61 -30 30 -61 40 snow_block", "kill @e[type=item]");
                cold = -32;
            }
            case 300 -> picture("5-shivering");
            case 301 -> cold = -60;
            case 440 -> {
                picture("6-freezing");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 470, 474, 478, 482 -> picture("7-breath-" + time);
            case 490 -> minecraft.stop();
            default -> {
            }
        }
    }

    private static void server(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().forEach(action));
    }

    private static void run(String... commands) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
        });
    }

    private static void picture(String name) {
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
