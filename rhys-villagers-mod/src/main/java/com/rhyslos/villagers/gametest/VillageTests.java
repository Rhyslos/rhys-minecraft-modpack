package com.rhyslos.villagers.gametest;

import com.rhyslos.villagers.trade.Order;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.shared.Cartography;
import com.rhyslos.rhylib.shared.Places;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.dialogue.Dialogue;
import com.rhyslos.villagers.dialogue.Facts;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.Quest;
import com.rhyslos.villagers.quests.Quests;
import com.rhyslos.villagers.registry.ModEntities;
import com.rhyslos.villagers.registry.ModItems;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.trade.Coins;
import com.rhyslos.villagers.trade.Goods;
import com.rhyslos.villagers.trade.Trading;
import com.rhyslos.villagers.village.Ruins;
import com.rhyslos.villagers.village.Buildings;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.VillageEvents;
import com.rhyslos.villagers.village.Villages;
import com.rhyslos.villagers.registry.ModBlocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.rhyslos.villagers.gametest.TestHelp.BASE;
import static com.rhyslos.villagers.gametest.TestHelp.player;

@GameTestHolder(Villagers.MOD_ID)
@PrefixGameTestTemplate(false)
public class VillageTests {
    private static Village village(GameTestHelper helper) {
        Village village = new Village(UUID.randomUUID(), "Testham", helper.absolutePos(BASE), Village.today(helper.getLevel()));
        Villages.of(helper.getLevel()).add(village);
        return village;
    }

