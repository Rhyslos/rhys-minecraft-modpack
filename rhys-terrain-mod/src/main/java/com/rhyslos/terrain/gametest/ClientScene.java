package com.rhyslos.terrain.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Set;

/** Flies to the best places in a world of our own type and takes pictures. */
@EventBusSubscriber(modid = Terrain.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static final String[] NAMES = {"60-mountains", "61-waterfall", "62-lake", "63-epic", "64-foothills"};
    private static int step = -1;
    private static int waited;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        int time = Scene.tick(Terrain.MOD_ID, Terrain.WORLD, true);
        if (time < 40) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        waited++;
        if (step < 0) {
            Scene.run("gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false", "time set 3000");
            minecraft.options.renderDistance().set(14);
            minecraft.options.hideGui = true;
            Scene.server(player -> player.setGameMode(GameType.SPECTATOR));
            next();
        } else if (step == NAMES.length) {
            minecraft.stop();
        } else if (waited >= 700 || waited > 200 && waited % 20 == 0 && minecraft.levelRenderer.hasRenderedAllSections()) {
            Scene.picture(NAMES[step]);
            next();
        }
    }

    private static void next() {
        step++;
        waited = 0;
        int now = step;
        Scene.server(player -> {
            Plan plan = WorldPlan.current().plan();
            int[] at = switch (now) {
                case 0 -> highest(plan, -1100, -500, 700);
                case 1 -> waterfall(plan);
                case 2 -> lake(plan);
                case 3 -> highest(plan, 0, 0, 9000);
                default -> new int[]{-1100, plan.ground(-1100, 300), 300};
            };
            if (at == null) {
                throw new IllegalStateException("Nothing to take a picture of for " + now);
            }
            LogUtils.getLogger().info("Picture {} of {} {} {}", now, at[0], at[1], at[2]);
            int far = now == 1 ? 46 : now == 2 ? 90 : 150;
            // From the side with the lowest land, so nothing is in the way.
            double best = 1e9;
            double turn = 0;
            for (double t = 0; t < Math.PI * 2; t += Math.PI / 8) {
                double height = 0;
                for (int d = 10; d <= far; d += 10) {
                    height = Math.max(height, plan.ground((int) (at[0] + Math.sin(t) * d), (int) (at[2] + Math.cos(t) * d)) - (now == 1 ? 0 : at[1] * 0.2));
                }
                if (height < best) {
                    best = height;
                    turn = t;
                }
            }
            double x = at[0] + Math.sin(turn) * far;
            double z = at[2] + Math.cos(turn) * far;
            double y = Math.max(plan.ground((int) x, (int) z) + 12, now == 1 ? at[1] + 4 : now == 2 ? at[1] + 45 : at[1] - 20);
            double down = y + 1.6 - (now == 1 ? at[1] - 12 : now == 2 ? at[1] : at[1] - 35);
            player.teleportTo(player.serverLevel(), x, y, z, Set.of(), (float) Math.toDegrees(Math.atan2(-(at[0] - x), at[2] - z)), (float) Math.toDegrees(Math.atan2(down, far)));
        });
    }

    private static int[] highest(Plan plan, int centerX, int centerZ, int around) {
        int[] best = {0, 0, 0};
        int step = Math.max(8, around / 250);
        for (int x = centerX - around; x <= centerX + around; x += step) {
            for (int z = centerZ - around; z <= centerZ + around; z += step) {
                int y = plan.groundQuick(x, z);
                if (y > best[1]) {
                    best = new int[]{x, y, z};
                }
            }
        }
        return best;
    }

    private static int[] waterfall(Plan plan) {
        for (int x = -2000; x < 2000; x += Tile.SIZE) {
            for (int z = -2000; z < 2000; z += Tile.SIZE) {
                int[] found = plan.waterfall(x, z, 18);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static int[] lake(Plan plan) {
        for (int x = -1500; x < 1500; x += 32) {
            for (int z = -1500; z < 1500; z += 32) {
                int water = plan.water(x, z);
                if (water > 66 && plan.water(x + 24, z) == water && plan.water(x - 24, z) == water && plan.water(x, z + 24) == water) {
                    return new int[]{x, water, z};
                }
            }
        }
        return null;
    }
}
