package com.timeron.brainstorm.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.image.Image;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Global, persistent list of imported illustrations (stored in ~/.brainstorm/illustrations).
 * Every picture is scaled down to at most {@link #MAX_SIZE} px on its longest side when imported.
 */
public class IllustrationLibrary {
    public static final int MAX_SIZE = 50;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final class Entry {
        public String id;
        public String name;
        transient Image image;

        public Image image() {
            return image;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /** Longest side of the pictures of user stickers (shown at 52–64 px, kept sharp on HiDPI screens). */
    public static final int STICKER_SIZE = 128;

    private final Path dir;
    private final int maxSize;
    private final ObservableList<Entry> entries = FXCollections.observableArrayList();

    public IllustrationLibrary(Path dir) {
        this(dir, MAX_SIZE);
    }

    public IllustrationLibrary(Path dir, int maxSize) {
        this.dir = dir;
        this.maxSize = maxSize;
    }

    public int maxSize() {
        return maxSize;
    }

    /** The user's own stickers: {@code ~/.brainstorm/stickers}. */
    public static Path stickersDir() {
        return defaultDir().resolveSibling("stickers");
    }

    public static Path defaultDir() {
        String override = System.getProperty("brainstorm.library");
        if (override != null && !override.isBlank()) return Path.of(override);
        return Path.of(System.getProperty("user.home"), ".brainstorm", "illustrations");
    }

    public ObservableList<Entry> entries() {
        return entries;
    }

    public void load() {
        entries.clear();
        try {
            Files.createDirectories(dir);
            Set<String> known = new HashSet<>();
            Path index = dir.resolve("library.json");
            if (Files.exists(index)) {
                Entry[] list = GSON.fromJson(Files.readString(index, StandardCharsets.UTF_8), Entry[].class);
                if (list != null) {
                    for (Entry e : list) {
                        if (e == null || e.id == null || !Files.exists(file(e.id)) || !known.add(e.id)) continue;
                        if (e.name == null) e.name = e.id;
                        e.image = readImage(file(e.id));
                        entries.add(e);
                    }
                }
            }
            // pick up PNGs copied into the folder by hand
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.png")) {
                for (Path p : ds) {
                    String id = p.getFileName().toString().replaceFirst("\\.png$", "");
                    if (!known.add(id)) continue;
                    Entry e = new Entry();
                    e.id = id;
                    e.name = id;
                    e.image = readImage(p);
                    entries.add(e);
                }
            }
        } catch (Exception ex) {
            System.err.println("Cannot load illustration library: " + ex);
        }
    }

    /** Imports a picture file: scales it to max 50 px and stores it in the library. */
    public Entry importFile(File file) throws IOException {
        byte[] png = ImageUtil.loadScaledPng(file, maxSize);
        String name = file.getName().replaceFirst("\\.[^.]+$", "");
        return add(png, name);
    }

    /** Adds already-scaled PNG bytes (e.g. from an opened map). Returns the existing entry for identical content. */
    public Entry add(byte[] png, String name) throws IOException {
        String id = ImageUtil.hash(png);
        Entry existing = find(id);
        if (existing != null) return existing;
        Files.createDirectories(dir);
        Files.write(file(id), png);
        Entry e = new Entry();
        e.id = id;
        e.name = name == null || name.isBlank() ? id : name;
        e.image = new Image(new ByteArrayInputStream(png));
        entries.add(0, e);
        saveIndex();
        return e;
    }

    public Entry find(String id) {
        for (Entry e : entries) if (e.id.equals(id)) return e;
        return null;
    }

    public byte[] bytes(Entry e) throws IOException {
        return Files.readAllBytes(file(e.id));
    }

    public void rename(Entry e, String name) {
        e.name = name;
        int i = entries.indexOf(e);
        if (i >= 0) entries.set(i, e); // refresh list cells
        saveIndex();
    }

    public void remove(Entry e) {
        entries.remove(e);
        try {
            Files.deleteIfExists(file(e.id));
        } catch (IOException ex) {
            System.err.println("Cannot delete " + e.id + ": " + ex);
        }
        saveIndex();
    }

    private Path file(String id) {
        return dir.resolve(id + ".png");
    }

    private static Image readImage(Path p) throws IOException {
        return new Image(new ByteArrayInputStream(Files.readAllBytes(p)));
    }

    private void saveIndex() {
        try {
            Files.writeString(dir.resolve("library.json"), GSON.toJson(new ArrayList<>(List.copyOf(entries))), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            System.err.println("Cannot save illustration library: " + ex);
        }
    }
}
