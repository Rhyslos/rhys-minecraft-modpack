package com.rhyslos.villagers.dialogue;

import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Cartography;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.Quest;
import com.rhyslos.villagers.quests.Quests;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.trade.Coins;
import com.rhyslos.villagers.trade.Goods;
import com.rhyslos.villagers.trade.Order;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** What's true right now: "facts" decide which lines fit, and "words" go into the text. */
public final class Facts {
    /** Every fact a dialogue file can ask about. */
    public static final Set<String> FACTS = new TreeSet<>(Set.of("job", "tier", "mood", "child", "feeling", "knows", "time", "weather", "month", "raid", "food", "hamlet", "attacked", "hurt",
            "quest", "quest_type", "order", "vacancy", "letter", "suspect", "following", "can_follow", "can_settle", "rumour", "neighbour", "repair", "water", "guest", "player_hurt", "coins", "trades", "learning", "medicine", "building", "atlas", "linking", "remembers", "ruin", "ruin_news"));
    /** Every {word} a dialogue file can use. */
    public static final Set<String> WORDS = new TreeSet<>(Set.of("player", "name", "job", "village", "vacancy", "quest_needs", "quest_about", "quest_coins", "quest_amount", "quest_done", "quest_days", "quest_price", "quest_giver",
            "order", "order_left", "order_days", "neighbour", "neighbour_direction", "neighbour_distance", "rumour_place", "rumour_job", "repair_price", "heal_price", "learning", "stolen", "medicine_offer", "helper", "building", "copy_price", "link_price", "ruin", "ruin_direction"));

    public final Map<String, String> facts = new HashMap<>();
    public final Map<String, String> words = new HashMap<>();

