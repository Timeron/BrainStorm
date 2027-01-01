package com.timeron.brainstorm.model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A single node of the map: central topic, main topic, subtopic, floating topic or summary topic. */
public class Topic {
    public String id = Ids.next();
    public String title = "";
    public List<Topic> children = new ArrayList<>();

    /** Free-form notes (plain text). */
    public String notes;
    /** Pictures attached to the notes (ids in {@link MindMap#illustrations}). */
    public List<String> noteImages = new ArrayList<>();
    /** Short tags shown under the title. */
    public List<String> labels = new ArrayList<>();
    /** Web/file URL, or "topic:&lt;id&gt;" for a link to another topic. */
    public String link;
    /** Built-in sticker id (see ui.Stickers). Mutually exclusive with {@link #illustration}. */
    public String sticker;
    /** Imported illustration id (key in {@link MindMap#illustrations}). */
    public String illustration;
    /** Marker ids, at most one per marker category. */
    public List<String> markers = new ArrayList<>();
    /** Centre position, used only for floating topics. */
    public Double x, y;
    /**
     * A free-standing topic placed on the map background ("New topic here"): drawn like a main topic (the second
     * level) and the start of its own tree. Only matters for floating topics; null/false = an ordinary floating topic.
     */
    public Boolean standalone;

    public boolean isStandalone() {
        return Boolean.TRUE.equals(standalone);
    }

    /**
     * Set on the topic that imports another map ("import root"): the absolute path of the imported .bstorm file.
     * Its subtree is a read-only copy of that map, refreshed from the file whenever the map is opened.
     */
    public String importFile;
    /** The import's path relative to the folder of the importing map (found again when both are moved together). */
    public String importRelative;
    /** Fingerprint of the imported content last applied, to tell whether the file has changed. */
    public String importHash;
    /** True when the imported file could not be found at the last refresh (the last known content is shown). */
    public transient boolean importMissing;

    public transient Topic parent;

    public Topic() {
    }

    public Topic(String title) {
        this.title = title;
    }

    public Topic addChild(Topic child) {
        child.parent = this;
        children.add(child);
        return child;
    }

    public Topic addChild(int index, Topic child) {
        child.parent = this;
        children.add(Math.max(0, Math.min(index, children.size())), child);
        return child;
    }

    public boolean isAncestorOf(Topic other) {
        for (Topic p = other == null ? null : other.parent; p != null; p = p.parent) {
            if (p == this) return true;
        }
        return false;
    }

    public void forEach(Consumer<Topic> action) {
        action.accept(this);
        for (Topic c : children) c.forEach(action);
    }

    public boolean hasNotes() {
        return notes != null && !notes.isBlank();
    }

    /** Notes text or note pictures. */
    public boolean hasNoteContent() {
        return hasNotes() || (noteImages != null && !noteImages.isEmpty());
    }

    public boolean hasLink() {
        return link != null && !link.isBlank();
    }

    public int depth() {
        int d = 0;
        for (Topic p = parent; p != null; p = p.parent) d++;
        return d;
    }
}
