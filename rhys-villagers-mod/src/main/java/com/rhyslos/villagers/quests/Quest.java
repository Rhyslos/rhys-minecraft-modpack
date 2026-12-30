package com.rhyslos.villagers.quests;

import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.trade.Coins;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Something a village needs help with. What the villagers say about it is in dialogue/quest_(type).json. */
public class Quest {
    public enum Type {
        /** Someone important is gone, and a new one has to be brought here. */
        WORKER,
        /** Materials or money for a new building. */
        BUILD,
        /** Monsters near the village. */
        HUNT,
        /** Take a letter to the next village. */
        LETTER,
        /** The food is running out. */
        WINTER,
        /** The archers need arrows. */
        ARROWS,
        /** The forge has gone cold. */
        FUEL,
        /** A sick child, and someone who'd pay better for the medicine. */
        MEDICINE,
        /** Someone has been stealing, and has a reason for it. */
        THIEF,
        /** Helps a master become a Grand Master. */
        MASTERPIECE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final int id;
    public final Type type;
    public UUID giver;
    public String giverName;
    /** Whoever took it on, or null. */
    public UUID player;
    /** What it's about: a job, a building or someone's name. */
    public String about = "";
    public final Map<Item, Integer> needs = new LinkedHashMap<>();
    /** Monsters to kill, and how many are done. */
    public int amount;
    public int done;
    public int coins;
    public int reputation = 8;
    /** The day it's too late, or for a masterpiece the day it's finished. */
    public long lastDay;
    public BlockPos target;
    public UUID suspect;
    /** The materials are handed in and someone is working on it. */
    public boolean working;

    public Quest(int id, Type type, RhyVillager giver, long lastDay) {
        this(id, type, giver.getUUID(), giver.getName().getString(), lastDay);
    }

    private Quest(int id, Type type, UUID giver, String giverName, long lastDay) {
        this.id = id;
        this.type = type;
        this.giver = giver;
        this.giverName = giverName;
        this.lastDay = lastDay;
    }

    public Quest need(Item item, int count) {
        needs.put(item, count);
        return this;
    }

    public boolean isTaken() {
        return player != null;
    }

    public boolean isFor(Player player) {
        return player.getUUID().equals(this.player);
    }

    /** Whether everything is in place to finish it with whoever asked. */
    public boolean isReady(Player player) {
        return switch (type) {
            case HUNT -> done >= amount;
            case WORKER, LETTER, THIEF -> false;
            default -> !working && needs.entrySet().stream().allMatch(need -> Coins.count(player, need.getKey()) >= need.getValue());
        };
    }

    /** What to bring, like "16 bread and 12 potatoes". */
    public MutableComponent needsText() {
        MutableComponent text = Component.empty();
        int i = 0;
        for (Map.Entry<Item, Integer> need : needs.entrySet()) {
            if (i > 0) {
                text.append(i == needs.size() - 1 ? " and " : ", ");
            }
            String key = "needs.rhys_villagers." + BuiltInRegistries.ITEM.getKey(need.getKey()).getPath();
            text.append(need.getValue() + " ").append(Component.translatableWithFallback(key, need.getKey().getDescription().getString()));
            i++;
        }
        return text;
    }

    /** The name of the job or building it's about. */
    public Component aboutText() {
        return switch (type) {
            case WORKER -> Component.translatable("job.rhys_villagers." + about);
            case BUILD -> Component.translatable("building.rhys_villagers." + about);
            default -> Component.literal(about);
        };
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Id", id);
        tag.putString("Type", type.name());
        tag.putUUID("Giver", giver);
        tag.putString("GiverName", giverName);
        if (player != null) {
            tag.putUUID("Player", player);
        }
        if (suspect != null) {
            tag.putUUID("Suspect", suspect);
        }
        if (target != null) {
            tag.putLong("Target", target.asLong());
        }
        tag.putString("About", about);
        CompoundTag items = new CompoundTag();
        needs.forEach((item, count) -> items.putInt(BuiltInRegistries.ITEM.getKey(item).toString(), count));
        tag.put("Needs", items);
        tag.putInt("Amount", amount);
        tag.putInt("Done", done);
        tag.putInt("Coins", coins);
        tag.putInt("Reputation", reputation);
        tag.putLong("LastDay", lastDay);
        tag.putBoolean("Working", working);
        return tag;
    }

    public static Quest load(CompoundTag tag) {
        Quest quest = new Quest(tag.getInt("Id"), Type.valueOf(tag.getString("Type")), tag.getUUID("Giver"), tag.getString("GiverName"), tag.getLong("LastDay"));
        quest.player = tag.hasUUID("Player") ? tag.getUUID("Player") : null;
        quest.suspect = tag.hasUUID("Suspect") ? tag.getUUID("Suspect") : null;
        quest.target = tag.contains("Target") ? BlockPos.of(tag.getLong("Target")) : null;
        quest.about = tag.getString("About");
        CompoundTag items = tag.getCompound("Needs");
        items.getAllKeys().forEach(item -> quest.needs.put(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)), items.getInt(item)));
        quest.amount = tag.getInt("Amount");
        quest.done = tag.getInt("Done");
        quest.coins = tag.getInt("Coins");
        quest.reputation = tag.getInt("Reputation");
        quest.working = tag.getBoolean("Working");
        return quest;
    }
}
