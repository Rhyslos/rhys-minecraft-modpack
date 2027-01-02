package com.rhyslos.villagers.dialogue;

import com.rhyslos.rhylib.network.Send;
import com.rhyslos.rhylib.shared.Cartography;
import com.rhyslos.rhylib.shared.WaterCarriers;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.quests.Quest;
import com.rhyslos.villagers.quests.Quests;
import com.rhyslos.villagers.roads.ForAtlases;
import com.rhyslos.villagers.roads.VillageMap;
import com.rhyslos.villagers.trade.Coins;
import com.rhyslos.villagers.trade.Goods;
import com.rhyslos.villagers.trade.Trading;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A conversation between a player and a villager. The server decides everything that's said and done. */
public final class Talk {
    /** The value is the step times 16, plus which answer. */
    public static final ResourceLocation REPLY = Villagers.id("reply");
    public static final ResourceLocation LEAVE = Villagers.id("leave");
    public static final ResourceLocation BACK = Villagers.id("back");
    private static final int MOST_REPLIES = 9;
    public static final int BED_PRICE = 3;
    public static final int MAP_PRICE = 8;
    public static final int COPY_PRICE = 15;
    /** Extra for the paper and ink, when the player didn't bring any. */
    private static final int COPY_MATERIALS = 8;
    public static final int LINK_PRICE = 40;

    private record Conversation(RhyVillager villager, List<Dialogue.Reply> replies, int step) {
    }

    private static final Map<UUID, Conversation> TALKING = new ConcurrentHashMap<>();

    private Talk() {
    }

    /** What a dialogue file can write after "do", and whether it worked. */
    public static final Set<String> ACTIONS = Set.of("trade", "collect_order", "accept_quest", "finish_quest", "pay_quest", "report_ruin", "give_up_quest", "deliver_letter", "sell_medicine", "turn_in_thief", "pay_for_thief", "share_with_thief",
            "heal", "repair", "rent_bed", "fill_water", "buy_map", "copy_atlas", "link_atlas", "draw_way", "follow", "stay", "settle");

    // Conversations

    public static void start(ServerPlayer player, RhyVillager villager) {
        villager.meet(player);
        villager.talkWith(player);
        villager.playSound(SoundEvents.VILLAGER_AMBIENT, 1, villager.getVoicePitch());
        if (villager.tier() == 4 && villager.village() != null && Cartography.atlases() != null) {
            // Worth remembering where you met them.
            Village home = villager.village();
            Component title = Component.translatable("landmark.rhys_villagers.grand_master", villager.getName(), Component.translatable("job.rhys_villagers." + villager.job().id()));
            Cartography.atlases().mark(player, player.serverLevel(), new Cartography.Landmark("grand master " + home.id(), "grand_master", title.getString(), home.center().offset(0, 0, -40)));
        }
        say(player, villager, "hello");
    }

    /** The villager this player is talking to, if they're still close enough. */
    public static RhyVillager partner(ServerPlayer player) {
        Conversation conversation = TALKING.get(player.getUUID());
        if (conversation == null || !conversation.villager.isAlive() || conversation.villager.isRemoved() || conversation.villager.level() != player.level() || conversation.villager.distanceToSqr(player) > 100) {
            return null;
        }
        return conversation.villager;
    }

    private static void say(ServerPlayer player, RhyVillager villager, String topicName) {
        Facts facts = new Facts(player, villager);
        Set<String> remembered = villager.memories(player);
        Dialogue.Topic topic = Dialogue.topics().get(topicName.equals("quest") ? "quest_" + facts.facts.get("quest_type") : topicName);
        if (topic == null) {
            leave(player);
            return;
        }
        String text = Dialogue.fill(Dialogue.say(topic, facts.facts, remembered, villager.getRandom()), facts.words);
        List<Dialogue.Reply> replies = Dialogue.replies(topic, facts.facts, remembered);
        if (replies.size() > MOST_REPLIES) {
            // Saying goodbye is always last, and always possible.
            replies = new ArrayList<>(replies.subList(0, MOST_REPLIES - 1));
            replies.add(Dialogue.replies(topic, facts.facts, remembered).getLast());
        }
        Conversation old = TALKING.get(player.getUUID());
        int step = old == null ? 1 : old.step + 1;
        TALKING.put(player.getUUID(), new Conversation(villager, replies, step));
        String about = villager.isBaby() ? "child" : "job." + villager.job().id() + "." + villager.tier();
        Send.to(player, new DialoguePayload(villager.getId(), about + "." + facts.facts.get("feeling"), text, replies.stream().map(reply -> Dialogue.fill(reply.text(), facts.words)).toList(), step));
    }

    /** What the player can answer right now. */
    public static List<Dialogue.Reply> replies(ServerPlayer player) {
        Conversation conversation = TALKING.get(player.getUUID());
        return conversation == null ? List.of() : conversation.replies;
    }

