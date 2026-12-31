package com.rhyslos.music.songs;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** The folder with songs, and the file that says where each of them plays. Both stay on the server's computer. */
public final class SongLibrary {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final long BIGGEST = 64L * 1024 * 1024;
    private static final Pattern PLACE = Pattern.compile("[a-z0-9_:/.-]{1,100}");
    private static final String HELP = """
            Put your songs in the "songs" folder, as .ogg files (Ogg Vorbis).
            The name of the file is the name players see.
            Then open the music player in the game (M) and press "Set up songs" to choose where each song plays.
            Your choices are saved in places.json. If you rename a song, it keeps its places.
            """;

    /** One song. */
    public record Entry(String id, String name, Path file, int size, int seconds) {
    }

    /** What a file looked like, to notice when it changes. */
    private record Look(long size, long changed) {
    }

    private record Known(Look look, Entry entry, String problem) {
    }

    private final Path folder;
    private final Path placesFile;
    private final Map<Path, Known> known = new HashMap<>();
    private final Map<Path, Look> seen = new HashMap<>();
    private boolean scanned;
    private volatile Map<String, Entry> songs = Map.of();
    private volatile List<String> problems = List.of();
    private final Map<String, List<String>> places = new LinkedHashMap<>();
    /** What a song was called, only to make the file easier to read. */
    private final Map<String, String> names = new HashMap<>();

    public SongLibrary(Path root) {
        this.folder = root.resolve("songs");
        this.placesFile = root.resolve("places.json");
        try {
            Files.createDirectories(folder);
            Files.writeString(root.resolve("README.txt"), HELP);
        } catch (IOException e) {
            LOGGER.error("Couldn't make the folder for songs", e);
        }
        readPlaces();
    }

    public Path folder() {
        return folder;
    }

    /** Every song, by id, in alphabetical order. */
    public Map<String, Entry> songs() {
        return songs;
    }

    public List<String> problems() {
        return problems;
    }

    /** Looks for new, changed and removed files. Returns whether anything is different. Only one thread may do this. */
    public boolean scan() {
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            stream.forEach(files::add);
        } catch (IOException e) {
            LOGGER.warn("Couldn't look through the songs", e);
            return false;
        }
        List<Entry> found = new ArrayList<>();
        List<String> wrong = new ArrayList<>();
        Map<Path, Look> now = new HashMap<>();
        for (Path file : files) {
            String fileName = file.getFileName().toString();
            if (Files.isDirectory(file) || fileName.startsWith(".")) {
                continue;
            }
            try {
                Look look = new Look(Files.size(file), Files.getLastModifiedTime(file).toMillis());
                now.put(file, look);
                Known before = known.get(file);
                if (before == null || !before.look.equals(look)) {
                    // A file that's still being copied changes from one look to the next.
                    if (scanned && !look.equals(seen.get(file))) {
                        continue;
                    }
                    before = read(file, fileName, look);
                    known.put(file, before);
                }
                if (before.entry != null) {
                    found.add(before.entry);
                } else {
                    wrong.add(before.problem);
                }
            } catch (IOException e) {
                LOGGER.warn("Couldn't read {}", file, e);
            }
        }
        known.keySet().retainAll(now.keySet());
        seen.clear();
        seen.putAll(now);
        scanned = true;
        found.sort(Comparator.comparing(entry -> entry.name.toLowerCase(Locale.ROOT)));
        wrong.sort(Comparator.naturalOrder());
        Map<String, Entry> result = new LinkedHashMap<>();
        found.forEach(entry -> result.putIfAbsent(entry.id, entry));
        boolean changed = !new ArrayList<>(result.values()).equals(new ArrayList<>(songs.values())) || !wrong.equals(problems);
        songs = Collections.unmodifiableMap(result);
        problems = List.copyOf(wrong);
        return changed;
    }

    private static Known read(Path file, String fileName, Look look) throws IOException {
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".ogg")) {
            return new Known(look, null, fileName + ": needs to be an .ogg file");
        }
        if (look.size > BIGGEST) {
            return new Known(look, null, fileName + ": is bigger than 64 MB");
        }
        int seconds = OggInfo.seconds(file);
        if (seconds < 0) {
            return new Known(look, null, fileName + ": isn't Ogg Vorbis inside, so save it again as that");
        }
        return new Known(look, new Entry(id(file), fileName.substring(0, fileName.length() - 4), file, (int) look.size, seconds), null);
    }

    /** The same file always gets the same id, whatever it's called. */
    public static String id(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buffer = new byte[65536];
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // Where songs play

    public synchronized List<String> places(String song) {
        return places.getOrDefault(song, List.of());
    }

    public synchronized void setPlaces(String song, List<String> chosen) {
        List<String> clean = List.copyOf(new TreeSet<>(chosen.stream().filter(place -> PLACE.matcher(place).matches()).toList()));
        if (clean.contains(Groups.MENU)) {
            // Only one song plays there, so it moves.
            places.replaceAll((other, where) -> where.stream().filter(place -> !place.equals(Groups.MENU)).toList());
        }
        places.put(song, clean);
        savePlaces();
    }

    private void readPlaces() {
        if (!Files.exists(placesFile)) {
            return;
        }
        try {
            for (JsonElement element : JsonParser.parseString(Files.readString(placesFile)).getAsJsonArray()) {
                JsonObject song = element.getAsJsonObject();
                List<String> chosen = new ArrayList<>();
                song.getAsJsonArray("places").forEach(place -> chosen.add(place.getAsString()));
                places.put(song.get("id").getAsString(), List.copyOf(chosen));
                names.put(song.get("id").getAsString(), song.get("name").getAsString());
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Couldn't read places.json, so it's kept as places-broken.json", e);
            places.clear();
            try {
                Files.copy(placesFile, placesFile.resolveSibling("places-broken.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // There's nothing more to save.
            }
        }
    }

    private void savePlaces() {
        JsonArray list = new JsonArray();
        places.forEach((id, chosen) -> {
            Entry entry = songs.get(id);
            JsonObject song = new JsonObject();
            song.addProperty("name", entry == null ? names.getOrDefault(id, "?") : entry.name);
            song.addProperty("id", id);
            JsonArray where = new JsonArray();
            chosen.forEach(where::add);
            song.add("places", where);
            list.add(song);
        });
        try {
            // Written next to it first, so a crash can't leave half a file.
            Path next = placesFile.resolveSibling("places.json.new");
            Files.writeString(next, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(list));
            Files.move(next, placesFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.error("Couldn't save where the songs play", e);
        }
    }
}
