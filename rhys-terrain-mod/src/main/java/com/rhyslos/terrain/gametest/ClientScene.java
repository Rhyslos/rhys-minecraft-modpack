package com.rhyslos.terrain.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.world.MountainBiomes;
import com.rhyslos.terrain.sea.ModSea;
import com.rhyslos.terrain.sea.SeaAnimal;
import com.rhyslos.terrain.sea.Species;
import com.rhyslos.terrain.world.SeaFeature;
import net.minecraft.world.level.block.Blocks;
import com.rhyslos.terrain.wild.ModWild;
import com.rhyslos.terrain.wild.WildAnimal;
import com.rhyslos.terrain.wild.WildSpecies;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.concurrent.ConcurrentHashMap;

/** Flies to the best places in a world of our own type and takes pictures. */
@EventBusSubscriber(modid = Terrain.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static final String[] NAMES = {"60-mountains", "61-waterfall", "62-lake", "63-ledge", "64-village", "65-bridge", "66-epic", "67-forest", "68-birches", "69-dark-forest", "70-yew", "71-coast", "72-hills", "73-river", "74-gorge", "75-crossroads", "76-stop", "77-monument", "78-shipwreck", "79-cliffs", "80-mixed-forest", "81-river-mouth", "82-spruces", "83-plains", "84-lake-shore", "85-mountain-home", "86-maple-forest", "87-lowlands", "88-reef-trench", "89-trench-bottom", "90-way-down", "91-harbour", "92-harbour-deck", "93-harbour-corals", "94-mega-mountain", "95-mega-top",
            "96-riverlands", "97-by-a-stream", "98-open-plains", "99-great-hall", "100-great-hall-floor", "101-collapsed-cave", "102-mega-cavern",
            "103-kelp-forest", "104-seagrass", "105-rocky-reef", "106-coral-garden", "107-the-deep", "108-small-sea-animals", "109-large-sea-animals",
            "110-dwarven-street", "111-dwarven-throne", "112-dwarven-statues", "113-dwarven-city", "114-wild-animals", "115-birds-in-the-air"};
    /** Places that other pictures show well enough. Every one takes half a minute. */
    private static final Set<Integer> SKIPPED = Set.of(1, 5, 8, 11, 12, 13, 18, 19, 21, 22, 23, 24, 25);
    private static final List<int[]> FORESTS = new ArrayList<>();
    private static int step = -1;
    private static int waited;
    /** Finding the next place can take the server a while. */
    private static volatile boolean moving;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        int time = Scene.tick(Terrain.MOD_ID, Terrain.WORLD, true);
        if (time < 40) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (moving) {
            return;
        }
        waited++;
        if (step < 0) {
            watch();
            Scene.run("gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false", "time set 3000");
            minecraft.options.renderDistance().set(10);
            minecraft.options.hideGui = true;
            minecraft.options.cloudStatus().set(CloudStatus.OFF);
            Scene.server(player -> player.setGameMode(GameType.SPECTATOR));
            next();
        } else if (step == NAMES.length) {
            minecraft.stop();
        } else if (waited >= 1700 || waited > (step == 34 ? 1100 : 120) && waited % 20 == 0 && loaded(minecraft) >= 195 && minecraft.levelRenderer.hasRenderedAllSections()) {
            Scene.server(player -> countHoles(player.serverLevel(), player.chunkPosition()));
            LogUtils.getLogger().info("rhys_terrain: {} after {} ticks with {} chunks", NAMES[step], waited, loaded(minecraft));
            Scene.picture(NAMES[step]);
            next();
        }
    }

    private static int loaded(Minecraft minecraft) {
        int count = 0;
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                count += minecraft.level.getChunkSource().hasChunk(minecraft.player.chunkPosition().x + x, minecraft.player.chunkPosition().z + z) ? 1 : 0;
            }
        }
        return count;
    }

    private static void next() {
        do {
            step++;
        } while (SKIPPED.contains(step));
        waited = 0;
        int now = step;
        moving = true;
        // A mega mountain doesn't fit in the usual distance.
        Minecraft.getInstance().options.renderDistance().set(now == 34 ? 16 : 10);
        Scene.server(player -> {
            goTo(player, now);
            moving = false;
        });
    }

    private static void goTo(ServerPlayer player, int now) {
        Plan plan = WorldPlan.current().plan();
        int[] at = switch (now) {
            case 0 -> highest(plan, -1100, -500, 700);
            case 1 -> waterfall(plan);
            case 2 -> lake(plan);
            case 3 -> onRoad(plan, true);
            case 4 -> village(player.serverLevel());
            case 5 -> onRoad(plan, false);
            case 6 -> highest(plan, 0, 0, 7000);
            case 7 -> biome(player.serverLevel(), Biomes.FOREST);
            case 8 -> biome(player.serverLevel(), Biomes.BIRCH_FOREST);
            case 9 -> biome(player.serverLevel(), Biomes.DARK_FOREST);
            case 10 -> yew(player.serverLevel());
            case 11 -> coast(plan);
            case 12 -> hills(plan);
            case 13 -> river(plan, false);
            case 14 -> river(plan, true);
            case 15 -> fork(plan);
            case 16 -> stop(player.serverLevel(), 0);
            case 17 -> underwater(player, StructureTags.ON_OCEAN_EXPLORER_MAPS);
            case 18 -> underwater(player, StructureTags.SHIPWRECK);
            case 19 -> cliffs(plan);
            case 20 -> mixed(player.serverLevel(), plan);
            case 21 -> mouth(plan);
            case 22 -> spruces(player.serverLevel(), plan);
            case 23 -> hills(plan);
            case 24 -> lake(plan);
            case 25 -> shelf(plan);
            case 26 -> biome(player.serverLevel(), MountainBiomes.MAPLE);
            case 27 -> biome(player.serverLevel(), MountainBiomes.LOWLANDS);
            case 28, 29 -> trench(player, plan);
            case 30 -> wayDown(plan);
            case 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55 -> new int[3];
            // Far away, so the world closes while a lot of land is being made. It used to get stuck then.
            default -> new int[]{9000, 150, 9000};
        };
        if (now >= 31 && now <= 33) {
            harbour(player, now);
            return;
        }
        if (now == 54 || now == 55) {
            wild(player, now == 55);
            return;
        }
        if (now >= 50 && now <= 53) {
            city(player, plan, now);
            return;
        }
        if (now >= 43 && now <= 49) {
            sea(player, plan, now);
            return;
        }
        if (now >= 36 && now <= 42) {
            view(player, plan, now);
            return;
        }
        if (now == 34 || now == 35) {
            mega(player, plan, now == 35);
            return;
        }
        if (at == null) {
            LogUtils.getLogger().error("rhys_terrain: nothing to take a picture of for {}", now);
            return;
        }
        LogUtils.getLogger().info("rhys_terrain: picture {} of {} {} {}", now, at[0], at[1], at[2]);
        int far = now == 1 || now == 3 || now == 5 ? 46 : now == 2 || now == 4 || now == 11 || now == 13 || now == 15 ? 75 : now == 19 || now == 21 || now == 22 ? 80 : now >= 16 ? 42 : now == 12 ? 110 : now >= 7 ? now == 10 ? 22 : 40 : 130;
        // These are seen the way a player on foot sees them.
        boolean onFoot = now >= 23 && now <= 25 || now == 27;
        far = now == 17 ? 70 : now == 18 ? 34 : now == 23 ? 20 : now == 24 ? 85 : now == 25 ? 34 : now == 27 ? 30 : now == 28 || now == 30 ? 24 : now == 29 ? 12 : far;
        // From the side with the lowest land, so nothing is in the way.
        double best = 1e9;
        double turn = 0;
        for (double t = 0; t < Math.PI * 2; t += Math.PI / 8) {
            double height = 0;
            for (int d = 10; d <= far; d += 10) {
                height = Math.max(height, plan.ground((int) (at[0] + Math.sin(t) * d), (int) (at[2] + Math.cos(t) * d)) - (now == 1 || now == 3 ? 0 : at[1] * 0.2));
            }
            if (height < best) {
                best = height;
                turn = t;
            }
        }
        double x = at[0] + Math.sin(turn) * far;
        double z = at[2] + Math.cos(turn) * far;
        double y = Math.max(plan.ground((int) x, (int) z) + 12, now == 1 ? at[1] + 4 : now == 3 || now == 5 ? at[1] + 18 : now == 2 || now == 4 || now >= 11 ? at[1] + 40 : now >= 7 ? at[1] + (now == 10 ? 7 : 26) : at[1] - 10);
        if (onFoot) {
            y = Math.max(Shape.SEA + 2, plan.top((int) x, (int) z) + 1.2);
            // Away from where the land is lowest, and straight ahead.
            player.teleportTo(player.serverLevel(), x, y, z, Set.of(), (float) Math.toDegrees(Math.atan2(-(at[0] - x), at[2] - z)), -3);
            return;
        }
        if (now == 28 || now == 29) {
            // From inside it, looking along it and a bit down.
            player.teleportTo(player.serverLevel(), at[0], now == 28 ? -12 : at[1] + 6, at[2], Set.of(), (float) Math.toDegrees(Math.atan2(-(at[3]), at[4])), now == 28 ? 30 : 10);
            return;
        }
        if (now == 17 || now == 18) {
            y = at[1] + (now == 17 ? 24 : 14);
        }
        double down = y + 1.6 - (now == 1 ? at[1] - 12 : now >= 2 && now <= 5 || now >= 7 ? at[1] + (now == 10 ? 5 : 0) : at[1] - 30);
        player.teleportTo(player.serverLevel(), x, y, z, Set.of(), (float) Math.toDegrees(Math.atan2(-(at[0] - x), at[2] - z)), (float) Math.toDegrees(Math.atan2(down, far)));
    }

    /** Goes around in larger and larger squares until something fits. */
    private static int[] nearest(int step, int far, BiPredicate<Integer, Integer> fits) {
        for (int out = 0; out < far; out += step) {
            for (int side = -out; side <= out; side += step) {
                int[][] places = {{side, -out}, {side, out}, {-out, side}, {out, side}};
                for (int[] place : places) {
                    if (fits.test(place[0], place[1])) {
                        return place;
                    }
                }
            }
        }
        return null;
    }

    private static double hall(Plan plan, int x, int y, int z) {
        return plan.hall(plan.finished(x, z), x, y, z);
    }

    /** The Riverlands, the plains, and what's under the ground. */
    private static void view(ServerPlayer player, Plan plan, int now) {
        int[] best = null;
        if (now == 42) {
            int[] middle = nearest(Shape.DEFAULT.megaApart(), 40000, (x, z) -> plan.megaMountain(x, z) != null);
            int[] top = plan.megaMountain(middle[0], middle[1]);
            int[] inside = nearest(6, 420, (x, z) -> hall(plan, top[0] + x, 120, top[1] + z) < -4);
            best = inside == null ? null : new int[]{top[0] + inside[0], top[1] + inside[1]};
        } else {
            best = switch (now) {
                case 36 -> nearest(60, 8000, (x, z) -> plan.riverlands(x, z) > 0.9 && plan.riverlands(x + 110, z + 110) > 0.9 && plan.riverlands(x - 110, z - 110) > 0.9);
                case 37 -> nearest(12, 8000, (x, z) -> plan.riverlands(x, z) > 0.95 && plan.shore(x, z) > 2 && plan.shore(x, z) < 4);
                case 38 -> nearest(60, 8000, (x, z) -> plan.plains(x, z) > 0.95 && plan.plains(x + 150, z) > 0.95 && plan.plains(x - 150, z) > 0.95 && plan.plains(x, z + 150) > 0.95);
                case 39, 40 -> nearest(12, 8000, (x, z) -> hall(plan, x, -100, z) < -7);
                default -> nearest(8, 8000, (x, z) -> plan.collapsed(x, z) > 14 && plan.thick(x, z) < 0.3);
            };
        }
        if (best == null) {
            LogUtils.getLogger().error("rhys_terrain: nothing to take a picture of for {}", now);
            return;
        }
        int x = best[0];
        int z = best[1];
        int ground = plan.top(x, z);
        LogUtils.getLogger().info("rhys_terrain: {} is at {} {} {}", NAMES[now], x, ground, z);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION));
        ServerLevel level = player.serverLevel();
        if (now >= 39 && now != 41) {
            // Where there's the longest view, along the hall.
            double[] turn = {0, 0};
            int y = now == 42 ? 120 : -100;
            while (now == 40 && hall(plan, x, y - 1, z) < 0) {
                y--;
            }
            for (int t = 0; t < 16; t++) {
                int far = 0;
                while (far < 120 && hall(plan, (int) (x + Math.cos(t * Math.PI / 8) * far), y + 3, (int) (z + Math.sin(t * Math.PI / 8) * far)) < 0) {
                    far += 3;
                }
                turn = far > turn[1] ? new double[]{t * Math.PI / 8, far} : turn;
            }
            player.teleportTo(level, x + 0.5, y + 1.5, z + 0.5, Set.of(), (float) Math.toDegrees(turn[0]) - 90, now == 40 ? 2 : 14);
        } else if (now == 36) {
            player.teleportTo(level, x - 75, ground + 48, z - 75, Set.of(), -45, 30);
        } else if (now == 41) {
            player.teleportTo(level, x - 22, ground + 30, z - 22, Set.of(), -45, 42);
        } else {
            player.teleportTo(level, x + 0.5, ground + (now == 37 ? 1.5 : 6), z + 0.5, Set.of(), now == 37 ? 40 : 90, now == 37 ? 4 : 5);
        }
    }

    /** All the wild animals in a row, and then the birds with their wings out. */
    private static void wild(ServerPlayer player, boolean birds) {
        ServerLevel level = player.serverLevel();
        BlockPos middle = new BlockPos(0, birds ? 262 : 240, 0);
        int i = 0;
        for (int n = 0; n <= WildSpecies.values().length; n++) {
            boolean fawn = n == WildSpecies.values().length;
            WildSpecies species = WildSpecies.values()[fawn ? 1 : n];
            if (birds && (!species.isBird() || fawn)) {
                continue;
            }
            WildAnimal animal = ModWild.type(species).create(level);
            double side = i % 5 * 2.2 - 4.4;
            BlockPos spot = BlockPos.containing(side, middle.getY() + (birds ? 0 : 2 - i / 5), -5 - (2 - i / 5) * 2.5);
            if (!birds) {
                for (BlockPos floor : BlockPos.betweenClosed(spot.offset(-1, -1, -1), spot.offset(1, -1, 1))) {
                    level.setBlockAndUpdate(floor, Blocks.GRASS_BLOCK.defaultBlockState());
                }
            }
            animal.setNoAi(true);
            animal.setNoGravity(true);
            animal.moveTo(side + 0.5, spot.getY(), spot.getZ() + 0.5, 35, 0);
            animal.yBodyRot = 35;
            animal.yHeadRot = 35;
            animal.setOnGround(!birds);
            if (fawn) {
                animal.setAge(-24000);
            }
            level.addFreshEntity(animal);
            i++;
        }
        player.teleportTo(level, 0.5, middle.getY() + (birds ? 0.4 : 1.6), 0.5, Set.of(), 180, birds ? 0 : 8);
    }

    /** The nearest dwarven city: down the street, the throne, the statues, and from up under the roof. */
    private static void city(ServerPlayer player, Plan plan, int now) {
        int[] middle = plan.nearestCity(0, 0, 12);
        Plan.Dwarven hall = middle == null ? null : plan.dwarves(middle[0], middle[2]).stream().filter(Plan.Dwarven::city).findFirst().orElse(null);
        if (hall == null) {
            LogUtils.getLogger().error("rhys_terrain: nothing to take a picture of for {}", now);
            return;
        }
        LogUtils.getLogger().info("rhys_terrain: dwarven city at {} {} {}, {} by {}", hall.x(), hall.floor(), hall.z(), hall.longest() * 2, hall.wide() * 2);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION));
        int half = (int) (hall.longest() * 0.8);
        int along = now == 50 ? -half + 24 : now == 51 ? half - 30 : now == 52 ? -half + 26 : -half + 34;
        int across = now == 53 ? 12 : now == 50 ? 1 : 0;
        int up = now == 53 ? 20 : now == 50 ? 2 : 5;
        float turn = (hall.alongX() ? -90 : 0) + (now == 52 ? 180 : now == 53 ? (hall.alongX() ? -12 : 12) : 0);
        player.teleportTo(player.serverLevel(), hall.x() + (hall.alongX() ? along : across) + 0.5, hall.floor() + up, hall.z() + (hall.alongX() ? across : along) + 0.5, Set.of(), turn, now == 53 ? 24 : 2);
    }

    private static final List<ResourceKey<Biome>> SEAS = List.of(SeaFeature.KELP, SeaFeature.SEAGRASS, SeaFeature.ROCKS, SeaFeature.CORAL, SeaFeature.DEEP, SeaFeature.CORAL, SeaFeature.CORAL);

    /** Every kind of sea floor, and then all the animals in a row. */
    private static void sea(ServerPlayer player, Plan plan, int now) {
        ServerLevel level = player.serverLevel();
        var source = level.getChunkSource();
        int[] best = nearest(48, 9000, (x, z) -> plan.inland(x, z) < -0.05 && plan.groundQuick(x, z) < 50
                && source.getGenerator().getBiomeSource().getNoiseBiome(x >> 2, 12, z >> 2, source.randomState().sampler()).is(SEAS.get(now - 43))
                && source.getGenerator().getBiomeSource().getNoiseBiome(x + 24 >> 2, 12, z + 24 >> 2, source.randomState().sampler()).is(SEAS.get(now - 43)));
        if (best == null) {
            LogUtils.getLogger().error("rhys_terrain: nothing to take a picture of for {}", now);
            return;
        }
        int x = best[0];
        int z = best[1];
        int floor = plan.top(x, z);
        LogUtils.getLogger().info("rhys_terrain: {} is at {} {} {}", NAMES[now], x, floor, z);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION));
        player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, MobEffectInstance.INFINITE_DURATION));
        if (now < 48) {
            player.teleportTo(level, x + 0.5, floor + 6, z + 0.5, Set.of(), -45, 14);
            return;
        }
        // In the air above the sea, where they're easy to see.
        int i = 0;
        for (Species species : Species.values()) {
            boolean large = species.wide > 1;
            if (large != (now == 49)) {
                continue;
            }
            SeaAnimal animal = ModSea.type(species).create(level);
            double side = large ? i % 3 * 4.2 - 4.2 : i % 5 * 1.5 - 3;
            double up = large ? i / 3 * 2.8 : i / 5 * 1.25;
            BlockPos spot = BlockPos.containing(x + side, 180 + up, z - (large ? 9 : 5));
            level.setBlockAndUpdate(spot, Blocks.WATER.defaultBlockState());
            animal.setNoAi(true);
            animal.setNoGravity(true);
            animal.moveTo(x + side + 0.5, 180 + up, z - (large ? 9 : 5) + 0.5, 60, 0);
            animal.yBodyRot = 60;
            level.addFreshEntity(animal);
            i++;
        }
        player.teleportTo(level, x + 0.5, 180 + (now == 49 ? 1.5 : 0.2), z + 0.5, Set.of(), 180, 4);
    }

    private static int[] harbour;

    /** The nearest harbour by the sea: from out on the water, from the quay, and from below. */
    private static void harbour(ServerPlayer player, int now) {
        Plan plan = WorldPlan.current().plan();
        if (Landscape.roads() == null) {
            return;
        }
        double nearest = 1e9;
        for (int i = -10; i < 10 && now == 31; i++) {
            for (int j = -10; j < 10; j++) {
                int[] middle = plan.village(i, j);
                int[] found = plan.allowsVillage(middle[0], middle[1]) ? Landscape.roads().harbour(middle[0], middle[1]) : null;
                if (found != null && plan.inland(found[0] + found[2] * 40, found[1] + found[3] * 40) < 0 && Math.hypot(middle[0], middle[1]) < nearest) {
                    nearest = Math.hypot(middle[0], middle[1]);
                    harbour = found;
                }
            }
        }
        if (harbour == null) {
            LogUtils.getLogger().error("rhys_terrain: no harbour");
            return;
        }
        LogUtils.getLogger().info("rhys_terrain: harbour at {} {}, out is {} {}", harbour[0], harbour[1], harbour[2], harbour[3]);
        // This many blocks along the shore and out from it, the place it looks at, and how high up.
        double[] view = now == 31 ? new double[]{-58, 62, 0, -4, 112} : now == 32 ? new double[]{30, 8, -10, -6, 71} : new double[]{19, 36, -2, 14, 58};
        double x = harbour[0] + harbour[2] * view[1] - harbour[3] * view[0];
        double z = harbour[1] + harbour[3] * view[1] + harbour[2] * view[0];
        double toX = harbour[0] + harbour[2] * view[3] - harbour[3] * view[2];
        double toZ = harbour[1] + harbour[3] * view[3] + harbour[2] * view[2];
        player.teleportTo(player.serverLevel(), x, view[4], z, Set.of(), (float) Math.toDegrees(Math.atan2(-(toX - x), toZ - z)), now == 31 ? 30 : now == 32 ? 12 : 12);
    }

    /** The nearest mega mountain, from as far away as there's time for, and from the top. */
    private static void mega(ServerPlayer player, Plan plan, boolean top) {
        int[] best = null;
        int apart = Shape.DEFAULT.megaApart();
        for (int i = -1; i < 1; i++) {
            for (int j = -1; j < 1; j++) {
                int[] middle = plan.megaMountain(i * apart + apart / 2, j * apart + apart / 2);
                best = middle != null && (best == null || Math.hypot(middle[0], middle[1]) < Math.hypot(best[0], best[1])) ? middle : best;
            }
        }
        if (best == null) {
            return;
        }
        int[] peak = highest(plan, best[0], best[1], 300);
        LogUtils.getLogger().info("rhys_terrain: mega mountain at {} {}, the top is {} {} {}", best[0], best[1], peak[0], peak[1], peak[2]);
        if (top) {
            player.teleportTo(player.serverLevel(), peak[0] + 0.5, peak[1] + 6, peak[2] + 0.5, Set.of(), 30, 22);
        } else {
            player.teleportTo(player.serverLevel(), peak[0] - 130, peak[1] + 5, peak[2] + 110, Set.of(), (float) Math.toDegrees(Math.atan2(-130, -110)), 24);
        }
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

    /** Where a road crosses the steepest mountainside nearby, or the middle of its longest bridge. */
    private static int[] onRoad(Plan plan, boolean steep) {
        int[] best = null;
        double most = 0;
        if (Landscape.roads() == null) {
            return null;
        }
        Set<Landscape.Way> ways = new HashSet<>();
        for (int x = -2500; x <= 2500; x += 500) {
            for (int z = -2500; z <= 2500; z += 500) {
                ways.addAll(Landscape.roads().near(x, z, x + 100, z + 100));
            }
        }
        for (Landscape.Way way : ways) {
            int wet = 0;
            for (int i = 60; i < way.x().length - 60; i++) {
                int x = way.x()[i];
                int z = way.z()[i];
                wet = plan.water(x, z) != Tile.DRY ? wet + 1 : 0;
                double much = steep ? Math.max(Math.abs(plan.ground(x + 8, z) - plan.ground(x - 8, z)), Math.abs(plan.ground(x, z + 8) - plan.ground(x, z - 8))) : wet;
                if (much > most) {
                    most = much;
                    best = new int[]{x, (int) way.y()[i], z};
                }
            }
        }
        return best;
    }

    private static int[] village(ServerLevel level) {
        if (Landscape.roads() == null) {
            return null;
        }
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        // A road always goes from the middle of one village to another.
        int real = 0;
        int all = 0;
        int[] best = null;
        Set<Landscape.Way> ways = new HashSet<>();
        for (int x = -4000; x <= 4000; x += 500) {
            for (int z = -4000; z <= 4000; z += 500) {
                ways.addAll(Landscape.roads().near(x, z, x + 100, z + 100));
            }
        }
        for (Landscape.Way way : ways) {
            for (int i : new int[]{0, way.x().length - 1}) {
                boolean there = level.getChunk(way.x()[i] >> 4, way.z()[i] >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet().stream()
                        .anyMatch(start -> start.getValue().isValid() && structures.wrapAsHolder(start.getKey()).is(StructureTags.VILLAGE));
                all++;
                real += there ? 1 : 0;
                if (!there) {
                    LogUtils.getLogger().info("rhys_terrain: no village at {} {} {} in {}", way.x()[i], way.y()[i], way.z()[i], level.getChunkSource().getGenerator().getBiomeSource()
                            .getNoiseBiome(way.x()[i] >> 2, (int) way.y()[i] >> 2, way.z()[i] >> 2, level.getChunkSource().randomState().sampler()).unwrapKey().orElse(null));
                }
                if (there && (best == null || way.y()[i] > best[1])) {
                    best = new int[]{way.x()[i], (int) way.y()[i], way.z()[i]};
                }
            }
        }
        LogUtils.getLogger().info("rhys_terrain: {} of {} road ends are in a real village", real, all);
        if (real < all) {
            throw new IllegalStateException(all - real + " of " + all + " road ends are where there's no village");
        }
        return best;
    }

    private static int[] biome(ServerLevel level, ResourceKey<Biome> wanted) {
        var found = level.findClosestBiome3d(biome -> biome.is(wanted), new BlockPos(0, 80, 0), 5000, 64, 64);
        if (found == null) {
            return null;
        }
        // A bit further in than the very edge.
        BlockPos pos = found.getFirst();
        int x = pos.getX() + Integer.signum(pos.getX()) * 50;
        int z = pos.getZ() + Integer.signum(pos.getZ()) * 50;
        int[] at = {x, WorldPlan.current().plan().top(x, z), z};
        FORESTS.add(at);
        return at;
    }

    /** Looks for one that grew by itself, in the land made for the other pictures. */
    private static int[] yew(ServerLevel level) {
        BlockPos first = null;
        int count = 0;
        for (int[] middle : FORESTS) {
            for (int x = -9; x <= 9; x++) {
                for (int z = -9; z <= 9; z++) {
                    var chunk = level.getChunk((middle[0] >> 4) + x, (middle[2] >> 4) + z);
                    for (int i = 0; i < chunk.getSectionsCount(); i++) {
                        var section = chunk.getSection(i);
                        if (!section.maybeHas(ClientScene::isYew)) {
                            continue;
                        }
                        for (int block = 0; block < 4096; block++) {
                            if (isYew(section.getBlockState(block & 15, block >> 8, block >> 4 & 15))) {
                                count++;
                                BlockPos pos = new BlockPos(chunk.getPos().getBlockX(block & 15), SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i), block >> 8), chunk.getPos().getBlockZ(block >> 4 & 15));
                                first = first == null ? pos : first;
                            }
                        }
                    }
                }
            }
        }
        LogUtils.getLogger().info("rhys_terrain: {} yew logs in the forests, the first at {}", count, first);
        return first == null ? null : new int[]{first.getX(), first.getY(), first.getZ()};
    }

    private static boolean isYew(BlockState state) {
        return state.is(ModBlocks.YEW_LOG);
    }

    /** Land all around, and no mountains. */
    private static int[] hills(Plan plan) {
        for (int x = 0; x < 4000; x += 50) {
            for (int z = -1000; z < 1000; z += 50) {
                if (plan.inland(x, z) > 0.35 && plan.above(x, z) < 5 && plan.above(x + 150, z) < 5 && plan.above(x - 150, z) < 5) {
                    return new int[]{x, plan.ground(x, z), z};
                }
            }
        }
        return null;
    }

    private static int[] cliffs(Plan plan) {
        for (int x = -4000; x < 4000; x += 6) {
            for (int z = -2000; z < 2000; z += 90) {
                if (plan.inland(x, z) < 0 && plan.inland(x + 6, z) >= 0 && plan.ground(x + 18, z) > 82 && plan.ground(x + 18, z + 40) > 78) {
                    return new int[]{x, 72, z};
                }
            }
        }
        return null;
    }

    private static int[] mouth(Plan plan) {
        for (int x = -3000; x < 3000; x += 8) {
            for (int z = -3000; z < 3000; z += 8) {
                if (plan.water(x, z) == Shape.SEA && plan.inland(x, z) < 0.01 && plan.water(x + 8, z) == Shape.SEA) {
                    return new int[]{x, Shape.SEA, z};
                }
            }
        }
        return null;
    }

    /** The nearest one, seen from the water beside it. */
    private static int[] underwater(ServerPlayer player, TagKey<Structure> wanted) {
        ServerLevel level = player.serverLevel();
        BlockPos found = level.findNearestMapStructure(wanted, BlockPos.ZERO, 60, false);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 20 * 600, 0, false, false));
        if (found == null) {
            return null;
        }
        for (var start : level.getChunk(found.getX() >> 4, found.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
            if (start.isValid()) {
                LogUtils.getLogger().info("rhys_terrain: under water at {}, box {}, sea floor {}", found, start.getBoundingBox(), WorldPlan.current().plan().groundQuick(found.getX(), found.getZ()));
            }
        }
        return new int[]{found.getX(), WorldPlan.current().plan().groundQuick(found.getX(), found.getZ()), found.getZ()};
    }

    private static final Map<String, Integer> BUSY = new ConcurrentHashMap<>();
    private static final Map<String, Integer> SERVER = new ConcurrentHashMap<>();
    private static int samples;
    private static int serverSamples;

    /** Looks at what the threads that make the land are doing, fifty times a second, so it's clear what takes time. */
    private static void watch() {
        Thread watcher = new Thread(() -> {
            while (true) {
                for (Map.Entry<Thread, StackTraceElement[]> thread : Thread.getAllStackTraces().entrySet()) {
                    String name = thread.getKey().getName();
                    StackTraceElement[] stack = thread.getValue();
                    boolean server = name.startsWith("Server thread");
                    if (stack.length == 0 || thread.getKey().getState() != Thread.State.RUNNABLE || !server && !name.startsWith("Worker-Main")) {
                        continue;
                    }
                    // Finding the places for the pictures isn't a part of the game.
                    if (server && Arrays.stream(stack).anyMatch(line -> line.getClassName().contains("ClientScene"))) {
                        continue;
                    }
                    if (server) {
                        serverSamples++;
                    } else {
                        samples++;
                    }
                    Set<String> seen = new HashSet<>();
                    for (StackTraceElement line : stack) {
                        String type = line.getClassName();
                        if (!type.contains("$$") && !line.getMethodName().startsWith("lambda") && (type.startsWith("com.rhyslos") || type.startsWith("net.minecraft.world.level") || type.startsWith("net.minecraft.server.level"))) {
                            seen.add(type.substring(type.lastIndexOf('.') + 1) + "." + line.getMethodName());
                        }
                    }
                    seen.forEach(what -> (server ? SERVER : BUSY).merge(what, 1, Integer::sum));
                }
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "Terrain watcher");
        watcher.setDaemon(true);
        watcher.start();
    }

    private static void logBusy() {
        LogUtils.getLogger().info("rhys_terrain: land threads, {} looks: {}", samples, most(BUSY, samples, 90));
        LogUtils.getLogger().info("rhys_terrain: server thread, {} looks: {}", serverSamples, most(SERVER, serverSamples, 50));
    }

    private static List<String> most(Map<String, Integer> busy, int all, int count) {
        return busy.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(count).map(entry -> entry.getKey() + " " + Math.round(entry.getValue() * 1000.0 / Math.max(1, all)) / 10.0).toList();
    }

    private static int whole;
    private static int holes;
    private static int flooded;
    private static final Set<ChunkPos> COUNTED = new HashSet<>();

    /** Looks at the finished land, with both kinds of caves in it: how much of the gentle ground is open, and how much of that is full of water. */
    private static void countHoles(ServerLevel level, ChunkPos middle) {
        Plan plan = WorldPlan.current().plan();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                var chunk = level.getChunkSource().getChunkNow(middle.x + dx, middle.z + dz);
                if (chunk == null || !COUNTED.add(chunk.getPos())) {
                    continue;
                }
                for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++) {
                    for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++) {
                        int top = plan.top(x, z);
                        if (plan.inland(x, z) < 0.01 || plan.water(x, z) != Tile.DRY || plan.shore(x, z) < 3 || plan.road(x, z) < 8 || plan.isVillage(x, z) || plan.entranceAt(x, z) < 30 || top - plan.lowest(x, z) > 12) {
                            continue;
                        }
                        whole++;
                        BlockState there = level.getBlockState(pos.set(x, top - 1, z));
                        if (there.isAir() || !there.getFluidState().isEmpty()) {
                            holes++;
                            flooded += there.getFluidState().isEmpty() ? 0 : 1;
                        }
                    }
                }
            }
        }
        logBusy();
        LogUtils.getLogger().info("rhys_terrain: {} holes in {} blocks of gentle ground, and {} of them are flooded", holes, whole, flooded);
    }

    /** The deepest part of a trench, and which way it goes from there. */
    private static int[] trench(ServerPlayer player, Plan plan) {
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 20 * 600, 0, false, false));
        int[] at = nearest(400, 20000, (x, z) -> plan.reefIn(x, z) != null);
        if (at == null) {
            return null;
        }
        int[] middle = plan.reefIn(at[0], at[1]);
        int alongX = 0;
        int alongZ = 0;
        double most = -1;
        for (double turn = 0; turn < 6.2; turn += 0.2) {
            double sum = 0;
            for (int d = 15; d < 90; d += 15) {
                sum += plan.trench(middle[0] + (int) (Math.sin(turn) * d), middle[1] + (int) (Math.cos(turn) * d));
            }
            if (sum > most) {
                most = sum;
                alongX = (int) (Math.sin(turn) * 50);
                alongZ = (int) (Math.cos(turn) * 50);
            }
        }
        return new int[]{middle[0], plan.groundQuick(middle[0], middle[1]), middle[1], alongX, alongZ};
    }

    /** An entrance to the caves. */
    private static int[] wayDown(Plan plan) {
        for (int x = -3000; x < 3000; x += 4) {
            for (int z = -3000; z < 3000; z += 4) {
                if (plan.entranceAt(x, z) < 3 && (plan.lowlands(x, z) > 0.8 || plan.thick(x, z) < 0.05 && plan.thick(x + 25, z) < 0.05 && plan.thick(x - 25, z) < 0.05)) {
                    return new int[]{x, plan.ground(x, z), z};
                }
            }
        }
        return null;
    }

    /** Level ground with a mountain right behind it. */
    private static int[] shelf(Plan plan) {
        for (int x = -3000; x < 3000; x += 24) {
            for (int z = -3000; z < 3000; z += 24) {
                int y = plan.groundQuick(x, z);
                if (plan.aboveQuick(x, z) < 38 || Math.max(plan.groundQuick(x + 90, z), plan.groundQuick(x, z + 90)) < y + 35) {
                    continue;
                }
                boolean level = true;
                for (int i = 0; i < 9 && level; i++) {
                    level = Math.abs(plan.groundQuick(x + i % 3 * 18 - 18, z + i / 3 * 18 - 18) - y) < 5;
                }
                if (level) {
                    return new int[]{x, y, z};
                }
            }
        }
        return null;
    }

    /** Halfway up, where all the kinds of trees are. */
    private static int[] mixed(ServerLevel level, Plan plan) {
        for (int x = -3000; x < 3000; x += 64) {
            for (int z = -3000; z < 3000; z += 64) {
                int y = plan.ground(x, z);
                if (plan.above(x, z) > 12 && plan.above(x, z) < 24 && plan.aboveQuick(x + 70, z) > 35 && plan.inland(x, z) > 0.15
                        && level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(x >> 2, y >> 2, z >> 2, level.getChunkSource().randomState().sampler()).is(MountainBiomes.MIXED)) {
                    return new int[]{x, y, z};
                }
            }
        }
        return null;
    }

    /** High up, where the forest is still growing. */
    private static int[] spruces(ServerLevel level, Plan plan) {
        for (int x = -3000; x < 3000; x += 64) {
            for (int z = -3000; z < 3000; z += 64) {
                int y = plan.ground(x, z);
                if (plan.above(x, z) > 30 && plan.above(x, z) < 60 && level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(x >> 2, y >> 2, z >> 2, level.getChunkSource().randomState().sampler()).is(Biomes.TAIGA)) {
                    return new int[]{x, y, z};
                }
            }
        }
        return null;
    }

    private static int[] coast(Plan plan) {
        for (int x = 0; x < 6000; x += 4) {
            if (plan.inland(x, 300) < 0 != plan.inland(x + 4, 300) < 0) {
                return new int[]{x, Shape.SEA, 300};
            }
        }
        return null;
    }

    /** In the lowlands, or where it runs between mountains. */
    private static int[] river(Plan plan, boolean deep) {
        for (int x = -2000; x < 2500; x += 24) {
            for (int z = -2000; z < 2500; z += 24) {
                if (plan.water(x, z) != Shape.SEA || plan.inland(x, z) < 0.15) {
                    continue;
                }
                int high = Math.min(Math.max(plan.groundQuick(x + 130, z), plan.groundQuick(x, z + 130)), Math.max(plan.groundQuick(x - 130, z), plan.groundQuick(x, z - 130)));
                if (deep ? high > 125 : high < 80) {
                    return new int[]{x, Shape.SEA, z};
                }
            }
        }
        return null;
    }

    private static final List<int[]> STOPS = new ArrayList<>();

    /** Buildings beside the road. The villagers mod isn't always there, so it's asked in a roundabout way. */
    private static int[] stop(ServerLevel level, int which) {
        if (STOPS.isEmpty() && Landscape.roads() != null) {
            try {
                Class<?> maps = Class.forName("com.rhyslos.villagers.roads.VillageMap");
                Object map = maps.getMethod("of", ServerLevel.class).invoke(null, level);
                Set<Object> kinds = new HashSet<>();
                Set<Object> all = new HashSet<>();
                for (int x = -4000; x <= 4000; x += 250) {
                    for (int z = -4000; z <= 4000; z += 250) {
                        for (Object inn : (List<?>) maps.getMethod("innsNear", BlockPos.class, int.class).invoke(map, new BlockPos(x, 64, z), 400)) {
                            BlockPos middle = (BlockPos) inn.getClass().getMethod("middle").invoke(inn);
                            Object kind = inn.getClass().getMethod("stop").invoke(inn);
                            if (all.add(middle) && kinds.add(kind)) {
                                LogUtils.getLogger().info("rhys_terrain: a {} at {}", kind, middle);
                                STOPS.add(new int[]{middle.getX(), WorldPlan.current().plan().top(middle.getX(), middle.getZ()), middle.getZ()});
                            }
                        }
                    }
                }
                LogUtils.getLogger().info("rhys_terrain: {} stops of {} kinds", all.size(), kinds.size());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return which < STOPS.size() ? STOPS.get(which) : null;
    }

    /** Where one road leaves another. */
    private static int[] fork(Plan plan) {
        if (Landscape.roads() == null) {
            return null;
        }
        Set<Landscape.Way> ways = new HashSet<>();
        for (int x = -2500; x <= 2500; x += 500) {
            for (int z = -2500; z <= 2500; z += 500) {
                ways.addAll(Landscape.roads().near(x, z, x + 100, z + 100));
            }
        }
        for (Landscape.Way way : ways) {
            for (Landscape.Way other : ways) {
                Set<Long> there = new HashSet<>();
                for (int i = 0; i < other.x().length; i++) {
                    there.add(BlockPos.asLong(other.x()[i], 0, other.z()[i]));
                }
                for (int i = 111; i < way.x().length - 110 && other != way; i++) {
                    if (there.contains(BlockPos.asLong(way.x()[i], 0, way.z()[i])) != there.contains(BlockPos.asLong(way.x()[i - 1], 0, way.z()[i - 1]))) {
                        LogUtils.getLogger().info("rhys_terrain: a crossroads at {} {}", way.x()[i], way.z()[i]);
                        return new int[]{way.x()[i], (int) way.y()[i], way.z()[i]};
                    }
                }
            }
        }
        return null;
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
        for (int x = -4000; x < 4000; x += 50) {
            for (int z = -4000; z < 4000; z += 50) {
                if (plan.lake(x, z) > -45) {
                    continue;
                }
                int water = plan.water(x, z);
                if (water == Shape.SEA && plan.lake(x, z) < -45 && plan.water(x + 30, z) == water && plan.water(x - 30, z) == water && plan.water(x, z + 30) == water) {
                    return new int[]{x, water, z};
                }
            }
        }
        return null;
    }
}
