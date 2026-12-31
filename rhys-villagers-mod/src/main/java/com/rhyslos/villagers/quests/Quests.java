package com.rhyslos.villagers.quests;

import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.Quest.Type;
import com.rhyslos.villagers.registry.ModItems;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.trade.Coins;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Which quests a village has, and what happens when they're done or left undone. */
public final class Quests {
    /** How long you have after saying yes. */
    public static final int DAYS = 10;
    public static final int STOLEN = 20;
    public static final int MEDICINE_OFFER = 25;
    public static final int MASTERPIECE_DAYS = 5;
    /** The jobs where being a Grand Master gives players something new. */
    public static final Set<Job> CAN_MASTER = Set.of(Job.BLACKSMITH, Job.MERCHANT, Job.PRIEST, Job.CARTOGRAPHER);

    private Quests() {
    }

    // New quests

    public static void newDay(ServerLevel level, Village village, long day) {
        for (Quest quest : List.copyOf(village.quests)) {
            if (quest.working && quest.lastDay <= day) {
                finishMasterpiece(level, village, quest);
            } else if (!quest.working && quest.lastDay < day) {
                village.quests.remove(quest);
                if (quest.isTaken() && level.getPlayerByUUID(quest.player) instanceof ServerPlayer player) {
                    player.sendSystemMessage(Component.translatable("message.rhys_villagers.quest_failed", quest.giverName, village.name()).withStyle(ChatFormatting.RED));
                    village.changeReputation(player, -8);
                } else if (quest.isTaken()) {
                    village.changeReputation(quest.player, -8);
                }
            }
        }
        offerMore(level, village, day);
    }

    /** Keeps up to two unanswered quests in the village, starting with real problems. */
    public static void offerMore(ServerLevel level, Village village, long day) {
        List<RhyVillager> villagers = new ArrayList<>(village.villagers(level));
        villagers.removeIf(villager -> villager.isBaby() || village.quests.stream().anyMatch(quest -> quest.giver.equals(villager.getUUID())));
        if (villagers.isEmpty()) {
            return;
        }
        Random random = new Random(level.random.nextLong());
        Collections.shuffle(villagers, random);
        for (Job job : village.vacancies().keySet()) {
            if (village.quests.stream().noneMatch(quest -> quest.type == Type.WORKER && quest.about.equals(job.id()))) {
                Quest quest = new Quest(village.newQuestId(), Type.WORKER, villagers.getFirst(), day + 20);
                quest.about = job.id();
                quest.coins = 40;
                quest.reputation = 20;
                village.quests.add(quest);
                return;
            }
        }
        for (RhyVillager master : villagers) {
            boolean trusted = level.players().stream().anyMatch(player -> village.reputation(player) >= 60);
            if (trusted && master.tier() == 3 && CAN_MASTER.contains(master.job()) && village.grandMaster() == null && !has(village, Type.MASTERPIECE)) {
                village.quests.add(masterpiece(village, master, day));
                return;
            }
        }
        if (village.quests.stream().filter(quest -> !quest.isTaken()).count() >= 2) {
            return;
        }
        List<Type> types = new ArrayList<>(village.isHamlet() ? List.of(Type.HUNT, Type.LETTER, Type.WINTER) : List.of(Type.BUILD, Type.HUNT, Type.LETTER, Type.ARROWS, Type.FUEL, Type.MEDICINE, Type.THIEF));
        Collections.shuffle(types, random);
        if (village.food() < 12) {
            types.addFirst(Type.WINTER);
        }
        for (Type type : types) {
            if (has(village, type)) {
                continue;
            }
            Quest quest = create(level, village, villagers, type, day, random);
            if (quest != null) {
                village.quests.add(quest);
                return;
            }
        }
    }

    private static boolean has(Village village, Type type) {
        return village.quests.stream().anyMatch(quest -> quest.type == type);
    }

