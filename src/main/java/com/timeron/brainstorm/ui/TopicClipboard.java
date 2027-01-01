package com.timeron.brainstorm.ui;

import com.timeron.brainstorm.io.MapStorage;
import com.timeron.brainstorm.model.Boundary;
import com.timeron.brainstorm.model.Ids;
import com.timeron.brainstorm.model.Illustration;
import com.timeron.brainstorm.model.MindMap;
import com.timeron.brainstorm.model.Relationship;
import com.timeron.brainstorm.model.Summary;
import com.timeron.brainstorm.model.Topic;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Copies topics with all their subtopics to the system clipboard and back, so branches can be moved
 * between maps – also between two BrainStorm windows (separate processes).
 * <p>
 * The clipboard gets two flavours: a BrainStorm one (a small map whose floating topics are the copied
 * branches, with their notes, pictures, stickers, relationships, boundaries and summaries) and plain text
 * (an indented outline) for other programs. Plain text from other programs is pasted as an outline, too.
 */
final class TopicClipboard {
    /** Registered by name with the system, so other BrainStorm processes see the same format. */
    static final DataFormat FORMAT = existingOr("application/x-brainstorm-topics");

    private TopicClipboard() {
    }

    private static DataFormat existingOr(String id) {
        DataFormat f = DataFormat.lookupMimeType(id);
        return f != null ? f : new DataFormat(id);
    }

    // =====================================================================================  copy

    /** Puts the branches of {@code topics} (topics inside another copied branch are skipped) on the clipboard. */
    static int copy(MindMap map, Collection<Topic> topics) {
        List<Topic> tops = topLevel(map, topics);
        if (tops.isEmpty()) return 0;
        MindMap copy = MapStorage.fromJson(MapStorage.toJson(map)); // deep copy to cut out of
        MindMap clip = new MindMap();
        clip.root = new Topic("clipboard");
        clip.floating = new ArrayList<>();
        clip.illustrations = new LinkedHashMap<>(copy.illustrations);
        clip.stickers = new LinkedHashMap<>(copy.stickers);
        Set<String> ids = new HashSet<>();
        for (Topic t : tops) {
            Topic c = copy.find(t.id);
            if (c == null) continue;
            c.parent = null;
            c.x = null;
            c.y = null;
            c.forEach(x -> { // a copy of an imported map is an ordinary, editable copy
                x.importFile = null;
                x.importRelative = null;
                x.importHash = null;
            });
            clip.floating.add(c);
            c.forEach(x -> ids.add(x.id));
        }
        for (Summary s : copy.summaries) {
            if (!s.topicIds.isEmpty() && ids.containsAll(s.topicIds)) {
                clip.summaries.add(s);
                s.topic.forEach(x -> ids.add(x.id));
            }
        }
        for (Boundary b : copy.boundaries) {
            if (!b.topicIds.isEmpty() && ids.containsAll(b.topicIds)) {
                clip.boundaries.add(b);
                ids.add(b.id);
            }
        }
        for (Relationship r : copy.relationships) {
            if (ids.contains(r.fromId) && ids.contains(r.toId)) clip.relationships.add(r);
        }
        clip.pruneIllustrations();
        ClipboardContent content = new ClipboardContent();
        content.put(FORMAT, MapStorage.toJson(clip));
        content.putString(outline(clip.floating));
        Clipboard.getSystemClipboard().setContent(content);
        return clip.floating.size();
    }

    /** The selected topics without those lying inside another selected branch, in the order of the map. */
    private static List<Topic> topLevel(MindMap map, Collection<Topic> topics) {
        Set<Topic> chosen = new HashSet<>(topics);
        List<Topic> ordered = new ArrayList<>();
        map.root.forEach(t -> {
            if (chosen.contains(t)) ordered.add(t);
        });
        for (Topic f : map.floating) f.forEach(t -> {
            if (chosen.contains(t)) ordered.add(t);
        });
        for (Summary s : map.summaries) s.topic.forEach(t -> {
            if (chosen.contains(t)) ordered.add(t);
        });
        ordered.removeIf(t -> ordered.stream().anyMatch(o -> o != t && o.isAncestorOf(t)));
        return ordered;
    }

    private static String outline(List<Topic> tops) {
        StringBuilder sb = new StringBuilder();
        for (Topic t : tops) outline(t, 0, sb);
        return sb.toString();
    }

    private static void outline(Topic t, int depth, StringBuilder sb) {
        sb.append("\t".repeat(depth)).append(t.title == null ? "" : t.title.replace('\n', ' ')).append(System.lineSeparator());
        for (Topic c : t.children) outline(c, depth + 1, sb);
    }

