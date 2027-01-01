package com.rhyslos.villagers.gametest;

import com.rhyslos.rhylib.skills.SkillBox;
import com.rhyslos.rhylib.skills.SkillPage;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.villagers.Villagers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.rhyslos.villagers.gametest.TestHelp.player;

/** The skill trees belong to other mods, but this one is tested together with all of them. */
@GameTestHolder(Villagers.MOD_ID)
@PrefixGameTestTemplate(false)
public class SkillTests {
    /** Found in the world, even though there's also a recipe for them. */
    private static final Set<Item> FOUND = Set.of(Items.COAL, Items.WHEAT, Items.STRING, Items.BONE_MEAL, Items.GOLD_NUGGET, Items.IRON_NUGGET, Items.LAPIS_LAZULI, Items.REDSTONE, Items.DIAMOND, Items.EMERALD,
            Items.SLIME_BALL, Items.DRIED_KELP, Items.HONEY_BOTTLE, Items.RAW_COPPER, Items.RAW_GOLD, Items.RAW_IRON, Items.BLAZE_POWDER);

    /**
     * Plays through every tree: learn what's open, make what can be made from what you've learned, and repeat.
     * Nobody should ever get stuck because a key needs something from further on.
     */
    @GameTest(template = "empty")
    public static void nobodyGetsStuck(GameTestHelper helper) {
        List<SkillBox> boxes = Skills.pages().stream().flatMap(page -> page.boxes().stream()).toList();
        if (Skills.pages().size() < 3) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<Item, List<List<Ingredient>>> recipes = new HashMap<>();
        for (RecipeHolder<?> recipe : level.getRecipeManager().getRecipes()) {
            ItemStack result = recipe.value().getResultItem(level.registryAccess());
            recipes.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(recipe.value().getIngredients().stream().filter(part -> !part.isEmpty()).toList());
        }
        Set<SkillBox> learned = new HashSet<>();
        Set<String> done = new HashSet<>();
        Set<Item> made = new HashSet<>(FOUND);
        made.add(BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:rhycorium")));
        boolean news = true;
        while (news) {
            news = false;
            for (SkillBox box : boxes) {
                if (!learned.contains(box) && done.containsAll(box.after()) && (box.needs() == null || canGet(box.needs().thing(), made))) {
                    news |= learned.add(box);
                }
            }
            for (Item item : BuiltInRegistries.ITEM) {
                if (!made.contains(item) && canMake(item, boxes, learned, done)
                        && (!recipes.containsKey(item) || recipes.get(item).stream().anyMatch(parts -> parts.stream().allMatch(part -> Arrays.stream(part.getItems()).anyMatch(stack -> made.contains(stack.getItem())))))) {
                    news |= made.add(item);
                }
            }
            for (SkillBox box : boxes) {
                if (learned.contains(box) && box.key().stream().anyMatch(key -> canGet(key, made))) {
                    news |= done.add(box.id());
                }
            }
        }
        List<String> stuck = boxes.stream().filter(box -> !done.contains(box.id())).map(box -> box.id() + (learned.contains(box) ? " (can't make the key)" : " (can't learn it)")).toList();
        helper.assertTrue(stuck.isEmpty(), "Stuck: " + stuck);
        helper.succeed();
    }

    private static boolean canGet(SkillBox.Thing thing, Set<Item> made) {
        return made.stream().anyMatch(item -> thing.is(new ItemStack(item)));
    }

    /** Until the box is done, you can only try its key. */
    private static boolean canMake(Item item, List<SkillBox> boxes, Set<SkillBox> open, Set<String> done) {
        ItemStack stack = new ItemStack(item);
        List<SkillBox> locking = boxes.stream().filter(box -> box.locks(stack)).toList();
        return locking.isEmpty() || locking.stream().anyMatch(box -> open.contains(box) && (!box.hasAttempts() || done.contains(box.id()) || box.isKey(stack)));
    }

    @GameTest(template = "empty")
    public static void everyPageMakesSense(GameTestHelper helper) {
        for (SkillPage page : Skills.pages()) {
            helper.assertTrue(page.boxes().size() > 10, page.id() + " has only " + page.boxes().size() + " boxes");
            Set<Integer> places = new HashSet<>();
            for (SkillBox box : page.boxes()) {
                helper.assertTrue(places.add(box.column() * 100 + box.row()), box.id() + " is on top of another box");
                helper.assertTrue(Skills.before(box).stream().allMatch(before -> before != null && before.column() < box.column()), box.id() + " should be to the right of what comes before it");
                helper.assertTrue(box.rank() == 0 || !box.after().isEmpty(), box.id() + " has nothing before it");
            }
        }
        helper.succeed();
    }

    /** One player, from a new world to the first stairs. */
    @GameTest(template = "empty")
    public static void attemptsGetBetter(GameTestHelper helper) {
        if (Skills.pages().size() < 3) {
            helper.succeed();
            return;
        }
        ServerPlayer player = player(helper, Items.AIR);
        SkillBox ladder = Skills.box("woodworking/w1");
        SkillBox slabs = Skills.box("woodworking/b1");
        ItemStack stairs = new ItemStack(Items.BIRCH_STAIRS);
        ItemStack slab = new ItemStack(Items.BIRCH_SLAB);
        helper.assertTrue(Skills.canMake(player, stairs), "without the trees you can make everything");
        Skills.testing = false;
        try {
            helper.assertTrue(Skills.missing(player, stairs) == slabs && Skills.trying(player, stairs) == null, "stairs should need slabs and stairs, not " + Skills.missing(player, stairs));
            helper.assertTrue(Skills.canMake(player, new ItemStack(Items.LADDER)) && Skills.canMake(player, new ItemStack(Items.TORCH)), "ladders and torches are open from the start");
            Skills.made(player, new ItemStack(Items.LADDER));
            helper.assertTrue(Skills.state(player).isDone(ladder), "making a ladder should finish the first box");
            helper.assertTrue(Skills.trying(player, stairs) == null, "it still needs planks");
            Skills.made(player, new ItemStack(Items.OAK_PLANKS));
            helper.assertTrue(Skills.trying(player, stairs) == slabs && Skills.trying(player, slab) == null && !Skills.canMake(player, slab), "now you can try stairs, but not slabs");
            int tries = 0;
            do {
                int percent = Skills.state(player).percent(slabs);
                int wanted = tries == 9 ? 100 : 10 + 5 * tries;
                helper.assertTrue(percent == wanted, "attempt " + (tries + 1) + " should have a chance of " + wanted + "%, not " + percent);
                tries++;
            } while (!Skills.attempt(player, slabs));
            helper.assertTrue(tries <= 10, "the tenth attempt should always work, but it took " + tries);
            helper.assertTrue(Skills.state(player).isDone(slabs) && Skills.canMake(player, slab) && Skills.trying(player, stairs) == null, "now both are easy");
            Item steel = BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:steel_pickaxe"));
            helper.assertFalse(Skills.canMake(player, new ItemStack(steel)), "steel is for experts");
        } finally {
            Skills.testing = true;
        }
        helper.succeed();
    }

    /** The real crafting grid, with real clicks. Nothing may be copied or disappear. */
    @GameTest(template = "empty")
    public static void attemptsInTheGrid(GameTestHelper helper) {
        if (Skills.pages().size() < 3) {
            helper.succeed();
            return;
        }
        ServerPlayer player = player(helper, Items.AIR);
        Item flour = BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_farming:flour"));
        Skills.testing = false;
        try {
            Skills.made(player, new ItemStack(Items.STONE_HOE));
            int tries = 0;
            while (!Skills.state(player).isDone(Skills.box("cooking/a1"))) {
                player.getInventory().clearContent();
                player.inventoryMenu.getSlot(1).set(new ItemStack(Items.WHEAT, 1));
                player.inventoryMenu.getSlot(2).set(new ItemStack(Items.WHEAT, 1));
                helper.assertTrue(player.inventoryMenu.getSlot(0).getItem().is(flour), "wheat should make flour, not " + player.inventoryMenu.getSlot(0).getItem());
                player.inventoryMenu.clicked(0, 0, tries % 2 == 0 ? ClickType.PICKUP : ClickType.QUICK_MOVE, player);
                tries++;
                boolean worked = Skills.state(player).isDone(Skills.box("cooking/a1"));
                int got = player.getInventory().countItem(flour);
                helper.assertTrue(worked ? got > 0 : got == 0, "attempt " + tries + (worked ? " worked" : " failed") + ", but it gave " + got + " flour");
                helper.assertTrue(player.inventoryMenu.getCarried().isEmpty() && !player.inventoryMenu.getSlot(1).hasItem() && !player.inventoryMenu.getSlot(2).hasItem() && player.getInventory().countItem(Items.WHEAT) == (worked ? 0 : 1), "a failure should give back one of the two wheat, not " + player.getInventory().countItem(Items.WHEAT));
                helper.assertTrue(tries <= 10, "it should have worked by now");
            }
            // And after that it's normal crafting.
            player.getInventory().clearContent();
            player.inventoryMenu.getSlot(1).set(new ItemStack(Items.WHEAT, 5));
            player.inventoryMenu.getSlot(2).set(new ItemStack(Items.WHEAT, 5));
            player.inventoryMenu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(player.getInventory().countItem(flour) >= 5 && !player.inventoryMenu.getSlot(1).hasItem(), "ten wheat should all become flour now");
        } finally {
            Skills.testing = true;
        }
        helper.succeed();
    }
}
