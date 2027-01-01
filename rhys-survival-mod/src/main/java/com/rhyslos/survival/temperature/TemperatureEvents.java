package com.rhyslos.survival.temperature;

import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Warmth;
import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.clothing.Clothing;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.light.Fire;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModEffects;
import com.rhyslos.survival.water.ThirstEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Keeps every player's temperature up to date, once a second, and applies what it does to them. */
public final class TemperatureEvents {
    public static final ResourceLocation STAT = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "temperature");
    public static final ResourceKey<DamageType> HEAT = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "heat"));
    private static final ResourceLocation SLOWDOWN = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "temperature_slowdown");
    private static final ResourceLocation SNOW_SLOWDOWN = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "heavy_armour_in_snow");
    /** How many blocks away a fire can still be felt. */
    private static final int FIRE_RANGE = 6;

    private TemperatureEvents() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.tickCount % 20 == 0) {
                update(player);
            }
            breathe(player);
        }
    }

    /** Small clouds from the mouth in the cold, that everyone nearby can see. */
    private static void breathe(ServerPlayer player) {
        float temperature = player.getData(ModAttachments.BODY_TEMPERATURE).temperature;
        // You breathe faster when you're freezing. Each breath is a few puffs in a row.
        int pause = temperature < Climate.FREEZING ? 45 : 70;
        if (temperature >= Climate.COLD || player.tickCount % pause > 6 || player.tickCount % 2 != 0 || player.isUnderWater()) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 mouth = player.getEyePosition().add(look.scale(0.45)).add(0, -0.16, 0);
        // With a count of 0, the next three numbers are the direction it moves in.
        player.serverLevel().sendParticles(ParticleTypes.WHITE_SMOKE, mouth.x, mouth.y, mouth.z, 0, look.x, look.y + 0.15, look.z, 0.06);
    }

    public static void update(ServerPlayer player) {
        BodyTemperature body = player.getData(ModAttachments.BODY_TEMPERATURE);
        float before = body.temperature;
        boolean affected = SurvivalConfig.TEMPERATURE.get() && player.gameMode.isSurvival() && player.isAlive();
        if (affected) {
            float fire = warmthFromFire(player.level(), player.blockPosition());
            body.wetness = wetness(player, body.wetness, fire);
            body.temperature = Climate.step(before, target(player, body.wetness, fire));
        } else {
            body.temperature = 0;
            body.wetness = 0;
        }
        applyEffects(player, before, body.temperature, affected);
        showEffect(player, body.temperature);
        PlayerStats.send(player, STAT, body.temperature);
    }

    private static float target(ServerPlayer player, float wetness, float fire) {
        float target = Climate.target(surroundings(player, wetness, fire));
        if (Calendar.isWinter(player.level()) && player.level().dimensionType().natural() && player.level().canSeeSky(player.blockPosition())) {
            target -= player.level().isNight() ? 20 : 12;
        }
        if (target < 0) {
            target = Math.min(target + Warmth.of(player), 0);
        }
        // A cooling inlay helps in the desert, but the Nether is too much for it.
        if (target > 0 && !player.level().dimensionType().ultraWarm()) {
            for (ItemStack armour : player.getArmorSlots()) {
                target = Math.max(target - Clothing.cooling(armour), 0);
            }
        }
        return target;
    }

    private static Climate.Surroundings surroundings(ServerPlayer player, float wetness, float fire) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        var fireProtection = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FIRE_PROTECTION);
        float warm = 0;
        int metal = 0;
        int fireProof = 0;
        for (ItemStack armour : player.getArmorSlots()) {
            warm += Clothing.warmth(armour);
            if (Clothing.isBareMetal(armour)) {
                metal++;
            }
            if (armour.getEnchantmentLevel(fireProtection) > 0) {
                fireProof++;
            }
        }
        return new Climate.Surroundings(level.getBiome(pos).value().getBaseTemperature(), level.dimensionType().ultraWarm(), level.isNight(), level.canSeeSky(pos),
                pos.getY(), wetness, fire, warm, metal, fireProof, player.hasEffect(MobEffects.FIRE_RESISTANCE));
    }

    private static float wetness(ServerPlayer player, float wetness, float fire) {
        if (player.isInWater()) {
            return 1;
        }
        if (player.isInWaterOrRain()) {
            return Math.min(wetness + 0.04F, 1);
        }
        return Math.max(wetness - (fire > 0 ? 0.05F : 0.015F), 0);
    }

    /** From 0 to 60, depending on how close the nearest fire is. */
    public static float warmthFromFire(Level level, BlockPos pos) {
        double nearest = Double.MAX_VALUE;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-FIRE_RANGE, -3, -FIRE_RANGE), pos.offset(FIRE_RANGE, 3, FIRE_RANGE))) {
            double distance = near.distSqr(pos);
            if (distance < nearest && Fire.warmsPlayers(level.getBlockState(near))) {
                nearest = distance;
            }
        }
        // Full warmth for the first two blocks, then less and less.
        return Math.clamp((float) (60 * (1 - (Math.sqrt(nearest) - 2) / (FIRE_RANGE - 1))), 0, 60);
    }

    /** A thin layer that lies everywhere all winter shouldn't slow anyone down. */
    private static boolean isHeavySnow(BlockState state) {
        return state.is(BlockTags.SNOW) && !(state.is(ModTags.EASY_WHEN_THIN) && state.hasProperty(BlockStateProperties.LAYERS) && state.getValue(BlockStateProperties.LAYERS) == 1);
    }

    private static void applyEffects(ServerPlayer player, float before, float now, boolean affected) {
        boolean freezing = now < Climate.FREEZING;
        boolean burning = now > Climate.BURNING;
        slow(player, SLOWDOWN, freezing || burning ? -0.15 : 0);
        slow(player, SNOW_SLOWDOWN, affected && (isHeavySnow(player.getBlockStateOn()) || isHeavySnow(player.getInBlockState())) ? -0.08 * heavyPieces(player) : 0);
        if (!affected) {
            return;
        }

        if (now > Climate.HOT) {
            if (SurvivalConfig.THIRST.get()) {
                ThirstEvents.exhaust(player, player.getData(ModAttachments.THIRST), (now - Climate.HOT) * 0.01F);
            } else {
                player.causeFoodExhaustion((now - Climate.HOT) * 0.004F);
            }
        }
        if ((freezing || burning) && player.tickCount % 80 == 0 && player.level().getDifficulty() != Difficulty.PEACEFUL) {
            player.hurt(freezing ? player.damageSources().freeze() : heat(player), 1);
        }

        if (before >= Climate.COLD && now < Climate.COLD) {
            tell(player, "cold");
        } else if (before >= Climate.FREEZING && freezing) {
            tell(player, "freezing");
        } else if (before <= Climate.HOT && now > Climate.HOT) {
            tell(player, "hot");
        } else if (before <= Climate.BURNING && burning) {
            tell(player, "burning");
        }
    }

    /** Shows it like a potion effect, which tells how to fix it in the inventory. */
    private static void showEffect(ServerPlayer player, float temperature) {
        Holder<MobEffect> now = ModEffects.of(temperature);
        for (Holder<MobEffect> effect : ModEffects.TEMPERATURE) {
            if (effect != now && player.hasEffect(effect)) {
                player.removeEffect(effect);
            }
        }
        if (now != null && !player.hasEffect(now)) {
            player.addEffect(new MobEffectInstance(now, MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
        }
    }

    private static int heavyPieces(ServerPlayer player) {
        int pieces = 0;
        for (ItemStack armour : player.getArmorSlots()) {
            if (Clothing.isHeavy(armour)) {
                pieces++;
            }
        }
        return pieces;
    }

    private static void slow(ServerPlayer player, ResourceLocation id, double amount) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (amount == 0) {
            speed.removeModifier(id);
        } else {
            speed.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static DamageSource heat(ServerPlayer player) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HEAT));
    }

    private static void tell(ServerPlayer player, String state) {
        player.displayClientMessage(Component.translatable("message.rhys_survival." + state), true);
    }

    /** Shivering slows down healing, and freezing stops it. */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            float temperature = player.getData(ModAttachments.BODY_TEMPERATURE).temperature;
            if (temperature < Climate.FREEZING) {
                event.setCanceled(true);
            } else if (temperature < Climate.COLD) {
                event.setAmount(event.getAmount() * 0.5F);
            }
        }
    }
}