    public Facts(ServerPlayer player, RhyVillager villager) {
        ServerLevel level = player.serverLevel();
        Village village = villager.village();
        long day = Village.today(level);
        FACTS.forEach(fact -> facts.put(fact, "no"));
        WORDS.forEach(word -> words.put(word, "?"));

        facts.put("job", villager.job().id());
        facts.put("tier", String.valueOf(villager.tier()));
        facts.put("mood", villager.mood().id());
        yes("child", villager.isBaby());
        yes("hurt", villager.getHealth() < villager.getMaxHealth() * 0.6F);
        yes("player_hurt", player.getHealth() < player.getMaxHealth() || player.hasEffect(MobEffects.POISON));
        long time = level.getDayTime() % 24000;
        facts.put("time", time < 5000 ? "morning" : time < 11000 ? "day" : time < 13500 ? "evening" : "night");
        facts.put("weather", level.isThundering() ? "storm" : level.isRaining() ? "rain" : "clear");
        facts.put("month", Calendar.isRunning() ? Calendar.month(level).id() : "none");
        facts.put("knows", villager.knows(player));
        int coins = Coins.count(player);
        facts.put("coins", coins == 0 ? "none" : coins < 100 ? "some" : "many");
        Goods.Shop shop = Goods.of(villager.job());
        yes("trades", !villager.isBaby() && !(shop.sells().isEmpty() && shop.buys().isEmpty()));

        words.put("player", player.getName().getString());
        words.put("name", villager.getName().getString());
        words.put("job", jobName(villager.job()));
        words.put("stolen", String.valueOf(Quests.STOLEN));
        words.put("medicine_offer", String.valueOf(Quests.MEDICINE_OFFER));

        Cartography.Atlases atlases = Cartography.atlases();
        int carried = atlases == null ? 0 : atlases.count(player);
        facts.put("atlas", carried == 0 ? "no" : carried == 1 || !atlases.canLink() ? "one" : "several");
        yes("linking", atlases != null && atlases.canLink());
        words.put("copy_price", String.valueOf(Talk.copyPrice(player)));
        words.put("link_price", String.valueOf(Talk.LINK_PRICE));

        ItemStack held = player.getMainHandItem();
        yes("repair", villager.job() == Job.BLACKSMITH && Goods.canRepair(held));
        words.put("repair_price", String.valueOf(Goods.repairPrice(held)));
        words.put("heal_price", String.valueOf(healPrice(player)));
        yes("water", player.getInventory().items.stream().anyMatch(stack -> stack.is(Items.GLASS_BOTTLE) || stack.is(Items.BUCKET)));

        if (villager.learning() != Job.NONE) {
            facts.put("learning", villager.learning().id());
            words.put("learning", jobName(villager.learning()));
        }
        yes("following", villager.isFollowing(player));
        Village here = Villages.of(level).at(villager.blockPosition(), Village.RADIUS);
        yes("can_settle", villager.isFollowing(player) && here != null && here.isSafe() && !here.id().equals(villager.villageId()));
        if (here != null && village == null) {
            village = here;
        }
        if (village == null) {
            facts.put("feeling", "neutral");
            facts.put("food", "enough");
            words.put("village", "this place");
            return;
        }
        words.put("village", village.name());
        facts.put("feeling", Village.feeling(village.reputation(player)));
        facts.put("food", village.food() < 12 ? "low" : village.food() > 80 ? "plenty" : "enough");
        yes("hamlet", village.isHamlet());
        yes("raid", village.isUnderAttack());
        yes("attacked", village.wasAttacked(day));
        yes("guest", village.isGuest(player, level.getDayTime()));
        village.vacancies().keySet().stream().findFirst().ifPresent(job -> {
            facts.put("vacancy", job.id());
            words.put("vacancy", jobName(job));
        });
        village.nextProject().ifPresent(kind -> {
            facts.put("building", kind.id());
            words.put("building", kind.title().getString().toLowerCase(Locale.ROOT));
        });

        Quest quest = Quests.from(villager, player);
        if (quest != null) {
            facts.put("quest", !quest.isTaken() ? "offer" : quest.working ? "working" : quest.isReady(player) ? "ready" : "waiting");
            facts.put("quest_type", quest.type.id());
            describe(quest, day);
        }
        Quest stolen = suspectedOf(villager, player, village);
        if (stolen != null) {
            facts.put("suspect", "yes");
            words.put("quest_giver", stolen.giverName);
        }
        Quest letter = Quests.letterFor(player, level, village);
        if (letter != null) {
            facts.put("letter", "yes");
            words.put("quest_giver", letter.giverName);
        }
        Village home = village;
        yes("medicine", villager.job() == Job.MERCHANT && home.quests.stream().anyMatch(q -> q.type == Quest.Type.MEDICINE && q.isFor(player) && q.isReady(player)));

        for (Order order : village.orders) {
            if (order.player().equals(player.getUUID()) && order.job() == villager.job()) {
                boolean ready = order.ready() <= day;
                if (ready || !facts.get("order").equals("ready")) {
                    facts.put("order", ready ? "ready" : "waiting");
                    words.put("order", order.item().getHoverName().getString());
                    words.put("order_left", String.valueOf(order.left()));
                    words.put("order_days", String.valueOf(Math.max(order.ready() - day, 0)));
                }
            }
        }

        // A villager goes along to an empty job, or to bring an abandoned village back to life.
        boolean wanted = Quests.mine(player, level, Quest.Type.WORKER).stream().anyMatch(q -> {
            Village asking = Quests.villageOf(level, q);
            return asking != home && (villager.job() == Job.NONE || villager.job().id().equals(q.about));
        });
        boolean lost = Villages.of(level).all().stream().anyMatch(other -> other.isAbandoned() && other != home && Villages.flatDistance(other.center(), home.center()) < 3000);
        yes("can_follow", !villager.isBaby() && !villager.isFollowing(player) && village.reputation(player) >= 0 && (wanted || lost && (villager.job() == Job.NONE || village.reputation(player) >= 15)));

        VillageMap map = VillageMap.of(level);
        VillageMap.Spot spot = map.at(village.center(), 260);
        List<VillageMap.Spot> neighbours = spot == null ? List.of() : map.neighbours(spot);
        if (!neighbours.isEmpty()) {
            VillageMap.Spot next = neighbours.get(villager.getRandom().nextInt(neighbours.size()));
            facts.put("neighbour", "yes");
            words.put("neighbour", next.name());
            words.put("neighbour_direction", direction(village.center(), next.center()));
            words.put("neighbour_distance", String.valueOf(Math.round(Villages.flatDistance(village.center(), next.center()) / 50) * 50));
        }
        rumour(level, village, map);
        ruins(level, player, villager, village, map, neighbours);
    }

