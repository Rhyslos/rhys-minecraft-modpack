package com.rhyslos.rhylib.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What one player has learned. Boxes are saved by name, so the tree can change between versions. */
public final class SkillProgress {
    private static final Codec<Set<String>> NAMES = Codec.STRING.listOf().xmap(HashSet::new, set -> new ArrayList<>(set).stream().sorted().toList());
    public static final Codec<SkillProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NAMES.optionalFieldOf("learned", Set.of()).forGetter(progress -> progress.learned),
            NAMES.optionalFieldOf("done", Set.of()).forGetter(progress -> progress.done),
            NAMES.optionalFieldOf("found", Set.of()).forGetter(progress -> progress.found),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("tries", Map.of()).forGetter(progress -> progress.tries)).apply(instance, SkillProgress::new));

    /** Boxes where an attempt worked out. */
    final Set<String> learned;
    /** Boxes without attempts, where you've made or found the key. */
    final Set<String> done;
    /** Boxes where you've had what they need from somewhere else. */
    final Set<String> found;
    /** How many attempts have failed. */
    final Map<String, Integer> tries;

    public SkillProgress() {
        this(Set.of(), Set.of(), Set.of(), Map.of());
    }

    SkillProgress(Set<String> learned, Set<String> done, Set<String> found, Map<String, Integer> tries) {
        this.learned = new HashSet<>(learned);
        this.done = new HashSet<>(done);
        this.found = new HashSet<>(found);
        this.tries = new HashMap<>(tries);
    }

    SkillProgress copy() {
        return new SkillProgress(learned, done, found, tries);
    }

    void clear() {
        List.of(learned, done, found).forEach(Set::clear);
        tries.clear();
    }
}
