package com.rhyslos.farming.crops;

import java.util.List;
import java.util.Locale;

/** Every new crop. */
public enum Crop {
    ONION(true, 2), GARLIC(true, 1), LEEK(true, 2), TOMATO(false, 3), BELL_PEPPER(false, 3), CABBAGE(true, 3), BROCCOLI(true, 3), LETTUCE(false, 2), BEANS(false, 2), PEAS(false, 2),
    RICE(false, 0), BARLEY(true, 0), OATS(true, 0),
    HOPS(false, 0),
    THYME(true, 0), BASIL(false, 0), PARSLEY(true, 0);

    public static final List<Crop> HERBS = List.of(THYME, BASIL, PARSLEY);

    /** Keeps growing a little in the bad months. */
    public final boolean hardy;
    /** How much it feeds you raw, or 0 if you can't eat it like that. */
    public final int nutrition;

    Crop(boolean hardy, int nutrition) {
        this.hardy = hardy;
        this.nutrition = nutrition;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isHerb() {
        return HERBS.contains(this);
    }

    /** The last growth stage. */
    public int lastAge() {
        return isHerb() ? 1 : 3;
    }
}
