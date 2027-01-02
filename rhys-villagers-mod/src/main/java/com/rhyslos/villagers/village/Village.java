package com.rhyslos.villagers.village;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.Mood;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.Quest;
import com.rhyslos.villagers.quests.Quests;
import com.rhyslos.villagers.registry.ModEntities;
import com.rhyslos.villagers.roads.Names;
import com.rhyslos.villagers.roads.HarbourPlan;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.trade.Goods;
import com.rhyslos.villagers.trade.Order;
import com.rhyslos.villagers.village.Buildings.Kind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** One village: who lives there, what it owns, who it likes, and what's going on. */
public class Village {
    /** How far out it reaches. */
    public static final int RADIUS = 80;
    private static final int MAX_REPUTATION = 100;
    /** From the Farming and Cooking mod. Empty without it. */
    private static final TagKey<Biome> FERTILE = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(RhyMods.FARMING, "fertile"));
    /** What every village has from the start. The rest comes from quests. */
    public static final Kind[] START = {Kind.CHURCH, Kind.TAVERN, Kind.FORGE, Kind.MARKET, Kind.BANK};

    /** Someone who lives here. Remembered even while they aren't loaded. */
    public record Resident(String name, Job job, boolean child) {
    }

    /** Something being built, and the day it's done. */
    private record Project(Kind kind, long ready) {
    }

    private final UUID id;
    private final String name;
    private final BlockPos center;
    private boolean hamlet;
    private boolean abandoned;
    private long lastDay = -1;
    private long lastRaid;
    private int food = 20;
    private int nextQuest = 1;

    private final Map<UUID, Resident> residents = new HashMap<>();
    private final Map<UUID, Integer> reputation = new HashMap<>();
    /** Jobs nobody does any more, and since which day. */
    private final Map<Job, Long> vacancies = new EnumMap<>(Job.class);
    private final Map<Kind, BlockPos> workplaces = new EnumMap<>(Kind.class);
    private final Map<Kind, BoundingBox> buildings = new EnumMap<>(Kind.class);
    private final Deque<Kind> toBuild = new ArrayDeque<>();
    private final List<Project> projects = new ArrayList<>();
    public final List<Order> orders = new ArrayList<>();
    public final List<Quest> quests = new ArrayList<>();
    /** What each player has got from the banker today. */
    public final Map<UUID, Integer> bankedToday = new HashMap<>();

    private Job grandMaster;
    /** New villages get a few more people once the buildings are up. */
    private boolean settling;
    /** Whether it's known if this village has a harbour. */
    private boolean knowsHarbour;
    /** Who has paid for a bed in the tavern, and until when. */
    private final Map<UUID, Long> guests = new HashMap<>();
    /** Since which day nobody has lived here, or -1. Only for villages that died while they were known. */
    private long emptySince = -1;
    /** Whether anyone has seen what's in the empty houses, and whether it's gone. */
    private boolean haunted;
    private boolean cleared;
    /** Who was there when it was cleared, and hasn't been thanked for it yet. */
    private final Set<UUID> heroes = new HashSet<>();
    /** The day people move back, or -1. */
    private long returning = -1;
    /** The day the mending started, or -1. */
    private long mending = -1;
    /** People who are on their way, and show up when someone is near. */
    private int arriving;
    private long attacked = -100;
    private boolean raidTonight;
    private final Set<UUID> raiders = new HashSet<>();
    private final Set<UUID> fallen = new HashSet<>();

    public Village(UUID id, String name, BlockPos center, long today) {
        this.id = id;
        this.name = name;
        this.center = center;
        this.lastRaid = today;
        this.lastDay = today;
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public BlockPos center() {
        return center;
    }

    public boolean isHamlet() {
        return hamlet;
    }

    public void setHamlet() {
        hamlet = true;
    }

    public boolean isAbandoned() {
        return abandoned;
    }

    public void setAbandoned(boolean abandoned) {
        this.abandoned = abandoned;
    }

    /** Whether someone can move in. Not as long as there are skeletons in the houses. */
    public boolean isSafe() {
        return !haunted || cleared;
    }

    public long emptySince() {
        return emptySince;
    }

    public boolean isHero(Player player) {
        return abandoned && cleared && returning < 0 && heroes.contains(player.getUUID());
    }

    public int food() {
        return food;
    }

    public void addFood(int amount) {
        food = Math.clamp(food + amount, 0, 400);
    }

    public int population() {
        return residents.size();
    }

    public Map<UUID, Resident> residents() {
        return residents;
    }

    public boolean has(Job job) {
        return residents.values().stream().anyMatch(resident -> resident.job == job);
    }

    public Map<Job, Long> vacancies() {
        return vacancies;
    }

    public Job grandMaster() {
        return grandMaster;
    }

    public void setGrandMaster(RhyVillager villager) {
        grandMaster = villager.job();
        villager.becomeGrandMaster();
        update(villager);
    }

    public void setSettling() {
        settling = true;
    }

    public void setAttacked(long day) {
        attacked = day;
    }

    public boolean wasAttacked(long day) {
        return day - attacked < 10;
    }

    public void addGuest(Player player, long time) {
        guests.put(player.getUUID(), time + 24000);
    }

    public boolean isGuest(Player player, long time) {
        return guests.getOrDefault(player.getUUID(), 0L) > time;
    }

    // Buildings

    public BlockPos placeFor(Kind kind) {
        BlockPos place = workplaces.get(kind);
        // Everyone shares the middle of the village until there's a building for them.
        return place != null ? place : kind == Kind.CHURCH && workplaces.containsKey(Kind.TAVERN) ? workplaces.get(Kind.TAVERN) : center;
    }

    public boolean hasBuilding(Kind kind) {
        return workplaces.containsKey(kind);
    }

    public BoundingBox building(Kind kind) {
        return buildings.get(kind);
    }

    public void plan(Kind... kinds) {
        toBuild.addAll(List.of(kinds));
    }

    /** Puts up the next planned building, if there's room for it. */
    public void buildNext(ServerLevel level) {
        Kind kind = toBuild.poll();
        if (kind != null) {
            build(level, kind);
        }
    }

    public boolean build(ServerLevel level, Kind kind) {
        BlockPos spot = Buildings.findSpot(level, kind, center, hamlet ? 4 : 14, hamlet ? 30 : 64, buildings.values());
        if (spot == null) {
            return false;
        }
        buildAt(level, kind, spot);
        return true;
    }

    public void buildAt(ServerLevel level, Kind kind, BlockPos spot) {
        workplaces.put(kind, Buildings.build(level, kind, spot, center));
        buildings.put(kind, Buildings.box(kind, spot));
    }

    /** Takes over a building that was put up together with the land. */
    public void adopt(Kind kind, BlockPos origin) {
        adopt(kind, origin, Rotation.NONE);
    }

    public void adopt(Kind kind, BlockPos origin, Rotation turn) {
        // Houses belong to whoever sleeps in them, and there can be many.
        if (kind != Kind.HOUSE || hamlet) {
            workplaces.put(kind, kind.workplace(origin, turn));
            buildings.put(kind, Buildings.box(kind, origin, turn));
        }
    }

    /** The harbour comes with the land too, but it's so far from the middle that it may not be loaded at first. */
    private void findHarbour(ServerLevel level) {
        if (knowsHarbour || hamlet || settling) {
            return;
        }
        VillageMap.Spot spot = VillageMap.of(level).at(center, 100);
        if (spot != null && !VillageMap.of(level).knowsHarbour(spot)) {
            return;
        }
        HarbourPlan plan = spot == null ? null : VillageMap.of(level).harbour(spot);
        if (plan == null) {
            knowsHarbour = true;
            return;
        }
        if (!level.isPositionEntityTicking(Harbour.workplace(plan, Kind.BOATYARD)) || !level.isPositionEntityTicking(Harbour.workplace(plan, Kind.PIER))) {
            return;
        }
        knowsHarbour = true;
        if (!Harbour.isBuilt(level, plan)) {
            return;
        }
        for (Kind kind : Kind.values()) {
            if (Harbour.has(plan, kind)) {
                workplaces.put(kind, Harbour.workplace(plan, kind));
                buildings.put(kind, Harbour.building(plan, kind));
            }
        }
        for (Job job : new Job[]{Job.FISHER, Job.FISHER, Job.SHIPWRIGHT}) {
            RhyVillager villager = spawn(level, placeFor(hasBuilding(job.building) ? job.building : Kind.PIER), false);
            if (villager != null) {
                villager.setJob(job, villager.tier());
                update(villager);
            }
        }
        // A harbour with many houses has more people in it, and they do whatever the village needs.
        for (int i = plan.homes() - 2; i > 0; i--) {
            spawn(level, placeFor(Kind.PIER), false);
        }
    }

    public void startProject(Kind kind, long ready) {
        projects.add(new Project(kind, ready));
    }

    public boolean isBuilding(Kind kind) {
        return projects.stream().anyMatch(project -> project.kind == kind);
    }

    /** What's being built right now. */
    public Optional<Kind> nextProject() {
        return projects.stream().map(Project::kind).findFirst();
    }

    public boolean isBedFree(ServerLevel level, BlockPos bed, RhyVillager wants) {
        BoundingBox tavern = buildings.get(Kind.TAVERN);
        if (tavern != null && tavern.isInside(bed) && wants.job() != Job.INNKEEPER) {
            return false;
        }
        return villagers(level).stream().noneMatch(other -> other != wants && bed.equals(other.bed()));
    }

    private int beds(ServerLevel level) {
        int guestBeds = hasBuilding(Kind.TAVERN) ? 3 : 0;
        return (int) level.getPoiManager().getCountInRange(type -> type.is(PoiTypes.HOME), center, RADIUS, PoiManager.Occupancy.ANY) - guestBeds;
    }

    // People

    /** Everyone from this village who is around right now. */
    public List<RhyVillager> villagers(ServerLevel level) {
        return level.getEntitiesOfClass(RhyVillager.class, new AABB(center).inflate(RADIUS + 40, 80, RADIUS + 40), villager -> id.equals(villager.villageId()) && villager.isAlive());
    }

    /** Adds someone, and gives a grown-up the job the village needs the most. */
    public void welcome(ServerLevel level, RhyVillager villager, boolean findJob) {
        villager.settle(id, villager.hasCustomName() ? null : Names.person(villager.getRandom()), Mood.values()[villager.getRandom().nextInt(Mood.values().length)]);
        if (findJob && !villager.isBaby()) {
            Job job = nextJob();
            float luck = villager.getRandom().nextFloat();
            villager.setJob(job, luck < 0.6F ? 1 : luck < 0.9F ? 2 : 3);
        }
        update(villager);
        abandoned = false;
    }

    /** Someone moves in from another village and takes over an empty job if they can. */
    public Job settle(ServerLevel level, RhyVillager villager, ServerPlayer helper) {
        villager.follow(null);
        villager.setBed(null);
        Village old = villager.village();
        if (old != null) {
            old.residents.remove(villager.getUUID());
            if (villager.tier() == 4 && old != this) {
                old.grandMaster = null;
                grandMaster = grandMaster == null ? villager.job() : grandMaster;
            }
        }
        villager.settle(id, null, villager.mood());
        if (vacancies.containsKey(villager.job())) {
            fill(level, villager.job(), helper);
        } else if (villager.job() == Job.NONE && !villager.isBaby() && !vacancies.isEmpty()) {
            Job job = vacancies.keySet().iterator().next();
            villager.setJob(job, villager.isApprenticeOf(job) ? 2 : 1);
            fill(level, job, helper);
        } else if (villager.job() == Job.NONE && !villager.isBaby()) {
            villager.setJob(nextJob(), 1);
        }
        if (abandoned) {
            revive(level);
            if (helper != null) {
                changeReputation(helper, 20);
            }
        }
        update(villager);
        return villager.job();
    }

    public void update(RhyVillager villager) {
        residents.put(villager.getUUID(), new Resident(villager.getName().getString(), villager.job(), villager.isBaby()));
    }

    /** The small places by the road only have work for the ones who can do it there. */
    private List<Job> hamletJobs() {
        if (hasBuilding(Kind.TAVERN)) {
            return List.of(Job.INNKEEPER, Job.GUARD, Job.FARMER, Job.MERCHANT);
        }
        List<Job> jobs = new ArrayList<>();
        if (hasBuilding(Kind.FORGE)) {
            jobs.add(Job.BLACKSMITH);
        }
        if (hasBuilding(Kind.MARKET) || hasBuilding(Kind.CART)) {
            jobs.addAll(List.of(Job.MERCHANT, Job.HUNTER));
        }
        if (hasBuilding(Kind.WATCHTOWER)) {
            jobs.addAll(List.of(Job.GUARD, Job.ARCHER));
        }
        if (hasBuilding(Kind.FIELD)) {
            jobs.add(Job.FARMER);
        }
        return jobs;
    }

    private Job nextJob() {
        List<Job> needed = new ArrayList<>(hamlet ? hamletJobs() : Job.NEEDED);
        if (hasBuilding(Kind.FISH_MARKET)) {
            needed.addAll(List.of(Job.FISHER, Job.SHIPWRIGHT, Job.FISHER));
        }
        residents.values().forEach(resident -> needed.remove(resident.job));
        needed.removeAll(vacancies.keySet());
        return needed.isEmpty() ? Job.NONE : needed.getFirst();
    }

    private void fill(ServerLevel level, Job job, ServerPlayer helper) {
        vacancies.remove(job);
        BoundingBox building = job.building == null ? null : buildings.get(job.building);
        if (building != null) {
            Buildings.setDusty(level, building, false);
        }
        Quests.onJobFilled(level, this, job, helper);
    }

    /** Leaves a job empty, if nobody else does it. */
    public void vacate(ServerLevel level, Job job) {
        if (job == Job.NONE || has(job)) {
            return;
        }
        vacancies.put(job, today(level));
        // With nobody to run it, the workplace gathers dust.
        if (job.building != null && buildings.containsKey(job.building) && residents.values().stream().noneMatch(resident -> resident.job.building == job.building)) {
            Buildings.setDusty(level, buildings.get(job.building), true);
        }
    }

    public void onDeath(ServerLevel level, RhyVillager villager, ServerPlayer killer) {
        residents.remove(villager.getUUID());
        if (killer != null) {
            changeReputation(killer, -40);
        }
        Job job = villager.job();
        if (villager.tier() == 4) {
            grandMaster = null;
            Villages.of(level).onGrandMasterDeath();
        }
        vacate(level, job);
        Component text = Component.translatable("message.rhys_villagers.died", villager.getName(), Component.translatable("job.rhys_villagers." + job.id()), name).withStyle(ChatFormatting.GRAY);
        tell(level, text);
        if (residents.isEmpty()) {
            abandoned = true;
            emptySince = today(level);
            haunted = false;
            cleared = false;
            returning = -1;
            mending = -1;
            arriving = 0;
            raiders.clear();
            tell(level, Component.translatable("message.rhys_villagers.village_lost", name).withStyle(ChatFormatting.RED));
        }
        Villages.of(level).setDirty();
    }

    // Reputation

    public int reputation(Player player) {
        return reputation.getOrDefault(player.getUUID(), 0);
    }

    /** For players who aren't online. */
    public void changeReputation(UUID player, int amount) {
        reputation.put(player, Math.clamp(reputation.getOrDefault(player, 0) + amount, -MAX_REPUTATION, MAX_REPUTATION));
    }

    public void changeReputation(ServerPlayer player, int amount) {
        int before = reputation(player);
        int now = Math.clamp(before + amount, -MAX_REPUTATION, MAX_REPUTATION);
        reputation.put(player.getUUID(), now);
        if (now != before && Math.abs(amount) >= 3) {
            player.displayClientMessage(Component.translatable(amount > 0 ? "message.rhys_villagers.reputation_up" : "message.rhys_villagers.reputation_down", name, now)
                    .withStyle(amount > 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        }
        Villages.of(player.serverLevel()).setDirty();
    }

    /** Hated, disliked, neutral, liked or loved. */
    public static String feeling(int reputation) {
        return reputation <= -50 ? "hated" : reputation < -10 ? "disliked" : reputation < 15 ? "neutral" : reputation < 60 ? "liked" : "loved";
    }

    // Time

    public static long today(ServerLevel level) {
        return level.getServer().overworld().getDayTime() / 24000;
    }

    /** Called every few seconds while someone is near. */
    public void tick(ServerLevel level) {
        if (settling && toBuild.isEmpty()) {
            settling = false;
            VillageEvents.populate(level, this);
        }
        buildNext(level);
        findHarbour(level);
        long day = today(level);
        rebuild(level);
        if (day < lastDay) {
            lastDay = day;
        }
        // Villages rest while nobody is near, but catch up on a few days.
        for (long d = Math.max(lastDay + 1, day - 2); d <= day; d++) {
            newDay(level, d);
        }
        lastDay = day;
        List<RhyVillager> villagers = villagers(level);
        villagers.forEach(this::update);
        tickRaid(level, villagers);
        if (level.getGameTime() % 400 < 100) {
            heal(level, villagers);
        }
        Quests.mark(this, villagers);
        Villages.of(level).setDirty();
    }

    /** The elder looks after wounded villagers who come to the church. While it's light and calm, hurt guards get help where they stand. */
    private void heal(ServerLevel level, List<RhyVillager> villagers) {
        boolean calm = level.isDay() && raiders.isEmpty();
        for (RhyVillager elder : villagers) {
            if (elder.job() != Job.PRIEST) {
                continue;
            }
            villagers.stream().filter(villager -> villager.getHealth() < villager.getMaxHealth() && villager.distanceToSqr(elder) < 100).forEach(villager -> villager.heal(2 + elder.tier() * 2));
            if (calm) {
                villagers.stream().filter(villager -> villager.job().fights() && villager.getHealth() < villager.getMaxHealth() * 0.7F && villager.distanceToSqr(elder) < 144 && elder.hasLineOfSight(villager)).findFirst()
                        .ifPresent(guard -> throwPotion(level, elder, guard));
            }
        }
    }

    private static void throwPotion(ServerLevel level, RhyVillager elder, RhyVillager guard) {
        ThrownPotion potion = new ThrownPotion(level, elder);
        potion.setItem(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HEALING));
        double dx = guard.getX() - elder.getX();
        double dz = guard.getZ() - elder.getZ();
        double far = Math.sqrt(dx * dx + dz * dz);
        potion.shoot(dx, guard.getY() - elder.getEyeY() + far * 0.25, dz, 0.6F, 2);
        level.addFreshEntity(potion);
        elder.swing(InteractionHand.MAIN_HAND);
        level.playSound(null, elder.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.NEUTRAL, 0.6F, 0.9F);
    }

    public void newDay(ServerLevel level, long day) {
        List<RhyVillager> villagers = villagers(level);
        bankedToday.clear();
        for (RhyVillager villager : villagers) {
            villager.boughtToday.clear();
            villager.addSupplies(1 + villager.tier());
            if (villager.gainExperience(1)) {
                tell(level, Component.translatable("message.rhys_villagers.tier_up", villager.getName(), Component.translatable("job.rhys_villagers." + villager.job().id()), villager.tier()).withStyle(ChatFormatting.AQUA));
            }
            Goods.restock(villager);
            if (villager.isBaby()) {
                // Children hang around whoever is best at their job.
                villagers.stream().filter(master -> master.tier() >= 3 && master.job() != Job.NONE).max(Comparator.comparingInt(RhyVillager::tier)).ifPresent(master -> villager.watch(master.job()));
            } else if (villager.job() == Job.NONE && vacancies.isEmpty()) {
                Job job = nextJob();
                if (job != Job.NONE) {
                    villager.setJob(job, villager.isApprenticeOf(job) ? 2 : 1);
                    // So the next one doesn't get the same job.
                    update(villager);
                }
            }
            if (villager.job() == Job.FARMER) {
                // More grows by the streams in the Riverlands.
                addFood((level.getBiome(center).is(FERTILE) ? 4 : 3) * villager.tier());
            } else if (villager.job() == Job.FISHER) {
                addFood(2 * villager.tier());
            }
        }
        if (mending >= 0 && population() < 9 && arriving == 0) {
            // Word gets around, and a new one comes every day.
            arriving = 1;
        }
        addFood(-Math.max(population() - 2, 0));
        haveChildren(level, villagers);
        fillJobs(level, villagers, day);
        for (Project project : List.copyOf(projects)) {
            if (project.ready <= day) {
                // If there's no room right now, they try again tomorrow. It has been paid for.
                if (build(level, project.kind)) {
                    projects.remove(project);
                    tell(level, Component.translatable("message.rhys_villagers.built", name, project.kind.title()).withStyle(ChatFormatting.GOLD));
                    if (project.kind == Kind.HOUSE) {
                        workplaces.remove(Kind.HOUSE);
                    }
                }
            }
        }
        orders.removeIf(order -> {
            // Ordered things are kept for ten days.
            if (order.ready() + 10 >= day) {
                return false;
            }
            if (level.getPlayerByUUID(order.player()) instanceof ServerPlayer player) {
                changeReputation(player, -10);
            } else {
                changeReputation(order.player(), -10);
            }
            return true;
        });
        Quests.newDay(level, this, day);
        int between = VillagersConfig.DAYS_BETWEEN_RAIDS.get();
        raidTonight = !hamlet && between > 0 && population() >= 4 && day - lastRaid > 3 && level.random.nextInt(between) == 0 && level.hasNearbyAlivePlayer(center.getX(), center.getY(), center.getZ(), 128);
    }

    private void haveChildren(ServerLevel level, List<RhyVillager> villagers) {
        long adults = villagers.stream().filter(villager -> !villager.isBaby()).count();
        if (adults < 2 || population() >= VillagersConfig.MOST_VILLAGERS.get() || food < 12 + population() * 2 || beds(level) <= population() || level.random.nextInt(3) != 0) {
            return;
        }
        RhyVillager parent = villagers.stream().filter(villager -> !villager.isBaby()).findFirst().orElseThrow();
        RhyVillager child = spawn(level, parent.blockPosition(), true);
        if (child != null) {
            addFood(-10);
            tell(level, Component.translatable("message.rhys_villagers.born", child.getName(), name).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** After twelve days someone steps in: an apprentice if there is one, or else anyone without a job. */
    private void fillJobs(ServerLevel level, List<RhyVillager> villagers, long day) {
        for (Map.Entry<Job, Long> vacancy : List.copyOf(vacancies.entrySet())) {
            Job job = vacancy.getKey();
            if (day - vacancy.getValue() < VillagersConfig.DAYS_TO_FILL_JOB.get()) {
                continue;
            }
            villagers.stream().filter(villager -> !villager.isBaby() && villager.job() == Job.NONE)
                    .max(Comparator.comparing(villager -> villager.isApprenticeOf(job))).ifPresent(villager -> {
                        villager.setJob(job, villager.isApprenticeOf(job) ? 2 : 1);
                        update(villager);
                        fill(level, job, null);
                        tell(level, Component.translatable("message.rhys_villagers.took_over", villager.getName(), Component.translatable("job.rhys_villagers." + job.id())).withStyle(ChatFormatting.AQUA));
                    });
        }
    }

    public RhyVillager spawn(ServerLevel level, BlockPos near, boolean child) {
        RhyVillager villager = ModEntities.VILLAGER.get().create(level);
        if (villager == null) {
            return null;
        }
        BlockPos ground = level.getBlockState(near).getCollisionShape(level, near).isEmpty() ? near : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near);
        villager.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        if (child) {
            villager.setAge(-24000 * VillagersConfig.DAYS_TO_GROW_UP.get());
        }
        welcome(level, villager, !child);
        level.addFreshEntity(villager);
        return villager;
    }

    // Raids

    public boolean isUnderAttack() {
        return !raiders.isEmpty();
    }

    private void tickRaid(ServerLevel level, List<RhyVillager> villagers) {
        if (raidTonight && level.getDayTime() % 24000 > 13500) {
            raidTonight = false;
            startRaid(level);
        }
        if (raiders.isEmpty()) {
            return;
        }
        raiders.removeAll(fallen);
        fallen.clear();
        if (!raiders.isEmpty() && today(level) > lastRaid + 1) {
            // Whoever is left has wandered off, so nobody won anything.
            raiders.clear();
            return;
        }
        if (raiders.isEmpty()) {
            tell(level, Component.translatable("message.rhys_villagers.raid_won", name).withStyle(ChatFormatting.GREEN));
            level.players().stream().filter(player -> player.blockPosition().closerThan(center, RADIUS)).forEach(player -> changeReputation(player, 15));
            villagers.forEach(villager -> villager.heal(6));
        } else if (level.getGameTime() % 200 < 100) {
            BlockPos church = placeFor(Kind.CHURCH);
            level.playSound(null, church, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, 1);
            // They know where everyone is hiding.
            for (UUID raider : raiders) {
                if (level.getEntity(raider) instanceof Mob mob && mob.getTarget() == null) {
                    mob.getNavigation().moveTo(church.getX(), church.getY(), church.getZ(), 1);
                }
            }
        }
    }

    public void startRaid(ServerLevel level) {
        lastRaid = today(level);
        double turn = level.random.nextDouble() * Math.PI * 2;
        BlockPos from = center.offset((int) (Math.cos(turn) * 48), 0, (int) (Math.sin(turn) * 48));
        int size = 4 + Math.min(population() / 3, 5);
        for (int i = 0; i < size; i++) {
            BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, from.offset(level.random.nextInt(9) - 4, 0, level.random.nextInt(9) - 4));
            Mob raider = (i % 3 == 2 ? EntityType.VINDICATOR : EntityType.PILLAGER).create(level);
            if (raider == null || !level.isLoaded(spot)) {
                continue;
            }
            raider.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
            raider.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            raider.setPersistenceRequired();
            level.addFreshEntity(raider);
            raiders.add(raider.getUUID());
        }
        tell(level, Component.translatable("message.rhys_villagers.raid", name).withStyle(ChatFormatting.RED));
    }

    /** The first one to move back in. */
    public void revive(ServerLevel level) {
        abandoned = false;
        emptySince = -1;
        returning = -1;
        mending = today(level);
        heroes.clear();
        vacancies.clear();
        lastDay = today(level);
        food = 20;
        if (buildings.isEmpty()) {
            plan(START);
        }
    }

    /** How long it takes until everything is mended. */
    private static final int MENDING = 10;
    private static final int RETURNING = 10;

    /** How much of the village is mended, from 0 to 1. */
    public double mended(ServerLevel level) {
        return mending < 0 ? 0 : Math.clamp((level.getServer().overworld().getDayTime() / 24000.0 - mending) / MENDING, 0, 1);
    }

    public boolean isMending() {
        return mending >= 0;
    }

    /** The first ones to come back, and a block at a time where someone is there to see it. Everything else is mended when its land is loaded. */
    private void rebuild(ServerLevel level) {
        while (arriving > 0) {
            BlockPos near = center.offset(level.random.nextInt(13) - 6, 0, level.random.nextInt(13) - 6);
            RhyVillager villager = spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near), false);
            if (villager == null) {
                break;
            }
            if (arriving > 3) {
                // Two guards first, in case something is still around.
                villager.setJob(Job.GUARD, 2);
                update(villager);
            }
            arriving--;
        }
        if (mending < 0) {
            return;
        }
        double share = mended(level);
        int left = 0;
        ChunkPos middle = new ChunkPos(center);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(middle.x + x, middle.z + z);
                if (chunk == null) {
                    left++;
                } else {
                    Ruins.mend(level, chunk, share, 1);
                    left += Ruins.left(chunk);
                }
            }
        }
        if (share >= 1 && left == 0) {
            mending = -1;
        }
    }

    /** Called every few seconds while someone is near and nobody lives here. */
    void tickRuin(ServerLevel level) {
        if (cleared) {
            return;
        }
        ChunkPos middle = new ChunkPos(center);
        boolean found = false;
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(middle.x + x, middle.z + z);
                if (chunk == null) {
                    // There could be more of them in there.
                    return;
                }
                found |= chunk.getBlockEntities().values().stream().anyMatch(block -> block instanceof SpawnerBlockEntity && Villages.flatDistance(block.getBlockPos(), center) < RADIUS && block.getBlockPos().getY() > center.getY() - 24);
            }
        }
        if (found) {
            haunted = true;
        } else if (haunted) {
            cleared = true;
            level.players().stream().filter(player -> !player.isSpectator() && player.blockPosition().closerThan(center, RADIUS + 20)).forEach(player -> {
                heroes.add(player.getUUID());
                player.sendSystemMessage(Component.translatable("message.rhys_villagers.ruin_cleared", name).withStyle(ChatFormatting.GREEN));
            });
        }
        Villages.of(level).setDirty();
    }

    /** As if someone had just broken the last spawner. Only for tests. */
    public void hauntedForTest(Player player) {
        haunted = true;
        cleared = true;
        heroes.add(player.getUUID());
    }

    /** Someone has told the people in another village that it's safe here. */
    public void tellNeighbours(ServerLevel level) {
        returning = today(level) + RETURNING;
        // Everyone who helped is thanked, whoever brought the news.
        heroes.forEach(hero -> changeReputation(hero, 20));
        heroes.clear();
        Villages.of(level).setDirty();
    }

    /** Called everywhere, also where nobody is near. The land isn't touched here. */
    void checkReturn(ServerLevel level) {
        if (abandoned && returning >= 0 && today(level) >= returning) {
            revive(level);
            arriving = 5;
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.rhys_villagers.rebuilding", name).withStyle(ChatFormatting.GREEN), false);
            Villages.of(level).setDirty();
        }
    }

    /** One of the raiders died. Those who are just out of sight still count. */
    void onRaiderDeath(UUID raider) {
        if (raiders.contains(raider)) {
            fallen.add(raider);
        }
    }

    /** Something everyone in the village would hear about. */
    public void tell(ServerLevel level, Component text) {
        level.players().stream().filter(player -> player.blockPosition().closerThan(center, RADIUS + 48)).forEach(player -> player.sendSystemMessage(text));
    }

    public MutableComponent title() {
        return Component.literal(name);
    }

    public int newQuestId() {
        return nextQuest++;
    }

    // Saving

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        tag.putLong("Center", center.asLong());
        tag.putBoolean("Hamlet", hamlet);
        tag.putBoolean("Abandoned", abandoned);
        tag.putLong("LastDay", lastDay);
        tag.putLong("LastRaid", lastRaid);
        tag.putBoolean("RaidTonight", raidTonight);
        tag.putInt("Food", food);
        tag.putBoolean("Settling", settling);
        tag.putBoolean("KnowsHarbour", knowsHarbour);
        tag.putLong("Attacked", attacked);
        tag.putLong("EmptySince", emptySince);
        tag.putBoolean("Haunted", haunted);
        tag.putBoolean("Cleared", cleared);
        tag.putLong("Returning", returning);
        tag.putLong("Mending", mending);
        tag.putInt("Arriving", arriving);
        ListTag helped = new ListTag();
        heroes.forEach(hero -> helped.add(NbtUtils.createUUID(hero)));
        tag.put("Heroes", helped);
        if (grandMaster != null) {
            tag.putString("GrandMaster", grandMaster.name());
        }
        CompoundTag paid = new CompoundTag();
        guests.forEach((uuid, time) -> paid.putLong(uuid.toString(), time));
        tag.put("Guests", paid);
        tag.putInt("NextQuest", nextQuest);
        ListTag people = new ListTag();
        residents.forEach((uuid, resident) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", uuid);
            entry.putString("Name", resident.name);
            entry.putString("Job", resident.job.name());
            entry.putBoolean("Child", resident.child);
            people.add(entry);
        });
        tag.put("Residents", people);
        tag.put("Reputation", numbers(reputation));
        tag.put("Banked", numbers(bankedToday));
        CompoundTag empty = new CompoundTag();
        vacancies.forEach((job, day) -> empty.putLong(job.name(), day));
        tag.put("Vacancies", empty);
        ListTag places = new ListTag();
        buildings.forEach((kind, box) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Kind", kind.name());
            entry.putIntArray("Box", new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            if (workplaces.containsKey(kind)) {
                entry.putLong("Work", workplaces.get(kind).asLong());
            }
            places.add(entry);
        });
        tag.put("Buildings", places);
        ListTag planned = new ListTag();
        toBuild.forEach(kind -> planned.add(StringTag.valueOf(kind.name())));
        tag.put("Planned", planned);
        ListTag building = new ListTag();
        projects.forEach(project -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Kind", project.kind.name());
            entry.putLong("Ready", project.ready);
            building.add(entry);
        });
        tag.put("Projects", building);
        ListTag ordered = new ListTag();
        orders.forEach(order -> ordered.add(order.save(registries)));
        tag.put("Orders", ordered);
        ListTag asked = new ListTag();
        quests.forEach(quest -> asked.add(quest.save()));
        tag.put("Quests", asked);
        ListTag attackers = new ListTag();
        raiders.forEach(raider -> attackers.add(NbtUtils.createUUID(raider)));
        tag.put("Raiders", attackers);
        return tag;
    }

    public static Village load(CompoundTag tag, HolderLookup.Provider registries) {
        Village village = new Village(tag.getUUID("Id"), tag.getString("Name"), BlockPos.of(tag.getLong("Center")), tag.getLong("LastDay"));
        village.hamlet = tag.getBoolean("Hamlet");
        village.abandoned = tag.getBoolean("Abandoned");
        village.lastRaid = tag.getLong("LastRaid");
        village.raidTonight = tag.getBoolean("RaidTonight");
        village.food = tag.getInt("Food");
        village.settling = tag.getBoolean("Settling");
        village.knowsHarbour = tag.getBoolean("KnowsHarbour");
        village.attacked = tag.getLong("Attacked");
        if (tag.contains("EmptySince")) {
            village.emptySince = tag.getLong("EmptySince");
            village.returning = tag.getLong("Returning");
            village.mending = tag.getLong("Mending");
        }
        village.haunted = tag.getBoolean("Haunted");
        village.cleared = tag.getBoolean("Cleared");
        village.arriving = tag.getInt("Arriving");
        tag.getList("Heroes", Tag.TAG_INT_ARRAY).forEach(hero -> village.heroes.add(NbtUtils.loadUUID(hero)));
        village.grandMaster = tag.contains("GrandMaster") ? Job.valueOf(tag.getString("GrandMaster")) : null;
        CompoundTag paid = tag.getCompound("Guests");
        paid.getAllKeys().forEach(key -> village.guests.put(UUID.fromString(key), paid.getLong(key)));
        village.nextQuest = tag.getInt("NextQuest");
        for (Tag entry : tag.getList("Residents", Tag.TAG_COMPOUND)) {
            CompoundTag person = (CompoundTag) entry;
            village.residents.put(person.getUUID("Id"), new Resident(person.getString("Name"), readJob(person), person.getBoolean("Child")));
        }
        readNumbers(tag.getCompound("Reputation"), village.reputation);
        readNumbers(tag.getCompound("Banked"), village.bankedToday);
        CompoundTag empty = tag.getCompound("Vacancies");
        empty.getAllKeys().forEach(job -> village.vacancies.put(Job.valueOf(job), empty.getLong(job)));
        for (Tag entry : tag.getList("Buildings", Tag.TAG_COMPOUND)) {
            CompoundTag place = (CompoundTag) entry;
            Kind kind = Kind.valueOf(place.getString("Kind"));
            int[] box = place.getIntArray("Box");
            village.buildings.put(kind, new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]));
            if (place.contains("Work")) {
                village.workplaces.put(kind, BlockPos.of(place.getLong("Work")));
            }
        }
        tag.getList("Planned", Tag.TAG_STRING).forEach(kind -> village.toBuild.add(Kind.valueOf(kind.getAsString())));
        for (Tag entry : tag.getList("Projects", Tag.TAG_COMPOUND)) {
            village.projects.add(new Project(Kind.valueOf(((CompoundTag) entry).getString("Kind")), ((CompoundTag) entry).getLong("Ready")));
        }
        tag.getList("Orders", Tag.TAG_COMPOUND).forEach(order -> {
            Order loaded = Order.load((CompoundTag) order, registries);
            // The mod it came from may be gone.
            if (!loaded.item().isEmpty()) {
                village.orders.add(loaded);
            }
        });
        tag.getList("Quests", Tag.TAG_COMPOUND).forEach(quest -> village.quests.add(Quest.load((CompoundTag) quest)));
        tag.getList("Raiders", Tag.TAG_INT_ARRAY).forEach(raider -> village.raiders.add(NbtUtils.loadUUID(raider)));
        return village;
    }

    private static Job readJob(CompoundTag person) {
        if (person.contains("Job", Tag.TAG_STRING)) {
            return Job.valueOf(person.getString("Job"));
        }
        // Older worlds saved a number.
        return Job.values()[Math.clamp(person.getInt("Job"), 0, Job.values().length - 1)];
    }

    private static CompoundTag numbers(Map<UUID, Integer> numbers) {
        CompoundTag tag = new CompoundTag();
        numbers.forEach((uuid, number) -> tag.putInt(uuid.toString(), number));
        return tag;
    }

    private static void readNumbers(CompoundTag tag, Map<UUID, Integer> numbers) {
        tag.getAllKeys().forEach(key -> numbers.put(UUID.fromString(key), tag.getInt(key)));
    }
}
