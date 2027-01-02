package com.rhyslos.villagers.gametest;

import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.rhylib.wiki.WikiBook;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.client.DialogueScreen;
import com.rhyslos.villagers.client.QuestScreen;
import com.rhyslos.villagers.client.TradeScreen;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.registry.ModItems;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.trade.Coins;
import com.rhyslos.villagers.village.Buildings;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.VillageBuildings;
import com.rhyslos.villagers.village.Ruins;
import com.rhyslos.villagers.village.VillageEvents;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Finds a village in a normal world, follows the road out of it, and talks to people on the way. */
@EventBusSubscriber(modid = Villagers.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static volatile Village village;
    private static volatile VillageMap.Spot spot;
    private static volatile boolean ready;
    private static volatile BlockPos ruin;
    private static int step;
    private static int waited;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        int time = Scene.tick(Villagers.MOD_ID, true);
        if (time < 40) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        waited++;
        if (waited > 4000) {
            Scene.picture("40-stuck");
            throw new IllegalStateException("Got stuck at step " + step + " with " + (village == null ? "no village" : village.population() + " people, " + village.quests.size() + " quests, a church: " + village.hasBuilding(Kind.CHURCH) + " and a tavern: " + village.hasBuilding(Kind.TAVERN) + " at " + village.center()));
        }
        switch (step) {
            case 0 -> {
                Scene.run("gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false", "time set 3000");
                minecraft.options.renderDistance().set(8);
                Scene.server(player -> {
                    VillageMap map = VillageMap.of(player.serverLevel());
                    // One that's fine, with a road.
                    for (int i = 0; spot == null && i < 170; i++) {
                        VillageMap.Spot near = map.nearest(new BlockPos(i % 13 * 700 - 4200, 64, i / 13 * 700 - 4200));
                        if (near != null && !near.isAbandoned() && !near.isAttacked() && !map.neighbours(near).isEmpty()
                                && player.serverLevel().getBiome(near.center().atY(100)).is(Biomes.PLAINS) && hasOpenRoad(map, near)) {
                            spot = near;
                        }
                    }
                    player.setGameMode(GameType.SPECTATOR);
                    view(player, spot.center().offset(0, 0, 45), 40, 180, 40);
                });
                next();
            }
            case 1 -> {
                if (waited % 20 == 0) {
                    Scene.server(player -> {
                        village = Villages.of(player.serverLevel()).at(spot.center(), 120);
                        ready = village != null && village.population() >= 9 && village.hasBuilding(Kind.CHURCH) && !village.quests.isEmpty();
                    });
                }
                if (ready) {
                    Scene.server(player -> {
                        // The buildings have to be a part of the village from the start, and not appear when someone comes.
                        int together = player.serverLevel().structureManager().startsForStructure(spot.chunk(), structure -> true).stream().mapToInt(start -> VillageBuildings.of(start).size()).sum();
                        LogUtils.getLogger().info("rhys_villagers: {} buildings came with the village", together);
                        if (together < 3) {
                            throw new IllegalStateException("Only " + together + " buildings came with the village");
                        }
                        // Every road has to lead to a village that's really there.
                        for (VillageMap.Road road : VillageMap.of(player.serverLevel()).roadsNear(spot.chunk())) {
                            for (VillageMap.Spot end : List.of(road.from(), road.to())) {
                                var villages = player.serverLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
                                boolean there = player.serverLevel().getChunk(end.chunk().x, end.chunk().z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet().stream()
                                        .anyMatch(start -> start.getValue().isValid() && villages.wrapAsHolder(start.getKey()).is(StructureTags.VILLAGE));
                                if (!there) {
                                    throw new IllegalStateException("A road leads to " + end.center() + ", where there's no village");
                                }
                            }
                        }
                    });
                    next();
                }
            }
            case 2 -> picture(200, "40-village", player -> {
                checkDoors(player.serverLevel());
                look(player, Kind.CHURCH);
            });
            case 3 -> picture(60, "41-church", player -> look(player, Kind.TAVERN));
            case 4 -> picture(60, "42-tavern", player -> look(player, Kind.MARKET));
            case 5 -> picture(60, "43-market", player -> look(player, Kind.FORGE));
            case 6 -> picture(60, "44-forge", player -> {
                player.setGameMode(GameType.SURVIVAL);
                Coins.give(player, 140);
                player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.QUEST_BOOK.get()));
                talkTo(player, village.villagers(player.serverLevel()).stream().filter(villager -> villager.job() == Job.BLACKSMITH).findFirst().orElseThrow());
            });
            case 7 -> {
                if (waited == 60) {
                    expect(DialogueScreen.class);
                    Scene.picture("45-dialogue");
                    pick("Show me what you have.");
                }
                if (waited == 80) {
                    expect(TradeScreen.class);
                    Scene.picture("46-trade");
                    minecraft.screen.onClose();
                }
                if (waited == 95) {
                    pick("Let's talk.");
                }
                if (waited == 130) {
                    pick("Heard any rumours?");
                }
                if (waited == 170) {
                    Scene.picture("47-rumour");
                    minecraft.screen.onClose();
                    Scene.server(player -> {
                        // Someone with a quest who's here right now.
                        village.villagers(player.serverLevel()).stream().filter(villager -> village.quests.stream().anyMatch(quest -> villager.getUUID().equals(quest.giver))).findFirst()
                                .ifPresentOrElse(villager -> talkTo(player, villager), () -> LogUtils.getLogger().error("rhys_villagers: nobody with a quest is here"));
                    });
                }
                if (waited == 230) {
                    pick("You look like you could use some help.");
                }
                if (waited == 290) {
                    Scene.picture("48-quest");
                    ((DialogueScreen) minecraft.screen).answer(0);
                }
                if (waited == 310) {
                    minecraft.screen.onClose();
                }
                if (waited == 320) {
                    Scene.server(player -> {
                        for (int i = 0; i < 9; i++) {
                            if (player.getInventory().getItem(i).is(ModItems.QUEST_BOOK.get())) {
                                ModItems.QUEST_BOOK.get().use(player.serverLevel(), player, InteractionHand.MAIN_HAND);
                            }
                        }
                    });
                }
                if (waited == 340) {
                    expect(QuestScreen.class);
                    Scene.picture("49-quest-book");
                    minecraft.setScreen(null);
                    Scene.server(ClientScene::lineUp);
                    next();
                }
            }
            case 8 -> picture(60, "50-jobs", player -> {
                player.setGameMode(GameType.SPECTATOR);
                player.serverLevel().getEntitiesOfClass(RhyVillager.class, player.getBoundingBox().inflate(20), RhyVillager::isNoAi).forEach(RhyVillager::discard);
                onRoad(player, 40, 6, 8);
            });
            case 9 -> picture(300, "51-signpost", player -> onRoad(player, 140, 16, 25));
            case 10 -> picture(400, "52-road", player -> {
                VillageMap.Road road = road(player.serverLevel());
                int middle = road.length() / 2;
                BlockPos pos = new BlockPos(road.x()[middle], 64, road.z()[middle]);
                view(player, pos.offset(0, 0, 40), 30, 180, 35);
            });
            case 11 -> {
                if (waited == 400) {
                    Scene.server(player -> {
                        VillageMap.Road road = road(player.serverLevel());
                        int middle = road.length() / 2;
                        BlockPos pos = player.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(road.x()[middle], 64, road.z()[middle]));
                        VillageEvents.buildHamlet(player.serverLevel(), pos);
                    });
                }
                if (waited == 520) {
                    Scene.picture("53-crossroads");
                    Scene.server(player -> {
                        // Everything that only stands by the roads, in a row.
                        BlockPos corner = player.blockPosition().offset(-24, 60, -30);
                        for (Kind kind : new Kind[]{Kind.STABLE, Kind.WELL, Kind.CAMP, Kind.CART, Kind.LOG_PILE, Kind.SHRINE}) {
                            Buildings.build(player.serverLevel(), kind, corner);
                            corner = corner.offset(kind.width + 2, 0, 0);
                        }
                        player.teleportTo(player.serverLevel(), player.getX(), corner.getY() + 6, corner.getZ() + 22, 180, 15);
                    });
                }
                if (waited == 600) {
                    Scene.picture("55-by-the-road");
                    Scene.server(player -> {
                        // The wagon from the driver's side, with the mule in front.
                        BlockPos corner = player.blockPosition().offset(0, 0, -60);
                        Buildings.build(player.serverLevel(), Kind.CART, corner);
                        player.teleportTo(player.serverLevel(), corner.getX() + 8, corner.getY() + 4, corner.getZ() + 11, 165, 28);
                    });
                }
                if (waited == 720) {
                    Scene.picture("58-wagon");
                    Scene.run("time set 14000");
                    Scene.server(player -> view(player, village.center().offset(0, 0, 30), 25, 180, 40));
                    next();
                }
            }
            case 12 -> {
                if (waited == 1600) {
                    Scene.server(player -> {
                        List<RhyVillager> people = village.villagers(player.serverLevel());
                        LogUtils.getLogger().info("rhys_villagers: {} of {} are asleep", people.stream().filter(RhyVillager::isSleeping).count(), people.stream().filter(villager -> !villager.job().fights()).count());
                        player.serverLevel().setDayTime(3000);
                        village.startRaid(player.serverLevel());
                        look(player, Kind.CHURCH);
                    });
                }
                if (waited == 2100 || waited == 2500 || waited == 3300) {
                    Scene.server(player -> {
                        List<RhyVillager> people = village.villagers(player.serverLevel());
                        BlockPos church = village.placeFor(Kind.CHURCH);
                        LogUtils.getLogger().info("rhys_villagers: under attack {}, {} of {} are in the church", village.isUnderAttack(), people.stream().filter(villager -> !villager.job().fights() && villager.blockPosition().closerThan(church, 9)).count(),
                                people.stream().filter(villager -> !villager.job().fights()).count());
                    });
                }
                if (waited == 2100) {
                    Scene.picture("54-raid");
                }
                if (waited == 3310) {
                    // The whole wiki, with every mod in it. The build prints it in the log.
                    try {
                        WikiBook.write(minecraft.gameDirectory.toPath().resolve("wiki"));
                    } catch (java.io.IOException e) {
                        throw new IllegalStateException("Couldn't write the wiki", e);
                    }
                    next();
                }
            }
            // A village nobody has lived in for a long time, and the same one when people are back.
            case 13 -> {
                if (waited == 1) {
                    Scene.run("time set 3000", "gamerule doMobSpawning false");
                    Scene.server(player -> {
                        player.setGameMode(GameType.SPECTATOR);
                        VillageMap map = VillageMap.of(player.serverLevel());
                        for (int i = 0; ruin == null && i < 400; i++) {
                            VillageMap.Spot near = map.nearest(new BlockPos(i % 20 * 700 - 7000, 64, i / 20 * 700 - 7000));
                            ruin = near != null && near.isAbandoned() ? near.center() : null;
                        }
                        view(player, ruin.offset(0, 0, 38), 20, 180, 30);
                    });
                }
                if (waited == 900) {
                    Scene.picture("59-ruin");
                    Scene.server(player -> {
                        ServerLevel level = player.serverLevel();
                        int broken = 0;
                        int left = 0;
                        for (int x = -6; x <= 6; x++) {
                            for (int z = -6; z <= 6; z++) {
                                var chunk = level.getChunk((ruin.getX() >> 4) + x, (ruin.getZ() >> 4) + z);
                                broken += Ruins.left(chunk);
                                Ruins.mend(level, chunk, 1, Integer.MAX_VALUE);
                                left += Ruins.left(chunk);
                            }
                        }
                        LogUtils.getLogger().info("rhys_villagers: the ruin at {} had {} broken blocks, and {} are left", ruin, broken, left);
                        if (broken < 200 || left > 0) {
                            throw new IllegalStateException("The ruin had " + broken + " broken blocks, and " + left + " are left");
                        }
                    });
                }
                if (waited == 1000) {
                    Scene.picture("59-ruin-mended");
                    minecraft.stop();
                }
            }
            default -> {
            }
        }
    }

    private static void next() {
        step++;
        waited = 0;
    }

    /** Waits a bit, takes the picture and gets ready for the next one. */
    private static void picture(int after, String name, Consumer<ServerPlayer> then) {
        if (waited == after) {
            Scene.picture(name);
            Scene.server(then);
            next();
        }
    }

    private static void expect(Class<?> screen) {
        if (!screen.isInstance(Minecraft.getInstance().screen)) {
            throw new IllegalStateException("Expected " + screen.getSimpleName() + " but it's " + Minecraft.getInstance().screen);
        }
    }

    private static void pick(String reply) {
        expect(DialogueScreen.class);
        DialogueScreen screen = (DialogueScreen) Minecraft.getInstance().screen;
        int index = screen.answers().indexOf(reply);
        if (index < 0) {
            throw new IllegalStateException("Can't answer \"" + reply + "\", only " + screen.answers());
        }
        screen.answer(index);
    }

    private static void view(ServerPlayer player, BlockPos pos, int up, float yaw, float pitch) {
        ServerLevel level = player.serverLevel();
        level.getChunk(pos);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) + up;
        player.teleportTo(level, pos.getX() + 0.5, y, pos.getZ() + 0.5, Set.of(), yaw, pitch);
    }

    private static void look(ServerPlayer player, Kind kind) {
        BoundingBox box = village.building(kind);
        if (box != null) {
            player.teleportTo(player.serverLevel(), box.getCenter().getX() + 8.5, box.minY() + 9, box.maxZ() + 13.5, Set.of(), 150, 26);
        }
    }

    private static void talkTo(ServerPlayer player, RhyVillager villager) {
        BlockPos pos = villager.blockPosition();
        player.teleportTo(player.serverLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5, Set.of(), 180, 10);
        Talk.start(player, villager);
    }

    private static void lineUp(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos middle = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
        for (int x = -7; x <= 7; x++) {
            for (int z = -1; z <= 9; z++) {
                level.setBlockAndUpdate(middle.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        List<Job> jobs = List.of(Job.values());
        for (int i = 0; i <= jobs.size(); i++) {
            RhyVillager villager = village.spawn(level, middle.offset(i % 7 * 2 - 6, 0, i / 7 * 3), false);
            villager.setNoAi(true);
            villager.setJob(jobs.get(i % jobs.size()), 2);
            if (i == jobs.size()) {
                villager.setJob(Job.BLACKSMITH, 3);
                villager.becomeGrandMaster();
            }
            villager.moveTo(middle.getX() + i % 7 * 2 - 5.5, middle.getY(), middle.getZ() + i / 7 * 3 + 0.5, 0, 0);
            villager.setYHeadRot(0);
            villager.setYBodyRot(0);
            villager.setNeedsHelp(i == 3);
        }
        player.teleportTo(level, middle.getX() + 0.5, middle.getY() + 1, middle.getZ() + 8.5, Set.of(), 180, 12);
    }

    private static boolean hasOpenRoad(VillageMap map, VillageMap.Spot spot) {
        return map.roadsNear(spot.chunk()).stream().anyMatch(road -> isGood(map, spot, road));
    }

    private static boolean isGood(VillageMap map, VillageMap.Spot spot, VillageMap.Road road) {
        boolean[] open = map.open(road);
        return (road.from().equals(spot) || road.to().equals(spot)) && open[48] && open[open.length - 49] && open[open.length / 2];
    }

    private static VillageMap.Road road(ServerLevel level) {
        VillageMap map = VillageMap.of(level);
        return map.roadsNear(spot.chunk()).stream().filter(road -> isGood(map, spot, road)).findFirst().orElseThrow();
    }

    /** On the road this many steps out of the village, looking away from it. */
    private static void onRoad(ServerPlayer player, int steps, int up, float pitch) {
        VillageMap.Road road = road(player.serverLevel());
        boolean start = road.from().equals(spot);
        int here = start ? steps : road.length() - 1 - steps;
        int ahead = start ? here + 12 : here - 12;
        float yaw = (float) Math.toDegrees(Math.atan2(-(road.x()[ahead] - road.x()[here]), road.z()[ahead] - road.z()[here]));
        view(player, new BlockPos(road.x()[here], 64, road.z()[here]), up, yaw, pitch);
    }

    /** Nobody can use a door that's high up in the air or down in a hole. */
    private static void checkDoors(net.minecraft.server.level.ServerLevel level) {
        for (Kind kind : Kind.values()) {
            if (village.building(kind) == null || kind.isByWater() || kind == Kind.MARKET || kind == Kind.FIELD) {
                continue;
            }
            var box = village.building(kind);
            int floor = box.minY() + 1;
            int outside = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, box.minX() + kind.width / 2, box.maxZ() + 2) - 1;
            LogUtils.getLogger().info("rhys_villagers: the floor of the {} is at {}, and the ground outside at {}", kind, floor, outside);
            if (Math.abs(floor - outside) > 1) {
                throw new IllegalStateException("Nobody can get in through the door of the " + kind);
            }
        }
    }
}
