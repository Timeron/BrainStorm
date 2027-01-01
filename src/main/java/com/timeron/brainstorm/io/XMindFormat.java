package com.timeron.brainstorm.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.timeron.brainstorm.model.Boundary;
import com.timeron.brainstorm.model.Illustration;
import com.timeron.brainstorm.model.MindMap;
import com.timeron.brainstorm.model.Relationship;
import com.timeron.brainstorm.model.Summary;
import com.timeron.brainstorm.model.Topic;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.imageio.ImageIO;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Import/export of XMind files (.xmind = zip archive).
 * <ul>
 *   <li>Export writes the current format (content.json) read by XMind 2020 and newer.</li>
 *   <li>Import reads both the current format (content.json) and legacy XMind 8 (content.xml).</li>
 * </ul>
 * Only the first sheet of a multi-sheet workbook is imported.
 */
public final class XMindFormat {
    /** Longest side of pictures kept in notes (same as the notes window). */
    public static final int NOTE_IMAGE_MAX = 1200;

    public static final String EXTENSION = "xmind";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final long MAX_ENTRY = 64L * 1024 * 1024;

    private XMindFormat() {
    }

    // =====================================================================================  markers

    /** BrainStorm marker id → XMind marker id. */
    private static String toXMindMarker(String id) {
        return switch (id) {
            case "progress-0" -> "task-start";
            case "progress-25" -> "task-quarter";
            case "progress-50" -> "task-half";
            case "progress-75" -> "task-3quar";
            case "progress-100" -> "task-done";
            case "symbol-check" -> "symbol-right";
            case "symbol-cross" -> "symbol-wrong";
            case "symbol-exclaim" -> "symbol-exclam";
            default -> id; // priority-N, flag-color, star-color, symbol-question, symbol-info, symbol-heart
        };
    }

