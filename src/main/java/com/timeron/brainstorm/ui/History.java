package com.timeron.brainstorm.ui;

import java.util.ArrayDeque;
import java.util.Deque;

/** Undo/redo stack of serialized map snapshots. */
final class History {
    private static final int LIMIT = 200;
    private final Deque<String> undo = new ArrayDeque<>();
    private final Deque<String> redo = new ArrayDeque<>();

    void push(String snapshot) {
        if (snapshot.equals(undo.peek())) return;
        undo.push(snapshot);
        while (undo.size() > LIMIT) undo.removeLast();
        redo.clear();
    }

    String undo(String current) {
        if (undo.isEmpty()) return null;
        redo.push(current);
        return undo.pop();
    }

    String redo(String current) {
        if (redo.isEmpty()) return null;
        undo.push(current);
        return redo.pop();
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
    }
}
