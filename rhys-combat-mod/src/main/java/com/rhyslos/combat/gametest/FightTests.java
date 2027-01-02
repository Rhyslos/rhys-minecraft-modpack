package com.rhyslos.combat.gametest;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.fight.Fight;
import com.rhyslos.combat.fight.Fighter;
import com.rhyslos.combat.fight.Move;
import com.rhyslos.combat.fight.Moves;
import com.rhyslos.combat.fight.SkeletonArms;
import com.rhyslos.combat.fight.Style;
import com.rhyslos.combat.fight.ThrownSpear;
import com.rhyslos.combat.fight.Weapons;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.combat.shield.ShieldKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static com.rhyslos.combat.gametest.TestHelp.BASE;
import static com.rhyslos.combat.gametest.TestHelp.player;

@GameTestHolder(Combat.MOD_ID)
@PrefixGameTestTemplate(false)
public class FightTests {
    /** Someone who stands still with a sword, and faces +z. */
    private static Mob swordsman(GameTestHelper helper, BlockPos pos) {
        Mob mob = helper.spawnWithNoFreeWill(EntityType.HUSK, pos);
        mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SWORDS.get(ArmourMetal.IRON).get()));
        look(mob, 0);
        return mob;
    }

    private static void look(LivingEntity entity, float yaw) {
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        entity.setXRot(0);
    }

    private static float lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    @GameTest(template = "empty")
    public static void movesMakeSense(GameTestHelper helper) {
        for (Style style : Style.values()) {
            for (Move move : Move.values()) {
                if (move == Move.THROW && style != Style.SPEAR || move == Move.DASH && style != Style.DAGGERS) {
                    continue;
                }
                String name = style + " " + move;
                Moves.Timing timing = Moves.timing(style, move);
                helper.assertTrue(timing.wind() <= timing.hit() && timing.hit() <= timing.follow() && timing.follow() <= timing.end(), name + " has its times mixed up");
                helper.assertTrue(!move.isSwing() || timing.follow() + style.missed <= timing.end(), name + " ends before you can do something else");
                for (float time = 0; time <= timing.end(); time += 0.02F) {
                    for (boolean firstPerson : new boolean[]{true, false}) {
                        Moves.Pose pose = Moves.pose(style, move, time, firstPerson);
                        helper.assertTrue(pose.blade.isFinite() && pose.grip.isFinite() && Math.abs(pose.blade.length() - 1) < 0.01, name + " is broken at " + time);
                        // Otherwise the weapon would spin around in the hands.
                        helper.assertTrue(new org.joml.Vector3f(pose.plane).normalize().cross(pose.blade).length() > 0.25F, name + " doesn't know where its edge is at " + time);
                    }
                }
                float step = Moves.step(style, move, timing.end());
                helper.assertTrue(move.isSwing() ? style == Style.DAGGERS ? step > 0.4 && step < 2 : step > 0.7 && step < 1 : step == 0, name + " goes " + step + " blocks");
            }
        }
        helper.assertTrue(Move.CUT1.next() == Move.CUT2 && Move.CUT2.next() == Move.CUT3 && Move.CUT3.next() == Move.CUT1, "the cuts should follow each other");
        helper.succeed();
    }

    /** Grass and leaves don't stop a blade, and stone does. */
    @GameTest(template = "empty")
    public static void cuttingThroughGrass(GameTestHelper helper) {
        LivingEntity[] victims = new LivingEntity[3];
        net.minecraft.world.level.block.Block[] between = {net.minecraft.world.level.block.Blocks.TALL_GRASS, net.minecraft.world.level.block.Blocks.OAK_LEAVES, net.minecraft.world.level.block.Blocks.STONE};
        for (int i = 0; i < 3; i++) {
            BlockPos pos = new BlockPos(1 + i * 2, 1, 2);
            Mob attacker = swordsman(helper, pos);
            victims[i] = helper.spawnWithNoFreeWill(EntityType.HUSK, pos.south(2));
            attacker.setTarget(victims[i]);
            helper.getLevel().setBlock(helper.absolutePos(pos.south()), between[i].defaultBlockState(), 2);
            helper.getLevel().setBlock(helper.absolutePos(pos.south().above()), i == 0 ? between[i].defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) : between[i].defaultBlockState(), 2);
            Fight.cut(attacker, false);
        }
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(lost(victims[0]) > 0, "grass stopped the sword");
            helper.assertTrue(lost(victims[1]) > 0, "leaves stopped the sword");
            helper.assertTrue(lost(victims[2]) == 0, "the sword went through stone");
            helper.succeed();
        });
    }

    private static void hold(Mob mob, Item weapon) {
        mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
    }

    /** A thrust hits everyone in a line, far away, and does little up close. */
    @GameTest(template = "empty")
    public static void spears(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SPEARS.get(ArmourMetal.IRON).get());
        // On the ground, like everyone else.
        player.setPos(helper.absoluteVec(new BlockPos(1, 0, 1).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        LivingEntity near = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 4));
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 5));
        LivingEntity beside = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 3));
        Fight.cut(player, true);
        helper.assertTrue(Fighter.of(player).style() == Style.SPEAR, "it should fight with a spear");

        // Two others with spears: one close to who it hits, and one further away.
        Mob[] others = new Mob[2];
        LivingEntity[] victims = new LivingEntity[2];
        for (int i = 0; i < 2; i++) {
            others[i] = swordsman(helper, new BlockPos(4 + i * 2, 1, 1));
            hold(others[i], ModItems.SPEARS.get(ArmourMetal.IRON).get());
            victims[i] = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4 + i * 2, 1, 2 + i * 2));
            others[i].setTarget(victims[i]);
            Fight.cut(others[i], true);
        }
        // They'd rather have the player.
        helper.onEachTick(() -> {
            others[0].setTarget(victims[0]);
            others[1].setTarget(victims[1]);
        });
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(lost(near) > 4 && lost(far) > 4, "it should go through both, and they lost " + lost(near) + " and " + lost(far));
            helper.assertTrue(lost(beside) == 0, "a thrust isn't wide");
            helper.assertTrue(lost(victims[0]) > 0 && lost(victims[0]) < lost(victims[1]) * 0.7F, "up close it did " + lost(victims[0]) + ", and " + lost(victims[1]) + " at a distance");
            helper.succeed();
        });
    }

    /** It flies, hurts, and can be picked up again. */
    @GameTest(template = "empty")
    public static void throwingASpear(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SPEARS.get(ArmourMetal.IRON).get());
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 0).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6));
        helper.assertTrue(Fight.canThrow(player), "a spear can be thrown");
        Fight.wind(player);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(lost(far) > 7, "it did " + lost(far));
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the spear should have left the hand");
            List<ThrownSpear> lying = helper.getLevel().getEntitiesOfClass(ThrownSpear.class, player.getBoundingBox().inflate(10));
            helper.assertTrue(lying.size() == 1, "there should be one spear, not " + lying.size());
            lying.getFirst().shakeTime = 0;
            lying.getFirst().playerTouch(player);
            helper.assertTrue(player.getInventory().countItem(ModItems.SPEARS.get(ArmourMetal.IRON).get()) == 1, "it should be picked up again");
            helper.succeed();
        });
    }

    /** A shield stops everything but heavy hits, a plain sword some of it, and both can parry. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void swordAndShield(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.IRON_SWORD);
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 1).getCenter().add(0, -0.5, 0)));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        look(player, 0);
        player.doTick();
        Mob attacker = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 3));
        hold(attacker, ModItems.SWORDS.get(ArmourMetal.IRON).get());
        helper.onEachTick(() -> {
            attacker.setTarget(player);
            look(attacker, 180);
            look(player, 0);
            // A shield has to be up for a moment, and the pretend player doesn't count by itself.
            player.doTick();
        });
        helper.assertTrue(Weapons.style(player) == Style.SHIELD, "it's a sword and a shield");
        // You can't be hurt right after you join.
        helper.runAfterDelay(70, () -> player.startUsingItem(InteractionHand.OFF_HAND));
        helper.runAfterDelay(74, () -> {
            attacker.doHurtTarget(player);
            helper.assertTrue(lost(player) == 0 && Fighter.of(attacker).isStaggered(), "it should be a parry, and it's " + Fighter.of(player).move());
        });
        helper.runAfterDelay(115, () -> {
            helper.assertTrue(Fighter.of(player).move() == Move.BLOCK, "it should still be blocking");
            attacker.doHurtTarget(player);
            helper.assertTrue(lost(player) == 0 && Fighter.of(player).stamina < Fighter.FULL, "a shield stops all of it, and it lost " + lost(player) + " with " + Fighter.of(player).stamina + " stamina");
            attacker.setPos(helper.absoluteVec(new BlockPos(3, 0, 3).getCenter().add(0, 0.5, 0)));
            Fight.cut(attacker, false);
            Fight.heavy(attacker);
        });
        helper.runAfterDelay(145, () -> {
            helper.assertTrue(lost(player) > 1, "a heavy hit should get through a shield, and it did " + lost(player));
            player.stopUsingItem();
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            helper.assertTrue(player.isUsingItem() && Weapons.isBlocking(player), "a plain sword should block too");
            helper.succeed();
        });
    }

    /** Quick, and you can slip out of an attack and dash back in. */
    @GameTest(template = "empty")
    public static void daggers(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.DAGGERS.get(ArmourMetal.IRON).get());
        helper.assertTrue(Weapons.style(player) == Style.ONE_HANDED, "one dagger alone is a short sword");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.IRON).get()));
        helper.assertTrue(Weapons.style(player) == Style.DAGGERS, "one in each hand are daggers");
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 1).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        LivingEntity front = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));
        LivingEntity beside = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 1, 2));
        Fighter fighter = Fighter.of(player);
        Fight.cut(player, false);
        player.setOnGround(true);
        helper.assertTrue(Fight.canDodge(player, fighter), "you can slip out of an attack with daggers");
        float[] first = new float[1];
        helper.runAfterDelay(8, () -> {
            first[0] = lost(front);
            helper.assertTrue(first[0] > 2 && first[0] < 5, "the first slash did " + first[0]);
            helper.assertTrue(lost(beside) == 0, "daggers only hit one");
            helper.assertTrue(!fighter.isBusy(), "after eight ticks it should be ready for the next");
            player.setOnGround(true);
            Fight.dodge(player, 180);
        });
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(!fighter.isBusy(), "it should be ready to dash");
            Fight.cut(player, false);
            helper.assertTrue(fighter.move() == Move.DASH, "after a dodge you dash, and it's " + fighter.move());
        });
        helper.runAfterDelay(23, () -> {
            helper.assertTrue(lost(front) - first[0] > 6, "the dash did " + (lost(front) - first[0]));
            helper.succeed();
        });
    }

    /** The left sword hits by itself, and both get worn. */
    @GameTest(template = "empty")
    public static void dualSwords(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.WOODEN_SWORD);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.NETHERITE_SWORD));
        helper.assertTrue(Weapons.style(player) == Style.DUAL, "a sword in each hand");
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 1).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        LivingEntity front = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));
        float[] right = new float[1];
        Fight.cut(player, false);
        helper.runAfterDelay(9, () -> {
            right[0] = lost(front);
            helper.assertTrue(right[0] > 2 && right[0] < 4, "the wooden sword did " + right[0]);
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1 && player.getOffhandItem().getDamageValue() == 0, "only the right one should be worn");
            Fight.cut(player, false);
            helper.assertTrue(Fighter.of(player).move() == Move.CUT2, "then comes the left one");
        });
        helper.runAfterDelay(18, () -> {
            helper.assertTrue(lost(front) - right[0] > 5.5, "the netherite sword did " + (lost(front) - right[0]));
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1 && player.getOffhandItem().getDamageValue() == 1, "now the left one should be worn too");
            CommonHooks.onItemRightClick(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(Weapons.isBlocking(player), "you can cross them to block");
            helper.succeed();
        });
    }

    /** With the sword in the left hand and nothing in the right one. */
    @GameTest(template = "empty")
    public static void leftHanded(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.assertTrue(Weapons.style(player) == null, "no weapon yet");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(Weapons.style(player) == Style.ONE_HANDED && Weapons.isMirrored(player), "it should be the other way around");
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 1).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        LivingEntity front = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));
        for (Move move : new Move[]{Move.CUT1, Move.CUT3}) {
            for (boolean firstPerson : new boolean[]{true, false}) {
                Moves.Pose pose = Moves.pose(Style.ONE_HANDED, move, 0.3F, firstPerson);
                float x = pose.grip.x;
                float foot = pose.footL.x;
                pose.mirror();
                helper.assertTrue(pose.grip.x == -x && pose.footR.x == -foot, "the picture should be mirrored");
            }
        }
        Fight.cut(player, false);
        helper.runAfterDelay(11, () -> {
            helper.assertTrue(lost(front) > 5 && lost(front) < 7, "it should hurt as much as in the right hand, and it did " + lost(front));
            helper.assertTrue(player.getOffhandItem().getDamageValue() == 1, "the sword should be worn");
            CommonHooks.onItemRightClick(player, InteractionHand.OFF_HAND);
            helper.assertTrue(Weapons.isBlocking(player), "you can block with it");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
            helper.assertTrue(Weapons.style(player) == null, "only with a free hand");
            helper.succeed();
        });
    }

    /** The round one is easiest to parry with, and the tower shield lets the least through. */
    @GameTest(template = "empty")
    public static void threeShields(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.IRON_SWORD);
        int before = 100;
        for (ShieldKind kind : ShieldKind.values()) {
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SHIELDS.get(kind).get()));
            helper.assertTrue(Weapons.style(player) == Style.SHIELD && Weapons.parryTicks(player) < before, kind + " has the wrong time to parry");
            before = Weapons.parryTicks(player);
            player.startUsingItem(InteractionHand.OFF_HAND);
            helper.assertTrue(Weapons.isBlocking(player), "you can block with " + kind);
            player.stopUsingItem();
            helper.assertTrue(TestHelp.hasRecipe(helper, Combat.id(kind.id())), "a recipe for " + kind);
        }
        helper.succeed();
    }

    /** Slash, slash and a punch with the shield, which leaves them open for the next slash. */
    @GameTest(template = "empty")
    public static void shieldPunch(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.IRON_SWORD);
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 1).getCenter().add(0, -0.5, 0)));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        look(player, 0);
        player.doTick();
        LivingEntity front = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));
        Fight.cut(player, false);
        Fight.cut(player, false);
        Fight.cut(player, false);
        helper.assertTrue(Fighter.of(player).move() == Move.CUT3, "it should be the third one");
        float[] punch = new float[1];
        helper.runAfterDelay(11, () -> {
            punch[0] = lost(front);
            helper.assertTrue(punch[0] > 0 && punch[0] < 4, "a punch hurts little, and it did " + punch[0]);
            helper.assertTrue(Fighter.of(front).isStaggered(), "it should knock them off balance");
            Fight.cut(player, false);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(lost(front) - punch[0] > 7, "the next slash should hit harder, and it did " + (lost(front) - punch[0]));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void normalSwords(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.IRON_SWORD);
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 1).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        LivingEntity front = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 3));
        LivingEntity beside = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 2));
        Fight.cut(player, false);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(lost(front) > 4 && lost(beside) > 4, "it did " + lost(front) + " and " + lost(beside));
            helper.succeed();
        });
    }

    /** The heavy hit is a whole turn. */
    @GameTest(template = "empty")
    public static void spearGoesAround(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SPEARS.get(ArmourMetal.IRON).get());
        player.setPos(helper.absoluteVec(new BlockPos(3, 0, 3).getCenter().add(0, -0.5, 0)));
        look(player, 0);
        player.doTick();
        List<LivingEntity> around = List.of(helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6)), helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 0)),
                helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 3)), helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 1, 3)));
        Fight.cut(player, false);
        Fight.heavy(player);
        helper.runAfterDelay(19, () -> {
            for (LivingEntity one : around) {
                helper.assertTrue(lost(one) > 4, "it should hit everyone, and one lost " + lost(one));
            }
            helper.succeed();
        });
    }

    /** It goes through armour, breaks it, and leaves you open when you miss. */
    @GameTest(template = "empty")
    public static void battleAxe(GameTestHelper helper) {
        Mob[] attackers = new Mob[3];
        LivingEntity[] victims = new LivingEntity[2];
        for (int i = 0; i < 3; i++) {
            attackers[i] = swordsman(helper, new BlockPos(1 + i * 2, 1, 2));
            attackers[i].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i == 0 ? ModItems.SWORDS.get(ArmourMetal.IRON).get() : ModItems.BATTLE_AXES.get(ArmourMetal.IRON).get()));
            if (i < 2) {
                victims[i] = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1 + i * 2, 1, 4));
                victims[i].setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                victims[i].setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                attackers[i].setTarget(victims[i]);
            }
        }
        helper.runAfterDelay(3, () -> {
            for (Mob attacker : attackers) {
                Fight.cut(attacker, false);
            }
            helper.assertTrue(Fighter.of(attackers[1]).style() == Style.AXE, "it should fight with an axe");
        });
        // The sword hits after 13 ticks at this speed, and the axe after 17. Then it has gone through after 24.
        helper.runAfterDelay(3 + 27, () -> {
            helper.assertTrue(lost(victims[1]) > lost(victims[0]) * 1.3F && lost(victims[0]) > 0, "the axe did " + lost(victims[1]) + " and the sword " + lost(victims[0]));
            helper.assertTrue(victims[1].getItemBySlot(EquipmentSlot.CHEST).getDamageValue() > victims[0].getItemBySlot(EquipmentSlot.CHEST).getDamageValue() + 3, "the axe should break armour");
            helper.assertTrue(!Fighter.of(attackers[1]).isBusy() && Fighter.of(attackers[2]).isBusy(), "only a miss should leave you stuck");
            helper.succeed();
        });
    }

    /** A wide cut hits what's in front and beside, and never what's behind or the dog. */
    @GameTest(template = "empty")
    public static void cutsHitInFront(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SWORDS.get(ArmourMetal.IRON).get());
        player.setPos(helper.absoluteVec(BASE.getCenter().add(0, -0.5, -1)));
        look(player, 0);
        LivingEntity front = helper.spawnWithNoFreeWill(EntityType.HUSK, BASE.south());
        LivingEntity beside = helper.spawnWithNoFreeWill(EntityType.HUSK, BASE.east(2).south(0));
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.HUSK, BASE.north(3));
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.PIG, BASE.west(2));
        // Counts what it holds. The pretend player in tests doesn't do that by itself.
        player.doTick();
        Fight.cut(player, false);
        helper.assertTrue(lost(front) == 0, "it shouldn't hit before the sword is there");
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(lost(front) > 4 && lost(beside) > 4, "front lost " + lost(front) + " and beside lost " + lost(beside));
            helper.assertTrue(lost(behind) == 0 && lost(cow) == 0, "it hit something behind, or an animal you didn't aim at");
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "the sword should wear down once");
            helper.assertTrue(Fighter.of(player).stamina < Fighter.FULL, "it should cost stamina");
            helper.succeed();
        });
    }

    /** Blocking at the last moment throws the attacker off balance. */
    @GameTest(template = "empty")
    public static void parrying(GameTestHelper helper) {
        Mob victim = swordsman(helper, BASE);
        Mob attacker = helper.spawnWithNoFreeWill(EntityType.HUSK, BASE.south(1));
        victim.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(Fighter.of(victim).move() == Move.BLOCK, "it should be blocking, not " + Fighter.of(victim).move());
            attacker.doHurtTarget(victim);
            helper.assertTrue(lost(victim) == 0 && Fighter.of(victim).move() == Move.PARRY, "a parry should stop everything");
            helper.assertTrue(Fighter.of(attacker).isStaggered(), "the attacker should be off balance");
            attacker.doHurtTarget(victim);
            helper.assertTrue(lost(victim) == 0, "nobody hits while they're off balance");
            float normal = hurt(victim, victim, 4);
            helper.assertTrue(hurt(attacker, victim, 4) > normal * 1.3F, "off balance, they should take more");
        });
        helper.runAfterDelay(50, () -> {
            helper.assertFalse(Fighter.of(attacker).isStaggered(), "it should be over by now");
            helper.succeed();
        });
    }

    private static float hurt(LivingEntity target, LivingEntity by, float amount) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        Mob other = EntityType.HUSK.create(target.level());
        other.setPos(by.position());
        target.hurt(target.damageSources().mobAttack(other), amount);
        float lost = lost(target);
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        return lost;
    }

    /** A late block takes most of it, but never from behind and never a heavy hit. */
    @GameTest(template = "empty")
    public static void blocking(GameTestHelper helper) {
        Mob victim = swordsman(helper, BASE);
        Mob attacker = swordsman(helper, BASE.south(2));
        look(attacker, 180);
        attacker.setTarget(victim);
        victim.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(12, () -> {
            attacker.doHurtTarget(victim);
            float blocked = lost(victim);
            helper.assertTrue(blocked > 0 && blocked < 3, "a block let through " + blocked);
            look(victim, 180);
            victim.invulnerableTime = 0;
            victim.setHealth(victim.getMaxHealth());
            attacker.doHurtTarget(victim);
            helper.assertTrue(lost(victim) > blocked * 2, "a block doesn't help from behind: " + lost(victim));
            victim.setHealth(victim.getMaxHealth());
            look(victim, 0);
            // The hits pushed it away.
            victim.setPos(helper.absoluteVec(BASE.getCenter().add(0, -0.5, 0)));
            victim.setDeltaMovement(0, 0, 0);
            look(attacker, 180);
            Fight.cut(attacker, false);
            Fight.heavy(attacker);
        });
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(lost(victim) > 6, "a heavy hit should go through a block, and it did " + lost(victim));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void gettingTired(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SWORDS.get(ArmourMetal.STEEL).get());
        Fighter fighter = Fighter.of(player);
        int cuts = 0;
        while (!Fight.isExhausted(player) && cuts < 50) {
            Fight.cut(player, false);
            cuts++;
        }
        helper.assertTrue(cuts >= 6 && cuts <= 12, "you get tired after " + cuts + " cuts in a row");
        Fight.cut(player, false);
        helper.assertTrue(fighter.weak && fighter.speed() < 1 && !Fight.canDodge(player, fighter), "then there should only be slow and weak cuts");
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(!Fight.isExhausted(player) && fighter.stamina == Fighter.FULL, "it should be back, and it's " + fighter.stamina);
            player.setOnGround(true);
            Fight.dodge(player, 180);
            helper.assertTrue(fighter.stamina == Fighter.FULL, "one dodge is free");
            Fight.dodge(player, 90);
            helper.assertTrue(fighter.stamina < Fighter.FULL, "many dodges aren't");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void skeletonsWithSpears(GameTestHelper helper) {
        AbstractSkeleton skeleton = helper.spawn(EntityType.SKELETON, BASE.south(3));
        hold(skeleton, ModItems.SPEARS.get(ArmourMetal.IRON).get());
        look(skeleton, 0);
        skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        LivingEntity victim = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, BASE);
        helper.onEachTick(() -> skeleton.setTarget(victim));
        helper.succeedWhen(() -> helper.assertTrue(lost(victim) > 10, "the skeleton should have hit it, and it lost " + lost(victim)));
    }

    /** In with a few slashes, back out, and in again with a dash. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void skeletonsWithDaggers(GameTestHelper helper) {
        AbstractSkeleton skeleton = helper.spawn(EntityType.SKELETON, BASE.south(3));
        hold(skeleton, ModItems.DAGGERS.get(ArmourMetal.IRON).get());
        skeleton.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.IRON).get()));
        look(skeleton, 0);
        skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        LivingEntity victim = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, BASE.south(5));
        java.util.Set<Move> seen = java.util.EnumSet.noneOf(Move.class);
        int[] sinceJump = {0};
        helper.onEachTick(() -> {
            skeleton.setTarget(victim);
            Move now = Fighter.of(skeleton).move();
            sinceJump[0] = now == Move.DODGE && !Fighter.of(skeleton).isSwinging() && Fighter.of(skeleton).time() < 0.06F ? 0 : sinceJump[0] + 1;
            if (now == Move.DASH && !seen.contains(Move.DASH)) {
                helper.assertTrue(sinceJump[0] >= 10, "you should have time to see it coming, and it took " + sinceJump[0]);
            }
            seen.add(now);
        });
        helper.succeedWhen(() -> helper.assertTrue(seen.contains(Move.CUT1) && seen.contains(Move.DODGE) && seen.contains(Move.DASH) && lost(victim) > 8, "it lost " + lost(victim) + " and the skeleton did " + seen));
    }

    /** Skeletons come with our bows or a sword, and know how to use both. */
    @GameTest(template = "empty")
    public static void skeletonWeapons(GameTestHelper helper) {
        for (EntityType<? extends AbstractSkeleton> type : java.util.List.of(EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED, EntityType.WITHER_SKELETON)) {
            Map<String, Integer> found = new TreeMap<>();
            AbstractSkeleton skeleton = type.create(helper.getLevel());
            for (int i = 0; i < 300; i++) {
                skeleton.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(type == EntityType.WITHER_SKELETON ? Items.STONE_SWORD : Items.BOW));
                SkeletonArms.arm(skeleton, skeleton.getRandom());
                ItemStack held = skeleton.getMainHandItem();
                found.merge(BuiltInRegistries.ITEM.getKey(held.getItem()).getPath(), 1, Integer::sum);
                boolean shoots = skeleton.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof RangedBowAttackGoal);
                helper.assertTrue(shoots == held.getItem() instanceof BowItem, type + " doesn't know what to do with " + held);
            }
            helper.assertTrue(found.size() >= (type == EntityType.BOGGED ? 1 : 2) && !found.containsKey("bow"), type + " carries " + found);
            if (type == EntityType.SKELETON) {
                int bows = found.getOrDefault("crude_bow", 0) + found.getOrDefault("hunting_bow", 0);
                helper.assertTrue(bows > 80 && bows < 160, "4 of 10 should have a bow, and " + bows + " of 300 have");
                helper.assertTrue(found.keySet().stream().anyMatch(name -> name.endsWith("battle_axe")), "some should have an axe: " + found);
                helper.assertTrue(found.keySet().stream().anyMatch(name -> name.endsWith("spear")), "some should have a spear: " + found);
                helper.assertTrue(found.keySet().stream().anyMatch(name -> name.endsWith("dagger")), "some should have daggers: " + found);
                helper.assertTrue(found.containsKey("iron_sword") || found.containsKey("copper_sword"), "some should have a sword and a shield: " + found);
            }
        }
        helper.succeed();
    }

    /** A real one, on its own. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void skeletonsFight(GameTestHelper helper) {
        AbstractSkeleton skeleton = helper.spawn(EntityType.SKELETON, BASE.south(3));
        skeleton.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SWORDS.get(ArmourMetal.IRON).get()));
        skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        LivingEntity victim = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, BASE);
        helper.onEachTick(() -> skeleton.setTarget(victim));
        helper.succeedWhen(() -> helper.assertTrue(lost(victim) > 12, "the skeleton should have hit it a few times, and it lost " + lost(victim) + " while " + Fighter.of(skeleton).move()));
    }

    @GameTest(template = "empty")
    public static void weaponsCanBeMade(GameTestHelper helper) {
        for (ArmourMetal metal : ArmourMetal.FOR_MAIL) {
            for (Item weapon : List.of(ModItems.SWORDS.get(metal).get(), ModItems.BATTLE_AXES.get(metal).get(), ModItems.SPEARS.get(metal).get(), ModItems.DAGGERS.get(metal).get())) {
                boolean made = helper.getLevel().getRecipeManager().getRecipes().stream().anyMatch(recipe -> recipe.value().getResultItem(helper.getLevel().registryAccess()).is(weapon));
                helper.assertTrue(made == ModItems.canBeMade(weapon), "a recipe for " + weapon);
            }
        }
        helper.succeed();
    }
}