    public static void onReply(ServerPlayer player, int value) {
        Conversation conversation = TALKING.get(player.getUUID());
        RhyVillager villager = partner(player);
        int index = value & 15;
        if (villager == null) {
            leave(player);
            return;
        }
        if (value >> 4 != (conversation.step & 0xFFFFFF) || index >= conversation.replies.size()) {
            return;
        }
        reply(player, villager, conversation.replies.get(index));
    }

    public static void reply(ServerPlayer player, RhyVillager villager, Dialogue.Reply reply) {
        String next = reply.topic();
        if (!reply.action().isEmpty()) {
            String other = act(player, villager, reply.action());
            if (other != null) {
                next = other;
            }
        }
        if (!reply.remember().isEmpty() && villager.remember(player, reply.remember()) && reply.reputation() != 0 && villager.village() != null) {
            villager.village().changeReputation(player, reply.reputation());
        }
        if (reply.action().equals("trade")) {
            return;
        }
        if (next.isEmpty()) {
            leave(player);
        } else {
            say(player, villager, next);
        }
    }

    public static void back(ServerPlayer player) {
        RhyVillager villager = partner(player);
        if (villager != null) {
            say(player, villager, "hello");
        }
    }

    public static void leave(ServerPlayer player) {
        Conversation conversation = TALKING.remove(player.getUUID());
        if (conversation != null) {
            conversation.villager.talkWith(null);
            Send.to(player, new DialoguePayload(0, "", "", List.of(), 0));
        }
    }

    public static void forget(UUID player) {
        Conversation conversation = TALKING.remove(player);
        if (conversation != null) {
            conversation.villager.talkWith(null);
        }
    }

    // Doing things

