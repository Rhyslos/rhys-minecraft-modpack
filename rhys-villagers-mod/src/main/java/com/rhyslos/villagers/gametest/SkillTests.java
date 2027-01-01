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
                if (!made.contains(item) && isLearned(item, boxes, learned)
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

    private static boolean isLearned(Item item, List<SkillBox> boxes, Set<SkillBox> learned) {
        List<SkillBox> locking = boxes.stream().filter(box -> box.locks(new ItemStack(item))).toList();
        return locking.isEmpty() || locking.stream().anyMatch(learned::contains);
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

    /** One player, from a new world to the first slabs. */
    @GameTest(template = "empty")
    public static void learningTakesTime(GameTestHelper helper) {
        if (Skills.pages().size() < 3) {
            helper.succeed();
            return;
        }
        ServerPlayer player = player(helper, Items.AIR);
        SkillBox ladder = Skills.box("woodworking/w1");
        SkillBox slabs = Skills.box("woodworking/b1");
        ItemStack stairs = new ItemStack(Items.BIRCH_STAIRS);
        helper.assertTrue(Skills.canMake(player, stairs), "without the trees you can make everything");
        Skills.testing = false;
        try {
            helper.assertTrue(Skills.missing(player, stairs) == slabs, "stairs should need slabs and stairs, not " + Skills.missing(player, stairs));
            helper.assertTrue(Skills.canMake(player, new ItemStack(Items.LADDER)) && Skills.canMake(player, new ItemStack(Items.TORCH)), "ladders and torches are open from the start");
            helper.assertFalse(Skills.learn(player, slabs), "the ladder comes first");
            Skills.made(player, new ItemStack(Items.LADDER));
            helper.assertTrue(Skills.state(player).isDone(ladder), "making a ladder should finish the first box");
            helper.assertFalse(Skills.learn(player, slabs), "it still needs planks");
            Skills.made(player, new ItemStack(Items.OAK_PLANKS));
            helper.assertTrue(Skills.learn(player, slabs), "now it can be learned");
            Skills.study(player, 23000);
            helper.assertFalse(Skills.canMake(player, stairs), "a day isn't over yet");
            Skills.study(player, 1000);
            helper.assertTrue(Skills.canMake(player, stairs) && !Skills.state(player).isDone(slabs), "after a day it's learned, but not finished");
            Skills.made(player, new ItemStack(Items.BIRCH_SLAB));
            helper.assertFalse(Skills.state(player).isDone(slabs), "slabs aren't the key");
            Skills.made(player, stairs);
            helper.assertTrue(Skills.state(player).isDone(slabs), "stairs are");
            Item steel = BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:steel_pickaxe"));
            helper.assertFalse(Skills.canMake(player, new ItemStack(steel)), "steel is for experts");
        } finally {
            Skills.testing = true;
        }
        helper.succeed();
    }
}
