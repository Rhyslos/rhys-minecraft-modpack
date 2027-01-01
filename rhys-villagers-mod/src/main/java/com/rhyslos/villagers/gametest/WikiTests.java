package com.rhyslos.villagers.gametest;

import com.google.gson.JsonObject;
import com.rhyslos.rhylib.skills.SkillBox;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.rhylib.wiki.WikiData;
import com.rhyslos.villagers.Villagers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** The wiki is made from every mod, and this one is tested together with all of them. */
@GameTestHolder(Villagers.MOD_ID)
@PrefixGameTestTemplate(false)
public class WikiTests {
    private static final List<String> MODS = List.of("rhylib", "rhys_survival", "rhys_blacksmithing", "rhys_farming", "rhys_villagers", "rhys_atlas", "rhys_music", "rhys_combat");

    private static boolean hasEverything() {
        return MODS.stream().allMatch(mod -> ModList.get().isLoaded(mod));
    }

    private static boolean fits(String keys, String mod, String id) {
        for (String key : keys.split(" ")) {
            String full = key.contains(":") ? key : mod + ":" + key;
            if (Pattern.matches(Pattern.quote(full).replace("*", "\\E.*\\Q"), id)) {
                return true;
            }
        }
        return false;
    }

    /** Nobody should look something up and not find out how to get it. */
    @GameTest(template = "empty")
    public static void everythingIsExplained(GameTestHelper helper) {
        if (!hasEverything()) {
            helper.succeed();
            return;
        }
        Level level = helper.getLevel();
        Set<Item> made = WikiData.ways(level).stream().map(way -> way.result().getItem()).collect(Collectors.toCollection(HashSet::new));
        Set<String> missing = new TreeSet<>();
        for (String mod : MODS) {
            JsonObject texts = WikiData.texts(mod);
            helper.assertTrue(texts != null, "The wiki texts of " + mod + " can't be read");
            for (Item item : WikiData.items()) {
                String id = BuiltInRegistries.ITEM.getKey(item).toString();
                if (id.startsWith(mod + ":") && !made.contains(item) && (!texts.has("find") || texts.getAsJsonObject("find").keySet().stream().noneMatch(keys -> fits(keys, mod, id)))) {
                    missing.add(id);
                }
            }
        }
        helper.assertTrue(missing.isEmpty(), "The wiki doesn't say how to get " + missing);
        helper.succeed();
    }

    /** Every name in the texts has to be something in the game, and every recipe in the guides has to be there. */
    @GameTest(template = "empty")
    public static void everyLinkWorks(GameTestHelper helper) {
        if (!hasEverything()) {
            helper.succeed();
            return;
        }
        Set<String> items = WikiData.items().stream().map(item -> BuiltInRegistries.ITEM.getKey(item).toString()).collect(Collectors.toSet());
        Set<String> made = WikiData.ways(helper.getLevel()).stream().map(way -> BuiltInRegistries.ITEM.getKey(way.result().getItem()).toString()).collect(Collectors.toSet());
        Set<String> boxes = Skills.pages().stream().flatMap(page -> page.boxes().stream()).map(SkillBox::id).collect(Collectors.toSet());
        Set<String> guides = new HashSet<>();
        MODS.forEach(mod -> WikiData.texts(mod).getAsJsonArray("pages").forEach(page -> guides.add(page.getAsJsonObject().get("id").getAsString())));
        Set<String> broken = new TreeSet<>();
        for (String mod : MODS) {
            JsonObject texts = WikiData.texts(mod);
            StringBuilder all = new StringBuilder();
            texts.getAsJsonArray("pages").forEach(page -> all.append(page.getAsJsonObject().get("html").getAsString()));
            for (String kind : List.of("find", "use", "facts")) {
                if (texts.has(kind)) {
                    texts.getAsJsonObject(kind).entrySet().forEach(entry -> {
                        all.append(entry.getValue().getAsString());
                        for (String key : entry.getKey().split(" ")) {
                            if (items.stream().noneMatch(id -> fits(key, mod, id))) {
                                broken.add(mod + " " + key);
                            }
                        }
                    });
                }
            }
            Matcher link = Pattern.compile("(\\[\\[|\\{\\{)([^\\]|}<]+)").matcher(all);
            while (link.find()) {
                String to = link.group(2);
                String id = to.contains(":") ? to : mod + ":" + to;
                boolean works = link.group(1).equals("{{") ? made.contains(id) : to.startsWith("guide:") ? guides.contains(to.substring(6)) : to.startsWith("skill:") ? boxes.contains(to.substring(6)) : items.contains(id);
                if (!works) {
                    broken.add(mod + " " + to);
                }
            }
        }
        helper.assertTrue(broken.isEmpty(), "These links in the wiki go nowhere: " + broken);
        helper.succeed();
    }

    /** Things only the game itself uses aren't shown, and things hammered on the anvil are. */
    @GameTest(template = "empty")
    public static void onlyWhatYouCanHold(GameTestHelper helper) {
        if (hasEverything()) {
            helper.assertTrue(Wiki.isHidden(BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:bronze_pickaxe_head"))), "tool heads are hidden");
            helper.assertFalse(Wiki.isHidden(BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:bronze_visor"))), "armour pieces aren't");
            Item pickaxe = BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:bronze_pickaxe"));
            helper.assertTrue(WikiData.ways(helper.getLevel()).stream().anyMatch(way -> way.kind().equals("smith") && way.result().is(pickaxe)), "a bronze pickaxe is hammered");
        }
        helper.succeed();
    }
}
