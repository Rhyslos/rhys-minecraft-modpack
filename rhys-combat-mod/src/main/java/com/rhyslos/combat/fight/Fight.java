package com.rhyslos.combat.fight;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatConfig;
import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.shield.CombatShield;
import com.rhyslos.combat.shield.ShieldKind;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.network.Send;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** The rules for fighting with two-handed weapons. Skeletons follow the same ones as players. */
public final class Fight {
    /** What a player's game asks for. */
    public static final ResourceLocation CUT = Combat.id("cut");
    public static final ResourceLocation HEAVY = Combat.id("heavy");
    public static final ResourceLocation DODGE = Combat.id("dodge");
    public static final ResourceLocation THROW = Combat.id("throw");
    /** Your stamina, from 0 to 100. Below zero means you're exhausted, and have that much back. */
    public static final ResourceLocation STAMINA = Combat.id("stamina");

    /** Dodging is for fighters. Nobody can do it with one of these in their hands, and the Magic mod puts its own things here. */
    public static final TagKey<Item> NO_DODGING = TagKey.create(Registries.ITEM, Combat.id("no_dodging"));
    /** How many ticks after a dodge you can dash back in with daggers. */
    private static final int DASH_TICKS = 22;
    /** The distance of a dodge, tick by tick. */
    private static final double[] DODGE_STEPS = {0.5, 0.5, 0.42, 0.33, 0.22, 0.13};
    private static final int STAGGERED_BY_PARRY = 30;
    private static final float WEAK_SPEED = 0.65F;
    /** Skeletons are slower than you, so you can see what's coming. */
    public static final float SKELETON_SPEED = 0.72F;

    private Fight() {
    }

    public static void init() {
        PlayerActions.handle(CUT, (player, stab) -> {
            Fighter fighter = Fighter.of(player);
            // It may still look a little busy here because of the way the message takes.
            boolean almost = fighter.move().isSwing() && fighter.time() > fighter.timing().follow() - 0.15F + (fighter.landed ? 0 : fighter.style().missed);
            if (canFight(player) && (!fighter.isBusy() || almost)) {
                player.stopUsingItem();
                cut(player, stab == 1);
                tell(player, fighter, false);
            } else {
                tell(player, fighter, true);
            }
        });
        PlayerActions.handle(HEAVY, (player, nothing) -> {
            Fighter fighter = Fighter.of(player);
            if (canFight(player) && fighter.isWindingUp() && fighter.move() != Move.HEAVY && !fighter.weak) {
                heavy(player);
                tell(player, fighter, false);
            }
        });
        PlayerActions.handle(THROW, (player, nothing) -> {
            Fighter fighter = Fighter.of(player);
            if (canThrow(player)) {
                player.stopUsingItem();
                wind(player);
                tell(player, fighter, false);
            } else {
                tell(player, fighter, true);
            }
        });
        PlayerActions.handle(DODGE, (player, direction) -> {
            if (player.isAlive() && !player.isSpectator() && canDodge(player, Fighter.of(player))) {
                player.stopUsingItem();
                dodge(player, direction);
                tell(player, Fighter.of(player), false);
            }
        });
    }

    private static boolean canFight(LivingEntity fighter) {
        return fighter.isAlive() && !fighter.isSpectator() && Weapons.isHeldBy(fighter);
    }

    // Starting on something. These run on both sides, so your own game doesn't have to wait for an answer.

    private static void hold(LivingEntity entity, Fighter fighter) {
        Style style = Weapons.style(entity);
        if (style != null) {
            fighter.hold(style);
            fighter.mirrored = Weapons.isMirrored(entity);
            fighter.isShort = Weapons.held(entity).getItem() instanceof Dagger;
        }
    }

    /** A cut that follows the one before it, or a stab. */
    public static void cut(LivingEntity attacker, boolean stab) {
        Fighter fighter = Fighter.of(attacker);
        boolean follows = fighter.move().isSwing();
        hold(attacker, fighter);
        boolean weak = isExhausted(attacker);
        float speed = weak ? WEAK_SPEED : attacker instanceof Player ? 1 : SKELETON_SPEED;
        boolean dashes = fighter.style() == Style.DAGGERS && !follows && fighter.sinceDodge < DASH_TICKS;
        fighter.set(dashes ? Move.DASH : stab ? Move.STAB : follows ? fighter.move().next() : Move.CUT1, speed);
        fighter.weak = weak;
        spend(attacker, weak ? 0 : CombatConfig.CUT_STAMINA.get().floatValue() * fighter.style().stamina);
    }

