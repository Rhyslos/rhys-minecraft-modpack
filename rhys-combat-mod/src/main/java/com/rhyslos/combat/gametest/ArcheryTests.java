package com.rhyslos.combat.gametest;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.archery.ArrowKind;
import com.rhyslos.combat.archery.BowKind;
import com.rhyslos.combat.archery.CombatArrow;
import com.rhyslos.combat.archery.ArcheryEvents;
import com.rhyslos.combat.archery.CombatBow;
import com.rhyslos.combat.archery.CombatCrossbow;
import com.rhyslos.combat.archery.CrossbowKind;
import com.rhyslos.combat.archery.Fletching;
import com.rhyslos.combat.archery.Quiver;
import com.rhyslos.combat.archery.QuiverSlot;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.rhyslos.combat.gametest.TestHelp.BASE;
import static com.rhyslos.combat.gametest.TestHelp.count;
import static com.rhyslos.combat.gametest.TestHelp.hasRecipe;
import static com.rhyslos.combat.gametest.TestHelp.player;

@GameTestHolder(Combat.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcheryTests {
    private static final boolean SURVIVAL = RhyMods.isInstalled(RhyMods.SURVIVAL);
    private static final boolean SMITHING = RhyMods.isInstalled(RhyMods.BLACKSMITHING);
    private static final boolean YEW = RhyMods.isInstalled(RhyMods.TERRAIN);

    private static ItemStack arrows(ArrowKind kind, int count) {
        return new ItemStack(ModItems.ARROWS.get(kind).get(), count);
    }

    private static List<AbstractArrow> flying(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(helper.absolutePos(BASE)).inflate(6));
    }

    /** Draws a bow for this long, lets go and returns the arrow. */
    private static AbstractArrow shoot(GameTestHelper helper, ServerPlayer player, BowKind kind, int ticks) {
        flying(helper).forEach(AbstractArrow::discard);
        CombatBow bow = ModItems.BOWS.get(kind).get();
        ItemStack stack = new ItemStack(bow);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        bow.releaseUsing(stack, helper.getLevel(), player, bow.getUseDuration(stack, player) - ticks);
        player.stopUsingItem();
        List<AbstractArrow> arrows = flying(helper);
        helper.assertTrue(arrows.size() == 1, kind + " shot " + arrows.size() + " arrows");
        return arrows.getFirst();
    }

    @GameTest(template = "empty")
    public static void bowsAreDifferent(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.getInventory().setItem(10, new ItemStack(Items.ARROW, 64));
        for (BowKind kind : BowKind.values()) {
            double speed = shoot(helper, player, kind, kind.draw).getDeltaMovement().length();
            helper.assertTrue(Math.abs(speed - kind.speed) < 0.35, kind + " shoots at " + speed + " instead of " + kind.speed);
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, kind + " should wear down");
            double weak = shoot(helper, player, kind, kind.draw / 3).getDeltaMovement().length();
            helper.assertTrue(weak < speed * 0.6, kind + " is too strong when it's only half drawn: " + weak);
        }
        flying(helper).forEach(AbstractArrow::discard);
        helper.assertTrue(player.getInventory().countItem(Items.ARROW) == 64 - 10, "ten arrows should be used");
        helper.assertTrue(BowKind.WARBOW.shaking(BowKind.WARBOW.draw + 10) == 0 && BowKind.WARBOW.shaking(200) == 1, "your arm should shake after a while");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longBowsNotOnHorses(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.getInventory().setItem(10, new ItemStack(Items.ARROW, 64));
        LivingEntity horse = helper.spawnWithNoFreeWill(EntityType.HORSE, BASE);
        player.startRiding(horse, true);
        for (BowKind kind : BowKind.values()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BOWS.get(kind).get()));
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.isUsingItem() == (kind.riding != BowKind.Riding.NEVER), kind + " on a horse");
            player.stopUsingItem();
        }
        player.stopRiding();
        helper.succeed();
    }

    /** How much health an arrow takes. */
    private static float hurt(GameTestHelper helper, LivingEntity target, AbstractArrow arrow) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        target.hurt(target.damageSources().arrow(arrow, null), 6);
        return target.getMaxHealth() - target.getHealth();
    }

    private static CombatArrow arrow(GameTestHelper helper, ArrowKind kind) {
        CombatArrow arrow = new CombatArrow(helper.getLevel(), 0, 0, 0, arrows(kind, 1), kind, false);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        return arrow;
    }

    @GameTest(template = "empty")
    public static void arrowsAreDifferent(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, BASE);
        helper.assertTrue(hurt(helper, cow, arrow(helper, ArrowKind.HUNTING)) > hurt(helper, cow, arrow(helper, ArrowKind.BODKIN)) * 1.5, "hunting arrows should hurt animals more");
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, BASE.east(2));
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        // What someone wears counts from the next tick.
        helper.runAfterDelay(5, () -> {
            float bodkin = hurt(helper, zombie, arrow(helper, ArrowKind.BODKIN));
            float fire = hurt(helper, zombie, arrow(helper, ArrowKind.FIRE));
            float hunting = hurt(helper, zombie, arrow(helper, ArrowKind.HUNTING));
            helper.assertTrue(bodkin > fire && fire > hunting, "bodkin " + bodkin + ", fire " + fire + ", hunting " + hunting);
            helper.assertTrue(arrow(helper, ArrowKind.FIRE).isOnFire() && !arrow(helper, ArrowKind.BODKIN).isOnFire(), "only fire arrows burn");
            helper.succeed();
        });
    }

    /** Arrows that hit someone usually drop again, but never a burned one. */
    @GameTest(template = "empty")
    public static void arrowsComeBack(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, BASE);
        for (ArrowKind kind : List.of(ArrowKind.BODKIN, ArrowKind.FIRE)) {
            for (int i = 0; i < 40; i++) {
                CombatArrow arrow = arrow(helper, kind);
                arrow.pickup = AbstractArrow.Pickup.ALLOWED;
                hurt(helper, cow, arrow);
            }
        }
        int back = count(helper, ModItems.ARROWS.get(ArrowKind.BODKIN).get());
        helper.assertTrue(back > 15 && back < 40, back + " of 40 arrows came back");
        helper.assertTrue(count(helper, ModItems.ARROWS.get(ArrowKind.FIRE).get()) == 0, "fire arrows are used up");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void quiver(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SMALL_QUIVER.get());
        player.getInventory().add(arrows(ArrowKind.BODKIN, 10));
        player.getInventory().add(arrows(ArrowKind.HUNTING, 30));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(Quiver.isWearing(player) && Quiver.count(Quiver.worn(player)) == 32, "a small quiver should be filled with 32, not " + Quiver.count(Quiver.worn(player)));
        helper.assertTrue(player.getInventory().countItem(ModItems.ARROWS.get(ArrowKind.HUNTING).get()) == 8, "8 should be left");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(((CombatArrow) shoot(helper, player, BowKind.RECURVE, 20)).kind == ArrowKind.BODKIN, "the first kind should be used first");
        Quiver.switchArrows(player);
        helper.assertTrue(((CombatArrow) shoot(helper, player, BowKind.RECURVE, 20)).kind == ArrowKind.HUNTING, "switching should change the arrow");
        Quiver.switchArrows(player);
        int left = Quiver.count(Quiver.worn(player));
        helper.assertTrue(left == 30, "two arrows should be gone, and there are " + left);
        // Until there are none of this kind.
        for (int i = 0; i < 9; i++) {
            shoot(helper, player, BowKind.RECURVE, 20);
        }
        helper.assertTrue(((CombatArrow) shoot(helper, player, BowKind.RECURVE, 20)).kind == ArrowKind.HUNTING, "when one kind is used up, the next is used");
        flying(helper).forEach(AbstractArrow::discard);

        // Medium armour has room for more.
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.item("iron_rangers_hood")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.item("iron_soft_boots")));
        helper.assertTrue(Quiver.capacity(player) == 40, "it should have room for 40, not " + Quiver.capacity(player));

        // Picking up arrows, from the ground and as items.
        // The last shot is only counted at the end of the tick, or here.
        Quiver.collect(player, ItemStack.EMPTY);
        int before = Quiver.count(Quiver.worn(player));
        ItemEntity item = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), arrows(ArrowKind.FIRE, 3));
        item.setNoPickUpDelay();
        item.playerTouch(player);
        helper.assertTrue(item.isRemoved() && Quiver.count(Quiver.worn(player)) == before + 3, "arrows should go in the quiver");

        boolean slot = false;
        for (Slot each : player.inventoryMenu.slots) {
            slot |= each instanceof QuiverSlot && each.getItem() == Quiver.worn(player);
        }
        helper.assertTrue(slot, "the quiver should be in the inventory");
        player.hurt(player.damageSources().genericKill(), 1000);
        helper.assertTrue(!Quiver.isWearing(player) && count(helper, ModItems.SMALL_QUIVER.get()) == 1, "it should drop when you die");
        helper.succeed();
    }

    /** An arrow in the ground goes back in the quiver. */
    @GameTest(template = "empty")
    public static void pullingArrowsOut(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        Quiver.wear(player, new ItemStack(ModItems.LARGE_QUIVER.get()));
        helper.setBlock(BASE, Blocks.DIRT);
        CombatArrow arrow = new CombatArrow(helper.getLevel(), player, arrows(ArrowKind.BODKIN, 1), new ItemStack(Items.BOW), ArrowKind.BODKIN, false);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        arrow.setPos(helper.absoluteVec(BASE.getCenter().add(0, 1.5, 0)));
        arrow.shoot(0, -1, 0, 1, 0);
        helper.getLevel().addFreshEntity(arrow);
        helper.runAfterDelay(30, () -> {
            arrow.playerTouch(player);
            helper.assertTrue(arrow.isRemoved() && Quiver.count(Quiver.worn(player)) == 1, "the arrow should be in the quiver");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void sinewAndPelts(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        int cows = 12;
        for (int i = 0; i < cows; i++) {
            LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, BASE);
            CombatArrow arrow = arrow(helper, ArrowKind.HUNTING);
            cow.hurt(cow.damageSources().arrow(arrow, player), 100);
        }
        int sinew = count(helper, ModItems.SINEW.get());
        helper.assertTrue(SURVIVAL ? sinew >= cows && sinew <= cows * 2 : sinew == 0, cows + " cows dropped " + sinew + " sinew");
        if (SURVIVAL) {
            int hides = count(helper, BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_survival:raw_cow_hide")));
            helper.assertTrue(hides > cows, "hunting arrows should give more than " + hides + " hides from " + cows + " cows");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fletchingTable(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.FLETCHING_TABLE);
        ServerPlayer player = player(helper, Items.AIR);
        BlockPos pos = helper.absolutePos(BASE);
        for (boolean table : new boolean[]{true, false}) {
            CraftingMenu menu = table ? new Fletching.Menu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), pos)) : new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), pos));
            helper.assertTrue(!table || menu.stillValid(player), "the table should stay open");
            for (ItemStack head : List.of(new ItemStack(ModItems.BODKIN_ARROWHEAD.get()), new ItemStack(ModItems.FLINT_ARROWHEAD.get()))) {
                menu.getSlot(1).set(head);
                menu.getSlot(2).set(new ItemStack(ModItems.ARROW_SHAFT.get()));
                menu.getSlot(3).set(new ItemStack(ModItems.PARCHMENT_FLETCHING.get()));
                boolean made = !menu.getSlot(0).getItem().isEmpty();
                helper.assertTrue(made == (table || head.is(ModItems.FLINT_ARROWHEAD.get())), head + (table ? " at a fletching table" : " at a crafting table"));
            }
        }
        helper.succeed();
    }

    /** Each takes its own time, and only shoots bolts. A quiver gives them what they need. */
    @GameTest(template = "empty")
    public static void crossbows(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemStack quiver = new ItemStack(ModItems.LARGE_QUIVER.get());
        Quiver.add(quiver, arrows(ArrowKind.HUNTING, 5), 64);
        Quiver.add(quiver, new ItemStack(ModItems.BOLTS.get(ArrowKind.BODKIN).get(), 9), 64);
        Quiver.wear(player, quiver);
        int bolts = 9;
        for (CrossbowKind kind : CrossbowKind.values()) {
            flying(helper).forEach(AbstractArrow::discard);
            CombatCrossbow crossbow = ModItems.CROSSBOWS.get(kind).get();
            ItemStack stack = new ItemStack(crossbow);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.assertTrue(CrossbowItem.getChargeDuration(stack, player) == kind.load, kind + " takes " + CrossbowItem.getChargeDuration(stack, player) + " ticks to load");
            helper.assertTrue(player.getProjectile(stack).is(CombatCrossbow.BOLTS), kind + " should find the bolts in the quiver, not " + player.getProjectile(stack));
            stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            stack.releaseUsing(helper.getLevel(), player, stack.getUseDuration(player) - kind.load);
            player.stopUsingItem();
            helper.assertTrue(CrossbowItem.isCharged(stack), kind + " should be loaded");
            Quiver.collect(player, ItemStack.EMPTY);
            stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            List<AbstractArrow> shot = flying(helper);
            helper.assertTrue(shot.size() == 1 && shot.getFirst() instanceof CombatArrow bolt && bolt.bolt && bolt.kind == ArrowKind.BODKIN, kind + " shot " + shot);
            double speed = shot.getFirst().getDeltaMovement().length();
            helper.assertTrue(Math.abs(speed - 3.15 * kind.speed) < 0.3, kind + " shoots at " + speed);
            helper.assertTrue(ArcheryEvents.throughArmour(shot.getFirst()) >= 0.5 + kind.throughArmour * 0.49, kind + " goes through " + ArcheryEvents.throughArmour(shot.getFirst()));
            helper.assertTrue(Quiver.count(Quiver.worn(player)) == 5 + --bolts, "a bolt should be used, and there are " + Quiver.count(Quiver.worn(player)));
            helper.assertTrue(hasRecipe(helper, Combat.id(kind.id() + (SURVIVAL || kind == CrossbowKind.HEAVY ? "" : "_alone"))) || hasRecipe(helper, Combat.id(kind.id())), "a recipe for " + kind);
        }
        flying(helper).forEach(AbstractArrow::discard);
        ItemStack bow = new ItemStack(ModItems.BOWS.get(BowKind.HUNTING).get());
        helper.assertTrue(player.getProjectile(bow).is(ModItems.ARROWS.get(ArrowKind.HUNTING).get()), "a bow should still get arrows");
        helper.succeed();
    }

    /** Every recipe is there in exactly one version, whichever mods are installed. */
    @GameTest(template = "empty")
    public static void archeryRecipes(GameTestHelper helper) {
        String without = SURVIVAL ? "" : "_alone";
        String wood = YEW ? "" : "_any_wood";
        for (String name : List.of("crude_bow" + without, "hunting_bow" + without, "longbow" + wood + without, "recurve_bow" + wood + without, "warbow" + wood, "small_quiver" + without, "large_quiver" + without, "fire_arrowhead" + without, "bow_grip" + without)) {
            helper.assertTrue(hasRecipe(helper, Combat.id(name)), "there should be a recipe for " + name);
        }
        long longbows = helper.getLevel().getRecipeManager().getRecipes().stream().filter(recipe -> recipe.value().getResultItem(helper.getLevel().registryAccess()).is(ModItems.BOWS.get(BowKind.LONGBOW).get())).count();
        helper.assertTrue(longbows == 1, "there are " + longbows + " recipes for a longbow");
        helper.assertTrue(hasRecipe(helper, Combat.id("bodkin_arrowhead")) != SMITHING, "with smithing, arrowheads are made at the anvil");
        helper.assertTrue(!hasRecipe(helper, ResourceLocation.withDefaultNamespace("bow")), "the hunting bow takes its place");
        if (SURVIVAL) {
            helper.assertTrue(new ItemStack(ModItems.BOWS.get(BowKind.WARBOW).get()).is(TagKey.create(Registries.ITEM, ResourceLocation.parse("rhys_survival:made_at_woodworking_bench"))), "bows should be made at the bench");
            helper.assertTrue(new ItemStack(ModItems.SINEW.get()).is(TagKey.create(Registries.ITEM, ResourceLocation.parse("rhys_survival:just_dries"))), "sinew should go on the rack as it is");
        }
        if (YEW) {
            Item yew = BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_terrain:yew_planks"));
            for (String name : List.of("longbow" + without, "recurve_bow" + without, "warbow")) {
                helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Combat.id(name)).orElseThrow().value().getIngredients().stream().anyMatch(part -> part.test(new ItemStack(yew)) && !part.test(new ItemStack(Items.OAK_PLANKS))), name + " should be made of yew");
            }
        }
        helper.succeed();
    }
}
