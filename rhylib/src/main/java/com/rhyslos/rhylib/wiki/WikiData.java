package com.rhyslos.rhylib.wiki;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.skills.SkillBox;
import com.rhyslos.rhylib.skills.SkillPage;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.rhylib.wiki.Wiki.Part;
import com.rhyslos.rhylib.wiki.Wiki.Way;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Collects everything that goes in the wiki. It works the same on a server, so a test can look for things that are missing. */
public final class WikiData {
    private static final Map<RecipeType<?>, Item> FIRES = Map.of(RecipeType.SMELTING, Items.FURNACE, RecipeType.CAMPFIRE_COOKING, Items.CAMPFIRE, RecipeType.SMOKING, Items.SMOKER, RecipeType.BLASTING, Items.BLAST_FURNACE);

    private WikiData() {
    }

    public static List<Item> items() {
        return BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR && item != Items.BARRIER && !(item instanceof SpawnEggItem) && !Wiki.isHidden(item)).toList();
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static List<Way> ways(Level level) {
        List<Way> ways = new ArrayList<>();
        level.getRecipeManager().getRecipes().stream().sorted(Comparator.comparing(recipe -> recipe.id().toString())).map(RecipeHolder::value).forEach(recipe -> {
            Way way = way(recipe, level);
            if (way != null) {
                ways.add(way);
            }
        });
        Wiki.WAYS.forEach(source -> source.accept(level, ways::add));
        // Without the ones that need something nobody can hold, or that are turned off.
        return ways.stream().filter(way -> !way.result().isEmpty() && !way.result().is(Items.BARRIER) && !Wiki.isHidden(way.result().getItem())
                && way.parts().stream().allMatch(part -> part == null || part.options().stream().anyMatch(item -> item != Items.BARRIER && !Wiki.isHidden(item)))).toList();
    }