    // =====================================================================================  paste

    /** What can be pasted: the branches, with fresh ids, and everything that belongs to them. */
    record Clip(List<Topic> topics, List<Relationship> relationships, List<Boundary> boundaries, List<Summary> summaries,
                Map<String, Illustration> illustrations, Map<String, Illustration> stickers) {
    }

    static boolean hasContent() {
        Clipboard cb = Clipboard.getSystemClipboard();
        return cb.hasContent(FORMAT) || (cb.hasString() && cb.getString() != null && !cb.getString().isBlank());
    }

    /** Reads the clipboard: BrainStorm topics, or plain text as an outline; {@code null} if there is nothing usable. */
    static Clip read() {
        Clipboard cb = Clipboard.getSystemClipboard();
        if (cb.hasContent(FORMAT)) {
            Object data = cb.getContent(FORMAT);
            String json = data instanceof String s ? s : data instanceof java.nio.ByteBuffer bb ? utf8(bb) : null;
            if (json != null) {
                try {
                    MindMap clip = MapStorage.fromJson(json);
                    if (clip != null && clip.floating != null && !clip.floating.isEmpty()) return fresh(clip);
                } catch (RuntimeException ex) {
                    System.err.println("Unreadable topics on the clipboard: " + ex);
                }
            }
        }
        if (cb.hasString()) {
            List<Topic> tops = parseOutline(cb.getString());
            if (!tops.isEmpty()) return new Clip(tops, List.of(), List.of(), List.of(), Map.of(), Map.of());
        }
        return null;
    }

    private static String utf8(java.nio.ByteBuffer bb) {
        byte[] b = new byte[bb.remaining()];
        bb.get(b);
        return new String(b, java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Gives everything new ids (the same branch may be pasted many times into one map) and fixes the references. */
    private static Clip fresh(MindMap clip) {
        Map<String, String> ids = new HashMap<>();
        List<Topic> all = new ArrayList<>();
        for (Topic f : clip.floating) f.forEach(all::add);
        for (Summary s : clip.summaries) s.topic.forEach(all::add);
        for (Topic t : all) ids.put(t.id, Ids.next());
        for (Boundary b : clip.boundaries) ids.put(b.id, Ids.next());
        for (Topic t : all) {
            t.id = ids.get(t.id);
            if (t.link != null && t.link.startsWith("topic:")) {
                String target = ids.get(t.link.substring(6));
                if (target != null) t.link = "topic:" + target;
            }
        }
        for (Boundary b : clip.boundaries) {
            b.id = ids.get(b.id);
            b.topicIds.replaceAll(id -> ids.getOrDefault(id, id));
        }
        for (Summary s : clip.summaries) {
            s.id = Ids.next();
            s.topicIds.replaceAll(id -> ids.getOrDefault(id, id));
        }
        for (Relationship r : clip.relationships) {
            r.id = Ids.next();
            r.fromId = ids.getOrDefault(r.fromId, r.fromId);
            r.toId = ids.getOrDefault(r.toId, r.toId);
        }
        return new Clip(clip.floating, clip.relationships, clip.boundaries, clip.summaries, clip.illustrations, clip.stickers);
    }

    /**
     * Plain text as topics: every non-empty line is a topic; a line indented deeper than the one before it
     * is its subtopic (tabs or spaces; bullets like "-", "*", "•" or "1." are dropped).
     */
    static List<Topic> parseOutline(String text) {
        List<Topic> tops = new ArrayList<>();
        if (text == null || text.isBlank()) return tops;
        Deque<Topic> stack = new ArrayDeque<>();
        Deque<Integer> indents = new ArrayDeque<>();
        int count = 0;
        for (String raw : text.split("\\R")) {
            if (raw.isBlank()) continue;
            int indent = 0;
            int i = 0;
            while (i < raw.length() && (raw.charAt(i) == ' ' || raw.charAt(i) == '\t')) {
                indent += raw.charAt(i) == '\t' ? 4 : 1;
                i++;
            }
            String title = raw.substring(i).strip().replaceFirst("^([-*•·–]|\\d+[.)])\\s+", "");
            if (title.length() > 500) title = title.substring(0, 500) + "…";
            Topic t = new Topic(title);
            while (!indents.isEmpty() && indents.peek() >= indent) {
                indents.pop();
                stack.pop();
            }
            if (stack.isEmpty()) tops.add(t);
            else stack.peek().addChild(t);
            stack.push(t);
            indents.push(indent);
            if (++count >= 2000) break; // a whole book on the clipboard is not an outline
        }
        return tops;
    }
}
