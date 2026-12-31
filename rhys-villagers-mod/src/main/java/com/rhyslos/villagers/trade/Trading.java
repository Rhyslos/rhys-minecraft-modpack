package com.rhyslos.villagers.trade;

import com.rhyslos.rhylib.network.Send;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import com.rhyslos.villagers.village.Village;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/** The server's side of the trade screen. Which villager it's about comes from the conversation. */
public final class Trading {
    /** The value is the tab times 1000, plus the row. */
    public static final ResourceLocation PICK = Villagers.id("trade");
    public static final int BUY = 0;
    public static final int SELL = 1;
    public static final int ORDER = 2;

    private Trading() {
    }

    public static void open(ServerPlayer player, RhyVillager villager) {
        List<TradePayload.Row> buy = new ArrayList<>();
        int coins = Coins.count(player);
        for (Goods.Good good : Goods.sells(villager)) {
            int price = Goods.price(villager, player, good);
            int left = villager.stock.getOrDefault(good.key(), 0);
            buy.add(new TradePayload.Row(good.stack(), price, left, left > 0 && coins >= price));
        }
        List<TradePayload.Row> sell = new ArrayList<>();
        for (Goods.Good good : Goods.of(villager.job()).buys()) {
            int left = wanted(player, villager, good);
            sell.add(new TradePayload.Row(good.stack(), Goods.worth(villager, good), left, left > 0 && Coins.count(player, good.item()) >= good.count()));
        }
        List<TradePayload.Row> order = new ArrayList<>();
        for (Goods.Good good : Goods.orders(villager)) {
            int price = Goods.price(villager, player, good);
            order.add(new TradePayload.Row(good.stack(), price, good.days(), coins >= upFront(price)));
        }
        Send.to(player, new TradePayload(Component.translatable("screen.rhys_villagers.trade_with", villager.getName()), coins, buy, sell, order));
    }

    private static int wanted(ServerPlayer player, RhyVillager villager, Goods.Good good) {
        if (villager.job() == Job.BANKER && villager.village() != null) {
            int left = VillagersConfig.BANKER_COINS_PER_DAY.get() - villager.village().bankedToday.getOrDefault(player.getUUID(), 0);
            return Math.max(left / good.price(), 0);
        }
        return Goods.wanted(villager, good);
    }

    public static int upFront(int price) {
        return (price + 1) / 2;
    }

    public static void pick(ServerPlayer player, int value) {
        RhyVillager villager = Talk.partner(player);
        boolean hated = villager != null && villager.village() != null && Village.feeling(villager.village().reputation(player)).equals("hated");
        if (villager == null || value < 0 || hated) {
            return;
        }
        int tab = value / 1000;
        int row = value % 1000;
        List<Goods.Good> goods = switch (tab) {
            case BUY -> Goods.sells(villager);
            case SELL -> Goods.of(villager.job()).buys();
            case ORDER -> Goods.orders(villager);
            default -> List.of();
        };
        if (row < goods.size()) {
            boolean traded = switch (tab) {
                case BUY -> buy(player, villager, goods.get(row));
                case SELL -> sell(player, villager, goods.get(row));
                default -> order(player, villager, goods.get(row));
            };
            if (traded) {
                player.serverLevel().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1, 1);
                villager.gainExperience(1);
                Village village = villager.village();
                if (village != null && player.getRandom().nextInt(4) == 0) {
                    village.changeReputation(player, 1);
                }
            }
        }
        open(player, villager);
    }

    public static boolean buy(ServerPlayer player, RhyVillager villager, Goods.Good good) {
        int left = villager.stock.getOrDefault(good.key(), 0);
        if (left < 1 || !Coins.pay(player, Goods.price(villager, player, good))) {
            return false;
        }
        villager.stock.put(good.key(), left - 1);
        Coins.give(player, good.item(), good.count());
        return true;
    }

    public static boolean sell(ServerPlayer player, RhyVillager villager, Goods.Good good) {
        int worth = Goods.worth(villager, good);
        if (wanted(player, villager, good) < 1 || !Coins.take(player, good.item(), good.count())) {
            return false;
        }
        Coins.give(player, worth);
        Village village = villager.village();
        if (villager.job() == Job.BANKER && village != null) {
            village.bankedToday.merge(player.getUUID(), worth, Integer::sum);
        } else {
            villager.boughtToday.merge(good.key(), 1, Integer::sum);
            // What they buy becomes tomorrow's goods.
            villager.addSupplies(1);
        }
        if (good.isFood() && village != null) {
            village.addFood(good.count());
        }
        return true;
    }

    public static boolean order(ServerPlayer player, RhyVillager villager, Goods.Good good) {
        Village village = villager.village();
        int price = Goods.price(villager, player, good);
        if (village == null || village.orders.stream().filter(order -> order.player().equals(player.getUUID())).count() >= 3 || !Coins.pay(player, upFront(price))) {
            return false;
        }
        long ready = Village.today(player.serverLevel()) + good.days();
        village.orders.add(new Order(player.getUUID(), villager.job(), good.stack(), price - upFront(price), ready));
        player.sendSystemMessage(Component.translatable("message.rhys_villagers.ordered", good.stack().getHoverName(), good.days(), price - upFront(price)));
        return true;
    }

    /** Hands over finished orders the player can pay for. Returns how many. */
    public static int collect(ServerPlayer player, RhyVillager villager) {
        Village village = villager.village();
        int collected = 0;
        for (Order order : village == null ? List.<Order>of() : List.copyOf(village.orders)) {
            if (order.player().equals(player.getUUID()) && order.job() == villager.job() && order.ready() <= Village.today(player.serverLevel()) && Coins.pay(player, order.left())) {
                village.orders.remove(order);
                player.getInventory().placeItemBackInInventory(order.item().copy());
                villager.gainExperience(2);
                village.changeReputation(player, 2);
                collected++;
            }
        }
        return collected;
    }
}
