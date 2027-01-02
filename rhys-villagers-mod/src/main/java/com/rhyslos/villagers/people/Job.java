package com.rhyslos.villagers.people;

import com.rhyslos.villagers.village.Buildings.Kind;

import java.util.List;
import java.util.Locale;

/** What a villager does for a living, and which building they do it in. */
public enum Job {
    NONE(null), FARMER(null), GUARD(Kind.WATCHTOWER), ARCHER(Kind.WATCHTOWER), PRIEST(Kind.CHURCH), BLACKSMITH(Kind.FORGE), CARTOGRAPHER(Kind.MARKET),
    MERCHANT(Kind.MARKET), BANKER(Kind.BANK), HUNTER(Kind.MARKET), INNKEEPER(Kind.TAVERN),
    /** Only where there is a harbour. */
    FISHER(Kind.FISH_MARKET), SHIPWRIGHT(Kind.BOATYARD);

    /** Who a village needs, most important first. Anyone after that has no job. */
    public static final List<Job> NEEDED = List.of(FARMER, GUARD, BLACKSMITH, INNKEEPER, PRIEST, ARCHER, BANKER, MERCHANT, CARTOGRAPHER, HUNTER, FARMER, GUARD, FARMER, ARCHER);

    public final Kind building;

    Job(Kind building) {
        this.building = building;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean fights() {
        return this == GUARD || this == ARCHER;
    }
}