    private static RhyVillager villager(GameTestHelper helper, Village village, Job job, int tier) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        RhyVillager villager = village.spawn(helper.getLevel(), helper.absolutePos(BASE), false);
        villager.setJob(job, tier);
        village.update(villager);
        return villager;
    }

    private static Quest quest(GameTestHelper helper, Village village, Quest.Type type, ServerPlayer player, RhyVillager... villagers) {
        Quest quest = Quests.create(helper.getLevel(), village, List.of(villagers), type, Village.today(helper.getLevel()), new Random(1));
        helper.assertTrue(quest != null, "No " + type + " quest");
        village.quests.add(quest);
        Quests.accept(player, village, quest);
        return quest;
    }

    /** Answers with the reply that goes to this topic or does this action. */
    private static void answer(GameTestHelper helper, ServerPlayer player, RhyVillager villager, String topicOrAction) {
        Dialogue.Reply reply = Talk.replies(player).stream().filter(r -> r.topic().equals(topicOrAction) || r.action().equals(topicOrAction)).findFirst().orElse(null);
        helper.assertTrue(reply != null, "Can't answer " + topicOrAction + ", only " + Talk.replies(player));
        Talk.reply(player, villager, reply);
    }

    @GameTest(template = "empty")
    public static void villagesSurviveMissingMods(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        Village village = new Village(UUID.randomUUID(), "Test", BlockPos.ZERO, 0);
        village.orders.add(new Order(UUID.randomUUID(), Job.BLACKSMITH, new ItemStack(Items.IRON_SWORD), 5, 3));
        village.orders.add(new Order(UUID.randomUUID(), Job.BLACKSMITH, ItemStack.EMPTY, 5, 3));
        village.residents().put(UUID.randomUUID(), new Village.Resident("Ola", Job.PRIEST, false));
        Village loaded = Village.load(village.save(registries), registries);
        helper.assertTrue(loaded.orders.size() == 1, "an order for something that's gone should be dropped, got " + loaded.orders);
        helper.assertTrue(loaded.has(Job.PRIEST), "people should keep their jobs");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void normalVillagersAreReplaced(GameTestHelper helper) {
        village(helper);
        Villager old = helper.spawn(EntityType.VILLAGER, BASE);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(old.isRemoved(), "The old villager is still here");
            List<RhyVillager> found = helper.getLevel().getEntitiesOfClass(RhyVillager.class, new AABB(helper.absolutePos(BASE)).inflate(4));
            helper.assertTrue(found.size() == 1 && found.getFirst().hasCustomName() && found.getFirst().job() == Job.FARMER, "Got " + found);
            helper.succeed();
        });
    }

    // Money

    @GameTest(template = "empty")
    public static void buyingAndSelling(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager smith = villager(helper, village, Job.BLACKSMITH, 1);
        ServerPlayer player = player(helper, Items.AIR);
        Goods.Good good = Goods.sells(smith).getFirst();
        int before = smith.stock.get(good.key());
        helper.assertFalse(Trading.buy(player, smith, good), "Bought without coins");
        Coins.give(player, 100);
        helper.assertTrue(Trading.buy(player, smith, good) && Coins.count(player) == 100 - good.price() && Coins.count(player, good.item()) == good.count(), "Buying went wrong");
        helper.assertTrue(smith.stock.get(good.key()) == before - 1, "The stock didn't go down");

        Goods.Good iron = Goods.of(Job.BLACKSMITH).buys().stream().filter(g -> g.item() == Items.RAW_IRON).findFirst().orElseThrow();
        Coins.give(player, Items.RAW_IRON, 64);
        int first = Goods.worth(smith, iron);
        int sold = 0;
        while (Trading.sell(player, smith, iron)) {
            sold++;
        }
        helper.assertTrue(sold == iron.limit() && Goods.worth(smith, iron) < first, "Sold " + sold + " for " + Goods.worth(smith, iron));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bankerHasALimit(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager banker = villager(helper, village, Job.BANKER, 1);
        ServerPlayer player = player(helper, Items.AIR);
        Coins.give(player, Items.GOLD_NUGGET, 640);
        Goods.Good nuggets = Goods.of(Job.BANKER).buys().getFirst();
        for (int i = 0; i < 100; i++) {
            Trading.sell(player, banker, nuggets);
        }
        helper.assertTrue(Coins.count(player) == VillagersConfig.BANKER_COINS_PER_DAY.get(), "Got " + Coins.count(player) + " coins");
        helper.succeed();
    }

    /** Nobody can buy something in one place and sell it for more in another, even where they're loved. */
    @GameTest(template = "empty")
    public static void noFreeMoney(GameTestHelper helper) {
        Map<Item, Double> cheapest = new HashMap<>();
        for (Job job : Job.values()) {
            for (List<Goods.Good> list : List.of(Goods.of(job).sells(), Goods.of(job).orders())) {
                list.forEach(good -> cheapest.merge(good.item(), Math.max(Math.ceil(good.price() * 0.8 - 0.01), 1) / good.count(), Math::min));
            }
        }
        helper.assertTrue(cheapest.size() > 40, "Only " + cheapest.size() + " things for sale");
        StringBuilder wrong = new StringBuilder();
        for (Job job : Job.values()) {
            Goods.of(job).buys().forEach(good -> {
                double worth = (double) good.price() / good.count();
                if (cheapest.getOrDefault(good.item(), 1e9) <= worth) {
                    wrong.append(job.id()).append(' ').append(good.key()).append(" pays ").append(worth).append(" but it costs ").append(cheapest.get(good.item())).append("; ");
                }
            });
        }
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orders(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager smith = villager(helper, village, Job.BLACKSMITH, 4);
        ServerPlayer player = player(helper, Items.AIR);
        Goods.Good sword = Goods.orders(smith).stream().filter(good -> good.price() == 1000).findFirst().orElseThrow();
        Coins.give(player, 1000);
        helper.assertTrue(Trading.order(player, smith, sword) && Coins.count(player) == 500, "Paid " + (1000 - Coins.count(player)));
        helper.assertTrue(Trading.collect(player, smith) == 0, "It was ready at once");
        long today = Village.today(helper.getLevel());
        helper.getLevel().getServer().overworld().setDayTime(helper.getLevel().getDayTime() + 24000L * sword.days());
        int collected = Trading.collect(player, smith);
        helper.getLevel().getServer().overworld().setDayTime(helper.getLevel().getDayTime() - 24000L * sword.days());
        helper.assertTrue(collected == 1 && Coins.count(player) == 0 && Coins.count(player, sword.item()) == 1, "Collected " + collected);

        // Forgetting about one costs reputation.
        Coins.give(player, 500);
        Trading.order(player, smith, sword);
        int before = village.reputation(player);
        village.newDay(helper.getLevel(), today + sword.days() + 11);
        helper.assertTrue(village.orders.isEmpty() && village.reputation(player) == before - 10, "Reputation went from " + before + " to " + village.reputation(player));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reputationChangesPrices(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager smith = villager(helper, village, Job.BLACKSMITH, 2);
        ServerPlayer player = player(helper, Items.AIR);
        Goods.Good good = Goods.sells(smith).stream().filter(g -> g.price() >= 10).findFirst().orElseThrow();
        int normal = Goods.price(smith, player, good);
        village.changeReputation(player, 70);
        int loved = Goods.price(smith, player, good);
        smith.hurt(player.damageSources().playerAttack(player), 1);
        helper.assertTrue(village.reputation(player) == 66, "Hitting someone gave " + village.reputation(player));
        village.changeReputation(player, -100);
        int disliked = Goods.price(smith, player, good);
        helper.assertTrue(loved < normal && normal < disliked, loved + " " + normal + " " + disliked);
        helper.succeed();
    }

    // Dialogue

    @GameTest(template = "empty")
    public static void dialogueFilesAreFine(GameTestHelper helper) {
        Map<String, Dialogue.Topic> topics = Dialogue.topics();
        helper.assertTrue(topics.size() >= 50, "Only read " + topics.size() + " topics");
        StringBuilder wrong = new StringBuilder();
        Pattern word = Pattern.compile("\\{([a-z_]+)}");
        topics.forEach((name, topic) -> {
            List<Dialogue.When> whens = new ArrayList<>(topic.lines().stream().map(Dialogue.Line::when).toList());
            whens.addAll(topic.replies().stream().map(Dialogue.Reply::when).toList());
            whens.forEach(when -> when.facts().keySet().stream().filter(fact -> !Facts.FACTS.contains(fact)).forEach(fact -> wrong.append(name).append(" asks about ").append(fact).append("; ")));
            List<String> texts = new ArrayList<>(topic.lines().stream().flatMap(line -> line.says().stream()).toList());
            topic.replies().forEach(reply -> {
                texts.add(reply.text());
                if (!reply.topic().isEmpty() && !reply.topic().equals("quest") && !topics.containsKey(reply.topic())) {
                    wrong.append(name).append(" goes to ").append(reply.topic()).append("; ");
                }
                if (!reply.action().isEmpty() && !Talk.ACTIONS.contains(reply.action())) {
                    wrong.append(name).append(" does ").append(reply.action()).append("; ");
                }
            });
            for (String text : texts) {
                for (Matcher matcher = word.matcher(text); matcher.find(); ) {
                    if (!Facts.WORDS.contains(matcher.group(1))) {
                        wrong.append(name).append(" uses {").append(matcher.group(1)).append("}; ");
                    }
                }
            }
            if (topic.replies().isEmpty() || topic.lines().isEmpty()) {
                wrong.append(name).append(" is empty; ");
            }
        });
        for (Quest.Type type : Quest.Type.values()) {
            if (!topics.containsKey("quest_" + type.id())) {
                wrong.append("nothing to say about ").append(type.id()).append("; ");
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** Every job, tier, feeling and age always has something to say about everything, without empty {words}. */
    @GameTest(template = "empty")
    public static void everyoneHasSomethingToSay(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager villager = villager(helper, village, Job.FARMER, 1);
        ServerPlayer player = player(helper, Items.AIR);
        for (Job job : Job.values()) {
            for (int tier = 1; tier <= 4; tier++) {
                villager.setJob(job, Math.min(tier, 3));
                for (int reputation : new int[]{-120, 70, 30, 100}) {
                    village.changeReputation(player, reputation);
                    Map<String, String> facts = new Facts(player, villager).facts;
                    Dialogue.topics().forEach((name, topic) -> {
                        if (!name.startsWith("quest_")) {
                            helper.assertFalse(Dialogue.say(topic, facts, Set.of(), villager.getRandom()).equals("..."), job + " has nothing to say about " + name);
                        }
                        helper.assertTrue(name.startsWith("quest_") || !Dialogue.replies(topic, facts, Set.of()).isEmpty(), "No answers to " + name);
                    });
                    for (int i = 0; i < 20; i++) {
                        Facts now = new Facts(player, villager);
                        String said = Dialogue.fill(Dialogue.say(Dialogue.topics().get("hello"), now.facts, Set.of(), villager.getRandom()), now.words);
                        helper.assertFalse(said.contains("{") || said.contains("?,") || said.contains(" ? "), said);
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void conversation(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager farmer = villager(helper, village, Job.FARMER, 1);
        ServerPlayer player = player(helper, Items.AIR);
        long day = helper.getLevel().getDayTime();
        for (int i = 0; i < 3; i++) {
            helper.getLevel().setDayTime(day + i * 24000L);
            Talk.start(player, farmer);
        }
        helper.getLevel().setDayTime(day);
        helper.assertTrue(farmer.isTalking() && farmer.knows(player).equals("acquaintance"), "Knows them as " + farmer.knows(player));
        answer(helper, player, farmer, "chat");
        answer(helper, player, farmer, "yourself");
        answer(helper, player, farmer, "thanks");
        int reputation = village.reputation(player);
        helper.assertTrue(reputation == 2 && farmer.memories(player).contains("kind"), "Being kind gave " + reputation);
        answer(helper, player, farmer, "chat");
        answer(helper, player, farmer, "yourself");
        helper.assertFalse(Talk.replies(player).stream().anyMatch(reply -> reply.topic().equals("thanks")), "Can be kind twice");
        Talk.leave(player);
        helper.assertFalse(farmer.isTalking(), "Still talking");
        helper.succeed();
    }

    // Quests

    @GameTest(template = "empty")
    public static void thiefHasThreeEndings(GameTestHelper helper) {
        for (String ending : List.of("turn_in_thief", "pay_for_thief", "share_with_thief")) {
            Village village = village(helper);
            RhyVillager banker = villager(helper, village, Job.BANKER, 1);
            RhyVillager farmer = villager(helper, village, Job.FARMER, 1);
            ServerPlayer player = player(helper, Items.AIR);
            Coins.give(player, 50);
            quest(helper, village, Quest.Type.THIEF, player, banker, farmer);
            Talk.start(player, farmer);
            answer(helper, player, farmer, "thief");
            answer(helper, player, farmer, ending);
            int coins = Coins.count(player) - 50;
            int reputation = village.reputation(player);
            boolean right = switch (ending) {
                case "turn_in_thief" -> coins == 12 && reputation == 6 && farmer.job() == Job.NONE && village.vacancies().containsKey(Job.FARMER);
                case "pay_for_thief" -> coins == -20 && reputation == 18 && farmer.job() == Job.FARMER;
                default -> coins == 15 && reputation == -12 && farmer.job() == Job.FARMER;
            };
            helper.assertTrue(right && village.quests.isEmpty(), ending + " gave " + coins + " coins and " + reputation + " reputation");
            banker.discard();
            farmer.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void medicineCanBeSold(GameTestHelper helper) {
        for (boolean sell : new boolean[]{false, true}) {
            Village village = village(helper);
            RhyVillager priest = villager(helper, village, Job.PRIEST, 1);
            RhyVillager merchant = villager(helper, village, Job.MERCHANT, 1);
            ServerPlayer player = player(helper, Items.AIR);
            Quest quest = quest(helper, village, Quest.Type.MEDICINE, player, priest, merchant);
            Talk.start(player, priest);
            answer(helper, player, priest, "quest");
            helper.assertFalse(Talk.replies(player).stream().anyMatch(reply -> reply.action().equals("finish_quest")), "Done without bringing anything");
            quest.needs.forEach((item, count) -> Coins.give(player, item, count));
            Talk.start(player, sell ? merchant : priest);
            answer(helper, player, sell ? merchant : priest, sell ? "medicine_offer" : "quest");
            answer(helper, player, sell ? merchant : priest, sell ? "sell_medicine" : "finish_quest");
            helper.assertTrue(Coins.count(player) == (sell ? 25 : 8) && village.reputation(player) == (sell ? -15 : 12) && Coins.count(player, Items.HONEYCOMB) == 0, "Got " + Coins.count(player) + " coins and " + village.reputation(player));
            priest.discard();
            merchant.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyJobsAreFilled(GameTestHelper helper) {
        Village village = village(helper);
        ServerLevel level = helper.getLevel();
        long today = Village.today(level);
        RhyVillager smith = villager(helper, village, Job.BLACKSMITH, 3);
        RhyVillager child = villager(helper, village, Job.NONE, 1);
        for (int day = 0; day < 2; day++) {
            child.watch(Job.BLACKSMITH);
        }
        smith.kill();
        helper.assertTrue(village.vacancies().containsKey(Job.BLACKSMITH), "The job isn't empty");
        Quests.offerMore(level, village, today);
        helper.assertTrue(village.quests.stream().anyMatch(quest -> quest.type == Quest.Type.WORKER), "Nobody asks for a new smith");
        village.newDay(level, today + 11);
        helper.assertTrue(child.job() == Job.NONE, "Took over too early");
        village.newDay(level, today + 12);
        helper.assertTrue(child.job() == Job.BLACKSMITH && child.tier() == 2, child.job() + " " + child.tier());
        helper.assertTrue(village.quests.stream().noneMatch(quest -> quest.type == Quest.Type.WORKER), "Still asking for a smith");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bringingANewWorker(GameTestHelper helper) {
        Village asking = village(helper);
        Village other = village(helper);
        ServerPlayer player = player(helper, Items.AIR);
        ServerLevel level = helper.getLevel();
        RhyVillager farmer = villager(helper, asking, Job.FARMER, 1);
        asking.vacancies().put(Job.PRIEST, Village.today(level));
        Quests.offerMore(level, asking, Village.today(level));
        Quests.accept(player, asking, asking.quests.getFirst());
        RhyVillager priest = villager(helper, other, Job.PRIEST, 2);
        Talk.start(player, priest);
        answer(helper, player, priest, "follow");
        answer(helper, player, priest, "follow_yes");
        helper.assertTrue(priest.isFollowing(player), "Doesn't follow");
        asking.settle(level, priest, player);
        helper.assertTrue(asking.has(Job.PRIEST) && !other.has(Job.PRIEST) && asking.vacancies().isEmpty() && asking.quests.isEmpty(), "Not settled");
        helper.assertTrue(Coins.count(player) == 40 && asking.reputation(player) == 20 && priest.tier() == 2 && !priest.isFollowing(player), "Got " + Coins.count(player));
        farmer.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void becomingAGrandMaster(GameTestHelper helper) {
        Village village = village(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, Items.AIR);
        RhyVillager smith = villager(helper, village, Job.BLACKSMITH, 3);
        Quest quest = Quests.masterpiece(village, smith, Village.today(level));
        village.quests.add(quest);
        Quests.accept(player, village, quest);
        quest.needs.forEach((item, count) -> Coins.give(player, item, count));
        helper.assertTrue(Quests.finish(player, village, quest) && smith.tier() == 3, "Didn't start");
        village.newDay(level, Village.today(level) + 5);
        helper.assertTrue(smith.tier() == 4 && village.grandMaster() == Job.BLACKSMITH && !Goods.orders(smith).isEmpty(), "Tier " + smith.tier());
        smith.kill();
        helper.assertTrue(village.grandMaster() == null, "Still remembered as a Grand Master");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lettersAndPromises(GameTestHelper helper) {
        Village from = village(helper);
        Village to = village(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, Items.AIR);
        RhyVillager farmer = villager(helper, from, Job.FARMER, 1);
        for (int i = 0; i < 2; i++) {
            Quest quest = new Quest(from.newQuestId(), Quest.Type.LETTER, farmer, Village.today(level) + 5);
            quest.target = to.center();
            quest.about = to.name();
            quest.coins = 10;
            from.quests.add(quest);
            Quests.accept(player, from, quest);
            if (i == 0) {
                helper.assertTrue(player.getInventory().countItem(Items.PAPER) == 1 && Coins.count(player, ModItems.QUEST_BOOK.get()) == 1, "No letter or quest book");
                Quests.deliver(player, to, Quests.letterFor(player, level, to));
                helper.assertTrue(Coins.count(player) == 10 && player.getInventory().countItem(Items.PAPER) == 0 && from.reputation(player) == 8 && to.reputation(player) == 5, "Delivering went wrong");
            } else {
                from.newDay(level, Village.today(level) + Quests.DAYS + 1);
                helper.assertTrue(from.quests.stream().noneMatch(q -> q.type == Quest.Type.LETTER && q.isTaken()) && from.reputation(player) == 0, "Breaking a promise left " + from.reputation(player));
            }
        }
        helper.succeed();
    }

    // Village life

    @GameTest(template = "empty")
    public static void childrenNeedFoodAndBeds(GameTestHelper helper) {
        Village village = village(helper);
        ServerLevel level = helper.getLevel();
        villager(helper, village, Job.GUARD, 1);
        villager(helper, village, Job.GUARD, 1);
        village.addFood(200);
        // More beds than people, counting other tests' villages, which don't have any.
        for (int i = 0; i < 40; i++) {
            village.newDay(level, Village.today(level));
        }
        helper.assertTrue(village.population() == 2, "A child was born without a bed");
        Buildings.build(level, Buildings.Kind.HOUSE, helper.absolutePos(new BlockPos(0, 0, 0)));
        helper.runAfterDelay(2, () -> {
            village.addFood(200);
            helper.assertBlockPresent(Blocks.WHITE_BED, new BlockPos(1, 1, 1));
            helper.succeed();
        });
    }

    /** Every building stands, and there's room for its owner to work. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everyBuildingWorks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int i = 0;
        for (Buildings.Kind kind : Buildings.Kind.values()) {
            if (kind.isByWater()) {
                continue;
            }
            BlockPos corner = helper.absolutePos(BASE).offset(4000 + 40 * i++, 0, 0);
            BlockPos work = Buildings.build(level, kind, corner);
            helper.assertTrue(level.getBlockState(work).getCollisionShape(level, work).isEmpty() && level.getBlockState(work.above()).getCollisionShape(level, work.above()).isEmpty(), kind + ": no room to work");
            helper.assertTrue(Buildings.box(kind, corner).inflatedBy(2).isInside(work), kind + ": works outside");
        }
        helper.succeed();
    }

    /** What falls down in an empty village comes back exactly as it was, apart from where someone has built something. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ruinsAreMended(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (Rotation turn : Rotation.values()) {
            BlockPos corner = helper.absolutePos(BASE).offset(6000 + turn.ordinal() * 64, 0, 0);
            Buildings.buildPart(level, BoundingBox.infinite(), Buildings.Kind.TAVERN, corner, Buildings.Style.PLAIN, turn);
            BoundingBox box = Buildings.box(Buildings.Kind.TAVERN, corner, turn);
            BlockPos work = Buildings.Kind.TAVERN.workplace(corner, turn);
            helper.assertTrue(box.isInside(work) && level.getBlockState(work).getCollisionShape(level, work).isEmpty(), "No room to work when it's turned " + turn);
            Map<BlockPos, BlockState> before = new HashMap<>();
            BlockPos.betweenClosedStream(box).forEach(pos -> before.put(pos.immutable(), level.getBlockState(pos)));
            List<LevelChunk> chunks = ChunkPos.rangeClosed(new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())), new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ()))).map(pos -> level.getChunk(pos.x, pos.z)).toList();
            chunks.forEach(chunk -> Ruins.decay(level, chunk, List.of(box)));
            List<BlockPos> broken = before.keySet().stream().filter(pos -> level.getBlockState(pos) != before.get(pos)).toList();
            helper.assertTrue(broken.size() > 60, "Only " + broken.size() + " blocks fell down");
            BlockPos own = broken.getFirst();
            level.setBlockAndUpdate(own, Blocks.DIAMOND_BLOCK.defaultBlockState());
            chunks.forEach(chunk -> Ruins.mend(level, chunk, 0.5, Integer.MAX_VALUE));
            int half = chunks.stream().mapToInt(Ruins::left).sum();
            helper.assertTrue(half > broken.size() * 0.3 && half < broken.size() * 0.75, half + " of " + broken.size() + " are left halfway");
            chunks.forEach(chunk -> Ruins.mend(level, chunk, 1, Integer.MAX_VALUE));
            helper.assertTrue(level.getBlockState(own).is(Blocks.DIAMOND_BLOCK), "Someone's own block was taken away");
            long wrong = broken.stream().filter(pos -> !pos.equals(own) && !level.getBlockState(pos).is(before.get(pos).getBlock())).count();
            helper.assertTrue(wrong == 0, wrong + " blocks didn't come back");
        }
        helper.succeed();
    }

    /** Skeletons keep people away. When they're gone and an elder knows, people move back after ten days. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ruinsComeBackToLife(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Village ruin = village(helper);
        ruin.setAbandoned(true);
        ServerPlayer player = player(helper, Items.AIR);
        int before = ruin.reputation(player);
        ruin.hauntedForTest(player);
        helper.assertTrue(ruin.isSafe() && ruin.isHero(player), "It isn't safe after the skeletons are gone");
        ruin.tellNeighbours(level);
        helper.assertTrue(!ruin.isHero(player) && ruin.reputation(player) == before + 20, "Nobody was thanked");
        helper.assertTrue(ruin.isAbandoned() && !ruin.isMending(), "They were back too early");
        ruin.revive(level);
        helper.assertTrue(!ruin.isAbandoned() && ruin.isMending() && ruin.mended(level) < 0.2, "Nobody moved back");
        helper.succeed();
    }

    /** A shovel turns a dirt slab into a path, and every step up a road is the same height. */
    @GameTest(template = "empty")
    public static void pathSlabs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.DIRT_SLAB.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        BlockPos real = helper.absolutePos(pos);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(real.getCenter(), Direction.UP, real, false)));
        helper.assertBlockPresent(ModBlocks.DIRT_PATH_SLAB.get(), pos);
        helper.assertTrue(level.getBlockState(real).getCollisionShape(level, real).max(Direction.Axis.Y) == 7 / 16.0, "The slab has the wrong height");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void farmersHarvest(GameTestHelper helper) {
        Village village = village(helper);
        RhyVillager farmer = villager(helper, village, Job.FARMER, 1);
        helper.getLevel().setDayTime(helper.getLevel().getDayTime() / 24000 * 24000 + 3000);
        BlockPos soil = new BlockPos(5, 0, 5);
        helper.setBlock(soil, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.setBlock(soil.above(), wheat.getStateForAge(7));
        helper.succeedWhen(() -> helper.assertBlockState(soil.above(), state -> state.is(Blocks.WHEAT) && !wheat.isMaxAge(state), () -> "Not harvested by " + farmer.position()));
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void guardsFight(GameTestHelper helper) {
        Village village = village(helper);
        villager(helper, village, Job.GUARD, 2);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        helper.succeedWhen(() -> helper.assertFalse(zombie.isAlive(), "The zombie has " + zombie.getHealth()));
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void archersShoot(GameTestHelper helper) {
        Village village = village(helper);
        villager(helper, village, Job.ARCHER, 2);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.setNoAi(true);
        helper.succeedWhen(() -> helper.assertFalse(zombie.isAlive(), "The zombie has " + zombie.getHealth()));
    }

    @GameTest(template = "empty")
    public static void otherModsKnowWhereVillagesAre(GameTestHelper helper) {
        Village village = village(helper);
        ServerLevel level = helper.getLevel();
        villager(helper, village, Job.GUARD, 1);
        helper.assertTrue(Places.at(level, village.center()) == Places.Place.VILLAGE, "Not a village");
        village.buildAt(level, Buildings.Kind.TAVERN, village.center().offset(0, 6000, 0).atY(200));
        BlockPos inside = village.building(Buildings.Kind.TAVERN).getCenter();
        helper.assertTrue(Places.at(level, inside) == Places.Place.TAVERN, "Not a tavern");
        village.setAbandoned(true);
        helper.assertTrue(VillageEvents.placeAt(level, village.center()) == Places.Place.NOWHERE, "An abandoned village has music");
        helper.succeed();
    }

    /** The atlas mod isn't here in every test, so this one only pretends. */
    @GameTest(template = "empty")
    public static void cartographersWorkOnAtlases(GameTestHelper helper) {
        Village village = village(helper);
        ServerPlayer player = player(helper, Items.AIR);
        RhyVillager cartographer = villager(helper, village, Job.CARTOGRAPHER, 1);
        List<String> done = new ArrayList<>();
        Cartography.Atlases before = Cartography.atlases();
        Cartography.setAtlases(new Cartography.Atlases() {
            @Override
            public int count(ServerPlayer carrier) {
                return carrier == player ? 2 : 0;
            }

            @Override
            public boolean canLink() {
                return !done.contains("off");
            }

            @Override
            public boolean copy(ServerPlayer carrier) {
                return done.add("copy");
            }

            @Override
            public boolean link(ServerPlayer carrier) {
                return done.add("link");
            }

            @Override
            public void sketch(ServerPlayer carrier, ServerLevel level, Map<ChunkPos, int[]> way, List<Cartography.Landmark> landmarks) {
            }

            @Override
            public void mark(ServerPlayer carrier, ServerLevel level, Cartography.Landmark landmark) {
                done.add(landmark.kind());
            }
        });
        try {
            Coins.give(player, 100);
            Talk.start(player, cartographer);
            answer(helper, player, cartographer, "atlas");
            answer(helper, player, cartographer, "copy_atlas");
            helper.assertTrue(done.equals(List.of("copy")) && Coins.count(player) == 77, "Without paper and ink: " + done + ", " + Coins.count(player) + " coins left");
            Coins.give(player, Items.BOOK, 1);
            Coins.give(player, Items.INK_SAC, 1);
            Talk.start(player, cartographer);
            answer(helper, player, cartographer, "atlas");
            answer(helper, player, cartographer, "copy_atlas");
            helper.assertTrue(Coins.count(player) == 62 && Coins.count(player, Items.BOOK) == 0, "With paper and ink: " + Coins.count(player) + " coins left");

            // Linking takes some experience.
            Talk.start(player, cartographer);
            answer(helper, player, cartographer, "atlas");
            answer(helper, player, cartographer, "atlas_too_new");
            cartographer.setJob(Job.CARTOGRAPHER, 2);
            Talk.start(player, cartographer);
            answer(helper, player, cartographer, "atlas");
            answer(helper, player, cartographer, "atlas_link");
            answer(helper, player, cartographer, "link_atlas");
            helper.assertTrue(done.equals(List.of("copy", "copy", "link")) && Coins.count(player) == 22, "Linking: " + done + ", " + Coins.count(player) + " coins left");
            // Some servers don't allow linking.
            done.add("off");
            Talk.start(player, cartographer);
            answer(helper, player, cartographer, "atlas");
            helper.assertTrue(Talk.replies(player).stream().noneMatch(reply -> reply.topic().equals("atlas_link") || reply.topic().equals("atlas_about_linking")), "Offers linking when it's off");
            village.setGrandMaster(cartographer);
            Talk.start(player, cartographer);
            helper.assertTrue(done.getLast().equals("grand_master"), "Didn't mark the Grand Master");
        } finally {
            Cartography.setAtlases(before);
        }
        helper.assertTrue(Cartography.landmarks(helper.getLevel(), village.center()).stream().anyMatch(landmark -> landmark.name().equals("Testham") && landmark.kind().equals("village")), "The village isn't a landmark");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everythingIsSaved(GameTestHelper helper) {
        Village village = village(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, Items.AIR);
        RhyVillager banker = villager(helper, village, Job.BANKER, 3);
        RhyVillager farmer = villager(helper, village, Job.FARMER, 1);
        quest(helper, village, Quest.Type.THIEF, player, banker, farmer);
        quest(helper, village, Quest.Type.BUILD, player, banker);
        village.startProject(Buildings.Kind.HOUSE, 5);
        village.plan(Village.START);
        village.vacancies().put(Job.PRIEST, 3L);
        village.changeReputation(player, 12);
        village.addGuest(player, 100);
        CompoundTag saved = village.save(level.registryAccess());
        CompoundTag again = Village.load(saved.copy(), level.registryAccess()).save(level.registryAccess());
        helper.assertTrue(saved.equals(again), saved + " became " + again);

        farmer.remember(player, "kind");
        CompoundTag person = farmer.saveWithoutId(new CompoundTag());
        RhyVillager copy = ModEntities.VILLAGER.get().create(level);
        copy.load(person);
        helper.assertTrue(copy.job() == Job.FARMER && copy.stock.equals(farmer.stock) && copy.memories(player).contains("kind") && village.id().equals(copy.villageId()), "The farmer forgot something");
        helper.succeed();
    }

    /** Asks a normal world where its villages are, and checks the roads between them. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void roadsLinkVillages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var source = MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        RandomState state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1);
        VillageMap map = new VillageMap(1, registries, new NoiseBasedChunkGenerator(source, settings), state, level, level.getServer().getStructureManager(), true);
        VillageMap.Spot spot = map.nearest(BlockPos.ZERO);
        helper.assertTrue(spot != null, "No villages");
        helper.assertTrue(map.at(spot.center().offset(20, 0, -20), 100).equals(spot), "Can't find it again");
        List<VillageMap.Road> roads = map.roadsNear(spot.chunk());
        long here = roads.stream().filter(road -> road.from().equals(spot) || road.to().equals(spot)).count();
        helper.assertTrue(here >= 1 || map.neighbours(spot).isEmpty(), "No road to " + spot.name());
        int possible = 0;
        int all = 0;
        for (int x = -2; x <= 2; x++) {
            for (VillageMap.Road road : map.roadsNear(new ChunkPos(x * 100, 0))) {
                boolean[] open = map.open(road);
                all++;
                possible += open[open.length / 2] ? 1 : 0;
            }
        }
        LogUtils.getLogger().info("{} of {} rhys_villagers roads are open halfway", possible, all);
        helper.assertTrue(possible > all / 3, "Only " + possible + " of " + all + " roads can be built");
        for (VillageMap.Road road : roads) {
            helper.assertTrue(road.x()[0] == road.from().center().getX() && Math.abs(road.x()[road.length() - 1] - road.to().center().getX()) <= 1, "The road doesn't reach");
            for (int i = 1; i < road.length(); i++) {
                helper.assertTrue(Math.abs(road.x()[i] - road.x()[i - 1]) <= 2 && Math.abs(road.z()[i] - road.z()[i - 1]) <= 2, "A hole in the road");
                helper.assertTrue(Math.abs(road.y()[i] - road.y()[i - 1]) <= 1, "The road goes up too fast");
                helper.assertTrue(road.open()[i] == road.open()[0], "Only a part of the road is built");
            }
        }
        helper.succeed();
    }
}
