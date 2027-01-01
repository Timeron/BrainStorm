package com.timeron.brainstorm.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The whole document: central topic tree, floating topics and the decorations between them. */
public class MindMap {
    public int formatVersion = 1;
    public String theme = "space";
    /** Custom background; null = the theme's background. */
    public MapBackground background;
    /** Topic colours by level; null = by branch (the theme's colours). */
    public LevelColors levelColors;
    /** How stickers are drawn: null = as the theme says (sketched in "Pencil"), "color" or "sketch". */
    public String stickerStyle;

    /** Number of levels of the map: the deepest topic's level (central topic = 1, floating topic = 1). */
    public int levelCount() {
        int max = depth(root);
        for (Topic f : floating) max = Math.max(max, depth(f) + (f.isStandalone() ? 1 : 0)); // a standalone topic starts at level 2
        return max;
    }

    private static int depth(Topic t) {
        int d = 0;
        for (Topic c : t.children) d = Math.max(d, depth(c));
        return d + 1;
    }
    public Topic root = new Topic("Central Topic");
    public List<Topic> floating = new ArrayList<>();
    public List<Relationship> relationships = new ArrayList<>();
    public List<Boundary> boundaries = new ArrayList<>();
    public List<Summary> summaries = new ArrayList<>();
    /** Illustrations used by topics, keyed by content hash. */
    public Map<String, Illustration> illustrations = new LinkedHashMap<>();
    /** The user's own stickers used in this map ("u-…" ids), embedded so the map opens anywhere. */
    public Map<String, Illustration> stickers = new LinkedHashMap<>();

    public static MindMap createDefault() {
        MindMap m = new MindMap();
        m.root.title = com.timeron.brainstorm.I18n.tr("Central Topic"); // a new map speaks the user's language
        for (int i = 1; i <= 4; i++) m.root.addChild(new Topic(com.timeron.brainstorm.I18n.trf("Main Topic %d", i)));
        return m;
    }

    // ------------------------------------------------------------------ lookup

    /** All topics by id: tree, floating trees and summary topics. */
    public Map<String, Topic> index() {
        Map<String, Topic> idx = new HashMap<>();
        root.forEach(t -> idx.put(t.id, t));
        for (Topic f : floating) f.forEach(t -> idx.put(t.id, t));
        for (Summary s : summaries) if (s.topic != null) idx.put(s.topic.id, s.topic);
        return idx;
    }

    public Topic find(String id) {
        return id == null ? null : index().get(id);
    }

    public Summary summaryOf(Topic t) {
        for (Summary s : summaries) if (s.topic == t || (s.topic != null && t != null && s.topic.id.equals(t.id))) return s;
        return null;
    }

    public boolean isSummaryTopic(Topic t) {
        return summaryOf(t) != null;
    }

    public boolean isFloating(Topic t) {
        return t != null && t.parent == null && floating.contains(t);
    }

    // ------------------------------------------------------------------ edits

    /** Removes a topic with its subtree; the central topic cannot be removed. */
    public void delete(Topic t) {
        if (t == null || t == root) return;
        Summary owner = summaryOf(t);
        if (owner != null) {
            summaries.remove(owner);
            return;
        }
        Set<String> gone = new HashSet<>();
        t.forEach(x -> gone.add(x.id));
        detach(t);
        relationships.removeIf(r -> gone.contains(r.fromId) || gone.contains(r.toId));
        for (Boundary b : boundaries) b.topicIds.removeIf(gone::contains);
        for (Summary s : summaries) s.topicIds.removeIf(gone::contains);
        cleanup();
    }

    /** Takes a topic out of its parent (or out of the floating list). */
    public void detach(Topic t) {
        if (t.parent != null) {
            t.parent.children.remove(t);
            t.parent = null;
        } else {
            floating.remove(t);
        }
    }