    /** A village close by where nobody lives any more, and whether the player has made it safe again. */
    private void ruins(ServerLevel level, ServerPlayer player, RhyVillager villager, Village village, VillageMap map, List<VillageMap.Spot> neighbours) {
        Villages villages = Villages.of(level);
        for (VillageMap.Spot spot : neighbours) {
            Village known = villages.at(spot.center(), 100);
            if (known == null ? spot.isAbandoned() : known.isAbandoned() && !known.isSafe()) {
                ruin(known == null ? spot.name() : known.name(), village.center(), spot.center());
            }
        }
        Village saved = savedBy(player, village);
        if (saved != null) {
            ruin(saved.name(), village.center(), saved.center());
            facts.put("ruin_news", villager.job() == Job.PRIEST || !village.has(Job.PRIEST) ? "elder" : "yes");
        }
    }

    private void ruin(String name, BlockPos from, BlockPos to) {
        facts.put("ruin", "yes");
        words.put("ruin", name);
        words.put("ruin_direction", direction(from, to));
    }

    /** The empty village this player has cleared and not told anyone about yet, or null. */
    public static Village savedBy(ServerPlayer player, Village village) {
        return Villages.of(player.serverLevel()).all().stream().filter(other -> other.isHero(player) && Villages.flatDistance(other.center(), village.center()) < 4000)
                .min(Comparator.comparingDouble(other -> Villages.flatDistance(other.center(), village.center()))).orElse(null);
    }

    private void rumour(ServerLevel level, Village village, VillageMap map) {
        if (village.grandMaster() != null) {
            facts.put("rumour", "here");
            words.put("rumour_job", jobName(village.grandMaster()));
            words.put("rumour_place", village.name());
            return;
        }
        VillageMap.Master found = map.nearestGrandMaster(level, village.center());
        if (found == null) {
            return;
        }
        // The closer you get, the more people know.
        double distance = Villages.flatDistance(found.center(), village.center());
        String direction = direction(village.center(), found.center());
        facts.put("rumour", distance < 1300 ? "close" : distance < 3200 ? "some_way" : "far");
        words.put("rumour_job", jobName(found.grandMasterJob()));
        words.put("rumour_place", distance < 1300 ? found.name() + ", " + direction + " of here" : direction + " of here");
    }

    private void describe(Quest quest, long day) {
        words.put("quest_needs", quest.needsText().getString());
        words.put("quest_about", quest.aboutText().getString().toLowerCase(Locale.ROOT));
        if (quest.type == Quest.Type.LETTER || quest.type == Quest.Type.THIEF) {
            words.put("quest_about", quest.about);
        }
        words.put("quest_coins", String.valueOf(quest.coins));
        words.put("quest_amount", String.valueOf(quest.amount));
        words.put("quest_done", String.valueOf(quest.done));
        words.put("quest_days", String.valueOf(Math.max(quest.lastDay - day, 0)));
        words.put("quest_price", String.valueOf(Quests.price(quest)));
        words.put("quest_giver", quest.giverName);
    }

    public static Quest suspectedOf(RhyVillager villager, ServerPlayer player, Village village) {
        return village.quests.stream().filter(quest -> quest.type == Quest.Type.THIEF && quest.isFor(player) && villager.getUUID().equals(quest.suspect)).findFirst().orElse(null);
    }

    public static int healPrice(ServerPlayer player) {
        return Math.max((int) Math.ceil((player.getMaxHealth() - player.getHealth()) / 4), 1);
    }

    private void yes(String fact, boolean is) {
        facts.put(fact, is ? "yes" : "no");
    }

    private static String jobName(Job job) {
        return Component.translatable("job.rhys_villagers." + job.id()).getString().toLowerCase(Locale.ROOT);
    }

    public static String direction(BlockPos from, BlockPos to) {
        double turn = Math.atan2(to.getZ() - from.getZ(), to.getX() - from.getX());
        String[] names = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
        return names[Math.floorMod((int) Math.round(turn / (Math.PI / 4)), 8)];
    }
}
