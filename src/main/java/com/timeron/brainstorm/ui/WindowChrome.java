package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuBar;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.List;

/**
 * Custom window decoration for an undecorated stage: a themed title bar (icon, menu, title, window buttons)
 * plus moving, maximizing (double-click or drag to the top edge) and resizing by the window edges.
 */
public final class WindowChrome {
    private static final double EDGE = 6;
    private static final String MAXIMIZE_ICON = "M1.5 1.5h9v9h-9z";
    private static final String RESTORE_ICON = "M3.5 1.5h7v7 M1.5 3.5h7v7h-7z";

    private final Stage stage;
    private final Runnable onClose;
    private final HBox bar = new HBox();
    private final SVGPath maximizeGlyph = glyph(MAXIMIZE_ICON);

    private boolean maximized;
    private Rectangle2D restoreBounds;

    // move
    private double dragOffsetX, dragOffsetY;
    private boolean moving;

    // resize
    private Cursor resizeCursor = Cursor.DEFAULT;
    private boolean resizing;
    private double startX, startY, startW, startH, startScreenX, startScreenY;

    public WindowChrome(Stage stage, MenuBar menu, Runnable onClose) {
        this.stage = stage;
        this.onClose = onClose;

        javafx.scene.image.Image appIcon = com.timeron.brainstorm.AppInfo.icon();
        ImageView icon = new ImageView(appIcon != null ? appIcon : Stickers.image("rocket"));
        icon.setFitWidth(18);
        icon.setFitHeight(18);
        icon.setSmooth(true);
        HBox iconBox = new HBox(icon);
        iconBox.setAlignment(Pos.CENTER);
        iconBox.getStyleClass().add("title-icon");

        if (menu != null) menu.getStyleClass().add("title-menu");

        Label title = new Label();
        title.textProperty().bind(stage.titleProperty());
        title.getStyleClass().add("title-text");
        title.setMinWidth(0);

        Region left = new Region(), right = new Region();
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        left.setMinWidth(12);
        right.setMinWidth(12);

        minimize = windowButton(glyph("M1.5 6h9"), tr("Minimize"), () -> stage.setIconified(true));
        maximize = windowButton(maximizeGlyph, tr("Maximize"), this::toggleMaximize);
        close = windowButton(glyph("M2 2l8 8 M10 2l-8 8"), tr("Close"), onClose);
        this.menu = menu;
        close.getStyleClass().add("close");

        bar.getChildren().addAll(iconBox);
        if (menu != null) bar.getChildren().add(menu);
        bar.getChildren().addAll(left, title, right, minimize, maximize, close);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("title-bar");

        bar.setOnMousePressed(this::onBarPressed);
        bar.setOnMouseDragged(this::onBarDragged);
        bar.setOnMouseReleased(this::onBarReleased);
        bar.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && isBarBackground(e)) toggleMaximize();
        });
    }

    private final Button minimize, maximize, close;
    private MenuBar menu;

    /** Replaces the menu (after a change of language) and translates the window buttons again. */
    public void setMenu(MenuBar newMenu) {
        int i = menu == null ? 1 : bar.getChildren().indexOf(menu);
        if (menu != null) bar.getChildren().remove(menu);
        if (newMenu != null) {
            newMenu.getStyleClass().add("title-menu");
            bar.getChildren().add(Math.max(1, i), newMenu);
        }
        menu = newMenu;
        minimize.setTooltip(new javafx.scene.control.Tooltip(tr("Minimize")));
        maximize.setTooltip(new javafx.scene.control.Tooltip(tr("Maximize")));
        close.setTooltip(new javafx.scene.control.Tooltip(tr("Close")));
    }

    /** The title bar node, to be placed at the top of the window. */
    public Node bar() {
        return bar;
    }

    /** Enables resizing by the window edges; call after the scene is set. */
    public void installResize(Scene scene) {
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, e -> {
            Cursor c = maximized ? Cursor.DEFAULT : edgeCursor(e.getSceneX(), e.getSceneY(), scene);
            if (c != resizeCursor) {
                resizeCursor = c;
                scene.setCursor(c == Cursor.DEFAULT ? null : c);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_EXITED_TARGET, e -> {
            if (!resizing && e.getTarget() == scene) {
                resizeCursor = Cursor.DEFAULT;
                scene.setCursor(null);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (maximized || resizeCursor == Cursor.DEFAULT || e.getButton() != MouseButton.PRIMARY) return;
            resizing = true;
            startX = stage.getX();
            startY = stage.getY();
            startW = stage.getWidth();
            startH = stage.getHeight();
            startScreenX = e.getScreenX();
            startScreenY = e.getScreenY();
            e.consume();
        });
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> {
            if (!resizing) return;
            double dx = e.getScreenX() - startScreenX, dy = e.getScreenY() - startScreenY;
            double minW = Math.max(stage.getMinWidth(), 320), minH = Math.max(stage.getMinHeight(), 240);
            Cursor c = resizeCursor;
            if (c == Cursor.E_RESIZE || c == Cursor.NE_RESIZE || c == Cursor.SE_RESIZE) {
                stage.setWidth(Math.max(minW, startW + dx));
            }
            if (c == Cursor.S_RESIZE || c == Cursor.SE_RESIZE || c == Cursor.SW_RESIZE) {
                stage.setHeight(Math.max(minH, startH + dy));
            }
            if (c == Cursor.W_RESIZE || c == Cursor.NW_RESIZE || c == Cursor.SW_RESIZE) {
                double w = Math.max(minW, startW - dx);
                stage.setX(startX + startW - w);
                stage.setWidth(w);
            }
            if (c == Cursor.N_RESIZE || c == Cursor.NW_RESIZE || c == Cursor.NE_RESIZE) {
                double h = Math.max(minH, startH - dy);
                stage.setY(startY + startH - h);
                stage.setHeight(h);
            }
            e.consume();
        });
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
            if (resizing) {
                resizing = false;
                e.consume();
            }
        });
    }

    private static Cursor edgeCursor(double x, double y, Scene scene) {
        boolean l = x < EDGE, r = x > scene.getWidth() - EDGE, t = y < EDGE, b = y > scene.getHeight() - EDGE;
        if (t && l) return Cursor.NW_RESIZE;
        if (t && r) return Cursor.NE_RESIZE;
        if (b && l) return Cursor.SW_RESIZE;
        if (b && r) return Cursor.SE_RESIZE;
        if (l) return Cursor.W_RESIZE;
        if (r) return Cursor.E_RESIZE;
        if (t) return Cursor.N_RESIZE;
        if (b) return Cursor.S_RESIZE;
        return Cursor.DEFAULT;
    }

    // ------------------------------------------------------------------ move / maximize

    private boolean isBarBackground(MouseEvent e) {
        Node n = e.getPickResult().getIntersectedNode();
        while (n != null && n != bar) {
            if (n instanceof Button || n.getStyleClass().contains("menu-button") || n.getStyleClass().contains("menu")) return false;
            n = n.getParent();
        }
        return true;
    }

    private void onBarPressed(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY || resizing || !isBarBackground(e)) return;
        moving = true;
        dragOffsetX = e.getScreenX() - stage.getX();
        dragOffsetY = e.getScreenY() - stage.getY();
    }

    private void onBarDragged(MouseEvent e) {
        if (!moving) return;
        if (maximized) { // pull the window out of the maximized state, keeping the cursor at the same relative spot
            double ratio = (e.getScreenX() - stage.getX()) / stage.getWidth();
            setMaximized(false);
            dragOffsetX = stage.getWidth() * ratio;
        }
        stage.setX(e.getScreenX() - dragOffsetX);
        stage.setY(e.getScreenY() - dragOffsetY);
    }

    private void onBarReleased(MouseEvent e) {
        if (!moving) return;
        moving = false;
        Rectangle2D vb = screenOf(e.getScreenX(), e.getScreenY()).getVisualBounds();
        if (e.getScreenY() <= vb.getMinY() + 2) setMaximized(true); // drag to the top edge = maximize
        else if (stage.getY() < vb.getMinY()) stage.setY(vb.getMinY()); // never hide the title bar
    }

    public boolean isMaximized() {
        return maximized;
    }

    /** Window bounds to remember: the restored size when maximized. */
    public Rectangle2D normalBounds() {
        return maximized && restoreBounds != null ? restoreBounds
                : new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
    }

    /** Maximizes the window (used when the window was maximized at the last exit). */
    public void maximize(Rectangle2D restoreTo) {
        setMaximized(true);
        if (restoreTo != null) restoreBounds = restoreTo;
    }

    public void toggleMaximize() {
        setMaximized(!maximized);
    }

    private void setMaximized(boolean max) {
        if (max == maximized) return;
        if (max) {
            restoreBounds = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
            Rectangle2D vb = screenOf(stage.getX() + stage.getWidth() / 2, stage.getY() + 10).getVisualBounds();
            stage.setX(vb.getMinX());
            stage.setY(vb.getMinY());
            stage.setWidth(vb.getWidth());
            stage.setHeight(vb.getHeight());
        } else if (restoreBounds != null) {
            stage.setWidth(restoreBounds.getWidth());
            stage.setHeight(restoreBounds.getHeight());
            stage.setX(restoreBounds.getMinX());
            stage.setY(restoreBounds.getMinY());
        }
        maximized = max;
        maximizeGlyph.setContent(max ? RESTORE_ICON : MAXIMIZE_ICON);
        bar.getScene().getRoot().pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("maximized"), max);
    }

    private static Screen screenOf(double x, double y) {
        List<Screen> s = Screen.getScreensForRectangle(x, y, 1, 1);
        return s.isEmpty() ? Screen.getPrimary() : s.get(0);
    }

    // ------------------------------------------------------------------ widgets

    static SVGPath glyph(String d) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        p.setFill(null);
        p.setStrokeWidth(1.2);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.getStyleClass().add("window-glyph");
        return p;
    }

    static Button windowButton(SVGPath glyph, String tip, Runnable action) {
        Button b = new Button(null, glyph);
        b.getStyleClass().add("window-button");
        b.setFocusTraversable(false);
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }
}