    /** XMind marker id → BrainStorm marker id, or null when there is no counterpart. */
    static String fromXMindMarker(String id) {
        if (id == null) return null;
        if (id.startsWith("priority-")) {
            try {
                int n = Integer.parseInt(id.substring(9));
                return "priority-" + Math.max(1, Math.min(6, n));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (id.startsWith("task-")) {
            return switch (id.substring(5)) {
                case "start" -> "progress-0";
                case "oct", "quarter" -> "progress-25";
                case "3oct", "half", "5oct" -> "progress-50";
                case "3quar", "7oct" -> "progress-75";
                case "done" -> "progress-100";
                default -> null;
            };
        }
        if (id.startsWith("flag-") || id.startsWith("star-")) {
            String prefix = id.substring(0, 5);
            String color = id.substring(5);
            return switch (color) {
                case "red", "orange", "yellow", "green", "blue", "purple" -> prefix + color;
                case "dark-blue" -> prefix + "blue";
                case "black", "gray", "grey", "dark-gray" -> prefix + "purple";
                default -> null;
            };
        }
        return switch (id) {
            case "symbol-right" -> "symbol-check";
            case "symbol-wrong" -> "symbol-cross";
            case "symbol-question" -> "symbol-question";
            case "symbol-exclam" -> "symbol-exclaim";
            case "symbol-info" -> "symbol-info";
            case "symbol-heart" -> "symbol-heart";
            default -> null;
        };
    }

    // =====================================================================================  export

    /**
     * Writes the map as an XMind workbook.
     *
     * @param stickerPng renders a BrainStorm sticker id to PNG bytes (stickers become pictures in XMind)
     * @param thumbnail  optional preview image shown by XMind's file browser
     */
    private static final String OPACITY_PROP = "brainstorm-line-opacity";
    private static final String BACKGROUND_PROP = "brainstorm-background";
    private static final String LEVEL_COLORS_PROP = "brainstorm-level-colors";

    private static String mixHex(String a, String b) {
        try {
            int x = Integer.parseInt(a.substring(1, 7), 16), y = Integer.parseInt(b.substring(1, 7), 16);
            int r = (((x >> 16) & 255) + ((y >> 16) & 255)) / 2, g = (((x >> 8) & 255) + ((y >> 8) & 255)) / 2,
                    bl = ((x & 255) + (y & 255)) / 2;
            return String.format("#%02x%02x%02x", r, g, bl);
        } catch (RuntimeException e) {
            return a;
        }
    }

    /** Sheet background: BrainStorm's own (exact) or XMind's sheet fill colour. */
    private static void readSheetBackground(MindMap map, JsonObject sheet) {
        if (!sheet.has("style") || !sheet.get("style").isJsonObject()) return;
        JsonObject st = sheet.getAsJsonObject("style");
        JsonObject p = st.has("properties") && st.get("properties").isJsonObject() ? st.getAsJsonObject("properties") : null;
        if (p == null) return;
        String levels = str(p, LEVEL_COLORS_PROP);
        if (levels != null) {
            try {
                com.timeron.brainstorm.model.LevelColors lc =
                        new com.google.gson.Gson().fromJson(levels, com.timeron.brainstorm.model.LevelColors.class);
                if (lc != null) {
                    lc.repair();
                    map.levelColors = lc;
                }
            } catch (RuntimeException ignored) {
                // keep the colours by branch
            }
        }
        String own = str(p, BACKGROUND_PROP);
        if (own != null) {
            try {
                com.timeron.brainstorm.model.MapBackground b =
                        new com.google.gson.Gson().fromJson(own, com.timeron.brainstorm.model.MapBackground.class);
                if (b != null) {
                    b.repair();
                    map.background = b;
                    return;
                }
            } catch (RuntimeException ignored) {
                // fall back to the fill colour
            }
        }
        String fill = str(p, "svg:fill");
        if (fill != null && fill.matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) {
            com.timeron.brainstorm.model.MapBackground b = new com.timeron.brainstorm.model.MapBackground();
            b.color1 = fill.substring(0, 7).toLowerCase();
            map.background = b;
        }
    }

    /** XMind style of a relationship (only the properties that differ from the default), or null. */
    private static JsonObject relationshipStyle(Relationship r) {
        JsonObject p = new JsonObject();
        if (r.color != null) p.addProperty("line-color", r.color.toUpperCase());
        if (r.pattern != null) {
            p.addProperty("line-pattern", switch (r.patternOrDefault()) {
                case Relationship.SOLID -> "solid";
                case Relationship.DOTTED -> "dot";
                case Relationship.DASH_DOT -> "dash-dot";
                default -> "dash";
            });
        }
        if (r.width != null) p.addProperty("line-width", fmt(r.widthOrDefault()) + "pt");
        if (r.arrows != null) {
            p.addProperty("arrow-begin-class", r.arrowAtStart() ? "org.xmind.arrowShape.triangle" : "org.xmind.arrowShape.none");
            p.addProperty("arrow-end-class", r.arrowAtEnd() ? "org.xmind.arrowShape.triangle" : "org.xmind.arrowShape.none");
        }
        if (r.opacity != null) p.addProperty(OPACITY_PROP, fmt(r.opacityOrDefault()));
        if (p.size() == 0) return null;
        JsonObject style = new JsonObject();
        style.addProperty("id", "style-" + r.id);
        style.add("properties", p);
        return style;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : Double.toString(Math.round(v * 100) / 100.0);
    }

    private static void readRelationshipStyle(Relationship rel, JsonObject style) {
        JsonObject p = style.has("properties") && style.get("properties").isJsonObject() ? style.getAsJsonObject("properties") : null;
        if (p == null) return;
        String color = str(p, "line-color");
        if (color != null && color.matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) rel.color = color.substring(0, 7).toLowerCase();
        String pattern = str(p, "line-pattern");
        if (pattern != null) {
            rel.pattern = switch (pattern) {
                case "solid" -> Relationship.SOLID;
                case "dot", "round-dot", "square-dot" -> Relationship.DOTTED;
                case "dash-dot", "dash-dot-dot" -> Relationship.DASH_DOT;
                default -> null;
            };
        }
        String width = str(p, "line-width");
        if (width != null) {
            double w = parseDouble(width.replaceAll("[^0-9.]", ""), -1);
            if (w > 0) rel.width = Math.abs(w - Relationship.DEFAULT_WIDTH) < 0.01 ? null : w;
        }
        String begin = str(p, "arrow-begin-class"), end = str(p, "arrow-end-class");
        if (begin != null || end != null) {
            boolean b = begin != null && !begin.endsWith(".none");
            boolean e = end == null || !end.endsWith(".none");
            rel.arrows = b && e ? Relationship.ARROW_BOTH : b ? Relationship.ARROW_START
                    : e ? null : Relationship.ARROW_NONE;
        }
        String opacity = str(p, OPACITY_PROP);
        if (opacity != null) {
            double o = parseDouble(opacity, 1);
            rel.opacity = o >= 0.995 ? null : Math.max(0.1, o);
        }
    }

    public static void export(MindMap map, Path file, Function<String, byte[]> stickerPng, BufferedImage thumbnail) throws IOException {
        map.cleanup();
        Exporter ex = new Exporter(map, stickerPng);
        JsonObject sheet = new JsonObject();
        sheet.addProperty("id", "sheet-" + map.root.id);
        sheet.addProperty("class", "sheet");
        sheet.addProperty("title", map.root.title.isBlank() ? "Sheet 1" : map.root.title);
        sheet.add("rootTopic", ex.topic(map.root, true));
        JsonArray rels = new JsonArray();
        for (Relationship r : map.relationships) {
            JsonObject o = new JsonObject();
            o.addProperty("id", r.id);
            o.addProperty("class", "relationship");
            o.addProperty("end1Id", r.fromId);
            o.addProperty("end2Id", r.toId);
            if (r.title != null && !r.title.isBlank()) o.addProperty("title", r.title);
            if (r.hasControls()) { // control vectors relative to the topic centres
                JsonObject cp = new JsonObject();
                cp.add("0", point(r.c1x, r.c1y));
                cp.add("1", point(r.c2x, r.c2y));
                o.add("controlPoints", cp);
            }
            JsonObject style = relationshipStyle(r);
            if (style != null) o.add("style", style);
            rels.add(o);
        }
        if (!rels.isEmpty()) sheet.add("relationships", rels);
        JsonObject theme = "blue".equals(map.theme) ? blueTheme() : "pencil".equals(map.theme) ? pencilTheme() : spaceTheme();
        JsonObject sp = new JsonObject();
        if (map.background != null) { // XMind shows one colour; BrainStorm keeps the whole background
            String fill = map.background.isGradient() ? mixHex(map.background.color1, map.background.color2) : map.background.color1;
            theme.getAsJsonObject("map").getAsJsonObject("properties").addProperty("svg:fill", fill.toUpperCase());
            sp.addProperty("svg:fill", fill.toUpperCase());
            sp.addProperty(BACKGROUND_PROP, new com.google.gson.Gson().toJson(map.background));
        }
        if (map.levelColors != null) sp.addProperty(LEVEL_COLORS_PROP, new com.google.gson.Gson().toJson(map.levelColors));
        if (sp.size() > 0) {
            JsonObject style = new JsonObject();
            style.addProperty("id", "style-sheet-" + map.root.id);
            style.add("properties", sp);
            sheet.add("style", style);
        }
        sheet.add("theme", theme);
        JsonArray content = new JsonArray();
        content.add(sheet);

        JsonObject metadata = new JsonObject();
        metadata.addProperty("dataStructureVersion", "2");
        metadata.addProperty("layoutEngineVersion", "3");
        JsonObject creator = new JsonObject();
        creator.addProperty("name", "BrainStorm");
        creator.addProperty("version", "1.0");
        metadata.add("creator", creator);

        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("content.json", GSON.toJson(content).getBytes(StandardCharsets.UTF_8));
        entries.put("metadata.json", GSON.toJson(metadata).getBytes(StandardCharsets.UTF_8));
        if (thumbnail != null) {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(thumbnail, "png", png);
            entries.put("Thumbnails/thumbnail.png", png.toByteArray());
        }
        entries.putAll(ex.resources);

        JsonObject fileEntries = new JsonObject();
        for (String name : entries.keySet()) fileEntries.add(name, new JsonObject());
        fileEntries.add("manifest.json", new JsonObject());
        JsonObject manifest = new JsonObject();
        manifest.add("file-entries", fileEntries);
        entries.put("manifest.json", GSON.toJson(manifest).getBytes(StandardCharsets.UTF_8));

        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream os = Files.newOutputStream(tmp); ZipOutputStream zip = new ZipOutputStream(os)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static final class Exporter {
        final MindMap map;
        final Function<String, byte[]> stickerPng;
        final Map<String, byte[]> resources = new LinkedHashMap<>();
        final Map<String, List<Boundary>> boundariesByParent = new HashMap<>();
        final Map<String, List<Summary>> summariesByParent = new HashMap<>();
        final Map<String, List<Boundary>> floatingBoundaries = new HashMap<>();

        private final int levelCount;

        Exporter(MindMap map, Function<String, byte[]> stickerPng) {
            this.map = map;
            this.levelCount = map.levelCount();
            this.stickerPng = stickerPng;
            Map<String, Topic> idx = map.index();
            for (Boundary b : map.boundaries) {
                Topic first = idx.get(b.topicIds.get(0));
                if (first == null) continue;
                if (first.parent == null) floatingBoundaries.computeIfAbsent(first.id, k -> new ArrayList<>()).add(b);
                else boundariesByParent.computeIfAbsent(first.parent.id, k -> new ArrayList<>()).add(b);
            }
            for (Summary s : map.summaries) {
                Topic first = idx.get(s.topicIds.get(0));
                if (first != null && first.parent != null) summariesByParent.computeIfAbsent(first.parent.id, k -> new ArrayList<>()).add(s);
            }
        }

        JsonObject topic(Topic t, boolean root) throws IOException {
            JsonObject o = new JsonObject();
            o.addProperty("id", t.id);
            o.addProperty("class", "topic");
            o.addProperty("title", t.title == null ? "" : t.title);
            if (root) o.addProperty("structureClass", "org.xmind.ui.map.unbalanced");
            if (map.levelColors != null) { // colours by level: XMind gets each topic's colour
                int level = 0;
                for (Topic p = t.parent; p != null; p = p.parent) level++;
                String c = map.levelColors.colorOf(level, levelCount).toUpperCase();
                JsonObject st = new JsonObject();
                st.addProperty("id", "style-" + t.id);
                st.add("properties", props("svg:fill", c, "border-line-color", c, "line-color", c).getAsJsonObject("properties"));
                o.add("style", st);
            }

            if (t.hasNoteContent()) {
                String text = t.notes == null ? "" : t.notes;
                JsonObject notes = new JsonObject();
                JsonObject plain = new JsonObject();
                plain.addProperty("content", text);
                notes.add("plain", plain);
                JsonObject html = new JsonObject();
                StringBuilder sb = new StringBuilder();
                if (!text.isEmpty()) for (String line : text.split("\\R", -1)) sb.append("<div>").append(escapeHtml(line)).append("</div>");
                for (String imgId : t.noteImages) { // note pictures as resources referenced from the HTML notes
                    Illustration ill = map.illustrations.get(imgId);
                    if (ill == null || ill.png == null) continue;
                    String path = "resources/note-" + imgId + ".png";
                    resources.putIfAbsent(path, Base64.getDecoder().decode(ill.png));
                    sb.append("<div><img src=\"xap:").append(path).append("\"/></div>");
                }
                html.addProperty("content", sb.toString());
                notes.add("realHTML", html);
                o.add("notes", notes);
            }
            if (!t.labels.isEmpty()) {
                JsonArray labels = new JsonArray();
                t.labels.forEach(labels::add);
                o.add("labels", labels);
            }
            if (t.hasLink()) {
                String link = t.link.startsWith("topic:") ? "xmind:#" + t.link.substring(6) : t.link;
                o.addProperty("href", link);
            }
            if (!t.markers.isEmpty()) {
                JsonArray markers = new JsonArray();
                for (String m : t.markers) {
                    JsonObject mo = new JsonObject();
                    mo.addProperty("markerId", toXMindMarker(m));
                    markers.add(mo);
                }
                o.add("markers", markers);
            }
            JsonObject image = image(t);
            if (image != null) o.add("image", image);

            JsonObject children = new JsonObject();
            if (!t.children.isEmpty()) {
                JsonArray attached = new JsonArray();
                for (Topic c : t.children) attached.add(topic(c, false));
                children.add("attached", attached);
            }
            if (root && !map.floating.isEmpty()) {
                JsonArray detached = new JsonArray();
                for (Topic f : map.floating) {
                    JsonObject fo = topic(f, false);
                    JsonObject pos = new JsonObject();
                    pos.addProperty("x", f.x == null ? 0 : f.x);
                    pos.addProperty("y", f.y == null ? 0 : f.y);
                    fo.add("position", pos);
                    detached.add(fo);
                }
                children.add("detached", detached);
            }
            List<Summary> sums = summariesByParent.getOrDefault(t.id, List.of());
            if (!sums.isEmpty()) {
                JsonArray summaryTopics = new JsonArray();
                JsonArray summaries = new JsonArray();
                for (Summary s : sums) {
                    summaryTopics.add(topic(s.topic, false));
                    JsonObject so = new JsonObject();
                    so.addProperty("id", s.id);
                    so.addProperty("range", range(t, s.topicIds));
                    so.addProperty("topicId", s.topic.id);
                    summaries.add(so);
                }
                children.add("summary", summaryTopics);
                o.add("summaries", summaries);
            }
            if (children.size() > 0) o.add("children", children);

            JsonArray boundaries = new JsonArray();
            for (Boundary b : boundariesByParent.getOrDefault(t.id, List.of())) boundaries.add(boundary(b, range(t, b.topicIds)));
            for (Boundary b : floatingBoundaries.getOrDefault(t.id, List.of())) boundaries.add(boundary(b, "master"));
            if (!boundaries.isEmpty()) o.add("boundaries", boundaries);
            return o;
        }

        private JsonObject image(Topic t) throws IOException {
            byte[] png = null;
            String name = null;
            if (t.sticker != null && stickerPng != null) {
                png = stickerPng.apply(t.sticker);
                name = "sticker-" + t.sticker + ".png";
            } else if (t.illustration != null) {
                Illustration ill = map.illustrations.get(t.illustration);
                if (ill != null && ill.png != null) {
                    png = Base64.getDecoder().decode(ill.png);
                    name = t.illustration + ".png";
                }
            }
            if (png == null) return null;
            String path = "resources/" + name;
            resources.putIfAbsent(path, png);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            JsonObject o = new JsonObject();
            o.addProperty("src", "xap:" + path);
            if (img != null) {
                double k = t.sticker != null ? 52.0 / Math.max(img.getWidth(), img.getHeight()) : 1.0;
                o.addProperty("width", Math.round(img.getWidth() * k));
                o.addProperty("height", Math.round(img.getHeight() * k));
            }
            return o;
        }

        private static JsonObject boundary(Boundary b, String range) {
            JsonObject o = new JsonObject();
            o.addProperty("id", b.id);
            o.addProperty("range", range);
            if (b.title != null && !b.title.isBlank()) o.addProperty("title", b.title);
            return o;
        }

        private static String range(Topic parent, List<String> ids) {
            int min = Integer.MAX_VALUE, max = -1;
            for (int i = 0; i < parent.children.size(); i++) {
                if (ids.contains(parent.children.get(i).id)) {
                    min = Math.min(min, i);
                    max = Math.max(max, i);
                }
            }
            return max < 0 ? "master" : "(" + min + "," + max + ")";
        }
    }

    /** A dark "Space" look for XMind: night-sky background and nebula branch colours. */
    private static JsonObject spaceTheme() {
        JsonObject theme = new JsonObject();
        theme.addProperty("id", "brainstorm-space");
        theme.addProperty("title", "Space");
        theme.add("map", props("svg:fill", "#050816",
                "multi-line-colors", "#7C5CFF #00D1FF #FF5CA8 #FFC857 #3DDC97 #FF7A45",
                "color-list", "#7C5CFF #00D1FF #FF5CA8 #FFC857 #3DDC97 #FF7A45",
                "line-tapered", "tapered"));
        theme.add("centralTopic", props("svg:fill", "#5B3FE0", "fo:color", "#FFFFFF", "border-line-color", "#CDBEFF",
                "line-color", "#8F6BFF", "fo:font-weight", "bold"));
        theme.add("mainTopic", props("svg:fill", "#1A1F4A", "fo:color", "#EAF0FF", "border-line-color", "#7C5CFF"));
        theme.add("subTopic", props("svg:fill", "#0C122C", "fo:color", "#DCE4FF", "border-line-color", "#5B8CFF"));
        theme.add("floatingTopic", props("svg:fill", "#0E2A3A", "fo:color", "#EAF0FF", "border-line-color", "#9BE7FF"));
        theme.add("summaryTopic", props("svg:fill", "#1A1F4A", "fo:color", "#EAF0FF", "border-line-color", "#FFC857"));
        theme.add("summary", props("line-color", "#FFC857"));
        theme.add("boundary", props("svg:fill", "#7C5CFF22", "line-color", "#7C5CFF", "fo:color", "#0B1024"));
        theme.add("relationship", props("line-color", "#9BE7FF", "fo:color", "#9BE7FF"));
        return theme;
    }

    /** Flat deep-teal background, solid blue topics, elbow connectors. */
    private static JsonObject blueTheme() {
        JsonObject theme = new JsonObject();
        theme.addProperty("id", "brainstorm-blue");
        theme.addProperty("title", "Blue");
        theme.add("map", props("svg:fill", "#0D2D42",
                "multi-line-colors", "#85C5DA #2F6D96 #3B80AD #1E4D6C #5BA6C9 #27608A",
                "color-list", "#85C5DA #2F6D96 #3B80AD #1E4D6C #5BA6C9 #27608A",
                "line-tapered", "none"));
        theme.add("centralTopic", props("svg:fill", "#0D2D42", "fo:color", "#D5DEE6", "border-line-color", "#2AB3F0",
                "border-line-width", "2pt", "line-color", "#3F82AD", "fo:font-weight", "bold",
                "shape-class", "org.xmind.topicShape.roundedRect"));
        theme.add("mainTopic", props("svg:fill", "#2F6D96", "fo:color", "#FFFFFF", "border-line-width", "0pt",
                "fo:font-weight", "bold", "shape-class", "org.xmind.topicShape.roundedRect"));
        theme.add("subTopic", props("svg:fill", "#1E4560", "fo:color", "#EEF3F7", "border-line-width", "0pt",
                "line-class", "org.xmind.branchConnection.roundedElbow", "shape-class", "org.xmind.topicShape.roundedRect"));
        theme.add("floatingTopic", props("svg:fill", "#163B55", "fo:color", "#EEF3F7", "border-line-color", "#5BA6C9"));
        theme.add("summaryTopic", props("svg:fill", "#1E4560", "fo:color", "#EEF3F7", "border-line-color", "#5BA6C9"));
        theme.add("summary", props("line-color", "#5BA6C9"));
        theme.add("boundary", props("svg:fill", "#2F6D9633", "line-color", "#3F82AD", "fo:color", "#FFFFFF"));
        theme.add("relationship", props("line-color", "#3F86B8", "fo:color", "#85C5DA"));
        return theme;
    }

    /** Light, graphite-on-paper theme matching BrainStorm's "Pencil". */
    private static JsonObject pencilTheme() {
        JsonObject theme = new JsonObject();
        theme.addProperty("id", "brainstorm-pencil");
        theme.addProperty("title", "Pencil");
        theme.add("map", props("svg:fill", "#F3EEE2",
                "multi-line-colors", "#3A3A3A #4A4038 #38434F #3F4A3C #4D3B45 #46423A",
                "color-list", "#3A3A3A #4A4038 #38434F #3F4A3C #4D3B45 #46423A",
                "line-tapered", "tapered"));
        theme.add("centralTopic", props("svg:fill", "#FAF7EF", "fo:color", "#222222", "border-line-color", "#2B2B2B",
                "border-line-width", "3pt", "line-color", "#333333", "fo:font-family", "Segoe Print",
                "shape-class", "org.xmind.topicShape.roundedRect"));
        theme.add("mainTopic", props("svg:fill", "#FAF7EF", "fo:color", "#262626", "border-line-color", "#3A3A3A",
                "border-line-width", "2pt", "fo:font-family", "Segoe Print", "shape-class", "org.xmind.topicShape.roundedRect"));
        theme.add("subTopic", props("svg:fill", "#FAF7EF", "fo:color", "#262626", "border-line-color", "#3A3A3A",
                "border-line-width", "1pt", "fo:font-family", "Segoe Print", "shape-class", "org.xmind.topicShape.roundedRect"));
        theme.add("floatingTopic", props("svg:fill", "#FAF7EF", "fo:color", "#262626", "border-line-color", "#555555"));
        theme.add("summaryTopic", props("svg:fill", "#FAF7EF", "fo:color", "#262626", "border-line-color", "#555555"));
        theme.add("summary", props("line-color", "#555555"));
        theme.add("boundary", props("svg:fill", "#3A3A3A14", "line-color", "#555555", "fo:color", "#262626"));
        theme.add("relationship", props("line-color", "#6A6A6A", "fo:color", "#333333"));
        return theme;
    }

    private static JsonObject point(double x, double y) {
        JsonObject p = new JsonObject();
        p.addProperty("x", x);
        p.addProperty("y", y);
        return p;
    }

    private static JsonObject props(String... kv) {
        JsonObject p = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) p.addProperty(kv[i], kv[i + 1]);
        JsonObject o = new JsonObject();
        o.add("properties", p);
        return o;
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // =====================================================================================  import

    /**
     * Reads an .xmind file (XMind 2020+ or XMind 8). Pictures are scaled to max {@code maxImageSide} px;
     * pictures written by our own export as "sticker-&lt;id&gt;.png" come back as stickers.
     */
    public static MindMap importFile(Path file, int maxImageSide, java.util.Set<String> stickerIds) throws IOException {
        Map<String, byte[]> zip = readZip(file);
        Importer im = new Importer(zip, maxImageSide, stickerIds);
        MindMap map;
        if (zip.containsKey("content.json")) {
            map = im.fromJson(new String(zip.get("content.json"), StandardCharsets.UTF_8));
        } else if (zip.containsKey("content.xml")) {
            map = im.fromXml(zip.get("content.xml"));
        } else {
            throw new IOException("Not an XMind file (no content.json or content.xml inside).");
        }
        map.repair();
        return map;
    }

    private static Map<String, byte[]> readZip(Path file) throws IOException {
        Map<String, byte[]> out = new HashMap<>();
        try (InputStream in = Files.newInputStream(file); ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry e;
            long total = 0;
            while ((e = zip.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                byte[] data = zip.readNBytes((int) MAX_ENTRY);
                total += data.length;
                if (total > 4 * MAX_ENTRY) throw new IOException("File too large.");
                out.put(e.getName().replace('\\', '/'), data);
            }
        } catch (java.util.zip.ZipException ex) {
            throw new IOException("Not an XMind file (not a zip archive): " + ex.getMessage(), ex);
        }
        return out;
    }

    private static final class Importer {
        final Map<String, byte[]> zip;
        final int maxImageSide;
        final MindMap map = new MindMap();
        final Map<String, String> imageCache = new HashMap<>(); // resource path -> illustration id
        final java.util.Set<String> stickerIds;

        Importer(Map<String, byte[]> zip, int maxImageSide, java.util.Set<String> stickerIds) {
            this.zip = zip;
            this.maxImageSide = maxImageSide;
            this.stickerIds = stickerIds == null ? java.util.Set.of() : stickerIds;
            map.floating.clear();
        }

        // ------------------------------------------------------------------ content.json

        MindMap fromJson(String json) throws IOException {
            JsonElement rootEl;
            try {
                rootEl = JsonParser.parseString(json);
            } catch (RuntimeException ex) {
                throw new IOException("Damaged content.json: " + ex.getMessage(), ex);
            }
            JsonObject sheet = rootEl.isJsonArray() && !rootEl.getAsJsonArray().isEmpty()
                    ? rootEl.getAsJsonArray().get(0).getAsJsonObject()
                    : rootEl.isJsonObject() ? rootEl.getAsJsonObject() : null;
            if (sheet == null || !sheet.has("rootTopic")) throw new IOException("The XMind file has no sheet.");
            map.root = jsonTopic(sheet.getAsJsonObject("rootTopic"), null, true);
            readSheetBackground(map, sheet);
            if (sheet.has("theme") && sheet.get("theme").isJsonObject()) {
                String themeId = str(sheet.getAsJsonObject("theme"), "id");
                if ("brainstorm-blue".equals(themeId)) map.theme = "blue";
                if ("brainstorm-pencil".equals(themeId)) map.theme = "pencil";
            }
            for (JsonElement re : arr(sheet, "relationships")) {
                JsonObject r = re.getAsJsonObject();
                Relationship rel = new Relationship(str(r, "end1Id"), str(r, "end2Id"));
                if (r.has("id")) rel.id = str(r, "id");
                String title = str(r, "title");
                rel.title = title == null ? "" : title;
                if (r.has("controlPoints") && r.get("controlPoints").isJsonObject()) {
                    JsonObject cp = r.getAsJsonObject("controlPoints");
                    double[] p0 = xy(cp.get("0")), p1 = xy(cp.get("1"));
                    if (p0 != null && p1 != null) {
                        rel.c1x = p0[0];
                        rel.c1y = p0[1];
                        rel.c2x = p1[0];
                        rel.c2y = p1[1];
                    }
                }
                if (r.has("style") && r.get("style").isJsonObject()) readRelationshipStyle(rel, r.getAsJsonObject("style"));
                map.relationships.add(rel);
            }
            return map;
        }

        Topic jsonTopic(JsonObject o, Topic parent, boolean root) {
            Topic t = new Topic(orEmpty(str(o, "title")));
            if (o.has("id")) t.id = str(o, "id");
            t.parent = parent;

            if (o.has("notes") && o.get("notes").isJsonObject()) {
                JsonObject notes = o.getAsJsonObject("notes");
                String plain = notes.has("plain") && notes.get("plain").isJsonObject() ? str(notes.getAsJsonObject("plain"), "content") : null;
                if (plain == null && notes.has("realHTML") && notes.get("realHTML").isJsonObject()) {
                    plain = htmlToText(str(notes.getAsJsonObject("realHTML"), "content"));
                }
                if (plain != null && !plain.isBlank()) t.notes = plain.strip();
                if (notes.has("realHTML") && notes.get("realHTML").isJsonObject()) {
                    addNoteImages(t, str(notes.getAsJsonObject("realHTML"), "content"));
                }
            }
            for (JsonElement l : arr(o, "labels")) if (l.isJsonPrimitive()) t.labels.add(l.getAsString());
            setLink(t, str(o, "href"));
            for (JsonElement m : arr(o, "markers")) {
                String id = m.isJsonObject() ? str(m.getAsJsonObject(), "markerId") : (m.isJsonPrimitive() ? m.getAsString() : null);
                addMarker(t, fromXMindMarker(id));
            }
            if (o.has("image") && o.get("image").isJsonObject()) setImage(t, str(o.getAsJsonObject("image"), "src"));

            JsonObject children = o.has("children") && o.get("children").isJsonObject() ? o.getAsJsonObject("children") : new JsonObject();
            for (JsonElement c : arr(children, "attached")) t.children.add(jsonTopic(c.getAsJsonObject(), t, false));
            for (JsonElement c : arr(children, "detached")) {
                JsonObject co = c.getAsJsonObject();
                Topic f = jsonTopic(co, null, false);
                JsonObject pos = co.has("position") && co.get("position").isJsonObject() ? co.getAsJsonObject("position") : null;
                f.x = pos != null && pos.has("x") ? pos.get("x").getAsDouble() : 0.0;
                f.y = pos != null && pos.has("y") ? pos.get("y").getAsDouble() : -200.0;
                map.floating.add(f);
            }
            Map<String, Topic> summaryTopics = new HashMap<>();
            for (JsonElement c : arr(children, "summary")) {
                Topic st = jsonTopic(c.getAsJsonObject(), null, false);
                st.children.clear();
                summaryTopics.put(st.id, st);
            }
            for (JsonElement se : arr(o, "summaries")) {
                JsonObject so = se.getAsJsonObject();
                List<String> ids = rangeIds(t, str(so, "range"));
                Topic st = summaryTopics.get(str(so, "topicId"));
                if (ids.isEmpty() || st == null) continue;
                Summary s = new Summary(ids);
                if (so.has("id")) s.id = str(so, "id");
                s.topic = st;
                map.summaries.add(s);
            }
            for (JsonElement be : arr(o, "boundaries")) {
                JsonObject bo = be.getAsJsonObject();
                addBoundary(t, str(bo, "range"), str(bo, "id"), str(bo, "title"));
            }
            return t;
        }

        // ------------------------------------------------------------------ content.xml (XMind 8)

        MindMap fromXml(byte[] xml) throws IOException {
            Document doc;
            try {
                DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
                f.setNamespaceAware(false);
                f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                f.setExpandEntityReferences(false);
                doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
            } catch (Exception ex) {
                throw new IOException("Damaged content.xml: " + ex.getMessage(), ex);
            }
            Element sheet = firstChild(doc.getDocumentElement(), "sheet");
            Element rootTopic = sheet == null ? null : firstChild(sheet, "topic");
            if (rootTopic == null) throw new IOException("The XMind file has no sheet.");
            map.root = xmlTopic(rootTopic, null);
            Element rels = firstChild(sheet, "relationships");
            if (rels != null) {
                for (Element r : children(rels, "relationship")) {
                    Relationship rel = new Relationship(attr(r, "end1"), attr(r, "end2"));
                    if (!attr(r, "id").isEmpty()) rel.id = attr(r, "id");
                    rel.title = text(firstChild(r, "title"));
                    Element cps = firstChild(r, "control-points");
                    if (cps != null) {
                        double[][] pts = new double[2][];
                        for (Element cp : children(cps, "control-point")) {
                            int i = (int) parseDouble(attr(cp, "index"), -1);
                            if ((i == 0 || i == 1) && !attr(cp, "x").isEmpty() && !attr(cp, "y").isEmpty()) {
                                pts[i] = new double[]{parseDouble(attr(cp, "x"), 0), parseDouble(attr(cp, "y"), 0)};
                            }
                        }
                        if (pts[0] != null && pts[1] != null) {
                            rel.c1x = pts[0][0];
                            rel.c1y = pts[0][1];
                            rel.c2x = pts[1][0];
                            rel.c2y = pts[1][1];
                        }
                    }
                    map.relationships.add(rel);
                }
            }
            return map;
        }

        Topic xmlTopic(Element e, Topic parent) {
            Topic t = new Topic(text(firstChild(e, "title")));
            if (!attr(e, "id").isEmpty()) t.id = attr(e, "id");
            t.parent = parent;
            setLink(t, attr(e, "href"));

            Element notes = firstChild(e, "notes");
            if (notes != null) {
                Element plain = firstChild(notes, "plain");
                String text = plain != null ? plain.getTextContent() : null;
                if (text == null || text.isBlank()) {
                    Element html = firstChild(notes, "html");
                    if (html != null) text = html.getTextContent();
                }
                if (text != null && !text.isBlank()) t.notes = text.strip();
            }
            Element labels = firstChild(e, "labels");
            if (labels != null) for (Element l : children(labels, "label")) if (!text(l).isEmpty()) t.labels.add(text(l));
            Element markerRefs = firstChild(e, "marker-refs");
            if (markerRefs != null) for (Element m : children(markerRefs, "marker-ref")) addMarker(t, fromXMindMarker(attr(m, "marker-id")));
            Element img = firstChild(e, "img");
            if (img != null) setImage(t, attr(img, "src"));

            Element children = firstChild(e, "children");
            Map<String, Topic> summaryTopics = new HashMap<>();
            if (children != null) {
                for (Element group : children(children, "topics")) {
                    String type = attr(group, "type");
                    for (Element c : children(group, "topic")) {
                        switch (type) {
                            case "attached" -> t.children.add(xmlTopic(c, t));
                            case "detached" -> {
                                Topic f = xmlTopic(c, null);
                                Element pos = firstChild(c, "position");
                                f.x = pos == null ? 0.0 : parseDouble(attr(pos, "x"), 0);
                                f.y = pos == null ? -200.0 : parseDouble(attr(pos, "y"), -200);
                                map.floating.add(f);
                            }
                            case "summary" -> {
                                Topic st = xmlTopic(c, null);
                                st.children.clear();
                                summaryTopics.put(st.id, st);
                            }
                            default -> { }
                        }
                    }
                }
            }
            Element summaries = firstChild(e, "summaries");
            if (summaries != null) {
                for (Element s : children(summaries, "summary")) {
                    List<String> ids = rangeIds(t, attr(s, "range"));
                    Topic st = summaryTopics.get(attr(s, "topic-id"));
                    if (ids.isEmpty() || st == null) continue;
                    Summary sum = new Summary(ids);
                    if (!attr(s, "id").isEmpty()) sum.id = attr(s, "id");
                    sum.topic = st;
                    map.summaries.add(sum);
                }
            }
            Element boundaries = firstChild(e, "boundaries");
            if (boundaries != null) {
                for (Element b : children(boundaries, "boundary")) {
                    addBoundary(t, attr(b, "range"), attr(b, "id"), text(firstChild(b, "title")));
                }
            }
            return t;
        }

        // ------------------------------------------------------------------ shared

        void addBoundary(Topic owner, String range, String id, String title) {
            List<String> ids = "master".equals(range) || range == null || range.isBlank() ? List.of(owner.id) : rangeIds(owner, range);
            if (ids.isEmpty()) return;
            Boundary b = new Boundary(ids);
            if (id != null && !id.isEmpty()) b.id = id;
            b.title = title == null ? "" : title;
            map.boundaries.add(b);
        }

        static List<String> rangeIds(Topic parent, String range) {
            List<String> out = new ArrayList<>();
            if (range == null) return out;
            String r = range.replaceAll("[()\\s]", "");
            String[] parts = r.split(",");
            if (parts.length != 2) return out;
            try {
                int a = Integer.parseInt(parts[0]), b = Integer.parseInt(parts[1]);
                for (int i = Math.max(0, a); i <= Math.min(b, parent.children.size() - 1); i++) out.add(parent.children.get(i).id);
            } catch (NumberFormatException ignored) {
                // malformed range: skip
            }
            return out;
        }

        static void addMarker(Topic t, String marker) {
            if (marker == null) return;
            String cat = marker.substring(0, marker.indexOf('-'));
            if (t.markers.stream().noneMatch(m -> m.startsWith(cat + "-"))) t.markers.add(marker);
        }

        static void setLink(Topic t, String href) {
            if (href == null || href.isBlank()) return;
            if (href.startsWith("xmind:#")) t.link = "topic:" + href.substring(7);
            else if (href.startsWith("#")) t.link = "topic:" + href.substring(1);
            else t.link = href;
        }

        void setImage(Topic t, String src) {
            if (src == null || !src.startsWith("xap:")) return;
            String path = src.substring(4);
            if (path.startsWith("/")) path = path.substring(1);
            String file = path.substring(path.lastIndexOf('/') + 1);
            if (file.startsWith("sticker-") && file.endsWith(".png")) {
                String sticker = file.substring(8, file.length() - 4);
                if (stickerIds.contains(sticker)) {
                    t.sticker = sticker;
                    return;
                }
                byte[] own = zip.get(path);
                if (sticker.startsWith("u-") && own != null) { // the user's own sticker, exported by BrainStorm
                    try {
                        byte[] png = ImageUtil.scaledPng(own, 128);
                        map.stickers.putIfAbsent(sticker, new Illustration("Sticker", Base64.getEncoder().encodeToString(png)));
                        t.sticker = sticker;
                        return;
                    } catch (IOException ex) {
                        // fall through: imported as an illustration
                    }
                }
            }
            String id = imageCache.get(path);
            if (id == null) {
                byte[] data = zip.get(path);
                if (data == null) return;
                try {
                    byte[] png = ImageUtil.scaledPng(data, maxImageSide);
                    id = ImageUtil.hash(png);
                    String name = path.substring(path.lastIndexOf('/') + 1).replaceFirst("\\.[^.]+$", "");
                    map.illustrations.putIfAbsent(id, new Illustration(name, Base64.getEncoder().encodeToString(png)));
                    imageCache.put(path, id);
                } catch (IOException ex) {
                    return; // unsupported picture (e.g. SVG): keep the topic without it
                }
            }
            t.illustration = id;
        }

        /** Pictures referenced from HTML notes ({@code <img src="xap:resources/...">}) become note pictures. */
        void addNoteImages(Topic t, String html) {
            if (html == null) return;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)<img[^>]*?src\\s*=\\s*\"xap:([^\"]+)\"").matcher(html);
            while (m.find()) {
                byte[] data = zip.get(m.group(1));
                if (data == null) continue;
                try {
                    byte[] png = ImageUtil.scaledPng(data, NOTE_IMAGE_MAX);
                    String id = ImageUtil.hash(png);
                    String path = m.group(1);
                    String name = path.substring(path.lastIndexOf('/') + 1).replaceFirst("\\.[^.]+$", "");
                    map.illustrations.putIfAbsent(id, new Illustration(name, Base64.getEncoder().encodeToString(png)));
                    if (!t.noteImages.contains(id)) t.noteImages.add(id);
                } catch (IOException ex) {
                    // unsupported picture format: skip it
                }
            }
        }

        static String htmlToText(String html) {
            if (html == null) return null;
            return html.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("(?i)</(div|p|li)>", "\n").replaceAll("<[^>]+>", "")
                    .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&");
        }
    }

    // =====================================================================================  JSON / XML helpers

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    private static JsonArray arr(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    private static double[] xy(JsonElement e) {
        if (e == null || !e.isJsonObject()) return null;
        JsonObject o = e.getAsJsonObject();
        if (!o.has("x") || !o.has("y")) return null;
        try {
            return new double[]{o.get("x").getAsDouble(), o.get("y").getAsDouble()};
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String local(String name) {
        int i = name.indexOf(':');
        return i < 0 ? name : name.substring(i + 1);
    }

    private static Element firstChild(Element parent, String localName) {
        if (parent == null) return null;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && local(el.getTagName()).equals(localName)) return el;
        }
        return null;
    }

    private static List<Element> children(Element parent, String localName) {
        List<Element> out = new ArrayList<>();
        NodeList list = parent.getChildNodes();
        for (int i = 0; i < list.getLength(); i++) {
            if (list.item(i) instanceof Element el && local(el.getTagName()).equals(localName)) out.add(el);
        }
        return out;
    }

    /** Attribute by local name, ignoring namespace prefixes such as xlink:, svg:, xhtml:. */
    private static String attr(Element e, String localName) {
        NamedNodeMap attrs = e.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Node a = attrs.item(i);
            if (local(a.getNodeName()).equals(localName)) return a.getNodeValue();
        }
        return "";
    }

    private static String text(Element e) {
        return e == null ? "" : e.getTextContent().strip();
    }

    private static double parseDouble(String s, double def) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
