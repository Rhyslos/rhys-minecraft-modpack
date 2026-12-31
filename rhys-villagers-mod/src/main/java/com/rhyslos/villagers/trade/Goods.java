package com.rhyslos.villagers.trade;

import java.util.Comparator;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.village.Village;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** What each job sells, buys and takes orders for. The lists are text files in data/rhys_villagers/trades. */
public final class Goods extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile Map<Job, Shop> shops = Map.of();

    /**
     * One thing in a shop.
     *
     * @param count how many of it the price is for
     * @param limit how many times it can be traded before the villager is out of stock or doesn't need more
     * @param days  how long an order takes
     */
    public record Good(Item item, int count, int price, int limit, int tier, int days) {
        public String key() {
            return BuiltInRegistries.ITEM.getKey(item).toString();
        }

        public ItemStack stack() {
            return new ItemStack(item, count);
        }

        public boolean isFood() {
            return item.components().has(DataComponents.FOOD);
        }
    }

    /** @param sells what players can buy, and buys is what they can sell */
    public record Shop(List<Good> sells, List<Good> buys, List<Good> orders) {
        private static final Shop EMPTY = new Shop(List.of(), List.of(), List.of());
    }

    public Goods() {
        super(new Gson(), "trades");
    }

    public static Shop of(Job job) {
        return shops.getOrDefault(job, Shop.EMPTY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Job, Shop> read = new EnumMap<>(Job.class);
        for (Job job : Job.values()) {
            JsonElement file = files.get(ResourceLocation.fromNamespaceAndPath("rhys_villagers", job.id()));
            if (file != null) {
                JsonObject shop = file.getAsJsonObject();
                read.put(job, new Shop(list(shop, "sells"), list(shop, "buys"), list(shop, "orders")));
            }
        }
        shops = Map.copyOf(read);
    }

    private static List<Good> list(JsonObject shop, String name) {
        List<Good> goods = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(shop, name, new JsonArray())) {
            JsonObject json = element.getAsJsonObject();
            ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(json, "item"));
            // Things from mods that aren't installed are left out, and some things are only there to stand in for them.
            if (json.has("without_mod") && ModList.get().isLoaded(json.get("without_mod").getAsString())
                    || json.has("with_mod") && !ModList.get().isLoaded(json.get("with_mod").getAsString())) {
                continue;
            }
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                if (!ModList.get().isLoaded(id.getNamespace())) {
                    continue;
                }
                LOGGER.warn("There's no item called {}, so nobody trades it", id);
                continue;
            }
            goods.add(new Good(BuiltInRegistries.ITEM.get(id), GsonHelper.getAsInt(json, "count", 1), GsonHelper.getAsInt(json, "price"), GsonHelper.getAsInt(json, "limit", 4),
                    GsonHelper.getAsInt(json, "tier", 1), GsonHelper.getAsInt(json, "days", 3)));
        }
        // New goods end up at the bottom when a villager gets better, so the list doesn't move while you're clicking.
        goods.sort(Comparator.comparingInt(Good::tier));
        return List.copyOf(goods);
    }

    // Stock

    /** Makes new things to sell out of the villager's supplies. */
    public static void restock(RhyVillager villager) {
        List<Good> sells = new ArrayList<>(of(villager.job()).sells());
        sells.removeIf(good -> good.tier > villager.tier());
        Collections.shuffle(sells, new Random(villager.getRandom().nextLong()));
        boolean opening = villager.stock.isEmpty();
        for (int round = 0; round < 20; round++) {
            for (Good good : sells) {
                int left = villager.stock.getOrDefault(good.key(), 0);
                int most = good.limit + villager.tier() - good.tier;
                if (left < most && (opening && left < (most + 1) / 2 || villager.supplies() > 0)) {
                    villager.stock.put(good.key(), left + 1);
                    if (!opening) {
                        villager.addSupplies(-1);
                    }
                }
            }
            opening = false;
        }
    }

    public static List<Good> sells(RhyVillager villager) {
        return of(villager.job()).sells().stream().filter(good -> good.tier <= villager.tier()).toList();
    }

    public static List<Good> orders(RhyVillager villager) {
        return of(villager.job()).orders().stream().filter(good -> good.tier <= villager.tier()).toList();
    }

    // Prices

    private static double kindness(RhyVillager villager, Player player) {
        Village village = villager.village();
        if (village == null) {
            return 1;
        }
        return switch (Village.feeling(village.reputation(player))) {
            case "hated" -> 1.6;
            case "disliked" -> 1.25;
            case "liked" -> 0.9;
            case "loved" -> 0.8;
            default -> 1;
        };
    }

    /** What the player pays. */
    public static int price(RhyVillager villager, Player player, Good good) {
        Village village = villager.village();
        double price = good.price * kindness(villager, player);
        if (good.isFood() && (Calendar.isWinter(villager.level()) || village != null && village.food() < 8)) {
            price *= 1.5;
        }
        return Math.max((int) Math.ceil(price - 0.01), 1);
    }

    /** What the villager pays. It falls to half as they get enough of something, except for the banker. */
    public static int worth(RhyVillager villager, Good good) {
        if (villager.job() == Job.BANKER) {
            return good.price;
        }
        double bought = villager.boughtToday.getOrDefault(good.key(), 0);
        return Math.max((int) Math.round(good.price * (1 - 0.5 * bought / good.limit)), 1);
    }

    /** How many more times the villager wants this today. */
    public static int wanted(RhyVillager villager, Good good) {
        return Math.max(good.limit - villager.boughtToday.getOrDefault(good.key(), 0), 0);
    }

    /** What fixing a tool or a piece of armour costs. */
    public static int repairPrice(ItemStack stack) {
        if (!stack.isDamaged()) {
            return 0;
        }
        return Math.max((int) Math.ceil(12.0 * stack.getDamageValue() / stack.getMaxDamage()), 1);
    }

    public static boolean canRepair(ItemStack stack) {
        return stack.isDamaged() && !stack.is(Items.BOW) && !stack.is(Items.FISHING_ROD) && !stack.is(Items.ELYTRA);
    }
}
