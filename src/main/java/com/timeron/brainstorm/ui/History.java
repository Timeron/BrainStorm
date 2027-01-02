package com.timeron.brainstorm.ui;

import com.timeron.brainstorm.io.MapStorage;
import com.timeron.brainstorm.model.Illustration;
import com.timeron.brainstorm.model.MindMap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Undo/redo stack of map snapshots.
 * <p>
 * A snapshot is the map as JSON <b>without the picture bytes</b>: illustrations, note pictures and the user's
 * stickers are kept once in a shared pool, keyed by their id. Ids are content hashes, so one id always means the
 * same picture and a snapshot only needs the id. Without this every step kept a full copy of every picture
 * (200 steps × a map with pictures could take hundreds of MB).
 */
final class History {
    private static final int LIMIT = 200;
    /** Upper bound of the snapshots' text (chars), so that huge maps keep fewer steps. */
    private static final long MAX_CHARS = 25_000_000L; // ≈ 50 MB

    private record Step(String json, Set<String> images) {
    }

    private final Deque<Step> undo = new ArrayDeque<>();
    private final Deque<Step> redo = new ArrayDeque<>();
    /** Picture bytes (Base64 PNG) by illustration / sticker id, shared by all snapshots. */
    private final Map<String, String> pool = new HashMap<>();
    /**
     * Picture ids of snapshots made by {@link #snapshot} but not stored yet (e.g. the state before a drag). Weak keys:
     * an entry goes away when nobody holds the snapshot any more.
     */
    private final Map<String, Set<String>> imagesOf = new java.util.WeakHashMap<>();
    private long chars;

    // ------------------------------------------------------------------ snapshots

    /** The map as a snapshot; its pictures go to the pool. */
    String snapshot(MindMap map) {
        Set<String> ids = new HashSet<>();
        Map<String, Illustration> ill = map.illustrations, st = map.stickers;
        try {
            map.illustrations = strip(ill, ids);
            map.stickers = strip(st, ids);
            String json = MapStorage.toJson(map);
            imagesOf.put(json, ids);
            return json;
        } finally {
            map.illustrations = ill;
            map.stickers = st;
        }
    }

    /** The map of a snapshot, with its pictures back from the pool. */
    MindMap restore(String json) {
        MindMap m = MapStorage.fromJson(json);
        fill(m.illustrations);
        fill(m.stickers);
        return m;
    }

    private Map<String, Illustration> strip(Map<String, Illustration> src, Set<String> ids) {
        if (src == null) return null;
        Map<String, Illustration> out = new LinkedHashMap<>();
        for (Map.Entry<String, Illustration> e : src.entrySet()) {
            Illustration i = e.getValue();
            if (i == null) continue;
            if (i.png != null) pool.putIfAbsent(e.getKey(), i.png);
            ids.add(e.getKey());
            out.put(e.getKey(), new Illustration(i.name, null));
        }
        return out;
    }

    private void fill(Map<String, Illustration> m) {
        if (m == null) return;
        for (Map.Entry<String, Illustration> e : m.entrySet()) {
            Illustration i = e.getValue();
            if (i != null && i.png == null) i.png = pool.get(e.getKey());
        }
    }

    // ------------------------------------------------------------------ stack

    void push(String snapshot) {
        Step top = undo.peek();
        if (top != null && snapshot.equals(top.json())) return;
        undo.push(step(snapshot));
        chars += snapshot.length();
        clearRedo();
        trim();
    }

    /** @param current snapshot of the map now (goes to redo); returns the snapshot to go back to, or null */
    String undo(String current) {
        if (undo.isEmpty()) return null;
        redo.push(step(current));
        chars += current.length();
        Step s = undo.pop();
        chars -= s.json().length();
        return s.json();
    }

    String redo(String current) {
        if (redo.isEmpty()) return null;
        undo.push(step(current));
        chars += current.length();
        Step s = redo.pop();
        chars -= s.json().length();
        return s.json();
    }

    boolean canUndo() {
        return !undo.isEmpty();
    }

    boolean canRedo() {
        return !redo.isEmpty();
    }

    void clear() {
        undo.clear();
        redo.clear();
        pool.clear();
        imagesOf.clear();
        chars = 0;
    }

    private Step step(String json) {
        Set<String> ids = imagesOf.remove(json); // stored now: the step keeps its picture ids itself
        return new Step(json, ids == null ? Set.of() : ids);
    }

    private void clearRedo() {
        for (Step s : redo) chars -= s.json().length();
        redo.clear();
    }

    /** Drops the oldest steps over the limits and the pictures nothing refers to any more. */
    private void trim() {
        boolean dropped = false;
        while (undo.size() > 1 && (undo.size() > LIMIT || chars > MAX_CHARS)) {
            chars -= undo.removeLast().json().length();
            dropped = true;
        }
        if (dropped) prunePool();
    }

    private void prunePool() {
        Set<String> used = new HashSet<>();
        for (Step s : undo) used.addAll(s.images());
        for (Step s : redo) used.addAll(s.images());
        for (Set<String> ids : imagesOf.values()) used.addAll(ids); // snapshots taken but not stored yet
        pool.keySet().retainAll(used);
    }

    // ------------------------------------------------------------------ diagnostics

    /** Chars of text held (snapshots + pictures), for tests. */
    long heldChars() {
        long n = chars;
        for (String png : pool.values()) n += png.length();
        return n;
    }

    int steps() {
        return undo.size() + redo.size();
    }
}
