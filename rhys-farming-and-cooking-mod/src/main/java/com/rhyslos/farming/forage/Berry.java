package com.rhyslos.farming.forage;

import java.util.Locale;

public enum Berry {
    BLUEBERRY, RASPBERRY, STRAWBERRY, BLACKBERRY;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
