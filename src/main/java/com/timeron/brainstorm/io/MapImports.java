package com.timeron.brainstorm.io;

import com.timeron.brainstorm.model.Boundary;
import com.timeron.brainstorm.model.MindMap;
import com.timeron.brainstorm.model.Relationship;
import com.timeron.brainstorm.model.Summary;
import com.timeron.brainstorm.model.Topic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Imported maps: a topic of one map can hold a live, read-only copy of another .bstorm file.
 * <p>
 * The importing topic ("import root") takes the imported map's central topic (title, notes, pictures…) and
 * gets its whole tree as subtopics; relationships, boundaries and summaries inside come along. Everything that
 * comes from the file gets an id starting with {@code <import root id>/}, which marks it read-only and lets a
 * refresh replace it. The copy is saved in the importing map too, so it still shows when the file is missing.
 * Imports inside the imported map are followed as well (cycles are cut).
 */
public final class MapImports {
    /** Separates the import root's id from the ids of the imported elements. */
    public static final String SEP = "/";

    private MapImports() {
    }

    /** What a refresh found. */
    public record Result(List<Topic> updated, List<Topic> missing) {
        public boolean isEmpty() {
            return updated.isEmpty() && missing.isEmpty();
        }
    }

    // =====================================================================================  queries

    public static boolean isImportRoot(Topic t) {
        return t != null && t.importFile != null;
    }

    /** Comes from an imported file (inside an import, not the import root itself): cannot be changed. */
    public static boolean isImported(String id) {
        return id != null && id.contains(SEP);
    }

    /** The import roots of the map that are not inside another import (those are refreshed with their parent). */
    public static List<Topic> importRoots(MindMap map) {
        List<Topic> out = new ArrayList<>();
        collect(map.root, out);
        for (Topic f : map.floating) collect(f, out);
        return out;
    }

    private static void collect(Topic t, List<Topic> out) {
        if (isImportRoot(t)) {
            out.add(t);
            return;
        }
        for (Topic c : t.children) collect(c, out);
    }

    /** Where the imported file is: its saved path, or – if that is gone – the same relative place next to the map. */
    public static Path locate(Topic root, Path mapFile) {
        if (root.importFile != null) {
            Path p = Path.of(root.importFile);
            if (Files.isRegularFile(p)) return p;
        }
        if (root.importRelative != null && mapFile != null && mapFile.toAbsolutePath().getParent() != null) {
            Path p = mapFile.toAbsolutePath().getParent().resolve(root.importRelative).normalize();
            if (Files.isRegularFile(p)) return p;
        }
        return null;
    }

    // =====================================================================================  refresh

    /**
     * Reads every imported file again and replaces the imported topics when the file has changed.
     *
     * @param mapFile the file of {@code map} (for relative paths and to stop a map importing itself); may be null
     */
    public static Result refreshAll(MindMap map, Path mapFile) {
        Set<Path> visiting = new HashSet<>();
        if (mapFile != null) visiting.add(norm(mapFile));
        return refreshAll(map, mapFile, visiting);
    }

    private static Result refreshAll(MindMap map, Path mapFile, Set<Path> visiting) {
        List<Topic> updated = new ArrayList<>(), missing = new ArrayList<>();
        for (Topic root : importRoots(map)) {
            Path file = locate(root, mapFile);
            if (file == null || visiting.contains(norm(file))) {
                root.importMissing = file == null;
                if (file == null) missing.add(root);
                continue;
            }
            try {
                if (load(map, root, file, mapFile, visiting)) updated.add(root);
            } catch (IOException ex) {
                root.importMissing = true;
                missing.add(root);
            }
        }
        return new Result(updated, missing);
    }

    /**
     * Fills {@code root} with the content of the map in {@code file} (replacing what it held before).
     *
     * @return true when the content differs from what was there before
     */
    public static boolean load(MindMap map, Topic root, Path file, Path mapFile) throws IOException {
        Set<Path> visiting = new HashSet<>();
        if (mapFile != null) visiting.add(norm(mapFile));
        if (visiting.contains(norm(file))) throw new IOException("A map cannot import itself.");
        return load(map, root, file, mapFile, visiting);
    }

    private static boolean load(MindMap map, Topic root, Path file, Path mapFile, Set<Path> visiting) throws IOException {
        Path real = norm(file);
        MindMap src = MapStorage.load(real);
        visiting.add(real);
        try {
            refreshAll(src, real, visiting); // imports inside the imported map, relative to its own folder
        } finally {
            visiting.remove(real);
        }
        String hash = ImageUtil.hash(MapStorage.toJson(src).getBytes(StandardCharsets.UTF_8));
        boolean changed = !hash.equals(root.importHash);
        apply(map, root, src);
        root.importHash = hash;
        root.importFile = real.toString();
        root.importRelative = relative(mapFile, real);
        root.importMissing = false;
        return changed;
    }

