package com.rhyslos.villagers.people;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.dialogue.Talk;
import com.rhyslos.villagers.trade.Goods;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** A villager with a name, a job, a tier and things to do. It replaces the normal ones. */
public class RhyVillager extends AbstractVillager implements RangedAttackMob {
    private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(RhyVillager.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(RhyVillager.class, EntityDataSerializers.INT);
    /** Shows a mark over the head of someone who needs help. */
    private static final EntityDataAccessor<Boolean> NEEDS_HELP = SynchedEntityData.defineId(RhyVillager.class, EntityDataSerializers.BOOLEAN);

    private UUID village;
    private Mood mood = Mood.CHEERFUL;
    private int experience;
    /** What the stock is made from. It grows a little each day, and faster when players sell materials. */
    private int supplies = 6;
    /** How many of each thing for sale is left. */
    public final Map<String, Integer> stock = new TreeMap<>();
    /** How many of each thing has been bought from players today. */
    public final Map<String, Integer> boughtToday = new TreeMap<>();
    /** The job a child has been watching, and for how many days. */
    private Job learning = Job.NONE;
    private int daysLearned;
    private BlockPos bed;
    /** Whoever this villager is walking with, on the way to another village. */
    private UUID following;
    /** What they remember about each player. */
    private CompoundTag people = new CompoundTag();
    /** The player who's talking to it right now. Not saved. */
    private Player talkingTo;

    public RhyVillager(EntityType<? extends RhyVillager> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
            navigation.setCanFloat(true);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JOB, 0);
        builder.define(TIER, 1);
        builder.define(NEEDS_HELP, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        VillagerGoals.add(this, goalSelector, targetSelector);
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    // Who they are

    public Job job() {
        return Job.values()[Math.clamp(entityData.get(JOB), 0, Job.values().length - 1)];
    }

    public int tier() {
        return entityData.get(TIER);
    }

    public Mood mood() {
        return mood;
    }

    public boolean needsHelp() {
        return entityData.get(NEEDS_HELP);
    }

    public void setNeedsHelp(boolean help) {
        entityData.set(NEEDS_HELP, help);
    }

    public void setJob(Job job, int tier) {
        entityData.set(JOB, job.ordinal());
        entityData.set(TIER, tier);
        experience = tier == 3 ? VillagersConfig.TIER_3_EXPERIENCE.get() : tier == 2 ? VillagersConfig.TIER_2_EXPERIENCE.get() : 0;
        stock.clear();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0);
        }
        setItemSlot(EquipmentSlot.MAINHAND, tool(job, tier));
        setItemSlot(EquipmentSlot.OFFHAND, job == Job.GUARD ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.HEAD, job == Job.GUARD ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(job.fights() ? 25 + tier * 5 : 20);
        setHealth(getMaxHealth());
        Goods.restock(this);
    }

    /** Back to nothing, after losing everyone's trust. */
    public void loseJob() {
        setJob(Job.NONE, 1);
    }

    private static ItemStack tool(Job job, int tier) {
        return switch (job) {
            case GUARD -> new ItemStack(Items.IRON_SWORD);
            case ARCHER -> {
                // The bows from the Combat mod, and a better one for each tier.
                Item bow = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(RhyMods.COMBAT, tier >= 4 ? "warbow" : tier == 3 ? "longbow" : "hunting_bow"));
                yield new ItemStack(bow == Items.AIR ? Items.BOW : bow);
            }
            case FARMER -> new ItemStack(Items.IRON_HOE);
            case HUNTER -> new ItemStack(Items.IRON_AXE);
            case CARTOGRAPHER -> new ItemStack(Items.MAP);
            case FISHER -> new ItemStack(Items.FISHING_ROD);
            case SHIPWRIGHT -> new ItemStack(Items.IRON_AXE);
            case BLACKSMITH -> {
                Item hammer = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(RhyMods.BLACKSMITHING, "smithing_hammer"));
                yield new ItemStack(hammer == Items.AIR ? Items.IRON_AXE : hammer);
            }
            default -> ItemStack.EMPTY;
        };
    }

    public void settle(UUID village, String name, Mood mood) {
        this.village = village;
        this.mood = mood;
        if (name != null) {
            setCustomName(Component.literal(name));
        }
        setPersistenceRequired();
    }

    public UUID villageId() {
        return village;
    }

    /** The village they live in, or null. */
    public Village village() {
        return level() instanceof ServerLevel server && village != null ? Villages.of(server).get(village) : null;
    }

    // Getting better

    /** Returns true when they reach a new tier. */
    public boolean gainExperience(int amount) {
        experience += amount;
        int reached = experience >= VillagersConfig.TIER_3_EXPERIENCE.get() ? 3 : experience >= VillagersConfig.TIER_2_EXPERIENCE.get() ? 2 : 1;
        if (job() != Job.NONE && reached > tier()) {
            entityData.set(TIER, reached);
            betterBow();
            Goods.restock(this);
            return true;
        }
        return false;
    }

    public int experience() {
        return experience;
    }

    public void becomeGrandMaster() {
        entityData.set(TIER, 4);
        betterBow();
        Goods.restock(this);
    }

    /** Also for archers who got their bow before the Combat mod was there. */
    private void betterBow() {
        if (job() == Job.ARCHER) {
            setItemSlot(EquipmentSlot.MAINHAND, tool(Job.ARCHER, tier()));
        }
    }

    public int supplies() {
        return supplies;
    }

    public void addSupplies(int amount) {
        supplies = Math.clamp(supplies + amount, 0, 200);
    }

    /** A child watches a master at work. */
    public void watch(Job master) {
        if (learning != master) {
            learning = master;
            daysLearned = 0;
        }
        daysLearned++;
    }

    /** Has learned enough of this job to start at tier 2. */
    public boolean isApprenticeOf(Job job) {
        return learning == job && daysLearned >= 2;
    }

    public Job learning() {
        return learning;
    }

    // Walking along with a player

    public void follow(Player player) {
        following = player == null ? null : player.getUUID();
    }

    public Player followed() {
        return following == null ? null : level().getPlayerByUUID(following);
    }

    public boolean isFollowing(Player player) {
        return player.getUUID().equals(following);
    }

    public BlockPos bed() {
        return bed;
    }

    public void setBed(BlockPos bed) {
        this.bed = bed;
    }

    // Talking

    /** Called when someone starts to talk with them. They get to know you over several days. */
    public void meet(Player player) {
        CompoundTag memory = memory(player);
        int today = (int) (level().getDayTime() / 24000);
        if (!memory.contains("LastDay") || memory.getInt("LastDay") != today) {
            memory.putInt("Days", memory.getInt("Days") + 1);
            memory.putInt("LastDay", today);
        }
        people.put(player.getStringUUID(), memory);
    }

    private CompoundTag memory(Player player) {
        return people.getCompound(player.getStringUUID());
    }

    /** Stranger, acquaintance or friend. */
    public String knows(Player player) {
        int days = memory(player).getInt("Days");
        return days < 3 ? "stranger" : days < 8 ? "acquaintance" : "friend";
    }

    public Set<String> memories(Player player) {
        return memory(player).getCompound("Memories").getAllKeys();
    }

    /** Returns false if they remembered it already. */
    public boolean remember(Player player, String what) {
        if (memories(player).contains(what)) {
            return false;
        }
        CompoundTag memory = memory(player);
        CompoundTag memories = memory.getCompound("Memories");
        memories.putBoolean(what, true);
        memory.put("Memories", memories);
        people.put(player.getStringUUID(), memory);
        return true;
    }

    public void talkWith(Player player) {
        talkingTo = player;
    }

    public boolean isTalking() {
        return talkingTo != null;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive() || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (isSleeping()) {
                stopSleeping();
            }
            Talk.start(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (talkingTo != null) {
            if (talkingTo.isRemoved() || distanceToSqr(talkingTo) > 100 || hurtTime > 0) {
                talkingTo = null;
            } else {
                getNavigation().stop();
                getLookControl().setLookAt(talkingTo, 30, 30);
            }
        }
        if (tickCount % 100 == 0 && getHealth() < getMaxHealth() && isSleeping()) {
            heal(1);
        }
    }

    // Fighting

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power, getMainHandItem());
        double x = target.getX() - getX();
        double z = target.getZ() - getZ();
        arrow.shoot(x, target.getY(0.33) - arrow.getY() + Math.sqrt(x * x + z * z) * 0.2, z, 1.6F, 8 - tier() * 2);
        arrow.setBaseDamage(1.5 + tier() * 0.5);
        playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F);
        level().addFreshEntity(arrow);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof RhyVillager) && super.canAttack(target);
    }

    public static boolean isEnemy(LivingEntity target) {
        return target instanceof Enemy;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Guards don't hit their friends by accident.
        if (source.getEntity() instanceof RhyVillager) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player && village() != null) {
            village().changeReputation(player, -4);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server && village() != null) {
            village().onDeath(server, this, source.getEntity() instanceof ServerPlayer player ? player : null);
        }
    }

    // Required by Minecraft's own villagers, but trading works differently here

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
    }

    @Override
    protected void updateTrades() {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("job.rhys_villagers." + job().id());
    }

    // Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Job", job().name());
        tag.putInt("Tier", tier());
        tag.putString("Mood", mood.name());
        tag.putInt("Experience", experience);
        tag.putInt("Supplies", supplies);
        tag.putString("Learning", learning.name());
        tag.putInt("DaysLearned", daysLearned);
        tag.put("People", people);
        tag.put("Stock", numbers(stock));
        tag.put("BoughtToday", numbers(boughtToday));
        if (village != null) {
            tag.putUUID("Village", village);
        }
        if (following != null) {
            tag.putUUID("Following", following);
        }
        if (bed != null) {
            tag.putLong("Bed", bed.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(JOB, read(Job.values(), tag.getString("Job")).ordinal());
        entityData.set(TIER, Math.clamp(tag.getInt("Tier"), 1, 4));
        betterBow();
        mood = read(Mood.values(), tag.getString("Mood"));
        experience = tag.getInt("Experience");
        supplies = tag.getInt("Supplies");
        learning = read(Job.values(), tag.getString("Learning"));
        daysLearned = tag.getInt("DaysLearned");
        people = tag.getCompound("People");
        readNumbers(tag.getCompound("Stock"), stock);
        readNumbers(tag.getCompound("BoughtToday"), boughtToday);
        village = tag.hasUUID("Village") ? tag.getUUID("Village") : null;
        following = tag.hasUUID("Following") ? tag.getUUID("Following") : null;
        bed = tag.contains("Bed") ? BlockPos.of(tag.getLong("Bed")) : null;
    }

    private static <T extends Enum<T>> T read(T[] values, String name) {
        for (T value : values) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return values[0];
    }

    private static CompoundTag numbers(Map<String, Integer> numbers) {
        CompoundTag tag = new CompoundTag();
        numbers.forEach(tag::putInt);
        return tag;
    }

    private static void readNumbers(CompoundTag tag, Map<String, Integer> numbers) {
        numbers.clear();
        tag.getAllKeys().forEach(key -> numbers.put(key, tag.getInt(key)));
    }
}
