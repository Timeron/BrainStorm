package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.model.LevelColors;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

/**
 * "Topic colors": colours of the topics by branch (theme), by level (a colour per layer of the tree) or from
 * a gradient that is divided into 6 steps – or into as many steps as the map has levels, when it has more.
 * Changes are shown on the map at once; Apply stores them (one undo step), Cancel restores the previous look.
 */
public final class LevelColorsDialog {
    private static final String BRANCH = "branch";

    private static final List<String[]> PALETTE = List.of(
            new String[]{"Violet", "#7c5cff"}, new String[]{"Indigo", "#5b3fe0"}, new String[]{"Blue", "#4d8dff"},
            new String[]{"Cyan", "#00d1ff"}, new String[]{"Teal", "#00bfa5"}, new String[]{"Green", "#3ddc97"},
            new String[]{"Lime", "#a6e35b"}, new String[]{"Yellow", "#ffc857"}, new String[]{"Orange", "#ff7a45"},
            new String[]{"Red", "#ff5a5a"}, new String[]{"Pink", "#ff5ca8"}, new String[]{"Magenta", "#d45cff"},
            new String[]{"Lavender", "#c9b8ff"}, new String[]{"Sky", "#9be7ff"}, new String[]{"White", "#f2f5ff"},
            new String[]{"Grey", "#8a94b8"});

    /** Gradient presets: name, from, to. */
    private static final List<String[]> PRESETS = List.of(
            new String[]{"Nebula", "#7c5cff", "#00d1ff"}, new String[]{"Sunset", "#ff5ca8", "#ffc857"},
            new String[]{"Aurora", "#3ddc97", "#00a3d9"}, new String[]{"Fire", "#ff5a5a", "#ffd84d"},
            new String[]{"Ocean", "#4d8dff", "#00e5c0"}, new String[]{"Violet", "#c9b8ff", "#5b3fe0"},
            new String[]{"Candy", "#d45cff", "#9be7ff"}, new String[]{"Mono", "#f2f5ff", "#5a6285"});

    private final MapCanvas canvas;
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final LevelColors lc;
    private final int levelCount;
    private final int rows;
    private String mode;
    private int activeLevel;
    private boolean toActive;
    private boolean updating;

    private final ToggleGroup modeGroup = new ToggleGroup();
    private final ToggleButton branchMode = new ToggleButton(tr("By branch"));
    private final ToggleButton levelMode = new ToggleButton(tr("By level"));
    private final ToggleButton gradientMode = new ToggleButton(tr("Gradient"));
    private final List<ToggleButton> levelButtons = new ArrayList<>();
    private final List<Rectangle> levelSwatches = new ArrayList<>();
    private final Label stepsInfo = new Label();
    private final ToggleButton fromStop = new ToggleButton(tr("From"));
    private final ToggleButton toStop = new ToggleButton(tr("To"));
    private final Rectangle fromSwatch = new Rectangle(34, 18), toSwatch = new Rectangle(34, 18);
    private final Canvas gradientBar = new Canvas(300, 26);
    private final ColorPicker picker = new ColorPicker();
    private final VBox gradientSection = new VBox(8);
    private final Button themeColors = new Button(tr("Theme colors"));
    private final Label hint = new Label();

