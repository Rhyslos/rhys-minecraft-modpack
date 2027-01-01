package com.rhyslos.rhylib.skills;

import java.util.List;

/** One craft, with its own tab. */
public record SkillPage(String id, String name, int order, int colour, List<SkillBox> boxes) {
}
