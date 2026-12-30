package com.rhyslos.farming.forage;

import java.util.Locale;

public enum Mushroom {
    CHANTERELLE, PORCINI, BUTTON_MUSHROOM, OYSTER_MUSHROOM;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