    /** Returns another topic to continue with if it didn't go as planned, or null. */
    private static String act(ServerPlayer player, RhyVillager villager, String action) {
        Village village = villager.village();
        ServerLevel level = player.serverLevel();
        switch (action) {
            case "trade" -> Trading.open(player, villager);
            case "heal" -> {
                if (!Coins.pay(player, Facts.healPrice(player))) {
                    return "too_poor";
                }
                player.setHealth(player.getMaxHealth());
                List.copyOf(player.getActiveEffects()).stream().map(MobEffectInstance::getEffect).filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).forEach(player::removeEffect);
                level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 1, 1);
            }
            case "repair" -> {
                ItemStack held = player.getMainHandItem();
                if (!Goods.canRepair(held)) {
                    return "hello";
                }
                if (!Coins.pay(player, Goods.repairPrice(held))) {
                    return "too_poor";
                }
                held.setDamageValue(0);
                level.playSound(null, villager.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.6F, 1);
                villager.gainExperience(1);
            }
            case "rent_bed" -> {
                if (village == null || !Coins.pay(player, BED_PRICE)) {
                    return "too_poor";
                }
                village.addGuest(player, level.getDayTime());
            }
            case "fill_water" -> fillWater(player);
            case "buy_map" -> {
                VillageMap map = VillageMap.of(level);
                VillageMap.Spot spot = village == null ? null : map.at(village.center(), 260);
                List<VillageMap.Spot> neighbours = spot == null ? List.of() : map.neighbours(spot);
                if (neighbours.isEmpty()) {
                    return "hello";
                }
                if (!Coins.pay(player, MAP_PRICE)) {
                    return "too_poor";
                }
                player.getInventory().placeItemBackInInventory(drawMap(level, neighbours.get(player.getRandom().nextInt(neighbours.size()))));
            }
            case "copy_atlas", "link_atlas", "draw_way" -> {
                return workOnAtlas(player, villager, village, action);
            }
            case "follow" -> villager.follow(player);
            case "stay" -> villager.follow(null);
            case "settle" -> {
                Village here = Villages.of(level).at(villager.blockPosition(), Village.RADIUS);
                if (here == null || !here.isSafe()) {
                    return "hello";
                }
                here.settle(level, villager, player);
            }
            default -> {
                return village == null ? "hello" : actForVillage(player, villager, village, action);
            }
        }
        return null;
    }

    private static boolean hasPaperAndInk(ServerPlayer player) {
        return Coins.count(player, Items.BOOK) > 0 && Coins.count(player, Items.INK_SAC) > 0;
    }

    public static int copyPrice(ServerPlayer player) {
        return COPY_PRICE + (hasPaperAndInk(player) ? 0 : COPY_MATERIALS);
    }

    private static String workOnAtlas(ServerPlayer player, RhyVillager villager, Village village, String action) {
        Cartography.Atlases atlases = Cartography.atlases();
        int carried = atlases == null ? 0 : atlases.count(player);
        if (carried == 0 || action.equals("link_atlas") && (carried < 2 || villager.tier() < 2 || !atlases.canLink())) {
            return "hello";
        }
        switch (action) {
            case "copy_atlas" -> {
                boolean brought = hasPaperAndInk(player);
                if (!Coins.pay(player, copyPrice(player))) {
                    return "too_poor";
                }
                if (brought) {
                    Coins.take(player, Items.BOOK, 1);
                    Coins.take(player, Items.INK_SAC, 1);
                }
                atlases.copy(player);
            }
            case "link_atlas" -> {
                if (!Coins.pay(player, LINK_PRICE)) {
                    return "too_poor";
                }
                atlases.link(player);
            }
            default -> {
                ServerLevel level = player.serverLevel();
                VillageMap.Road road = village == null ? null : ForAtlases.roadOut(level, village.center(), player.getRandom());
                if (road == null) {
                    return "no_way";
                }
                if (!Coins.pay(player, MAP_PRICE)) {
                    return "too_poor";
                }
                ForAtlases.draw(player, level, village.center(), road);
            }
        }
        villager.gainExperience(1);
        player.serverLevel().playSound(null, villager.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.NEUTRAL, 1, 1);
        return null;
    }

    private static String actForVillage(ServerPlayer player, RhyVillager villager, Village village, String action) {
        Quest quest = Quests.from(villager, player);
        switch (action) {
            case "collect_order" -> {
                return Trading.collect(player, villager) > 0 ? null : "too_poor";
            }
            case "report_ruin" -> {
                Village saved = Facts.savedBy(player, village);
                if (saved == null) {
                    return "hello";
                }
                saved.tellNeighbours(player.serverLevel());
                village.changeReputation(player, 25);
            }
            case "accept_quest" -> {
                if (quest == null || quest.isTaken()) {
                    return "hello";
                }
                Quests.accept(player, village, quest);
            }
            case "finish_quest" -> {
                if (quest == null || !Quests.finish(player, village, quest)) {
                    return "hello";
                }
            }
            case "pay_quest" -> {
                if (quest == null || !Quests.payFor(player, village, quest)) {
                    return "too_poor";
                }
            }
            case "give_up_quest" -> {
                if (quest != null) {
                    Quests.giveUp(player, village, quest);
                }
            }
            case "deliver_letter" -> {
                Quest letter = Quests.letterFor(player, player.serverLevel(), village);
                if (letter == null) {
                    return "hello";
                }
                Quests.deliver(player, village, letter);
            }
            case "sell_medicine" -> {
                Quest medicine = village.quests.stream().filter(q -> q.type == Quest.Type.MEDICINE && q.isFor(player) && q.isReady(player)).findFirst().orElse(null);
                if (medicine == null) {
                    return "hello";
                }
                medicine.needs.forEach((item, count) -> Coins.take(player, item, count));
                medicine.coins = Quests.MEDICINE_OFFER;
                medicine.reputation = -15;
                Quests.reward(player, village, medicine);
            }
            case "turn_in_thief", "pay_for_thief", "share_with_thief" -> {
                Quest theft = Facts.suspectedOf(villager, player, village);
                if (theft == null) {
                    return "hello";
                }
                return judge(player, villager, village, theft, action);
            }
            default -> {
                return "hello";
            }
        }
        return null;
    }

    /** Three ways to end it, and the village hears about each of them. */
    private static String judge(ServerPlayer player, RhyVillager thief, Village village, Quest theft, String action) {
        switch (action) {
            case "turn_in_thief" -> {
                theft.reputation = 6;
                Quests.reward(player, village, theft);
                // Nobody will hire a thief.
                Job job = thief.job();
                thief.loseJob();
                village.update(thief);
                village.vacate(player.serverLevel(), job);
            }
            case "pay_for_thief" -> {
                if (!Coins.pay(player, Quests.STOLEN)) {
                    return "too_poor";
                }
                theft.coins = 0;
                theft.reputation = 18;
                Quests.reward(player, village, theft);
            }
            default -> {
                theft.coins = 15;
                theft.reputation = -12;
                Quests.reward(player, village, theft);
            }
        }
        return null;
    }

    private static void fillWater(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (stack.is(Items.BUCKET) && stack.getCount() == 1) {
                player.getInventory().items.set(i, new ItemStack(Items.WATER_BUCKET));
            } else if (stack.is(Items.GLASS_BOTTLE)) {
                int bottles = stack.getCount();
                player.getInventory().items.set(i, ItemStack.EMPTY);
                for (int j = 0; j < bottles; j++) {
                    player.getInventory().placeItemBackInInventory(PotionContents.createItemStack(Items.POTION, Potions.WATER));
                }
            }
        }
        // The village well also fills the waterskins of other mods.
        WaterCarriers.fillAll(player);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 1, 1);
    }

    private static ItemStack drawMap(ServerLevel level, VillageMap.Spot spot) {
        ItemStack map = MapItem.create(level, spot.center().getX(), spot.center().getZ(), (byte) 3, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, spot.center(), "+", MapDecorationTypes.PLAINS_VILLAGE);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.rhys_villagers.road_map", spot.name()));
        return map;
    }
}
