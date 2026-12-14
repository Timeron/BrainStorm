package com.timeron.brainstorm.ui;

import javafx.scene.control.Dialog;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** "Space" colour theme: deep night sky, nebula-coloured branches, solar-gold selection. */
public final class SpaceTheme {
    private SpaceTheme() {
    }

    public static final Color BG = Color.web("#050816");
    public static final Color PANEL = Color.web("#0b1024");
    public static final Color TEXT = Color.web("#eaf0ff");
    public static final Color MUTED = Color.web("#9aa6c8");

    public static final Color ROOT = Color.web("#8f6bff");
    public static final Color FLOATING = Color.web("#9be7ff");
    public static final Color RELATIONSHIP = Color.web("#9be7ff");
    public static final Color SELECTION = Color.web("#ffd166");
    public static final Color DROP = Color.web("#3ddc97");

    /** Branch palette: nebula violet, plasma cyan, pulsar pink, solar gold, aurora green, mars orange, neptune blue, orchid. */
    public static final Color[] BRANCHES = {
            Color.web("#7c5cff"), Color.web("#00d1ff"), Color.web("#ff5ca8"), Color.web("#ffc857"),
            Color.web("#3ddc97"), Color.web("#ff7a45"), Color.web("#5b8cff"), Color.web("#c77dff")
    };

    public static Color mix(Color a, Color b, double amountOfA) {
        double t = Math.max(0, Math.min(1, amountOfA));
        return new Color(a.getRed() * t + b.getRed() * (1 - t), a.getGreen() * t + b.getGreen() * (1 - t),
                a.getBlue() * t + b.getBlue() * (1 - t), 1);
    }

    public static Color alpha(Color c, double opacity) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), opacity);
    }

    public static String css(Color c) {
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.3f)", (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255), c.getOpacity());
    }

    public static URL stylesheet() {
        return SpaceTheme.class.getResource("/com/timeron/brainstorm/space.css");
    }

    private static String extraStylesheet;

    /** Theme-specific stylesheet (resource path) layered on top of space.css, or null. */
    public static void setExtraStylesheet(String resourcePath) {
        extraStylesheet = resourcePath;
    }

    public static List<String> stylesheets() {
        List<String> out = new ArrayList<>();
        URL css = stylesheet();
        if (css != null) out.add(css.toExternalForm());
        if (extraStylesheet != null) {
            URL extra = SpaceTheme.class.getResource(extraStylesheet);
            if (extra != null) out.add(extra.toExternalForm());
        }
        return out;
    }

    public static <T extends Dialog<?>> T style(T dialog) {
        dialog.getDialogPane().getStylesheets().addAll(stylesheets());
        return dialog;
    }
}