    private static Way way(Recipe<?> recipe, Level level) {
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty() || recipe.getIngredients().isEmpty()) {
            return null;
        }
        if (recipe instanceof CraftingRecipe crafting) {
            List<Part> parts = new ArrayList<>();
            for (Ingredient ingredient : crafting.getIngredients()) {
                parts.add(ingredient.isEmpty() ? null : Part.of(ingredient, 1));
            }
            Item station = Wiki.STATIONS.stream().map(find -> find.apply(result)).filter(found -> found != null).findFirst().orElse(Items.CRAFTING_TABLE);
            return new Way("craft", List.of(station), parts, recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 0, result, "");
        }
        if (recipe instanceof AbstractCookingRecipe && FIRES.containsKey(recipe.getType())) {
            return new Way("cook", List.of(FIRES.get(recipe.getType())), List.of(Part.of(recipe.getIngredients().getFirst(), 1)), 0, result, "");
        }
        return null;
    }

    public static JsonObject write(Level level, Skills.State skills) {
        JsonObject wiki = new JsonObject();
        JsonObject items = new JsonObject();
        for (Item item : items()) {
            items.add(id(item), item(item));
        }
        wiki.add("items", items);
        JsonArray ways = new JsonArray();
        ways(level).forEach(way -> ways.add(way(way)));
        wiki.add("ways", ways);
        JsonArray pages = new JsonArray();
        Skills.pages().forEach(page -> pages.add(page(page)));
        wiki.add("skills", pages);
        JsonObject odds = new JsonObject();
        odds.addProperty("on", skills.on());
        odds.addProperty("first", skills.odds().first());
        odds.addProperty("extra", skills.odds().extra());
        odds.addProperty("most", skills.odds().most());
        wiki.add("odds", odds);
        JsonObject mods = new JsonObject();
        for (String mod : Wiki.MODS) {
            JsonObject texts = texts(mod);
            if (texts != null) {
                texts.addProperty("name", ModList.get().getModContainerById(mod).orElseThrow().getModInfo().getDisplayName());
                mods.add(mod, texts);
            }
        }
        wiki.add("mods", mods);
        return wiki;
    }

    /** What a mod has written itself. */
    public static JsonObject texts(String mod) {
        Path folder = ModList.get().getModFileById(mod).getFile().findResource("assets", mod, "wiki");
        JsonObject texts;
        try (Reader reader = Files.newBufferedReader(folder.resolve("wiki.json"))) {
            texts = JsonParser.parseReader(reader).getAsJsonObject();
            for (var page : texts.getAsJsonArray("pages")) {
                JsonObject about = page.getAsJsonObject();
                about.addProperty("html", Files.readString(folder.resolve(about.get("id").getAsString() + ".html")));
            }
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Couldn't read the wiki texts of {}", mod, e);
            return null;
        }
        return texts;
    }

    private static JsonObject item(Item item) {
        ItemStack stack = new ItemStack(item);
        JsonObject json = new JsonObject();
        json.addProperty("n", item.getDescription().getString());
        JsonArray facts = new JsonArray();
        fact(facts, "Stacks to", String.valueOf(stack.getMaxStackSize()));
        if (stack.isDamageableItem()) {
            fact(facts, "Lasts for", stack.getMaxDamage() + " uses");
        }
        if (item instanceof TieredItem tool) {
            fact(facts, "Mining speed", number(tool.getTier().getSpeed()));
        }
        if (item instanceof ArmorItem armour) {
            fact(facts, "Armour", String.valueOf(armour.getDefense()));
            if (armour.getToughness() > 0) {
                fact(facts, "Toughness", number(armour.getToughness()));
            }
        }
        double damage = 1;
        double speed = 4;
        ItemAttributeModifiers modifiers = stack.getAttributeModifiers();
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.slot() == EquipmentSlotGroup.MAINHAND) {
                damage += entry.attribute().is(Attributes.ATTACK_DAMAGE) ? entry.modifier().amount() : 0;
                speed += entry.attribute().is(Attributes.ATTACK_SPEED) ? entry.modifier().amount() : 0;
            }
        }
        if (damage > 1) {
            fact(facts, "Attack damage", number(damage));
            fact(facts, "Attack speed", number(speed));
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            fact(facts, "Food", number(food.nutrition() / 2.0) + " drumsticks");
        }
        int burns = stack.getBurnTime(RecipeType.SMELTING);
        if (burns > 0) {
            fact(facts, "Burns for", number(burns / 20.0) + " seconds");
        }
        Wiki.FACTS.forEach(more -> more.add(stack, (name, value) -> fact(facts, name, value)));
        json.add("f", facts);
        JsonArray learn = new JsonArray();
        for (SkillPage page : Skills.pages()) {
            page.boxes().stream().filter(box -> box.locks(stack)).forEach(box -> learn.add(box.id()));
        }
        if (!learn.isEmpty()) {
            json.add("b", learn);
        }
        return json;
    }

    private static String number(double number) {
        double rounded = Math.round(number * 10) / 10.0;
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }

    private static void fact(JsonArray facts, String name, String value) {
        JsonArray fact = new JsonArray();
        fact.add(name);
        fact.add(value);
        facts.add(fact);
    }

    private static JsonArray ids(Stream<Item> items) {
        JsonArray ids = new JsonArray();
        items.filter(item -> !Wiki.isHidden(item)).map(WikiData::id).distinct().forEach(ids::add);
        return ids;
    }

    private static JsonObject way(Way way) {
        JsonObject json = new JsonObject();
        json.addProperty("k", way.kind());
        json.add("s", ids(way.stations().stream()));
        JsonArray parts = new JsonArray();
        for (Part part : way.parts()) {
            JsonArray one = new JsonArray();
            if (part != null) {
                one.add(part.count());
                one.addAll(ids(part.options().stream()));
            }
            parts.add(one);
        }
        json.add("p", parts);
        json.addProperty("w", way.width());
        json.addProperty("r", id(way.result().getItem()));
        json.addProperty("c", way.result().getCount());
        if (!way.note().isEmpty()) {
            json.addProperty("t", way.note());
        }
        return json;
    }

    private static JsonObject page(SkillPage page) {
        JsonObject json = new JsonObject();
        json.addProperty("id", page.id());
        json.addProperty("n", page.name());
        json.addProperty("colour", String.format("#%06x", page.colour() & 0xFFFFFF));
        JsonArray boxes = new JsonArray();
        for (SkillBox box : page.boxes()) {
            JsonObject one = new JsonObject();
            one.addProperty("id", box.id());
            one.addProperty("n", box.title());
            one.addProperty("t", box.text());
            one.addProperty("rank", box.rank());
            one.addProperty("x", box.column());
            one.addProperty("y", box.row());
            one.addProperty("tries", box.hasAttempts());
            one.addProperty("get", box.gotten() && box.rank() > 0);
            JsonArray after = new JsonArray();
            box.after().forEach(after::add);
            one.add("after", after);
            one.add("things", ids(box.things().stream().map(SkillBox.Thing::icon)));
            one.add("key", ids(box.key().stream().map(SkillBox.Thing::icon)));
            if (box.needs() != null) {
                one.addProperty("needs", id(box.needs().thing().icon()));
                one.addProperty("from", box.needs().from());
            }
            boxes.add(one);
        }
        json.add("boxes", boxes);
        return json;
    }
}