    /** Makes a quest of this kind, or null if it doesn't make sense in this village right now. */
    public static Quest create(ServerLevel level, Village village, List<RhyVillager> villagers, Type type, long day, Random random) {
        RhyVillager giver = switch (type) {
            case ARROWS -> find(villagers, Job.ARCHER);
            case FUEL -> find(villagers, Job.BLACKSMITH);
            case MEDICINE -> find(villagers, Job.PRIEST);
            case HUNT -> find(villagers, Job.GUARD);
            case THIEF -> find(villagers, Job.BANKER, Job.MERCHANT, Job.INNKEEPER);
            case WINTER -> find(villagers, Job.FARMER, Job.INNKEEPER);
            default -> villagers.getFirst();
        };
        if (giver == null) {
            return null;
        }
        Quest quest = new Quest(village.newQuestId(), type, giver, day + 6);
        switch (type) {
            case ARROWS -> quest.need(Items.FEATHER, 12).need(Items.FLINT, 12).coins = 14;
            case FUEL -> quest.need(Items.COAL, 24).coins = 14;
            case MEDICINE -> {
                if (villagers.stream().noneMatch(villager -> villager.job() == Job.MERCHANT)) {
                    return null;
                }
                quest.need(Items.HONEYCOMB, 3).need(Items.BROWN_MUSHROOM, 6).coins = 8;
                quest.reputation = 12;
            }
            case WINTER -> quest.need(Items.BREAD, 12).need(Items.POTATO, 16).coins = 12;
            case HUNT -> {
                quest.amount = 8 + random.nextInt(3) * 2;
                quest.coins = quest.amount + 8;
            }
            case BUILD -> {
                Kind kind = nextBuilding(village, random);
                quest.about = kind.id();
                quest.coins = 0;
                quest.reputation = 20;
                quest.lastDay = day + 12;
                switch (kind) {
                    case WATCHTOWER -> quest.need(Items.COBBLESTONE, 192).need(Items.OAK_LOG, 24).need(Items.IRON_INGOT, 8);
                    case GARRISON -> quest.need(Items.COBBLESTONE, 256).need(Items.OAK_LOG, 32).need(Items.IRON_INGOT, 12);
                    case FIELD -> quest.need(Items.OAK_LOG, 16).need(Items.WHEAT_SEEDS, 24).need(Items.WATER_BUCKET, 1);
                    default -> quest.need(Items.OAK_LOG, 32).need(Items.COBBLESTONE, 64).need(Items.WHITE_WOOL, 6);
                }
            }
            case LETTER -> {
                VillageMap.Spot spot = VillageMap.of(level).at(village.center(), 100);
                List<VillageMap.Spot> neighbours = spot == null ? List.of() : VillageMap.of(level).neighbours(spot).stream().filter(other -> !isLost(level, other)).toList();
                if (neighbours.isEmpty()) {
                    return null;
                }
                VillageMap.Spot to = neighbours.get(random.nextInt(neighbours.size()));
                quest.target = to.center();
                quest.about = to.name();
                quest.coins = 10 + (int) (Villages.flatDistance(to.center(), village.center()) / 60);
            }
            case THIEF -> {
                RhyVillager suspect = villagers.stream().filter(villager -> villager != giver && !villager.job().fights() && villager.job() != Job.PRIEST).findFirst().orElse(null);
                if (suspect == null) {
                    return null;
                }
                quest.suspect = suspect.getUUID();
                quest.about = suspect.getName().getString();
                quest.coins = 12;
            }
            default -> {
                return null;
            }
        }
        return quest;
    }

    private static RhyVillager find(List<RhyVillager> villagers, Job... jobs) {
        for (Job job : jobs) {
            for (RhyVillager villager : villagers) {
                if (villager.job() == job) {
                    return villager;
                }
            }
        }
        return null;
    }

    private static Kind nextBuilding(Village village, Random random) {
        if (!village.hasBuilding(Kind.WATCHTOWER) && !village.isBuilding(Kind.WATCHTOWER)) {
            return Kind.WATCHTOWER;
        }
        if (!village.hasBuilding(Kind.GARRISON) && !village.isBuilding(Kind.GARRISON) && random.nextBoolean()) {
            return Kind.GARRISON;
        }
        return random.nextInt(3) == 0 ? Kind.FIELD : Kind.HOUSE;
    }