    /** You can't spin around on a horse. */
    private static boolean canTurnHeavy(LivingEntity attacker) {
        return !(attacker.isPassenger() && Fighter.of(attacker).style().goesAround(Move.HEAVY));
    }

    /** Turns a cut that has barely started into a heavy hit. */
    public static void heavy(LivingEntity attacker) {
        Fighter fighter = Fighter.of(attacker);
        if (!canTurnHeavy(attacker)) {
            return;
        }
        fighter.set(Move.HEAVY, fighter.speed(), fighter.age());
        spend(attacker, (CombatConfig.HEAVY_STAMINA.get().floatValue() - CombatConfig.CUT_STAMINA.get().floatValue()) * fighter.style().stamina);
    }

    public static boolean canThrow(Player player) {
        return canFight(player) && player.getMainHandItem().getItem() instanceof Spear && !Fighter.of(player).isBusy() && !isExhausted(player);
    }

    /** Starts to throw a spear. */
    public static void wind(LivingEntity thrower) {
        Fighter fighter = Fighter.of(thrower);
        hold(thrower, fighter);
        fighter.set(Move.THROW, 1);
        spend(thrower, CombatConfig.HEAVY_STAMINA.get().floatValue() * fighter.style().stamina);
    }

    private static void letGo(ServerLevel level, LivingEntity thrower, Fighter fighter) {
        ItemStack spear = thrower.getMainHandItem();
        float damage = (float) thrower.getAttributeValue(Attributes.ATTACK_DAMAGE) * fighter.move().damage * (1 + charge(thrower) * 0.5F);
        boolean keeps = thrower.hasInfiniteMaterials();
        ItemStack thrown = spear.copyWithCount(1);
        thrown.hurtAndBreak(1, level, null, broken -> {
        });
        ThrownSpear flying = new ThrownSpear(level, thrower, thrown.isEmpty() ? spear.copyWithCount(1) : thrown, damage);
        flying.pickup = keeps ? AbstractArrow.Pickup.CREATIVE_ONLY : thrower instanceof Player && !thrown.isEmpty() ? AbstractArrow.Pickup.ALLOWED : AbstractArrow.Pickup.DISALLOWED;
        flying.shootFromRotation(thrower, thrower.getXRot(), thrower.getYHeadRot(), 0, 2, 0.6F);
        level.addFreshEntity(flying);
        if (!keeps) {
            spear.shrink(1);
        }
        sound(thrower, SoundEvents.TRIDENT_THROW.value(), 0.9F);
    }

    public static boolean canDodge(Player player, Fighter fighter) {
        if (player.isHolding(held -> held.is(NO_DODGING))) {
            return false;
        }
        // With daggers you can slip out of your own attack.
        boolean slips = fighter.style() == Style.DAGGERS && fighter.move().isSwing() && Weapons.style(player) == Style.DAGGERS;
        return (!fighter.isBusy() || slips) && !isExhausted(player) && player.onGround() && !player.isPassenger();
    }

