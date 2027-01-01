package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.model.MapBackground;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Window;

import java.util.List;

/**
 * "Map background": the theme's background, a colour from the palette, or a linear gradient whose axis
 * angle and offset can be set. Every change is shown on the map at once; Apply stores it (one undo step),
 * Cancel restores the previous look.
 */
public final class BackgroundDialog {
    private static final String THEME = "theme";

    /** Background palette: name and colour. */
    private static final List<String[]> PALETTE = List.of(
            new String[]{"Night", "#050818"}, new String[]{"Deep space", "#0b1024"}, new String[]{"Indigo", "#1b1550"},
            new String[]{"Plum", "#2a0f3d"}, new String[]{"Wine", "#3b0d1f"}, new String[]{"Deep sea", "#0b2536"},
            new String[]{"Teal", "#0d3b3b"}, new String[]{"Forest", "#0f3d2e"}, new String[]{"Charcoal", "#1c1c22"},
            new String[]{"Slate", "#2e3440"}, new String[]{"Violet", "#7c5cff"}, new String[]{"Sky", "#00a3d9"},
            new String[]{"Pink", "#ff5fa8"}, new String[]{"Orange", "#ff9a3c"}, new String[]{"White", "#ffffff"},
            new String[]{"Paper", "#f4f1ea"}, new String[]{"Ice", "#e8f1fb"}, new String[]{"Mint", "#eef7ee"},
            new String[]{"Cream", "#fdf0e0"}, new String[]{"Blush", "#fde8ef"});

    /** Gradient presets: name, from, to, angle, offset. */
    private static final List<Object[]> PRESETS = List.of(
            new Object[]{"Nebula", "#1b1550", "#050818", 90.0, 0.0},
            new Object[]{"Ocean", "#0b3d5c", "#04121c", 90.0, 0.0},
            new Object[]{"Aurora", "#0f3d2e", "#1b1550", 135.0, 0.0},
            new Object[]{"Dusk", "#2a0f3d", "#0b2536", 45.0, 0.0},
            new Object[]{"Sunset", "#ff9a3c", "#3b0d1f", 90.0, -40.0},
            new Object[]{"Steel", "#2e3440", "#0b1024", 135.0, 20.0},
            new Object[]{"Sky", "#e8f1fb", "#ffffff", 90.0, 0.0},
            new Object[]{"Paper", "#ffffff", "#f4f1ea", 45.0, 0.0});

    private final MapCanvas canvas;
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final MapBackground bg;
    private String mode;
    private boolean secondActive;
    private boolean updating;

    private final ToggleGroup modeGroup = new ToggleGroup();
    private final ToggleButton themeMode = new ToggleButton(tr("Theme"));
    private final ToggleButton solidMode = new ToggleButton(tr("Solid color"));
    private final ToggleButton gradientMode = new ToggleButton(tr("Gradient"));
    private final Canvas preview = new Canvas(360, 150);
    private final Starfield stars = new Starfield(7L);
    private final ToggleButton fromStop = new ToggleButton();
    private final ToggleButton toStop = new ToggleButton();
    private final Rectangle fromSwatch = new Rectangle(34, 18), toSwatch = new Rectangle(34, 18);
    private final Button swap = new Button("⇄");
    private final ColorPicker picker = new ColorPicker();
    private final Slider angle = new Slider(0, 360, 90);
    private final TextField angleField = new TextField();
    private final Canvas dial = new Canvas(46, 46);
    private final Slider offset = new Slider(-100, 100, 0);
    private final Label offsetValue = new Label();
    private final CheckBox starsBox = new CheckBox(tr("Stars over the background"));
    private final VBox colorSection = new VBox(8);
    private final VBox gradientSection = new VBox(8);
    private final Label hint = new Label();