    private static boolean isLost(ServerLevel level, VillageMap.Spot spot) {
        Village known = Villages.of(level).at(spot.center(), 120);
        return known == null ? spot.isAbandoned() : known.isAbandoned();
    }

    public static Quest masterpiece(Village village, RhyVillager master, long day) {
        Quest quest = new Quest(village.newQuestId(), Type.MASTERPIECE, master, day + 60);
        quest.about = master.job().id();
        quest.reputation = 20;
        return switch (master.job()) {
            case BLACKSMITH -> quest.need(Items.DIAMOND, 6).need(Items.NETHERITE_SCRAP, 2).need(Items.LAVA_BUCKET, 1);
            case MERCHANT -> quest.need(Items.EMERALD, 24).need(Items.ENDER_PEARL, 12).need(Items.BLAZE_ROD, 6);
            case PRIEST -> quest.need(Items.GHAST_TEAR, 3).need(Items.GOLDEN_APPLE, 3).need(Items.EXPERIENCE_BOTTLE, 8);
            default -> quest.need(Items.AMETHYST_SHARD, 24).need(Items.DIAMOND, 4).need(Items.ENDER_EYE, 4);
        };
    }

    // Taking and finishing

    public static void accept(ServerPlayer player, Village village, Quest quest) {
        quest.player = player.getUUID();
        long today = Village.today(player.serverLevel());
        quest.lastDay = quest.type == Type.MASTERPIECE ? today + 60 : today + (quest.type == Type.WORKER || quest.type == Type.BUILD ? DAYS * 2 : DAYS);
        if (quest.type == Type.LETTER) {
            ItemStack letter = new ItemStack(Items.PAPER);
            letter.set(DataComponents.CUSTOM_NAME, Component.translatable("item.rhys_villagers.letter", quest.about));
            player.getInventory().placeItemBackInInventory(letter);
        }
        if (Coins.count(player, ModItems.QUEST_BOOK.get()) == 0) {
            Coins.give(player, ModItems.QUEST_BOOK.get(), 1);
        }
        Villages.of(player.serverLevel()).setDirty();
    }

    public static void giveUp(ServerPlayer player, Village village, Quest quest) {
        village.quests.remove(quest);
        village.changeReputation(player, -3);
    }

    /** Hands over what they asked for. */
    public static boolean finish(ServerPlayer player, Village village, Quest quest) {
        if (!quest.isFor(player) || !quest.isReady(player)) {
            return false;
        }
        quest.needs.forEach((item, count) -> Coins.take(player, item, count));
        ServerLevel level = player.serverLevel();
        long today = Village.today(level);
        switch (quest.type) {
            case BUILD -> village.startProject(Kind.valueOf(quest.about.toUpperCase(Locale.ROOT)), today + 3);
            case WINTER -> village.addFood(30);
            case FUEL, ARROWS -> village.villagers(level).stream().filter(villager -> villager.getUUID().equals(quest.giver)).forEach(villager -> villager.addSupplies(10));
            case MASTERPIECE -> {
                quest.working = true;
                quest.lastDay = today + MASTERPIECE_DAYS;
                village.changeReputation(player, 10);
                return true;
            }
            default -> {
            }
        }
        reward(player, village, quest);
        return true;
    }

    /** What the building costs instead of materials. */
    public static int price(Quest quest) {
        return switch (quest.about) {
            case "watchtower" -> 300;
            case "garrison" -> 380;
            case "field" -> 90;
            default -> 180;
        };
    }

    public static boolean payFor(ServerPlayer player, Village village, Quest quest) {
        if (quest.type != Type.BUILD || !Coins.pay(player, price(quest))) {
            return false;
        }
        village.startProject(Kind.valueOf(quest.about.toUpperCase(Locale.ROOT)), Village.today(player.serverLevel()) + 3);
        reward(player, village, quest);
        return true;
    }