    /** Recomputes the relative paths of the imports, e.g. before the importing map is saved to {@code mapFile}. */
    public static void updateRelativePaths(MindMap map, Path mapFile) {
        for (Topic root : importRoots(map)) {
            if (root.importFile != null) root.importRelative = relative(mapFile, Path.of(root.importFile));
        }
    }

    private static String relative(Path mapFile, Path target) {
        if (mapFile == null || mapFile.toAbsolutePath().getParent() == null) return null;
        try {
            return mapFile.toAbsolutePath().getParent().relativize(norm(target)).toString().replace('\\', '/');
        } catch (IllegalArgumentException ex) { // another drive
            return null;
        }
    }

    private static Path norm(Path p) {
        return p.toAbsolutePath().normalize();
    }

    // =====================================================================================  copying the content

    private static void apply(MindMap map, Topic root, MindMap src) {
        String prefix = root.id + SEP;
        map.relationships.removeIf(r -> r.id.startsWith(prefix));
        map.boundaries.removeIf(b -> b.id.startsWith(prefix));
        map.summaries.removeIf(s -> s.id.startsWith(prefix));
        root.children.clear();

        Map<String, String> ids = new HashMap<>();
        ids.put(src.root.id, root.id);
        src.root.forEach(t -> {
            if (t != src.root) ids.put(t.id, prefix + t.id);
        });
        for (Summary s : src.summaries) if (s.topic != null) s.topic.forEach(t -> ids.put(t.id, prefix + t.id));
        for (Boundary b : src.boundaries) ids.put(b.id, prefix + b.id);

        // the imported central topic becomes the import root
        Topic sr = src.root;
        root.title = sr.title;
        root.notes = sr.notes;
        root.noteImages = new ArrayList<>(sr.noteImages);
        root.labels = new ArrayList<>(sr.labels);
        root.markers = new ArrayList<>(sr.markers);
        root.sticker = sr.sticker;
        root.illustration = sr.illustration;
        root.link = remapLink(sr.link, ids);

        for (Topic c : new ArrayList<>(sr.children)) {
            c.forEach(t -> {
                t.id = ids.get(t.id);
                t.link = remapLink(t.link, ids);
                t.x = null;
                t.y = null;
            });
            root.addChild(c);
        }
        for (Summary s : src.summaries) {
            if (s.topic == null || s.topicIds.isEmpty() || !ids.keySet().containsAll(s.topicIds)) continue;
            s.id = prefix + s.id;
            s.topicIds.replaceAll(ids::get);
            s.topic.forEach(t -> {
                t.id = ids.get(t.id);
                t.link = remapLink(t.link, ids);
            });
            map.summaries.add(s);
        }
        for (Boundary b : src.boundaries) {
            if (b.topicIds.isEmpty() || !ids.keySet().containsAll(b.topicIds) || b.topicIds.contains(src.root.id)) continue;
            b.id = ids.get(b.id);
            b.topicIds.replaceAll(ids::get);
            map.boundaries.add(b);
        }
        for (Relationship r : src.relationships) {
            if (!ids.containsKey(r.fromId) || !ids.containsKey(r.toId)) continue;
            r.id = prefix + r.id;
            r.fromId = ids.get(r.fromId);
            r.toId = ids.get(r.toId);
            map.relationships.add(r);
        }
        src.illustrations.forEach(map.illustrations::putIfAbsent);
        src.stickers.forEach(map.stickers::putIfAbsent);
    }

    private static String remapLink(String link, Map<String, String> ids) {
        if (link == null || !link.startsWith("topic:")) return link;
        String to = ids.get(link.substring(6));
        return to == null ? link : "topic:" + to;
    }

    /** A short name for messages: the file name of the import. */
    public static String fileName(Topic root) {
        if (root.importFile == null) return "";
        Path p = Path.of(root.importFile).getFileName();
        return p == null ? root.importFile : p.toString();
    }

    /** Number of topics the import brought (its root not counted). */
    public static int size(Topic root) {
        int[] n = {-1};
        root.forEach(t -> n[0]++);
        return n[0];
    }

    /** Is the file there (used before offering "Open the source map"). */
    public static boolean exists(Topic root) {
        return root.importFile != null && Files.isRegularFile(Path.of(root.importFile));
    }

}
