package com.rhyslos.villagers.people;

import java.util.Locale;

/** Every villager has a way of talking. */
public enum Mood {
    CHEERFUL, GRUMPY, SHY, PROUD;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
