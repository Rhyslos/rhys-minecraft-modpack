package com.rhyslos.rhylib.skills;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * One box in a skill tree.
 *
 * @param id      the page and the box, like "smithing/iron_tools"
 * @param rank    0 for novice, up to 4 for master
 * @param after   the boxes that have to be done before this one
 * @param key     what you attempt to make, or just have to make or get when there are no attempts
 * @param gotten  whether it's enough to have the key, for things that aren't made by hand
 * @param sure    whether it works the first time, because one of them costs so much
 * @param needs   something from elsewhere that you have to get hold of first, or null
 */
public record SkillBox(String id, String title, String text, int rank, int column, int row, List<String> after, List<Thing> things, List<Thing> key, boolean gotten, boolean sure, Need needs) {
    /**
     * An item or a whole group of them.
     *
     * @param icon   what it looks like
     * @param group  every item it stands for, or null for just the one
     * @param locked whether you have to learn the box to make it. Otherwise it's only shown.
     */
    public record Thing(Item icon, TagKey<Item> group, boolean locked) {
        public boolean is(ItemStack stack) {
            return group != null ? stack.is(group) : stack.is(icon);
        }
    }

    /** @param from the name of the craft it comes from */
    public record Need(Thing thing, String from, int colour) {
    }

    /** Written as "mod:item", "#mod:group mod:icon", or with a ? in front when it's only shown. Null when the item isn't in the game. */
    private static Thing thing(String text) {
        boolean shown = text.startsWith("?");
        String[] parts = (shown ? text.substring(1) : text).split(" ");
        ResourceLocation icon = ResourceLocation.parse(parts[parts.length - 1]);
        if (!BuiltInRegistries.ITEM.containsKey(icon)) {
            return null;
        }
        TagKey<Item> group = parts.length == 2 ? TagKey.create(Registries.ITEM, ResourceLocation.parse(parts[0].substring(1))) : null;
        return new Thing(BuiltInRegistries.ITEM.get(icon), group, !shown);
    }

    private static List<Thing> things(JsonObject box, String name) {
        List<Thing> found = new ArrayList<>();
        if (box.has(name)) {
            for (JsonElement element : box.getAsJsonArray(name)) {
                Thing thing = thing(element.getAsString());
                if (thing != null) {
                    found.add(thing);
                }
            }
        }
        return found;
    }

    /** Null when nothing in the box is in the game, because a mod is missing or it isn't made yet. */
    static SkillBox read(String page, String id, JsonObject box) {
        List<Thing> things = things(box, "things");
        if (things.stream().noneMatch(Thing::locked)) {
            return null;
        }
        List<Thing> key = things(box, "key");
        if (key.isEmpty()) {
            key = List.of(things.stream().filter(Thing::locked).findFirst().orElseThrow());
        }
        int rank = box.get("rank").getAsInt();
        Need needs = null;
        if (box.has("needs")) {
            JsonObject need = box.getAsJsonObject("needs");
            Thing thing = thing(need.get("thing").getAsString());
            if (thing != null && ModList.get().isLoaded(need.get("mod").getAsString())) {
                needs = new Need(thing, need.get("from").getAsString(), 0xFF000000 | Integer.parseInt(need.get("colour").getAsString(), 16));
            }
        }
        List<String> after = new ArrayList<>();
        box.getAsJsonArray("after").forEach(other -> after.add(page + "/" + other.getAsString()));
        return new SkillBox(page + "/" + id, box.get("title").getAsString(), box.get("text").getAsString(), rank, box.get("column").getAsInt(), box.get("row").getAsInt(), after, things, key,
                rank == 0 || box.has("gotten") && box.get("gotten").getAsBoolean(), box.has("sure") && box.get("sure").getAsBoolean(), needs);
    }

    /** Whether you have to try the key until it works. Otherwise everything in it can be made as soon as the box is open. */
    public boolean hasAttempts() {
        return rank > 0 && !gotten && !sure;
    }

    public boolean locks(ItemStack stack) {
        return things.stream().anyMatch(thing -> thing.locked && thing.is(stack));
    }

    public boolean isKey(ItemStack stack) {
        return key.stream().anyMatch(thing -> thing.is(stack));
    }
}