    public static void reward(ServerPlayer player, Village village, Quest quest) {
        village.quests.remove(quest);
        Coins.give(player, quest.coins);
        village.changeReputation(player, quest.reputation);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    public static void onKill(ServerPlayer player, LivingEntity monster) {
        for (Village village : Villages.of(player.serverLevel()).all()) {
            for (Quest quest : village.quests) {
                if (quest.type == Type.HUNT && quest.isFor(player) && quest.done < quest.amount && Villages.flatDistance(village.center(), monster.blockPosition()) < Village.RADIUS + 60) {
                    quest.done++;
                    player.displayClientMessage(Component.translatable("message.rhys_villagers.hunt", quest.done, quest.amount), true);
                    Villages.of(player.serverLevel()).setDirty();
                }
            }
        }
    }

    /** The worker quest is over when someone has the job, whoever found them. */
    public static void onJobFilled(ServerLevel level, Village village, Job job, ServerPlayer helper) {
        for (Quest quest : List.copyOf(village.quests)) {
            if (quest.type == Type.WORKER && quest.about.equals(job.id())) {
                village.quests.remove(quest);
                if (helper != null) {
                    reward(helper, village, quest);
                }
            }
        }
    }

    private static void finishMasterpiece(ServerLevel level, Village village, Quest quest) {
        if (!village.residents().containsKey(quest.giver)) {
            village.quests.remove(quest);
            return;
        }
        // If the master is out of sight, it waits until tomorrow.
        village.villagers(level).stream().filter(villager -> villager.getUUID().equals(quest.giver)).findFirst().ifPresent(master -> {
            village.quests.remove(quest);
            village.setGrandMaster(master);
            village.tell(level, Component.translatable("message.rhys_villagers.grand_master", master.getName(), village.name()).withStyle(ChatFormatting.GOLD));
        });
    }

    /** The right village for a letter this player carries, or null. */
    public static Quest letterFor(Player player, ServerLevel level, Village here) {
        return mine(player, level, Type.LETTER).stream().filter(quest -> Villages.flatDistance(quest.target, here.center()) < 120).findFirst().orElse(null);
    }

    public static List<Quest> mine(Player player, ServerLevel level, Type type) {
        List<Quest> quests = new ArrayList<>();
        Villages.of(level).all().forEach(village -> village.quests.stream().filter(quest -> quest.type == type && quest.isFor(player)).forEach(quests::add));
        return quests;
    }

    public static Village villageOf(ServerLevel level, Quest quest) {
        return Villages.of(level).all().stream().filter(village -> village.quests.contains(quest)).findFirst().orElse(null);
    }

    public static void deliver(ServerPlayer player, Village here, Quest quest) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.PAPER) && stack.has(DataComponents.CUSTOM_NAME) && stack.getHoverName().getString().equals(Component.translatable("item.rhys_villagers.letter", quest.about).getString())) {
                stack.shrink(1);
                break;
            }
        }
        Village from = villageOf(player.serverLevel(), quest);
        if (from != null) {
            reward(player, from, quest);
        }
        here.changeReputation(player, 5);
    }

    /** Shows who needs help, and finds someone else to ask if they're gone. */
    public static void mark(Village village, List<RhyVillager> villagers) {
        for (Quest quest : List.copyOf(village.quests)) {
            if (village.residents().containsKey(quest.giver)) {
                continue;
            }
            RhyVillager other = villagers.stream().filter(villager -> !villager.isBaby()).findFirst().orElse(null);
            if (quest.type == Type.MASTERPIECE || !quest.isTaken() || other == null) {
                village.quests.remove(quest);
            } else {
                quest.giver = other.getUUID();
                quest.giverName = other.getName().getString();
            }
        }
        village.quests.removeIf(quest -> quest.type == Type.THIEF && !village.residents().containsKey(quest.suspect));
        for (RhyVillager villager : villagers) {
            villager.setNeedsHelp(village.quests.stream().anyMatch(quest -> !quest.isTaken() && quest.giver.equals(villager.getUUID())));
        }
    }

    /** The quest this villager would talk to this player about, or null. */
    public static Quest from(RhyVillager villager, Player player) {
        Village village = villager.village();
        return village == null ? null : village.quests.stream().filter(quest -> quest.giver.equals(villager.getUUID()) && (!quest.isTaken() || quest.isFor(player))).findFirst().orElse(null);
    }
}