    /** @param direction in degrees from where you look: 180 is straight back */
    public static void dodge(LivingEntity entity, int direction) {
        Fighter fighter = Fighter.of(entity);
        fighter.dodges = fighter.sinceDodge < 40 ? fighter.dodges + 1 : 1;
        int free = java.util.stream.StreamSupport.stream(entity.getArmorSlots().spliterator(), false).filter(Armour::isMedium).count() >= 3 ? 3 : 1;
        free += Weapons.style(entity) == Style.DAGGERS ? 2 : 0;
        fighter.set(Move.DODGE, 1);
        fighter.sinceDodge = 0;
        // Never forwards.
        int turn = Mth.clamp(Math.abs(Mth.wrapDegrees(direction)), 90, 180) * (Mth.wrapDegrees(direction) < 0 ? -1 : 1);
        fighter.dodge = Vec3.directionFromRotation(0, entity.getYRot() + turn);
        if (fighter.dodges > free) {
            spend(entity, CombatConfig.DODGE_STAMINA.get().floatValue());
        }
        if (!entity.level().isClientSide) {
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, entity.getSoundSource(), 0.6F, 1.5F);
        }
    }

    // Stamina

    /** Until half of it is back, you only have slow and weak swings. */
    public static boolean isExhausted(LivingEntity entity) {
        return entity instanceof Player player && !player.hasInfiniteMaterials() && (player.level().isClientSide ? PlayerStats.received(STAMINA, Fighter.FULL) < 0 : Fighter.of(player).exhausted);
    }

    private static void spend(LivingEntity entity, float amount) {
        if (!(entity instanceof ServerPlayer player) || player.hasInfiniteMaterials() || amount <= 0) {
            return;
        }
        Fighter fighter = Fighter.of(player);
        fighter.stamina = Math.max(fighter.stamina - amount, 0);
        fighter.rest = 0;
        fighter.exhausted |= fighter.stamina <= 0;
    }

    private static void recover(ServerPlayer player, Fighter fighter) {
        if (++fighter.rest > 16) {
            fighter.stamina = Math.min(fighter.stamina + CombatConfig.STAMINA_BACK.get().floatValue() / 20 * (fighter.move() == Move.BLOCK ? 0.4F : 1), Fighter.FULL);
            fighter.exhausted &= fighter.stamina < Fighter.FULL / 2;
        }
        int shown = fighter.exhausted ? -1 - Math.round(fighter.stamina) : Math.round(fighter.stamina);
        if (shown != fighter.sent && (player.tickCount % 2 == 0 || shown == 100 || shown < 0 != fighter.sent < 0)) {
            fighter.sent = shown;
            PlayerStats.send(player, STAMINA, shown);
        }
    }

    // Every tick

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        Fighter fighter = Fighter.known(entity);
        if (fighter == null && !Weapons.isHeldBy(entity)) {
            return;
        }
        fighter = Fighter.of(entity);
        // A player's own game decides where they go.
        boolean here = entity.isControlledByLocalInstance() && !(entity instanceof ServerPlayer);
        Style before = fighter.style();
        boolean wasMirrored = fighter.mirrored;
        hold(entity, fighter);
        // You can't start with one weapon and go on with another.
        if (fighter.move().isSwing() && (!Weapons.isHeldBy(entity) || before != fighter.style() || wasMirrored != fighter.mirrored)) {
            fighter.set(Move.GUARD, 1);
        }
        boolean blocking = Weapons.isBlocking(entity);
        if (blocking && !fighter.isBusy() && fighter.move() != Move.BLOCK && fighter.move() != Move.PARRY) {
            int waited = fighter.sinceBlock;
            fighter.set(Move.BLOCK, 1);
            // Tapping it again and again only blocks. Skeletons and guards never parry, because then you could never know.
            boolean parries = entity instanceof Player || fighter.style().isTwoHanded() && !(entity instanceof AbstractSkeleton);
            fighter.blockedFor = waited < 10 || !parries ? Weapons.parryTicks(entity) + 1 : 0;
        } else if (!blocking && fighter.move() == Move.BLOCK) {
            fighter.set(Move.GUARD, 1);
        }
        boolean winding = fighter.isWindingUp();
        Move move = fighter.move();
        int age = fighter.age();
        float forward = fighter.tick();
        if (here) {
            carry(entity, fighter, move, forward, age);
        }
        if (Weapons.isHeldBy(entity) && move != Move.GUARD) {
            // The whole body faces where you look.
            entity.yBodyRot = Mth.approachDegrees(entity.yBodyRot, entity.getYHeadRot(), 25);
        }
        if (entity.level() instanceof ServerLevel level) {
            if (winding && move == fighter.move() && !fighter.isWindingUp() && !fighter.struck) {
                fighter.struck = true;
                strike(level, entity, fighter);
            }
            if (fighter.isStaggered() && entity.tickCount % 5 == 0) {
                level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY(1.05), entity.getZ(), 3, 0.25, 0.1, 0.25, 0.05);
            }
            if (entity instanceof ServerPlayer player) {
                recover(player, fighter);
            }
        }
    }

    /** The move itself decides where you go, and not your feet. */
    private static void carry(LivingEntity entity, Fighter fighter, Move move, float forward, int age) {
        Vec3 speed = entity.getDeltaMovement();
        if (move == Move.DODGE && fighter.move() == Move.DODGE && age < DODGE_STEPS.length) {
            entity.setDeltaMovement(fighter.dodge.x * DODGE_STEPS[age], speed.y, fighter.dodge.z * DODGE_STEPS[age]);
        } else if (entity.isPassenger()) {
            return;
        } else if (move.isSwing() && fighter.isBusy() && (entity.onGround() || forward > 0)) {
            Vec3 ahead = Vec3.directionFromRotation(0, entity.getYHeadRot());
            // You stop at whoever is in front of you, instead of walking through them.
            AABB next = entity.getBoundingBox().move(ahead.scale(0.25 + forward)).deflate(0.1, 0, 0.1);
            if (forward > 0 && !entity.level().getEntitiesOfClass(LivingEntity.class, next, other -> other != entity && other.isAlive() && other.isPushable()).isEmpty()) {
                forward = 0;
            }
            entity.setDeltaMovement(ahead.x * forward, speed.y, ahead.z * forward);
        } else if (fighter.isStaggered() && entity.onGround()) {
            entity.setDeltaMovement(speed.x * 0.7, speed.y, speed.z * 0.7);
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.stopUsingItem();
            }
        }
    }

    // Hitting

    private static void strike(ServerLevel level, LivingEntity attacker, Fighter fighter) {
        Move move = fighter.move();
        if (move == Move.THROW) {
            letGo(level, attacker, fighter);
            return;
        }
        sound(attacker, SoundEvents.PLAYER_ATTACK_SWEEP, move == Move.HEAVY ? 0.6F : move == Move.STAB ? 1.3F : 0.85F);
        ItemStack sword = fighter.style().usesRight(move) ? Weapons.held(attacker) : attacker.getOffhandItem();
        boolean hit = false;
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(fighter.style().reach(move) + 1), target -> reaches(attacker, target, move));
        if (fighter.style() == Style.DAGGERS && targets.size() > 1) {
            // Too short for more than one, so it's the one you look at the most.
            Vec3 look = attacker.getViewVector(1);
            targets = List.of(Collections.max(targets, Comparator.comparingDouble(target -> target.getBoundingBox().getCenter().subtract(attacker.getEyePosition()).multiply(1, 0, 1).normalize().dot(look))));
        }
        for (LivingEntity target : targets) {
            if (hit(level, attacker, target, sword, fighter)) {
                hit = true;
            }
        }
        if (hit && fighter.style().isPunch(move)) {
            sound(attacker, fighter.style() == Style.SHIELD ? SoundEvents.SHIELD_BLOCK : SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7F);
        } else if (hit) {
            sound(attacker, move == Move.HEAVY ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, move == Move.HEAVY ? 0.7F : 0.9F);
            if (attacker instanceof Player) {
                if (fighter.style().usesRight(move)) {
                    Weapons.held(attacker).hurtAndBreak(1, attacker, Weapons.hand(attacker));
                }
                if (fighter.style().usesLeft(move)) {
                    attacker.getOffhandItem().hurtAndBreak(1, attacker, EquipmentSlot.OFFHAND);
                }
            }
        }
        if (hit) {
            fighter.landed = true;
            send(attacker, new FightMessage(attacker.getId(), FightMessage.HIT, 1, 0), true);
        }
    }

    static boolean reaches(LivingEntity attacker, LivingEntity target, Move move) {
        Style style = Fighter.of(attacker).style();
        float reach = style.reach(move) * (Fighter.of(attacker).isShort && !style.isPair() && !style.isPunch(move) ? 0.88F : 1);
        if (target == attacker || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand || attacker.isPassengerOfSameVehicle(target) || attacker.isAlliedTo(target)) {
            return false;
        }
        // Monsters don't hit each other by accident.
        if (attacker instanceof Mob mob && target != mob.getTarget() && !(target instanceof Player)) {
            return false;
        }
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getViewVector(1);
        AABB box = target.getBoundingBox();
        AABB wider = box.inflate(style.thrusts(move) ? 0.45 : 0.3);
        // From inside the box there's no side to hit, so then it only matters that they're not behind you.
        boolean aimed = wider.clip(eye, eye.add(look.scale(reach))).isPresent() || wider.contains(eye) && look.dot(box.getCenter().subtract(eye).multiply(1, 0, 1)) > 0;
        // A wide cut shouldn't hurt your dog, or a villager in the crowd.
        boolean careful = attacker instanceof Player && (target instanceof AbstractVillager || target instanceof Animal || target instanceof TamableAnimal || target.getType().getCategory().isFriendly());
        if (!aimed && (style.thrusts(move) || careful)) {
            return false;
        }
        if (!aimed) {
            Vec3 near = new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y - 0.4, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
            double high = Math.abs(near.y - (eye.y - 0.4));
            if (near.distanceTo(eye.add(0, -0.4, 0)) > reach || high > 1.3) {
                return false;
            }
            double away = Math.toDegrees(Math.atan2(target.getZ() - attacker.getZ(), target.getX() - attacker.getX())) - 90;
            double width = Math.toDegrees(Math.atan2(target.getBbWidth() / 2, Math.max(attacker.distanceTo(target), 0.5)));
            // The cuts from side to side are wide, and the ones from above are narrow.
            double arc = style.goesAround(move) ? 180 : move == Move.CUT1 || move == Move.CUT2 ? 65 : 28;
            if (Math.abs(Mth.wrapDegrees(away - attacker.getYHeadRot())) > arc + width) {
                return false;
            }
        }
        return canCutThrough(attacker, target);
    }

    /** Grass, flowers and leaves don't stop a blade. Only real blocks do. */
    public static boolean canCutThrough(LivingEntity attacker, LivingEntity target) {
        Vec3 eye = attacker.getEyePosition();
        return isOpen(attacker.level(), eye, target.getEyePosition()) || isOpen(attacker.level(), eye, target.position().add(0, target.getBbHeight() / 2, 0));
    }

    public static boolean isOpen(Level level, Vec3 from, Vec3 to) {
        return BlockGetter.traverseBlocks(from, to, level, (world, pos) -> {
            BlockState state = world.getBlockState(pos);
            if (state.is(BlockTags.LEAVES)) {
                return null;
            }
            return state.getCollisionShape(world, pos).clip(from, to, pos) == null ? null : false;
        }, world -> true);
    }

    private static boolean hit(ServerLevel level, LivingEntity attacker, LivingEntity target, ItemStack sword, Fighter fighter) {
        Move move = fighter.move();
        DamageSource source = attacker instanceof Player player ? attacker.damageSources().playerAttack(player) : attacker.damageSources().mobAttack(attacker);
        float damage = strength(attacker, fighter.style(), move) * fighter.style().damage(move) * (fighter.weak ? 0.5F : 1) * (attacker instanceof Player ? 1 : CombatConfig.SKELETON_DAMAGE.get().floatValue());
        if (fighter.style() == Style.SPEAR) {
            damage *= isTooClose(attacker, target) && !fighter.style().goesAround(move) ? CombatConfig.SPEAR_TOO_CLOSE.get().floatValue() : 1;
            damage *= 1 + charge(attacker) * CombatConfig.SPEAR_CHARGE.get().floatValue();
        }
        damage = EnchantmentHelper.modifyDamage(level, sword, target, source, damage);
        // The swings are far enough apart already.
        target.invulnerableTime = 0;
        Vec3 before = target.getDeltaMovement();
        if (!target.hurt(source, damage)) {
            return false;
        }
        target.setDeltaMovement(before);
        float knockback = fighter.style().knockback(move) + (float) attacker.getAttributeValue(Attributes.ATTACK_KNOCKBACK) * 0.4F;
        Vec3 away = Vec3.directionFromRotation(0, attacker.getYHeadRot());
        target.knockback(knockback, -away.x, -away.z);
        target.hurtMarked = true;
        if (fighter.style() == Style.AXE) {
            breakArmour(target, move == Move.HEAVY ? 12 : 5);
        }
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, sword);
        attacker.setLastHurtMob(target);
        Fighter other = Fighter.known(target);
        boolean blocked = other != null && (other.move() == Move.BLOCK || other.isStaggered());
        if ((move == Move.HEAVY || fighter.style().isPunch(move)) && !blocked && target.isAlive()) {
            stagger(target, move == Move.HEAVY ? 14 : 18);
        }
        return true;
    }

    /** Minecraft only counts what's in the right hand, so this adds the weapon in the left one when that's the one that hits. */
    private static float strength(LivingEntity attacker, Style style, Move move) {
        double all = attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (Weapons.isMirrored(attacker)) {
            all += sharpness(attacker.getOffhandItem());
        } else if (style.usesLeft(move)) {
            double more = sharpness(attacker.getOffhandItem()) - sharpness(attacker.getMainHandItem());
            all += style.usesRight(move) ? more / 2 : more;
        }
        return (float) all;
    }

    private static double sharpness(ItemStack weapon) {
        double[] damage = {0};
        weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> damage[0] += attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE ? modifier.amount() : 0);
        return damage[0];
    }

    /** Past the point of the spear. */
    private static boolean isTooClose(LivingEntity attacker, LivingEntity target) {
        return target.getBoundingBox().distanceToSqr(attacker.getEyePosition().add(0, -0.4, 0)) < 1.3 * 1.3;
    }

    /** From 0 to 1, how fast you're riding. A galloping horse is 1. */
    private static float charge(LivingEntity attacker) {
        return attacker.getVehicle() instanceof LivingEntity mount ? (float) Math.clamp((mount.getKnownMovement().horizontalDistance() - 0.1) / 0.25, 0, 1) : 0;
    }

    private static void breakArmour(LivingEntity target, int wear) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() && target.getItemBySlot(slot).isDamageableItem()) {
                target.getItemBySlot(slot).hurtAndBreak(wear, target, slot);
            }
        }
    }

    /** Whether this hit comes from the swing of a battle axe. */
    private static boolean isAxe(Fighter attacker) {
        return attacker != null && attacker.move().isSwing() && attacker.style() == Style.AXE;
    }

    public static void stagger(LivingEntity target, int ticks) {
        Fighter.of(target).stagger(ticks);
        target.stopUsingItem();
        tell(target, Fighter.of(target), true);
    }

    // Being hit

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();
        if (!(source.getEntity() instanceof LivingEntity attacker) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || victim.level().isClientSide) {
            return;
        }
        boolean close = source.getDirectEntity() == attacker && !source.is(DamageTypeTags.IS_EXPLOSION);
        Fighter theirs = Fighter.known(attacker);
        if (close && theirs != null && theirs.isStaggered()) {
            event.setCanceled(true);
            return;
        }
        if (close && isAxe(theirs)) {
            float through = CombatConfig.AXE_THROUGH_ARMOUR.get().floatValue();
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * (1 - through));
        }
        Fighter fighter = Fighter.known(victim);
        if (fighter == null) {
            return;
        }
        if (fighter.isDodging() && !source.is(DamageTypeTags.IS_EXPLOSION)) {
            event.setCanceled(true);
            return;
        }
        boolean heavy = theirs != null && theirs.move() == Move.HEAVY;
        if (close && fighter.move() == Move.BLOCK && !heavy && isInFront(victim, attacker)) {
            if (fighter.blockedFor <= Weapons.parryTicks(victim)) {
                event.setCanceled(true);
                parry(victim, fighter, attacker);
                return;
            }
            if (fighter.style() == Style.SHIELD) {
                // The shield itself does the rest. See onShield.
                return;
            }
            // An axe is hard to stop.
            spend(victim, Mth.clamp(event.getAmount() * fighter.style().blocking, 8, 40) * (isAxe(theirs) ? 1.8F : 1));
            sound(victim, SoundEvents.ANVIL_LAND, 1.7F, 0.35F);
            event.setAmount(event.getAmount() * (fighter.exhausted ? 0.5F : CombatConfig.BLOCK_LETS_THROUGH.get().floatValue()));
            if (fighter.exhausted) {
                stagger(victim, 20);
            }
        } else if (fighter.isStaggered()) {
            event.setAmount(event.getAmount() * CombatConfig.STAGGER_BONUS.get().floatValue());
        }
    }

    /** A shield stops everything but heavy hits, and arrows too. But it costs you stamina. */
    @SubscribeEvent
    public static void onShield(LivingShieldBlockEvent event) {
        LivingEntity victim = event.getEntity();
        Fighter fighter = Fighter.known(victim);
        if (!event.getBlocked() || fighter == null || fighter.style() != Style.SHIELD || !Weapons.isHeldBy(victim) || victim.level().isClientSide) {
            return;
        }
        Fighter theirs = event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker ? Fighter.known(attacker) : null;
        boolean heavy = theirs != null && theirs.move() == Move.HEAVY;
        ShieldKind shield = CombatShield.held(victim);
        Vec3 from = event.getDamageSource().getSourcePosition();
        if (shield != null && shield.covers > 0 && from != null && from.subtract(victim.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, victim.getYHeadRot())) < shield.covers) {
            // The small one doesn't reach that far around.
            event.setBlocked(false);
            return;
        }
        float cost = shield == null ? fighter.style().blocking : shield.blocking * (shield == ShieldKind.KITE && victim.isPassenger() ? 0.5F : 1);
        spend(victim, Mth.clamp(event.getBlockedDamage() * cost, 4, 30) * (isAxe(theirs) ? 1.8F : 1));
        if (heavy) {
            event.setBlockedDamage(event.getBlockedDamage() * (1 - (shield == null ? 0.5F : shield.heavy)));
        }
        if (fighter.exhausted) {
            // It's knocked aside.
            if (victim instanceof Player player) {
                player.getCooldowns().addCooldown(player.getUseItem().getItem(), 40);
            }
            stagger(victim, 20);
        }
    }

    /** No blocking in the middle of a swing, or when you're exhausted. A plain sword isn't made for it, so it has to be told how long. */
    @SubscribeEvent
    public static void onRaise(LivingEntityUseItemEvent.Start event) {
        LivingEntity entity = event.getEntity();
        boolean shield = event.getItem().getItem() instanceof ShieldItem;
        boolean sword = !(event.getItem().getItem() instanceof TwoHanded) && event.getItem().is(ItemTags.SWORDS);
        if (!shield && !sword || !Weapons.isHeldBy(entity)) {
            return;
        }
        if (entity instanceof Player && (Fighter.of(entity).isBusy() || isExhausted(entity))) {
            event.setCanceled(true);
        } else if (sword) {
            event.setDuration(72000);
        }
    }

    /** With an empty other hand you can block with a normal sword, and with two you cross them. */
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        Style style = Weapons.style(player);
        boolean mirrored = Weapons.isMirrored(player);
        boolean free = style == Style.ONE_HANDED && (mirrored || player.getOffhandItem().isEmpty()) || style != null && style.isPair();
        if (!free || event.getHand() != (mirrored ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND) || event.getItemStack().getUseDuration(player) > 0) {
            return;
        }
        player.startUsingItem(event.getHand());
        if (player.isUsingItem()) {
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    private static boolean isInFront(LivingEntity victim, LivingEntity attacker) {
        Vec3 look = Vec3.directionFromRotation(0, victim.getYHeadRot());
        Vec3 to = attacker.position().subtract(victim.position()).multiply(1, 0, 1).normalize();
        return look.dot(to) > 0.2;
    }

    private static void parry(LivingEntity victim, Fighter fighter, LivingEntity attacker) {
        fighter.set(Move.PARRY, 1);
        tell(victim, fighter, true);
        sound(victim, SoundEvents.ANVIL_LAND, 2, 0.6F);
        sound(victim, SoundEvents.PLAYER_ATTACK_CRIT, 1.5F);
        Vec3 look = Vec3.directionFromRotation(0, victim.getYHeadRot());
        ((ServerLevel) victim.level()).sendParticles(ParticleTypes.CRIT, victim.getX() + look.x, victim.getEyeY() - 0.2, victim.getZ() + look.z, 14, 0.15, 0.2, 0.15, 0.4);
        attacker.knockback(0.45, -look.x, -look.z);
        attacker.hurtMarked = true;
        stagger(attacker, STAGGERED_BY_PARRY);
    }

    /** With this sword it's the swing that hits, and not the click. */
    @SubscribeEvent
    public static void onClick(AttackEntityEvent event) {
        if (event.getEntity().getMainHandItem().getItem() instanceof TwoHanded) {
            event.setCanceled(true);
        }
    }

    // Telling everyone

    private static void sound(LivingEntity at, SoundEvent sound, float pitch) {
        sound(at, sound, pitch, 1);
    }

    private static void sound(LivingEntity at, SoundEvent sound, float pitch, float volume) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, at.getSoundSource(), volume, pitch + at.getRandom().nextFloat() * 0.1F);
    }

    /** @param self whether the one doing it needs to hear it too, because they didn't ask for it */
    public static void tell(LivingEntity entity, Fighter fighter, boolean self) {
        send(entity, new FightMessage(entity.getId(), fighter.move().ordinal(), fighter.speed(), fighter.age()), self);
    }

    private static void send(LivingEntity entity, FightMessage message, boolean self) {
        if (entity.level() instanceof ServerLevel level) {
            level.getChunkSource().chunkMap.getPlayers(entity.chunkPosition(), false).stream().filter(player -> player != entity).forEach(player -> Send.to(player, message));
            if (self && entity instanceof ServerPlayer player) {
                Send.to(player, message);
            }
        }
    }
}