    private BackgroundDialog(MapCanvas canvas, Window owner) {
        this.canvas = canvas;
        MapBackground current = canvas.getMapBackground();
        mode = current == null ? THEME : current.mode;
        bg = current != null ? current : defaults(canvas.getTheme());

        SpaceTheme.style(dialog);
        dialog.setTitle(tr("Map background"));
        dialog.initOwner(owner);
        dialog.getDialogPane().getStyleClass().add("bg-dialog");
        ButtonType apply = new ButtonType(tr("Apply"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, apply);
        dialog.getDialogPane().setContent(build());
        dialog.setResultConverter(b -> b);
        refreshControls();
        dialog.showAndWait().ifPresentOrElse(r -> {
            if (r == apply) canvas.setMapBackground(THEME.equals(mode) ? null : result());
            else canvas.cancelBackgroundPreview();
        }, canvas::cancelBackgroundPreview);
    }

    /** Opens the dialog (modal); the map shows every change live. */
    public static void show(MapCanvas canvas, Window owner) {
        new BackgroundDialog(canvas, owner);
    }

    private static MapBackground defaults(MapTheme theme) {
        MapBackground b = new MapBackground();
        Color base = theme.background();
        b.color1 = SpaceTheme.hex(SpaceTheme.mix(base, Color.web("#7c5cff"), 0.25));
        b.color2 = SpaceTheme.hex(base);
        b.stars = theme.starfield;
        return b;
    }

    // ------------------------------------------------------------------------------------------ layout

    private Node build() {
        for (ToggleButton t : List.of(themeMode, solidMode, gradientMode)) {
            t.setToggleGroup(modeGroup);
            t.getStyleClass().add("bg-mode");
            t.setFocusTraversable(false);
        }
        themeMode.setUserData(THEME);
        solidMode.setUserData(MapBackground.SOLID);
        gradientMode.setUserData(MapBackground.GRADIENT);
        themeMode.setTooltip(new Tooltip(tr("The background of the map's theme (the starry sky of Space)")));
        modeGroup.selectedToggleProperty().addListener((o, a, t) -> {
            if (t == null) { // keep one mode selected
                if (a != null) a.setSelected(true);
                return;
            }
            if (updating) return;
            mode = (String) t.getUserData();
            if (!THEME.equals(mode)) bg.mode = mode;
            if (!MapBackground.GRADIENT.equals(mode)) secondActive = false;
            changed();
        });
        HBox modes = new HBox(6, themeMode, solidMode, gradientMode);

        StackPane previewBox = new StackPane(preview);
        previewBox.getStyleClass().add("bg-preview");
        Rectangle clip = new Rectangle(360, 150);
        clip.setArcWidth(14);
        clip.setArcHeight(14);
        preview.setClip(clip);

        // colour stops + palette + custom colour
        setupStop(fromStop, fromSwatch, false);
        setupStop(toStop, toSwatch, true);
        swap.getStyleClass().add("small-button");
        swap.setTooltip(new Tooltip(tr("Swap the two colours")));
        swap.setOnAction(e -> {
            String c = bg.color1;
            bg.color1 = bg.color2;
            bg.color2 = c;
            changed();
        });
        HBox stops = new HBox(8, fromStop, swap, toStop);
        stops.setAlignment(Pos.CENTER_LEFT);

        FlowPane palette = new FlowPane(5, 5);
        palette.setPrefWrapLength(360);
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
        colorSection.getChildren().addAll(section(tr("Colors")), stops, palette, custom);

        // gradient: presets, angle, offset
        FlowPane presets = new FlowPane(6, 6);
        for (Object[] p : PRESETS) {
            MapBackground pb = new MapBackground();
            pb.mode = MapBackground.GRADIENT;
            pb.color1 = (String) p[1];
            pb.color2 = (String) p[2];
            pb.angle = (Double) p[3];
            pb.offset = (Double) p[4];
            Canvas sw = new Canvas(40, 24);
            sw.getGraphicsContext2D().setFill(BackgroundPainter.paint(pb, 40, 24));
            sw.getGraphicsContext2D().fillRoundRect(0, 0, 40, 24, 6, 6);
            Button b = new Button(null, sw);
            b.getStyleClass().addAll("marker-btn", "bg-preset");
            b.setTooltip(new Tooltip(tr((String) p[0])));
            b.setFocusTraversable(false);
            b.setOnAction(e -> {
                bg.color1 = pb.color1;
                bg.color2 = pb.color2;
                bg.angle = pb.angle;
                bg.offset = pb.offset;
                changed();
            });
            presets.getChildren().add(b);
        }

        angle.setMajorTickUnit(45);
        angle.setBlockIncrement(5);
        HBox.setHgrow(angle, Priority.ALWAYS);
        angle.valueProperty().addListener((o, a, v) -> {
            if (updating) return;
            bg.angle = Math.round(v.doubleValue());
            changed();
        });
        angleField.setPrefColumnCount(4);
        angleField.setTooltip(new Tooltip(tr("Angle of the gradient axis in degrees (0 = left → right, 90 = top → bottom)")));
        angleField.setOnAction(e -> commitAngleField());
        angleField.focusedProperty().addListener((o, a, f) -> {
            if (!f) commitAngleField();
        });
        dial.getStyleClass().add("bg-dial");
        Tooltip.install(dial, new Tooltip(tr("Drag to turn the gradient axis (Shift: steps of 15°)")));
        dial.setOnMousePressed(this::onDial);
        dial.setOnMouseDragged(this::onDial);
        dial.setCursor(javafx.scene.Cursor.HAND);
        HBox angleRow = new HBox(10, dial, angle, angleField, new Label("°"));
        angleRow.setAlignment(Pos.CENTER_LEFT);

        offset.setMajorTickUnit(50);
        offset.setBlockIncrement(5);
        HBox.setHgrow(offset, Priority.ALWAYS);
        offset.valueProperty().addListener((o, a, v) -> {
            if (updating) return;
            bg.offset = Math.round(v.doubleValue());
            changed();
        });
        offsetValue.setMinWidth(52);
        Button centre = new Button("0");
        centre.getStyleClass().add("small-button");
        centre.setTooltip(new Tooltip(tr("Colours meet in the middle")));
        centre.setOnAction(e -> {
            bg.offset = 0;
            changed();
        });
        HBox offsetRow = new HBox(10, offset, offsetValue, centre);
        offsetRow.setAlignment(Pos.CENTER_LEFT);
        Label offsetHint = new Label(tr("Moves the point where the colours meet along the axis: negative values give more of the second colour, positive more of the first."));
        offsetHint.getStyleClass().add("hint");
        offsetHint.setWrapText(true);

        gradientSection.getChildren().addAll(
                section(tr("Presets")), presets,
                section(tr("Angle of the axis")), angleRow,
                section(tr("Offset")), offsetRow, offsetHint);

        starsBox.setOnAction(e -> {
            if (updating) return;
            bg.stars = starsBox.isSelected();
            changed();
        });

        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        VBox left = new VBox(10, section(tr("Background")), modes, previewBox, hint, colorSection, starsBox);
        left.setPrefWidth(372);
        VBox right = new VBox(8, gradientSection);
        right.setPrefWidth(330);
        GridPane grid = new GridPane();
        grid.setHgap(22);
        grid.add(left, 0, 0);
        grid.add(right, 1, 0);
        grid.setPadding(new Insets(4, 4, 0, 4));
        return grid;
    }

    private void setupStop(ToggleButton stop, Rectangle swatch, boolean second) {
        swatch.setArcWidth(6);
        swatch.setArcHeight(6);
        swatch.setStroke(Color.rgb(255, 255, 255, 0.35));
        stop.setGraphic(swatch);
        stop.getStyleClass().add("bg-stop");
        stop.setFocusTraversable(false);
        stop.setOnAction(e -> {
            secondActive = second;
            refreshControls();
        });
    }

    private static Label section(String text) {
        Label l = new Label(text.toUpperCase());
        l.getStyleClass().add("section-title");
        return l;
    }

    // ------------------------------------------------------------------------------------------ behaviour

    private void setActiveColor(String hex) {
        if (THEME.equals(mode)) { // picking a colour leaves the theme background
            mode = MapBackground.SOLID;
            bg.mode = mode;
        }
        if (secondActive && bg.isGradient()) bg.color2 = hex;
        else bg.color1 = hex;
        changed();
    }

    private void commitAngleField() {
        if (updating) return;
        try {
            double v = Double.parseDouble(angleField.getText().replace("°", "").replace(',', '.').strip());
            bg.angle = ((Math.round(v) % 360) + 360) % 360;
            changed();
        } catch (NumberFormatException ex) {
            refreshControls();
        }
    }

    private void onDial(MouseEvent e) {
        double a = Math.toDegrees(Math.atan2(e.getY() - dial.getHeight() / 2, e.getX() - dial.getWidth() / 2));
        double step = e.isShiftDown() ? 15 : 1;
        bg.angle = ((Math.round(a / step) * step) % 360 + 360) % 360;
        changed();
    }

    private void changed() {
        canvas.previewMapBackground(THEME.equals(mode) ? null : result());
        refreshControls();
    }

    private MapBackground result() {
        MapBackground r = bg.copy();
        r.mode = THEME.equals(mode) ? MapBackground.SOLID : mode;
        r.repair();
        return r;
    }

    private void refreshControls() {
        updating = true;
        try {
            boolean theme = THEME.equals(mode), gradient = MapBackground.GRADIENT.equals(mode);
            (theme ? themeMode : gradient ? gradientMode : solidMode).setSelected(true);
            gradientSection.setDisable(!gradient);
            gradientSection.setOpacity(gradient ? 1 : 0.45);
            toStop.setVisible(gradient);
            toStop.setManaged(gradient);
            swap.setVisible(gradient);
            swap.setManaged(gradient);
            fromStop.setText(gradient ? tr("From") : tr("Color"));
            toStop.setText(tr("To"));
            fromStop.setSelected(!secondActive || !gradient);
            toStop.setSelected(secondActive && gradient);
            fromSwatch.setFill(BackgroundPainter.color(bg.color1, Color.BLACK));
            toSwatch.setFill(BackgroundPainter.color(bg.color2, Color.BLACK));
            picker.setValue(BackgroundPainter.color(secondActive && gradient ? bg.color2 : bg.color1, Color.BLACK));
            angle.setValue(bg.angle);
            angleField.setText(Long.toString(Math.round(bg.angle)));
            offset.setValue(bg.offset);
            long off = Math.round(bg.offset);
            offsetValue.setText((off > 0 ? "+" : "") + off + " %");
            starsBox.setSelected(theme ? canvas.getTheme().starfield : bg.stars);
            starsBox.setDisable(theme);
            colorSection.setOpacity(theme ? 0.6 : 1);
            hint.setText(theme
                    ? tr("The map uses its theme's background. Pick a colour or a gradient to change it.")
                    : gradient ? tr("Click “From” or “To”, then a colour of the palette (or Custom) to set that end of the gradient.")
                    : tr("Click a colour of the palette, or choose any colour under Custom."));
            paintPreview();
            paintDial();
        } finally {
            updating = false;
        }
    }

    private void paintPreview() {
        GraphicsContext g = preview.getGraphicsContext2D();
        double w = preview.getWidth(), h = preview.getHeight();
        if (THEME.equals(mode)) canvas.getTheme().paintBackground(stars, g, w, h, 0, 0);
        else BackgroundPainter.paint(result(), stars, g, w, h, 0, 0);
        if (MapBackground.GRADIENT.equals(mode)) { // the axis and the point where the colours meet
            double a = Math.toRadians(bg.angle), dx = Math.cos(a), dy = Math.sin(a);
            double half = (Math.abs(w * dx) + Math.abs(h * dy)) / 2;
            double mx = w / 2 + dx * half * (bg.offset / 100.0), my = h / 2 + dy * half * (bg.offset / 100.0);
            g.setStroke(Color.rgb(255, 255, 255, 0.55));
            g.setLineWidth(1.2);
            g.setLineDashes(5, 4);
            g.strokeLine(w / 2 - dx * half, h / 2 - dy * half, w / 2 + dx * half, h / 2 + dy * half);
            g.setLineDashes((double[]) null);
            g.setFill(Color.WHITE);
            g.fillOval(mx - 4, my - 4, 8, 8);
            g.setStroke(Color.rgb(0, 0, 0, 0.5));
            g.strokeOval(mx - 4, my - 4, 8, 8);
        }
    }

    private void paintDial() {
        GraphicsContext g = dial.getGraphicsContext2D();
        double s = dial.getWidth(), c = s / 2, r = s / 2 - 3;
        g.clearRect(0, 0, s, s);
        g.setFill(Color.web("#121a3d"));
        g.fillOval(c - r, c - r, 2 * r, 2 * r);
        g.setStroke(Color.web("#3a4690"));
        g.setLineWidth(1.2);
        g.strokeOval(c - r, c - r, 2 * r, 2 * r);
        double a = Math.toRadians(bg.angle), dx = Math.cos(a), dy = Math.sin(a);
        g.setStroke(Color.web("#9b7bff"));
        g.setLineWidth(2);
        g.strokeLine(c - dx * (r - 4), c - dy * (r - 4), c + dx * (r - 4), c + dy * (r - 4));
        double tx = c + dx * (r - 4), ty = c + dy * (r - 4);
        g.setFill(Color.web("#ffd166"));
        g.fillOval(tx - 3.5, ty - 3.5, 7, 7);
    }
}
