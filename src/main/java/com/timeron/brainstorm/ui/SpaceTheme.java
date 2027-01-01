package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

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

    /** Colour as #rrggbb (no opacity) – the form stored in map files. */
    public static String hex(Color c) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255));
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

    private static boolean light;

    /** Light application colours (View → Light interface): light.css goes on top of the other stylesheets. */
    public static void setLight(boolean on) {
        light = on;
    }

    public static boolean isLight() {
        return light;
    }

    public static List<String> stylesheets() {
        List<String> out = new ArrayList<>();
        URL css = stylesheet();
        if (css != null) out.add(css.toExternalForm());
        if (extraStylesheet != null) {
            URL extra = SpaceTheme.class.getResource(extraStylesheet);
            if (extra != null) out.add(extra.toExternalForm());
        }
        if (light) {
            URL l = SpaceTheme.class.getResource("/com/timeron/brainstorm/light.css");
            if (l != null) out.add(l.toExternalForm());
        }
        return out;
    }

    /** Re-applies {@link #stylesheets()} to every open window that uses them (main window, notes windows, popups). */
    public static void restyleOpenWindows() {
        URL css = stylesheet();
        if (css == null) return;
        String base = css.toExternalForm();
        for (javafx.stage.Window w : new ArrayList<>(javafx.stage.Window.getWindows())) {
            javafx.scene.Scene sc = w.getScene();
            if (sc == null) continue;
            if (sc.getStylesheets().contains(base)) sc.getStylesheets().setAll(stylesheets());
            if (sc.getRoot() != null && sc.getRoot().getStylesheets().contains(base)) sc.getRoot().getStylesheets().setAll(stylesheets());
        }
    }

    public static <T extends Dialog<?>> T style(T dialog) {
        dialog.getDialogPane().getStylesheets().addAll(stylesheets());
        dialog.getDialogPane().getStyleClass().add("themed-dialog");
        dialog.initStyle(javafx.stage.StageStyle.UNDECORATED);
        dialog.setOnShowing(e -> {
            dialog.setTitle(tr(dialog.getTitle())); // JavaFX's own titles and buttons have no Polish version
            for (javafx.scene.control.ButtonType t : dialog.getDialogPane().getButtonTypes()) {
                javafx.scene.Node n = dialog.getDialogPane().lookupButton(t);
                if (n instanceof javafx.scene.control.Button b) b.setText(tr(b.getText()));
            }
            dialog.getDialogPane().setHeader(dialogHeader(dialog));
        });
        return dialog;
    }

    /**
     * Header of a themed dialog: a title bar in the style of the main window (icon, title, close button,
     * drag to move), followed by the dialog's header text with its graphic, if it has one.
     */
    private static javafx.scene.Node dialogHeader(Dialog<?> dialog) {
        javafx.scene.image.Image appIcon = com.timeron.brainstorm.AppInfo.icon();
        javafx.scene.image.ImageView icon = new javafx.scene.image.ImageView(appIcon != null ? appIcon : Stickers.image("rocket"));
        icon.setFitWidth(16);
        icon.setFitHeight(16);
        icon.setSmooth(true);
        javafx.scene.control.Label title = new javafx.scene.control.Label();
        title.textProperty().bind(dialog.titleProperty());
        title.getStyleClass().add("title-text");
        title.setMinWidth(0);
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        javafx.scene.layout.HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        javafx.scene.control.Button close = WindowChrome.windowButton(WindowChrome.glyph("M2 2l8 8 M10 2l-8 8"), tr("Close"), () -> {
            javafx.stage.Window w = dialog.getDialogPane().getScene().getWindow();
            w.fireEvent(new javafx.stage.WindowEvent(w, javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST)); // like the system ✕
        });
        close.getStyleClass().add("close");
        javafx.scene.layout.HBox bar = new javafx.scene.layout.HBox(8, icon, title, spacer, close);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        bar.getStyleClass().addAll("title-bar", "dialog-title-bar");
        double[] grab = new double[2];
        bar.setOnMousePressed(e -> {
            grab[0] = e.getScreenX() - dialog.getX();
            grab[1] = e.getScreenY() - dialog.getY();
        });
        bar.setOnMouseDragged(e -> {
            dialog.setX(e.getScreenX() - grab[0]);
            dialog.setY(e.getScreenY() - grab[1]);
        });

        javafx.scene.layout.VBox header = new javafx.scene.layout.VBox(bar);
        String text = dialog.getHeaderText();
        if (text != null && !text.isBlank()) {
            javafx.scene.control.Label headerText = new javafx.scene.control.Label(text);
            headerText.setWrapText(true);
            headerText.getStyleClass().add("dialog-header-text");
            javafx.scene.layout.Region gap = new javafx.scene.layout.Region();
            javafx.scene.layout.HBox.setHgrow(gap, javafx.scene.layout.Priority.ALWAYS);
            javafx.scene.layout.HBox panel = new javafx.scene.layout.HBox(12, headerText, gap);
            if (dialog.getGraphic() != null) panel.getChildren().add(dialog.getGraphic());
            panel.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            panel.getStyleClass().add("dialog-header-panel");
            header.getChildren().add(panel);
        }
        return header;
    }
}
