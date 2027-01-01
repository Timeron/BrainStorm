package com.timeron.brainstorm.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Colours of topics by their level (layer) in the tree instead of by branch: level 1 is the central topic
 * (or a floating topic), level 2 its children, and so on. Either every level has its own colour
 * ({@link #LEVELS}) or the colours are taken from a gradient ({@link #GRADIENT}) in steps: the gradient is
 * divided into {@value #GRADIENT_STEPS} colours, or into as many colours as the map has levels when it has more.
 */
public class LevelColors {
    public static final String LEVELS = "levels", GRADIENT = "gradient";
    public static final int GRADIENT_STEPS = 6;

    /** {@link #LEVELS} or {@link #GRADIENT}. */
    public String mode = LEVELS;
    /** Colour of each level (#rrggbb), index 0 = level 1; deeper levels use the last colour. */
    public List<String> colors = new ArrayList<>();
    /** Gradient: colour of level 1 and of the last step. */
    public String from = "#7c5cff", to = "#00d1ff";

    public boolean isGradient() {
        return GRADIENT.equals(mode);
    }

    /** Number of colours the gradient is divided into for a map with {@code levelCount} levels. */
    public static int steps(int levelCount) {
        return Math.max(GRADIENT_STEPS, levelCount);
    }

    /** Colour (#rrggbb) of a level (0 = central topic) in a map that has {@code levelCount} levels. */
    public String colorOf(int level, int levelCount) {
        if (isGradient()) {
            int n = steps(levelCount);
            double t = n <= 1 ? 0 : Math.min(level, n - 1) / (double) (n - 1);
            return mix(from, to, t);
        }
        if (colors.isEmpty()) return from;
        return colors.get(Math.max(0, Math.min(level, colors.size() - 1)));
    }

    public LevelColors copy() {
        LevelColors c = new LevelColors();
        c.mode = mode;
        c.colors = new ArrayList<>(colors);
        c.from = from;
        c.to = to;
        return c;
    }

    public void repair() {
        if (!GRADIENT.equals(mode)) mode = LEVELS;
        if (colors == null) colors = new ArrayList<>();
        colors.removeIf(c -> c == null || !valid(c));
        if (!valid(from)) from = "#7c5cff";
        if (!valid(to)) to = "#00d1ff";
    }

    private static boolean valid(String c) {
        return c != null && c.matches("#[0-9a-fA-F]{6}");
    }

    /** Linear mix of two #rrggbb colours; t = 0 gives a, t = 1 gives b. */
    public static String mix(String a, String b, double t) {
        int x = Integer.parseInt(a.substring(1, 7), 16), y = Integer.parseInt(b.substring(1, 7), 16);
        int r = (int) Math.round(((x >> 16) & 255) * (1 - t) + ((y >> 16) & 255) * t);
        int g = (int) Math.round(((x >> 8) & 255) * (1 - t) + ((y >> 8) & 255) * t);
        int bl = (int) Math.round((x & 255) * (1 - t) + (y & 255) * t);
        return String.format("#%02x%02x%02x", r, g, bl);
    }
}
