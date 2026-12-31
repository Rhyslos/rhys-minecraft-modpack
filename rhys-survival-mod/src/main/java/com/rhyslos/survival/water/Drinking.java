package com.rhyslos.survival.water;

import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.WaterCarriers;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** Everything that happens when you drink. */
public final class Drinking {
    public static final ResourceLocation STAT = id("water");
    public static final ResourceLocation DRINK = id("drink");
    /** Sent instead of the amount when thirst is turned off, so the bar is hidden. */
    public static final float OFF = -1;

    /** One drink from a pot, waterskin or bottle is worth two and a half drops. */
    public static final int WATER_PER_DRINK = 5;
    private static final int WATER_PER_HANDFUL = 2;
    private static final int TICKS_BETWEEN_HANDFULS = 10;
    /** You only risk getting sick once per time you stop to drink. */
    private static final int SAME_STOP_TICKS = 400;

    private Drinking() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, path);
    }

    public static void init() {
        PlayerActions.handle(DRINK, (player, nothing) -> drinkFromHands(player));
        WaterCarriers.add(new WaterCarriers.Carrier() {
            @Override
            public boolean hasWater(ItemStack stack) {
                WaterContents inside = WaterContents.get(stack);
                return stack.getItem() instanceof WaterskinItem && inside.drinks() > 0 && inside.water() != Water.SEA;
            }

            @Override
            public void pour(ItemStack stack) {
                WaterContents inside = WaterContents.get(stack);
                WaterContents.set(stack, inside.withDrinks(inside.drinks() - 1));
            }

            @Override
            public ItemStack fill(ItemStack stack) {
                if (ThirstEvents.isWaterBottle(stack) && !stack.has(ModComponents.WATER)) {
                    // Fresh from a well.
                    ItemStack bottle = stack.copy();
                    WaterContents.set(bottle, WaterContents.of(Water.SAFE, 1));
                    return bottle;
                }
                if (!(stack.getItem() instanceof WaterskinItem skin)) {
                    return null;
                }
                ItemStack filled = stack.copy();
                WaterContents.set(filled, WaterContents.of(Water.SAFE, skin.size()));
                return filled;
            }
        });
    }

    public static boolean getsThirsty(ServerPlayer player) {
        return SurvivalConfig.THIRST.get() && player.gameMode.isSurvival() && player.isAlive();
    }

    /** Whether there's any room left. Works in the player's own game too, so nothing starts and then stops. */
    public static boolean canDrink(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return getsThirsty(serverPlayer) && player.getData(ModAttachments.THIRST).water < Thirst.MAX;
        }
        float water = PlayerStats.received(STAT, OFF);
        return !player.isCreative() && water >= 0 && water < Thirst.MAX;
    }

    public static void send(ServerPlayer player) {
        PlayerStats.send(player, STAT, SurvivalConfig.THIRST.get() ? player.getData(ModAttachments.THIRST).water : OFF);
    }

    /** A handful of the water, or rain, that the player is looking at. */
    public static void drinkFromHands(ServerPlayer player) {
        Thirst thirst = player.getData(ModAttachments.THIRST);
        long now = player.level().getGameTime();
        if (!canDrink(player) || now < thirst.nextDrink || !player.getMainHandItem().isEmpty()) {
            return;
        }
        Optional<BlockPos> water = Water.lookedAt(player);
        if (water.isEmpty() && !Water.canCatchRain(player)) {
            return;
        }
        thirst.nextDrink = now + TICKS_BETWEEN_HANDFULS;
        Water kind = water.map(pos -> Water.in(player.level().getBiome(pos))).orElse(Water.SAFE);
        player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.5F, 1.0F);
        drink(player, kind, WATER_PER_HANDFUL);
    }

    public static void drink(ServerPlayer player, Water kind, int amount) {
        if (!getsThirsty(player) || !kind.isLiquid()) {
            return;
        }
        Thirst thirst = player.getData(ModAttachments.THIRST);
        if (kind == Water.SEA) {
            thirst.add(-WATER_PER_HANDFUL);
            player.displayClientMessage(Component.translatable("message.rhys_survival.drank_sea_water"), true);
        } else {
            thirst.add(amount);
            if (kind != Water.SAFE) {
                riskSickness(player, thirst, kind);
            }
        }
        send(player);
    }

    private static void riskSickness(ServerPlayer player, Thirst thirst, Water kind) {
        long now = player.level().getGameTime();
        boolean sameStop = now < thirst.riskTakenUntil;
        thirst.riskTakenUntil = now + SAME_STOP_TICKS;
        if (kind == Water.SWAMPY || !sameStop && player.getRandom().nextDouble() < SurvivalConfig.STILL_WATER_SICKNESS_CHANCE.get()) {
            int ticks = SurvivalConfig.SICKNESS_SECONDS.get() * 20;
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, ticks));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks / 2));
            player.displayClientMessage(Component.translatable("message.rhys_survival.sick"), true);
        }
    }
}
