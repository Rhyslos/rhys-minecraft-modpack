package com.rhyslos.villagers.roads;

import net.minecraft.util.RandomSource;

/** Names for people and places. */
public final class Names {
    private static final String[] PEOPLE = {"Alva", "Arne", "Astrid", "Birger", "Bo", "Brynja", "Dagny", "Edda", "Egil", "Einar", "Elin", "Embla", "Erland", "Eskil", "Finn", "Freya", "Frode", "Gerd", "Greta", "Gudrun", "Gunnar", "Hakon", "Halvor",
            "Hedda", "Helga", "Idun", "Inga", "Ingrid", "Ivar", "Jorun", "Kari", "Kjell", "Knut", "Leif", "Liv", "Magnhild", "Nils", "Njal", "Oda", "Olav", "Orm", "Ragna", "Rolf", "Runa", "Sigrid", "Sigurd", "Siv", "Sten", "Svein", "Synne", "Thora",
            "Torbjorn", "Torstein", "Tuva", "Ulf", "Vigdis", "Yngve", "Yrsa", "Aldis", "Bertil", "Disa", "Folke", "Gro", "Hild", "Isak", "Jarl", "Laila", "Mons", "Peder", "Randi", "Solveig", "Tarald", "Unni", "Viggo"};
    private static final String[] FIRST = {"Ash", "Birch", "Black", "Bram", "Bright", "Clay", "Cold", "Crow", "Deer", "Elder", "Elm", "Fern", "Fox", "Frost", "Gold", "Grey", "Hazel", "High", "Honey", "Iron", "Kettle", "Linden", "Long", "Mill", "Moss",
            "Oak", "Old", "Otter", "Raven", "Red", "Rowan", "Rye", "Salt", "Silver", "Stone", "Sun", "Thorn", "Timber", "Wheat", "Willow", "Winter", "Wolf"};
    private static final String[] LAST = {"barrow", "bridge", "brook", "bury", "combe", "dale", "fell", "field", "ford", "gate", "ham", "haven", "hill", "hollow", "holt", "mere", "moor", "ridge", "stead", "ton", "vale", "wick", "wood"};

    private Names() {
    }

    public static String person(RandomSource random) {
        return PEOPLE[random.nextInt(PEOPLE.length)];
    }

    public static String village(RandomSource random) {
        return FIRST[random.nextInt(FIRST.length)] + LAST[random.nextInt(LAST.length)];
    }
}
