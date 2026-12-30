package com.rhyslos.farming.forage;

import java.util.Locale;

public enum Fruit {
    PEAR, PLUM, CHERRY;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