    /** Drops references that no longer make sense after edits (dangling ids, ranges spanning parents...). */
    public void cleanup() {
        Map<String, Topic> idx = index();
        Set<String> summaryTopicIds = new HashSet<>();
        for (Summary s : summaries) if (s.topic != null) summaryTopicIds.add(s.topic.id);

        for (Boundary b : boundaries) b.topicIds = normalizeRange(b.topicIds, idx, summaryTopicIds, true);
        boundaries.removeIf(b -> b.topicIds.isEmpty());
        // relationship ends are topics or boundaries
        Set<String> ends = new HashSet<>(idx.keySet());
        for (Boundary b : boundaries) ends.add(b.id);
        relationships.removeIf(r -> !ends.contains(r.fromId) || !ends.contains(r.toId) || r.fromId.equals(r.toId));
        for (Summary s : summaries) s.topicIds = normalizeRange(s.topicIds, idx, summaryTopicIds, false);
        summaries.removeIf(s -> s.topic == null || s.topicIds.isEmpty());
    }

    /**
     * Turns a set of ids into a contiguous range of siblings (ids sharing the parent of the first one).
     * A single floating topic is allowed only when {@code allowFloating} is set.
     */
    public List<String> normalizeRange(Collection<String> ids, Map<String, Topic> idx, Set<String> summaryTopicIds, boolean allowFloating) {
        List<Topic> topics = new ArrayList<>();
        for (String id : ids) {
            Topic t = idx.get(id);
            if (t != null && t != root && !summaryTopicIds.contains(id)) topics.add(t);
        }
        if (topics.isEmpty()) return new ArrayList<>();
        Topic parent = topics.get(0).parent;
        if (parent == null) {
            return allowFloating && floating.contains(topics.get(0)) ? new ArrayList<>(List.of(topics.get(0).id)) : new ArrayList<>();
        }
        int min = Integer.MAX_VALUE, max = -1;
        for (Topic t : topics) {
            if (t.parent != parent) continue;
            int i = parent.children.indexOf(t);
            min = Math.min(min, i);
            max = Math.max(max, i);
        }
        List<String> out = new ArrayList<>();
        if (max < 0) return out;
        for (int i = min; i <= max; i++) out.add(parent.children.get(i).id);
        return out;
    }

    /** Removes embedded illustrations that no topic uses any more. */
    public void pruneIllustrations() {
        Set<String> used = new HashSet<>();
        for (Topic t : index().values()) {
            if (t.illustration != null) used.add(t.illustration);
            if (t.noteImages != null) used.addAll(t.noteImages);
        }
        for (Boundary b : boundaries) if (b.illustration != null) used.add(b.illustration);
        illustrations.keySet().retainAll(used);
        Set<String> usedStickers = new HashSet<>();
        for (Topic t : index().values()) if (t.sticker != null) usedStickers.add(t.sticker);
        for (Boundary b : boundaries) if (b.sticker != null) usedStickers.add(b.sticker);
        stickers.keySet().retainAll(usedStickers);
    }

    /** Fixes nulls coming from hand-edited or older files and restores parent links. */
    public void repair() {
        if (root == null) root = new Topic("Central Topic");
        if (floating == null) floating = new ArrayList<>();
        if (relationships == null) relationships = new ArrayList<>();
        if (boundaries == null) boundaries = new ArrayList<>();
        if (summaries == null) summaries = new ArrayList<>();
        if (background != null) background.repair();
        if (levelColors != null) levelColors.repair();
        for (Relationship r : relationships) if (r != null) r.repairColor();
        if (illustrations == null) illustrations = new LinkedHashMap<>();
        if (stickers == null) stickers = new LinkedHashMap<>();
        repairTree(root, null);
        for (Topic f : floating) repairTree(f, null);
        for (Summary s : summaries) {
            if (s.topicIds == null) s.topicIds = new ArrayList<>();
            if (s.topic != null) {
                repairTree(s.topic, null);
                s.topic.children.clear();
            }
        }
        for (Boundary b : boundaries) {
            if (b.topicIds == null) b.topicIds = new ArrayList<>();
            if (b.title == null) b.title = "";
            if (b.markers == null) b.markers = new ArrayList<>();
        }
        for (Relationship r : relationships) if (r.title == null) r.title = "";
        cleanup();
    }

    private static void repairTree(Topic t, Topic parent) {
        t.parent = parent;
        if (t.id == null) t.id = Ids.next();
        if (t.title == null) t.title = "";
        if (t.children == null) t.children = new ArrayList<>();
        if (t.labels == null) t.labels = new ArrayList<>();
        if (t.noteImages == null) t.noteImages = new ArrayList<>();
        if (t.markers == null) t.markers = new ArrayList<>();
        for (Topic c : t.children) repairTree(c, t);
    }
}
