package com.rhyslos.villagers.dialogue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything villagers can say, read from the text files in data/rhys_villagers/dialogue.
 * Each file is a topic. How to write them is explained in "How to write dialogue.md".
 */
public final class Dialogue extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile Map<String, Topic> topics = Map.of();

    /** Which facts have to be true. "!winter" means anything but winter. */
    public record When(Map<String, List<String>> facts) {
        boolean fits(Map<String, String> now, Set<String> remembered) {
            for (Map.Entry<String, List<String>> entry : facts.entrySet()) {
                if (entry.getKey().equals("remembers")) {
                    for (String memory : entry.getValue()) {
                        boolean not = memory.startsWith("!");
                        if (remembered.contains(not ? memory.substring(1) : memory) == not) {
                            return false;
                        }
                    }
                    continue;
                }
                String value = now.getOrDefault(entry.getKey(), "no");
                boolean anyOf = false;
                boolean onlyNots = true;
                for (String wanted : entry.getValue()) {
                    if (wanted.startsWith("!")) {
                        if (value.equals(wanted.substring(1))) {
                            return false;
                        }
                    } else {
                        onlyNots = false;
                        anyOf |= value.equals(wanted);
                    }
                }
                if (!anyOf && !onlyNots) {
                    return false;
                }
            }
            return true;
        }
    }

    /** @param important wins over every line that isn't */
    public record Line(When when, List<String> says, boolean important) {
    }

    /**
     * Something the player can answer.
     *
     * @param action     what happens, or empty
     * @param topic      what they talk about next, or empty to stop talking
     * @param remember   something this villager won't forget about you
     * @param reputation only counts the first time, together with remember
     */
    public record Reply(When when, String text, String action, String topic, String remember, int reputation) {
    }

    public record Topic(List<Line> lines, List<Reply> replies) {
    }

    public Dialogue() {
        super(new Gson(), "dialogue");
    }

    public static Map<String, Topic> topics() {
        return topics;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Topic> read = new LinkedHashMap<>();
        files.forEach((id, file) -> {
            try {
                Topic topic = read(file.getAsJsonObject());
                // A file with the same name in another data pack's folder adds to the topic.
                read.merge(id.getPath(), topic, (a, b) -> new Topic(join(a.lines, b.lines), join(a.replies, b.replies)));
            } catch (RuntimeException e) {
                LOGGER.error("Something is written wrong in the dialogue file {}: {}", id, e.getMessage());
            }
        });
        topics = Map.copyOf(read);
    }

    private static <T> List<T> join(List<T> a, List<T> b) {
        List<T> both = new ArrayList<>(a);
        both.addAll(b);
        return both;
    }

    private static Topic read(JsonObject file) {
        List<Line> lines = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(file, "lines")) {
            JsonObject line = element.getAsJsonObject();
            lines.add(new Line(when(line), strings(line.get("says")), GsonHelper.getAsBoolean(line, "important", false)));
        }
        List<Reply> replies = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(file, "replies", new JsonArray())) {
            JsonObject reply = element.getAsJsonObject();
            replies.add(new Reply(when(reply), GsonHelper.getAsString(reply, "text"), GsonHelper.getAsString(reply, "do", ""), GsonHelper.getAsString(reply, "topic", ""),
                    GsonHelper.getAsString(reply, "remember", ""), GsonHelper.getAsInt(reply, "reputation", 0)));
        }
        return new Topic(lines, replies);
    }

    private static When when(JsonObject json) {
        Map<String, List<String>> facts = new LinkedHashMap<>();
        GsonHelper.getAsJsonObject(json, "when", new JsonObject()).entrySet().forEach(entry -> facts.put(entry.getKey(), strings(entry.getValue())));
        return new When(facts);
    }

    private static List<String> strings(JsonElement element) {
        if (!element.isJsonArray()) {
            return List.of(element.getAsString());
        }
        List<String> strings = new ArrayList<>();
        element.getAsJsonArray().forEach(string -> strings.add(string.getAsString()));
        return strings;
    }

    // Picking something to say

    /** The more a line is about this very moment, the more likely it is. */
    public static String say(Topic topic, Map<String, String> facts, Set<String> remembered, RandomSource random) {
        List<Line> fitting = new ArrayList<>(topic.lines.stream().filter(line -> line.when.fits(facts, remembered)).toList());
        if (fitting.stream().anyMatch(Line::important)) {
            fitting.removeIf(line -> !line.important);
        }
        int total = 0;
        for (Line line : fitting) {
            total += weight(line);
        }
        if (total == 0) {
            return "...";
        }
        int pick = random.nextInt(total);
        for (Line line : fitting) {
            pick -= weight(line);
            if (pick < 0) {
                return line.says.get(random.nextInt(line.says.size()));
            }
        }
        return "...";
    }

    private static int weight(Line line) {
        int facts = line.when.facts.size();
        return 1 + facts * facts * 2;
    }

    public static List<Reply> replies(Topic topic, Map<String, String> facts, Set<String> remembered) {
        return topic.replies.stream().filter(reply -> reply.when.fits(facts, remembered)).toList();
    }

    /** Swaps {village} and the like for what they are right now. */
    public static String fill(String text, Map<String, String> words) {
        for (Map.Entry<String, String> word : words.entrySet()) {
            text = text.replace("{" + word.getKey() + "}", word.getValue());
        }
        // "a archer" becomes "an archer".
        return text.replaceAll("\\b([Aa]) (?=[aeio])", "$1n ");
    }
}
