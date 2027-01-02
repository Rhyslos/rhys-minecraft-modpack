package com.rhyslos.villagers.village;

import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.MobSpawnType;
import com.rhyslos.rhylib.shared.Places;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.Quests;
import com.rhyslos.villagers.registry.ModEntities;
import com.rhyslos.villagers.roads.Names;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.village.Buildings.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Turns normal villages into ours when someone comes near, and keeps them going. */
public final class VillageEvents {
    /** Normal villagers waiting to be replaced. That can't happen while the game is still adding them. */
    private static final ConcurrentLinkedQueue<Villager> WAITING = new ConcurrentLinkedQueue<>();

    private VillageEvents() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity().getType() == EntityType.VILLAGER && event.getEntity() instanceof Villager villager) {
            WAITING.add(villager);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WAITING.clear();
        LOADED.clear();
        VillageMap.clear();
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        for (Villager villager = WAITING.poll(); villager != null; villager = WAITING.poll()) {
            if (villager.isAlive() && villager.level() instanceof ServerLevel home) {
                replace(home, villager);
            }
        }
        if (level.getGameTime() % 100 == 0) {
            for (Village village : List.copyOf(Villages.of(level).all())) {
                village.checkReturn(level);
                if (level.isPositionEntityTicking(village.center())) {
                    if (village.isAbandoned()) {
                        village.tickRuin(level);
                    } else {
                        village.tick(level);
                    }
                }
            }
        }
        changeLoaded(level);
        if (level.getGameTime() % 100 == 50) {
            level.players().forEach(player -> findCrossroads(level, player));
        }
    }

    /** Land that has just been loaded, and hasn't been shown to anyone yet. Changing it right then isn't allowed, so it waits for the next tick. */
    private static final ConcurrentLinkedQueue<ChunkPos> LOADED = new ConcurrentLinkedQueue<>();
    /** After this many days without people a village is a ruin. */
    private static final int FALLS_APART = 5;

    @SubscribeEvent
    public static void onLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && !event.isNewChunk()) {
            LOADED.add(event.getChunk().getPos());
        }
    }

    private static void changeLoaded(ServerLevel level) {
        for (ChunkPos pos = LOADED.poll(); pos != null; pos = LOADED.poll()) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            BlockPos middle = pos.getMiddleBlockPosition(64);
            Village village = chunk == null ? null : Villages.of(level).at(middle, Village.RADIUS + 30);
            if (village == null || village.isHamlet()) {
                continue;
            }
            if (village.isMending()) {
                Ruins.mend(level, chunk, village.mended(level), Integer.MAX_VALUE);
            } else if (village.isAbandoned() && village.emptySince() >= 0 && Village.today(level) - village.emptySince() >= FALLS_APART && Ruins.left(chunk) == 0 && !level.hasNearbyAlivePlayer(middle.getX(), middle.getY(), middle.getZ(), 64)) {
                Ruins.decay(level, chunk);
            }
        }
    }

    // Normal villages

    public static RhyVillager replace(ServerLevel level, Villager old) {
        RhyVillager villager = ModEntities.VILLAGER.get().create(level);
        if (villager == null) {
            return null;
        }
        villager.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        villager.setAge(old.getAge());
        if (old.hasCustomName()) {
            villager.setCustomName(old.getCustomName());
        }
        old.discard();
        if (level.dimension() == Level.OVERWORLD) {
            Village village = findOrStart(level, old.blockPosition());
            if (village.isAbandoned() && village.population() == 0) {
                if (old.getSpawnType() == MobSpawnType.STRUCTURE) {
                    // Nobody has lived here for a long time.
                    return null;
                }
                // Someone who was cured or brought here is a new beginning.
                village.revive(level);
            }
            village.welcome(level, villager, true);
        }
        level.addFreshEntity(villager);
        return villager;
    }

    public static Village findOrStart(ServerLevel level, BlockPos pos) {
        Villages villages = Villages.of(level);
        Village known = villages.at(pos, Village.RADIUS + 20);
        if (known != null) {
            return known;
        }
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
        BlockPos middle = start.isValid() ? VillageBuildings.middle(start) : pos;
        BlockPos center = level.isLoaded(middle) ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle) : middle.atY(pos.getY());
        VillageMap.Spot spot = start.isValid() ? VillageMap.of(level).at(start.getChunkPos()) : null;
        RandomSource random = RandomSource.create(level.getSeed() ^ center.asLong());
        Village village = new Village(UUID.randomUUID(), spot != null ? spot.name() : Names.village(random), center, Village.today(level));
        villages.add(village);
        if (!start.isValid()) {
            // Someone else's village, so nothing is built without being asked.
            return village;
        }
        List<BuildingPiece> ready = VillageBuildings.of(start);
        ready.forEach(piece -> village.adopt(piece.kind(), piece.origin(), piece.turn()));
        // Some villages have had a hard time. Not the ones where players have already settled down.
        boolean isNew = !level.isLoaded(center) || level.getChunkAt(center).getInhabitedTime() < 20 * 60 * 10;
        if (isNew && spot != null && spot.isAbandoned()) {
            // It was a ruin from the moment its land was made.
            village.setAbandoned(true);
            return village;
        }
        if (isNew && spot != null && spot.isAttacked()) {
            village.setAttacked(Village.today(level));
            village.vacancies().put(random.nextBoolean() ? Job.BLACKSMITH : Job.PRIEST, Village.today(level));
            burn(level, center, random);
        }
        if (ready.isEmpty()) {
            // A village from before the buildings came with the land.
            village.plan(Village.START);
        } else {
            // Where there wasn't room, the villagers find a place for the rest themselves in a few days.
            long day = Village.today(level) + 2;
            for (Kind kind : Village.START) {
                if (!village.hasBuilding(kind)) {
                    village.startProject(kind, day++);
                }
            }
        }
        village.setSettling();
        return village;
    }

    /** Small villages get a few more people, so the important jobs are taken. */
    static void populate(ServerLevel level, Village village) {
        while (village.population() < 9 && level.isLoaded(village.center())) {
            BlockPos near = village.center().offset(level.random.nextInt(17) - 8, 0, level.random.nextInt(17) - 8);
            if (village.spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near), false) == null) {
                break;
            }
        }
        VillageMap map = VillageMap.of(level);
        VillageMap.Spot spot = map.at(village.center(), 100);
        if (spot != null && map.hasGrandMaster(spot, Villages.of(level).grandMasterLuck())) {
            Job job = spot.grandMasterJob();
            List<RhyVillager> villagers = village.villagers(level).stream().filter(villager -> !villager.isBaby()).toList();
            villagers.stream().filter(villager -> villager.job() == job).findFirst().or(() -> villagers.stream().findFirst()).ifPresent(villager -> {
                if (villager.job() != job) {
                    villager.setJob(job, 3);
                }
                village.setGrandMaster(villager);
            });
        }
        Quests.offerMore(level, village, Village.today(level));
        Quests.offerMore(level, village, Village.today(level));
    }

    /** Holes in the walls and roofs, and scorched ground. */
    private static void burn(ServerLevel level, BlockPos center, RandomSource random) {
        for (int i = 0; i < 260; i++) {
            BlockPos pos = center.offset(random.nextInt(81) - 40, 0, random.nextInt(81) - 40);
            if (level.isLoaded(pos)) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).below();
                BlockState state = level.getBlockState(top);
                if (state.is(BlockTags.PLANKS) || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS) || state.is(BlockTags.LOGS)) {
                    level.setBlock(top, Blocks.AIR.defaultBlockState(), 2);
                } else if (state.is(Blocks.GRASS_BLOCK) && i % 3 == 0) {
                    level.setBlock(top, Blocks.COARSE_DIRT.defaultBlockState(), 2);
                }
            }
        }
    }

    // Crossroads

    private static void findCrossroads(ServerLevel level, ServerPlayer player) {
        VillageMap.of(level).prepare(player.chunkPosition());
        // The game can't wait for a search, and after a restart there's a lot to work out again. It asks again in five seconds.
        if (!VillageMap.of(level).isReady(player.chunkPosition())) {
            return;
        }
        for (VillageMap.Inn inn : VillageMap.of(level).innsNear(player.blockPosition(), 110)) {
            BlockPos spot = inn.middle();
            if (!level.isLoaded(spot) || !level.isPositionEntityTicking(spot)) {
                continue;
            }
            // Only where the land was made with the inn in it.
            Kind main = inn.stop().main();
            BlockPos house = inn.buildings().get(main);
            if (inn.stop().people > 0 && Villages.of(level).visitCrossroads(spot) && Villages.of(level).at(spot, 90) == null && level.isLoaded(house) && (main == Kind.CAMP ? level.getBlockState(Buildings.campfire(house)).is(BlockTags.CAMPFIRES) : hasFloor(level, main.workplace(house).below()))) {
                openInn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot), inn);
            }
        }
    }

    private static boolean hasFloor(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !Buildings.isNatural(state);
    }

    /** People move into the buildings at a stop along the road. */
    private static void openInn(ServerLevel level, BlockPos center, VillageMap.Inn inn) {
        Village hamlet = new Village(UUID.randomUUID(), Names.village(RandomSource.create(level.getSeed() ^ center.asLong())), center, Village.today(level));
        hamlet.setHamlet();
        Villages.of(level).add(hamlet);
        inn.buildings().forEach((kind, origin) -> hamlet.adopt(kind, origin));
        for (int i = 0; i < inn.stop().people; i++) {
            hamlet.spawn(level, hamlet.placeFor(inn.stop().main()), false);
        }
    }

    /** The same in land that's already there, for tests. */
    public static Village buildHamlet(ServerLevel level, BlockPos center) {
        Village hamlet = new Village(UUID.randomUUID(), Names.village(RandomSource.create(level.getSeed() ^ center.asLong())), center, Village.today(level));
        hamlet.setHamlet();
        Villages.of(level).add(hamlet);
        if (!hamlet.build(level, Kind.TAVERN)) {
            hamlet.setAbandoned(true);
            return hamlet;
        }
        hamlet.build(level, Kind.WATCHTOWER);
        hamlet.build(level, Kind.FIELD);
        hamlet.build(level, Kind.HOUSE);
        for (int i = 0; i < 4; i++) {
            hamlet.spawn(level, hamlet.placeFor(Kind.TAVERN), false);
        }
        return hamlet;
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (event.getEntity() instanceof Enemy && event.getEntity().level() instanceof ServerLevel level) {
            Villages.of(level).all().forEach(village -> village.onRaiderDeath(event.getEntity().getUUID()));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player && RhyVillager.isEnemy(event.getEntity())) {
            Quests.onKill(player, event.getEntity());
        }
    }

    /** The beds in a tavern are for guests who have paid. */
    @SubscribeEvent
    public static void onSleep(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        ServerLevel level = player.serverLevel();
        Village village = event.getProblem() != null || level.dimension() != Level.OVERWORLD ? null : Villages.of(level).at(event.getPos(), Village.RADIUS);
        if (village != null && !village.isAbandoned() && village.has(Job.INNKEEPER) && village.building(Kind.TAVERN) != null && village.building(Kind.TAVERN).isInside(event.getPos())
                && !village.isGuest(player, level.getDayTime())) {
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            player.displayClientMessage(Component.translatable("message.rhys_villagers.pay_first"), true);
        }
    }

    /** Lets other mods know when someone is in a village, its tavern or a raid. */
    public static Places.Place placeAt(ServerLevel level, BlockPos pos) {
        Village village = level.dimension() != Level.OVERWORLD ? null : Villages.of(level).at(pos, Village.RADIUS);
        if (village == null || village.isAbandoned()) {
            return Places.Place.NOWHERE;
        }
        if (village.isUnderAttack()) {
            return Places.Place.RAID;
        }
        boolean inTavern = village.building(Kind.TAVERN) != null && village.building(Kind.TAVERN).isInside(pos);
        return inTavern ? Places.Place.TAVERN : Places.Place.VILLAGE;
    }
}
