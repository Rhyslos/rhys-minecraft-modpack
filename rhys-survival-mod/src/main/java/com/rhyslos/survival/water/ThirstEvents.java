package com.rhyslos.survival.water;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Makes players thirsty, and lets them drink from normal Minecraft items. */
public final class ThirstEvents {
    public static final ResourceKey<DamageType> PARCHED = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "parched"));
    /** Even standing still makes you a little thirsty. One water takes over ten minutes. */
    private static final float RESTING = 0.01F;
    private static final int LOW = 6;

    private ThirstEvents() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Thirst thirst = player.getData(ModAttachments.THIRST);
        markFilledItems(player, thirst);

        // Whatever makes you hungry also makes you thirsty: sprinting, jumping, fighting and mining.
        float now = player.getFoodData().getExhaustionLevel();
        float work = thirst.lastFoodExhaustion < 0 ? 0 : now - thirst.lastFoodExhaustion;
        thirst.lastFoodExhaustion = now;
        if (Drinking.getsThirsty(player) && player.level().getDifficulty() != Difficulty.PEACEFUL) {
            // It drops by 4 whenever it turns into hunger. Healing costs 6 at once, which isn't thirsty work.
            work = work < 0 ? work + 4 : work;
            exhaust(player, thirst, Math.clamp(work, 0, 1) + (player.tickCount % 20 == 0 ? RESTING : 0));
            if (thirst.water <= 0 && player.tickCount % 80 == 0) {
                player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PARCHED)), 1);
            }
        }
        if (player.tickCount % 20 == 0) {
            Drinking.send(player);
        }
    }

    /** Uses up water, with a warning when it runs low. */
    public static void exhaust(ServerPlayer player, Thirst thirst, float amount) {
        int before = thirst.water;
        thirst.exhaust(amount * SurvivalConfig.THIRST_SPEED.get().floatValue());
        if (before > LOW && thirst.water <= LOW) {
            player.displayClientMessage(Component.translatable("message.rhys_survival.thirsty"), true);
        } else if (before > 0 && thirst.water <= 0) {
            player.displayClientMessage(Component.translatable("message.rhys_survival.parched"), true);
        }
    }

    /** Normal food and drinks give water too. The amounts are in a data map, so data packs can change them. */
    @SubscribeEvent
    public static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItem();
        if (isWaterBottle(stack)) {
            WaterContents contents = WaterContents.get(stack);
            Drinking.drink(player, contents.water().isLiquid() ? contents.water() : Water.STILL, Drinking.WATER_PER_DRINK);
            return;
        }
        Integer water = stack.getItemHolder().getData(ModDataMaps.WATER);
        if (water != null && Drinking.getsThirsty(player)) {
            player.getData(ModAttachments.THIRST).add(water);
            Drinking.send(player);
        }
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stack.is(Items.POTION) && stack.has(DataComponents.POTION_CONTENTS) && stack.get(DataComponents.POTION_CONTENTS).is(Potions.WATER);
    }

    /** Buckets and bottles remember what kind of water they were dipped in. */
    @SubscribeEvent
    public static void onDip(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && (event.getItemStack().is(Items.BUCKET) || event.getItemStack().is(Items.GLASS_BOTTLE))) {
            Water.lookedAt(player).ifPresent(pos -> player.getData(ModAttachments.THIRST).dippedIn = Water.in(player.level().getBiome(pos)));
        }
    }

    /** Runs right after, when the filled bucket or bottle is in the inventory. */
    private static void markFilledItems(ServerPlayer player, Thirst thirst) {
        if (thirst.dippedIn == Water.NONE) {
            return;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if ((stack.is(Items.WATER_BUCKET) || isWaterBottle(stack)) && !stack.has(ModComponents.WATER)) {
                stack.set(ModComponents.WATER, WaterContents.of(thirst.dippedIn, 1));
            }
        }
        thirst.dippedIn = Water.NONE;
    }
}
