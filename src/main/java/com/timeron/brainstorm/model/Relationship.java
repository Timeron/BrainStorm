package com.timeron.brainstorm.model;

/** A free connection (curved arrow) between two topics or boundaries, with its own look. */
public class Relationship {
    public String id = Ids.next();
    public String fromId;
    public String toId;
    public String title = "";
    /** Legacy single bend (perpendicular offset); used only when no control vectors are set. */
    public Double offset;
    /**
     * Control vectors of the cubic curve: (c1x, c1y) is relative to the centre of the start topic,
     * (c2x, c2y) relative to the centre of the end topic. Null = automatic curve.
     */
    public Double c1x, c1y, c2x, c2y;

    // ---- appearance (null = default) ----
    /** Line colour as #RRGGBB; null = the theme's relationship colour. */
    public String color;
    /** 0.1 – 1.0; null = 1. */
    public Double opacity;
    /** Line pattern: one of {@link #PATTERNS}; null = dashed. */
    public String pattern;
    /** Stroke width in px; null = {@link #DEFAULT_WIDTH}. */
    public Double width;
    /** Arrow heads: one of {@link #ARROWS}; null = end. */
    public String arrows;

    public static final String SOLID = "solid", DASHED = "dashed", DOTTED = "dotted", DASH_DOT = "dash-dot";
    public static final java.util.List<String> PATTERNS = java.util.List.of(SOLID, DASHED, DOTTED, DASH_DOT);
    public static final String ARROW_END = "end", ARROW_START = "start", ARROW_BOTH = "both", ARROW_NONE = "none";
    public static final java.util.List<String> ARROWS = java.util.List.of(ARROW_END, ARROW_BOTH, ARROW_START, ARROW_NONE);
    public static final double DEFAULT_WIDTH = 1.8;

    /** Converts a colour saved by older versions as rgba(r,g,b,a) to #rrggbb. */
    public void repairColor() {
        if (color == null || color.matches("#[0-9a-fA-F]{6}")) return;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("rgba?\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+).*").matcher(color.strip());
        color = m.matches() ? String.format("#%02x%02x%02x", Math.min(255, Integer.parseInt(m.group(1))),
                Math.min(255, Integer.parseInt(m.group(2))), Math.min(255, Integer.parseInt(m.group(3)))) : null;
    }

    public double opacityOrDefault() {
        return opacity == null ? 1.0 : Math.max(0.1, Math.min(1.0, opacity));
    }

    public String patternOrDefault() {
        return pattern != null && PATTERNS.contains(pattern) ? pattern : DASHED;
    }

    public double widthOrDefault() {
        return width == null ? DEFAULT_WIDTH : Math.max(0.5, Math.min(10, width));
    }

    public String arrowsOrDefault() {
        return arrows != null && ARROWS.contains(arrows) ? arrows : ARROW_END;
    }

    public boolean arrowAtEnd() {
        String a = arrowsOrDefault();
        return a.equals(ARROW_END) || a.equals(ARROW_BOTH);
    }

    public boolean arrowAtStart() {
        String a = arrowsOrDefault();
        return a.equals(ARROW_START) || a.equals(ARROW_BOTH);
    }

    public boolean hasControls() {
        return c1x != null && c1y != null && c2x != null && c2y != null;
    }

    public void clearControls() {
        c1x = c1y = c2x = c2y = null;
        offset = null;
    }

    public Relationship() {
    }

    public Relationship(String fromId, String toId) {
        this.fromId = fromId;
        this.toId = toId;
    }
}