    private LevelColorsDialog(MapCanvas canvas, Window owner) {
        this.canvas = canvas;
        levelCount = canvas.levelCount();
        rows = LevelColors.steps(levelCount);
        LevelColors current = canvas.getLevelColors();
        mode = current == null ? BRANCH : current.mode;
        lc = current != null ? current : new LevelColors();
        if (current == null) lc.colors = canvas.themeLevelColors(rows);
        while (lc.colors.size() < rows) { // new levels start with the colour of the deepest one set so far
            lc.colors.add(lc.colors.isEmpty() ? canvas.themeLevelColors(1).get(0) : lc.colors.get(lc.colors.size() - 1));
        }

        SpaceTheme.style(dialog);
        dialog.setTitle(tr("Topic colors"));
        dialog.initOwner(owner);
        dialog.getDialogPane().getStyleClass().add("bg-dialog");
        ButtonType apply = new ButtonType(tr("Apply"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, apply);
        dialog.getDialogPane().setContent(build());
        dialog.setResultConverter(b -> b);
        refreshControls();
        dialog.showAndWait().ifPresentOrElse(r -> {
            if (r == apply) canvas.setLevelColors(BRANCH.equals(mode) ? null : result());
            else canvas.cancelLevelColorsPreview();
        }, canvas::cancelLevelColorsPreview);
    }

    public static void show(MapCanvas canvas, Window owner) {
        new LevelColorsDialog(canvas, owner);
    }

    // ------------------------------------------------------------------------------------------ layout

    private Node build() {
        for (ToggleButton t : List.of(branchMode, levelMode, gradientMode)) {
            t.setToggleGroup(modeGroup);
            t.setFocusTraversable(false);
        }
        branchMode.setUserData(BRANCH);
        levelMode.setUserData(LevelColors.LEVELS);
        gradientMode.setUserData(LevelColors.GRADIENT);
        branchMode.setTooltip(new Tooltip(tr("Every main topic and its subtopics get one colour of the theme")));
        levelMode.setTooltip(new Tooltip(tr("Every level (layer) of the tree gets its own colour")));
        gradientMode.setTooltip(new Tooltip(tr("The levels take their colours step by step from a gradient")));
        modeGroup.selectedToggleProperty().addListener((o, a, t) -> {
            if (t == null) {
                if (a != null) a.setSelected(true);
                return;
            }
            if (updating) return;
            mode = (String) t.getUserData();
            if (!BRANCH.equals(mode)) lc.mode = mode;
            changed();
        });
        HBox modes = new HBox(6, branchMode, levelMode, gradientMode);

        // one row per level
        ToggleGroup levelGroup = new ToggleGroup();
        VBox levelList = new VBox(4);
        for (int i = 0; i < rows; i++) {
            int level = i;
            Rectangle sw = new Rectangle(30, 16);
            sw.setArcWidth(6);
            sw.setArcHeight(6);
            sw.setStroke(Color.rgb(255, 255, 255, 0.35));
            String name = trf("Level %d", i + 1) + (i == 0 ? " · " + tr("central topic") : i == 1 ? " · " + tr("main topics") : i == 2 ? " · " + tr("subtopics") : "");
            ToggleButton b = new ToggleButton(name + (i >= levelCount ? "  (" + tr("no topics yet") + ")" : ""), sw);
            b.setToggleGroup(levelGroup);
            b.getStyleClass().add("bg-stop");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setFocusTraversable(false);
            b.setOnAction(e -> {
                activeLevel = level;
                refreshControls();
            });
            levelButtons.add(b);
            levelSwatches.add(sw);
            levelList.getChildren().add(b);
        }
        ScrollPane levelScroll = new ScrollPane(levelList);
        levelScroll.setFitToWidth(true);
        levelScroll.setPrefViewportHeight(Math.min(rows, 8) * 34);
        levelScroll.getStyleClass().add("level-scroll");
        stepsInfo.getStyleClass().add("hint");
        stepsInfo.setWrapText(true);
        themeColors.getStyleClass().add("small-button");
        themeColors.setTooltip(new Tooltip(tr("Start again from the colours of the theme")));
        themeColors.setOnAction(e -> {
            lc.colors = canvas.themeLevelColors(rows);
            if (BRANCH.equals(mode)) {
                mode = LevelColors.LEVELS;
                lc.mode = mode;
            }
            changed();
        });

        // palette and custom colour: for the selected level, or the selected end of the gradient
        FlowPane palette = new FlowPane(5, 5);
        palette.setPrefWrapLength(330);
        for (String[] c : PALETTE) {
            Button b = new Button();
            b.getStyleClass().add("rel-swatch");
            b.setStyle("-fx-background-color: " + c[1] + ";");
            b.setTooltip(new Tooltip(tr(c[0])));
            b.setFocusTraversable(false);
            b.setOnAction(e -> setActiveColor(c[1]));
            palette.getChildren().add(b);
        }
        picker.getStyleClass().add("rel-color-picker");
        picker.setOnAction(e -> {
            if (!updating && picker.getValue() != null) setActiveColor(SpaceTheme.hex(picker.getValue()));
        });
        HBox custom = new HBox(8, new Label(tr("Custom:")), picker);
        custom.setAlignment(Pos.CENTER_LEFT);

        // gradient
        setupStop(fromStop, fromSwatch, false);
        setupStop(toStop, toSwatch, true);
        Button swap = new Button("⇄");
        swap.getStyleClass().add("small-button");
        swap.setTooltip(new Tooltip(tr("Swap the two colours")));
        swap.setOnAction(e -> {
            String c = lc.from;
            lc.from = lc.to;
            lc.to = c;
            changed();
        });
        HBox stops = new HBox(8, fromStop, swap, toStop);
        stops.setAlignment(Pos.CENTER_LEFT);
        FlowPane presets = new FlowPane(6, 6);
        for (String[] p : PRESETS) {
            Canvas sw = new Canvas(40, 20);
            sw.getGraphicsContext2D().setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web(p[1])), new Stop(1, Color.web(p[2]))));
            sw.getGraphicsContext2D().fillRoundRect(0, 0, 40, 20, 6, 6);
            Button b = new Button(null, sw);
            b.getStyleClass().addAll("marker-btn", "bg-preset");
            b.setTooltip(new Tooltip(tr(p[0])));
            b.setFocusTraversable(false);
            b.setOnAction(e -> {
                lc.from = p[1];
                lc.to = p[2];
                if (!LevelColors.GRADIENT.equals(mode)) {
                    mode = LevelColors.GRADIENT;
                    lc.mode = mode;
                }
                changed();
            });
            presets.getChildren().add(b);
        }
        gradientSection.getChildren().addAll(section(tr("Gradient")), stops, gradientBar, section(tr("Presets")), presets);

        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        for (Label l : List.of(hint, stepsInfo)) { // wrap to full height instead of ending with "…"
            l.setMinHeight(Region.USE_PREF_SIZE);
            l.setMaxWidth(330);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox levelHeader = new HBox(8, section(tr("Levels")), spacer, themeColors);
        levelHeader.setAlignment(Pos.CENTER_LEFT);
        VBox left = new VBox(10, section(tr("Color topics")), modes, hint, levelHeader, levelScroll, stepsInfo);
        left.setPrefWidth(330);
        VBox right = new VBox(10, gradientSection, section(tr("Colors")), palette, custom);
        right.setPrefWidth(330);
        GridPane grid = new GridPane();
        grid.setHgap(22);
        grid.add(left, 0, 0);
        grid.add(right, 1, 0);
        grid.setPadding(new Insets(4, 4, 0, 4));
        return grid;
    }

    private void setupStop(ToggleButton stop, Rectangle swatch, boolean to) {
        swatch.setArcWidth(6);
        swatch.setArcHeight(6);
        swatch.setStroke(Color.rgb(255, 255, 255, 0.35));
        stop.setGraphic(swatch);
        stop.getStyleClass().add("bg-stop");
        stop.setFocusTraversable(false);
        stop.setOnAction(e -> {
            toActive = to;
            if (!LevelColors.GRADIENT.equals(mode)) {
                mode = LevelColors.GRADIENT;
                lc.mode = mode;
                changed();
            } else {
                refreshControls();
            }
        });
    }

    private static Label section(String text) {
        Label l = new Label(text.toUpperCase());
        l.getStyleClass().add("section-title");
        return l;
    }

    // ------------------------------------------------------------------------------------------ behaviour

    private void setActiveColor(String hex) {
        if (LevelColors.GRADIENT.equals(mode)) {
            if (toActive) lc.to = hex;
            else lc.from = hex;
        } else {
            if (BRANCH.equals(mode)) { // picking a colour switches to colours by level
                mode = LevelColors.LEVELS;
                lc.mode = mode;
            }
            lc.colors.set(activeLevel, hex);
        }
        changed();
    }

    private void changed() {
        canvas.previewLevelColors(BRANCH.equals(mode) ? null : result());
        refreshControls();
    }

    private LevelColors result() {
        LevelColors r = lc.copy();
        r.mode = BRANCH.equals(mode) ? LevelColors.LEVELS : mode;
        r.repair();
        return r;
    }

    private void refreshControls() {
        updating = true;
        try {
            boolean branch = BRANCH.equals(mode), gradient = LevelColors.GRADIENT.equals(mode);
            (branch ? branchMode : gradient ? gradientMode : levelMode).setSelected(true);
            LevelColors shown = result();
            for (int i = 0; i < rows; i++) {
                levelSwatches.get(i).setFill(Color.web(shown.colorOf(i, levelCount)));
                ToggleButton b = levelButtons.get(i);
                b.setSelected(!gradient && i == activeLevel);
                b.setDisable(gradient);
                b.setOpacity(branch ? 0.55 : i >= levelCount ? 0.7 : 1);
            }
            fromStop.setSelected(gradient && !toActive);
            toStop.setSelected(gradient && toActive);
            fromSwatch.setFill(Color.web(lc.from));
            toSwatch.setFill(Color.web(lc.to));
            gradientSection.setOpacity(gradient ? 1 : 0.6);
            paintGradientBar(shown);
            picker.setValue(Color.web(gradient ? (toActive ? lc.to : lc.from) : lc.colors.get(activeLevel)));
            int steps = LevelColors.steps(levelCount);
            String levels = com.timeron.brainstorm.I18n.plural(levelCount, "%d level", "%d levels");
            stepsInfo.setText(gradient
                    ? (levelCount > LevelColors.GRADIENT_STEPS
                    ? trf("The gradient is divided into %d colours – one per level, because the map has %s. Level 1 takes the first colour, the deepest level the last one.", steps, levels)
                    : trf("The gradient is divided into %d colours (the map has %s). Level 1 takes the first colour, level 6 the last one.", steps, levels))
                    : trf("The map has %s. Deeper levels added later use the colour of the last level.", levels));
            hint.setText(branch
                    ? tr("Topics are coloured by branch, with the theme's colours. Choose “By level” or “Gradient” to colour them by layer.")
                    : gradient ? tr("Click “From” or “To”, then a colour of the palette (or Custom). Each level takes one step of the gradient.")
                    : tr("Click a level, then a colour of the palette (or Custom)."));
        } finally {
            updating = false;
        }
    }

    /** The gradient with its steps marked: one tick per level colour. */
    private void paintGradientBar(LevelColors shown) {
        GraphicsContext g = gradientBar.getGraphicsContext2D();
        double w = gradientBar.getWidth(), h = gradientBar.getHeight();
        g.clearRect(0, 0, w, h);
        int n = LevelColors.steps(levelCount);
        double cell = w / n;
        for (int i = 0; i < n; i++) { // stepped colours, as the topics get them
            LevelColors gr = shown.copy();
            gr.mode = LevelColors.GRADIENT;
            g.setFill(Color.web(gr.colorOf(i, levelCount)));
            g.fillRect(i * cell, 0, Math.ceil(cell), h);
            g.setFill(Color.rgb(0, 0, 0, 0.55));
            g.fillText(Integer.toString(i + 1), i * cell + 4, h - 7);
        }
        g.setStroke(Color.rgb(255, 255, 255, 0.35));
        g.strokeRoundRect(0.5, 0.5, w - 1, h - 1, 6, 6);
    }
}
