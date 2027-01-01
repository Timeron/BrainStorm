package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.model.Topic;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Effect;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Visual representation of one topic: image, markers, title, note/link icons and labels. */
class TopicView extends VBox {
    enum Kind { ROOT, MAIN, SUB, FLOATING, SUMMARY }

    static final String NOTES_ICON = "M4 1.5h6l3 3v10H4z M10 1.5v3h3 M6 7.5h5 M6 10h5 M6 12.5h3";
    static final String IMPORT_ICON = "M2.5 9.5v4h11v-4 M8 1.5v8 M5 6.5l3 3 3-3";
    static final String MISSING_ICON = "M8 1.8L14.6 13.7H1.4Z M8 6v3.6 M8 11.6v.2";
    static final String LINK_ICON = "M6.5 9.5l3-3 M8 4.5l1.5-1.5a2.5 2.5 0 0 1 3.5 3.5L11.5 8 M8 11.5L6.5 13a2.5 2.5 0 0 1-3.5-3.5L4.5 8";

    private static final BorderStrokeStyle DASHED = new BorderStrokeStyle(StrokeType.INSIDE, StrokeLineJoin.MITER,
            StrokeLineCap.BUTT, 10, 0, List.of(6.0, 4.0));

    private final Topic topic;
    private final Kind kind;
    private final Color color;
    private final MapTheme theme;
    private final double fontSize;
    private final FontWeight weight;
    private boolean selected, dropTarget;

    /** true: the colour comes from the map's level colours, so the central topic and subtopics show it too. */
    private final boolean levelColored;

    TopicView(Topic topic, Kind kind, Color color, Image illustration, MapTheme theme) {
        this(topic, kind, color, illustration, theme, false, null);
    }

    /** @param stickerInk pencil colour of a sketched sticker; null = the sticker in colour */
    TopicView(Topic topic, Kind kind, Color color, Image illustration, MapTheme theme, boolean levelColored, Color stickerInk) {
        this.levelColored = levelColored;
        this.topic = topic;
        this.kind = kind;
        this.color = color;
        this.theme = theme;
        this.fontSize = switch (kind) {
            case ROOT -> theme.rootFontSize;
            case MAIN -> 15;
            case FLOATING -> 14;
            default -> 13;
        };
        this.weight = switch (kind) {
            case ROOT -> FontWeight.BOLD;
            case MAIN -> theme.solidMain ? FontWeight.BOLD : FontWeight.SEMI_BOLD;
            case FLOATING -> FontWeight.SEMI_BOLD;
            default -> FontWeight.NORMAL;
        };

        setUserData(new Hit(Hit.Kind.TOPIC, topic.id));
        if (theme.sketch) {
            outline.setManaged(false);
            outline.setMouseTransparent(true);
            getChildren().add(outline);
        }
        setAlignment(Pos.CENTER);
        setSpacing(kind == Kind.ROOT ? 6 : 4);
        setPickOnBounds(true);
        setPadding(switch (kind) {
            case ROOT -> new Insets(14, 28, 14, 28);
            case MAIN -> new Insets(8, 16, 8, 16);
            case FLOATING -> new Insets(8, 14, 8, 14);
            default -> new Insets(5, 10, 5, 10);
        });

        // sticker or imported illustration
        if (topic.sticker != null) {
            ImageView iv = new ImageView(Stickers.image(topic.sticker, stickerInk));
            iv.setFitWidth(kind == Kind.ROOT ? 64 : 52);
            iv.setFitHeight(kind == Kind.ROOT ? 64 : 52);
            iv.setPreserveRatio(true); // the user's own stickers need not be square
            iv.setSmooth(true);
            getChildren().add(iv);
        } else if (illustration != null) {
            ImageView iv = new ImageView(illustration); // already at most 50 px
            iv.setSmooth(true);
            getChildren().add(iv);
        }

        HBox row = new HBox(5);
        row.setAlignment(Pos.CENTER);
        double markerSize = kind == Kind.ROOT ? 22 : (kind == Kind.MAIN ? 18 : 16);
        for (String m : topic.markers) {
            ImageView mv = new ImageView(Markers.image(m));
            mv.setFitWidth(markerSize);
            mv.setFitHeight(markerSize);
            mv.setSmooth(true);
            mv.setUserData(new Hit(Hit.Kind.MARKER, topic.id + "|" + m));
            mv.setCursor(Cursor.HAND);
            Tooltip.install(mv, tooltip(Markers.nameOf(m) + tr("  (click to change)")));
            row.getChildren().add(mv);
        }

        Label title = new Label(topic.title == null || topic.title.isEmpty() ? " " : topic.title);
        title.setWrapText(true);
        title.setTextAlignment(TextAlignment.CENTER);
        title.setAlignment(Pos.CENTER);
        title.setStyle(fontCss() + "-fx-text-fill: " + SpaceTheme.css(textColor()) + ";");
        double maxWidth = kind == Kind.ROOT ? 320 : 240;
        Text probe = new Text(title.getText());
        probe.setFont(Font.font(theme.fontFamily, weight, fontSize));
        if (probe.getLayoutBounds().getWidth() > maxWidth) title.setPrefWidth(maxWidth);
        title.setMinHeight(Region.USE_PREF_SIZE);
        title.setMinWidth(Region.USE_PREF_SIZE);
        row.getChildren().add(title);

        if (topic.hasNoteContent()) {
            String text = topic.hasNotes() ? (topic.notes.length() > 600 ? topic.notes.substring(0, 600) + "…" : topic.notes) : "";
            int pics = topic.noteImages.size();
            if (pics > 0) text += (text.isEmpty() ? "" : "\n\n") + "+ " + com.timeron.brainstorm.I18n.plural(pics, "%d picture", "%d pictures");
            row.getChildren().add(icon(NOTES_ICON, new Hit(Hit.Kind.NOTES, topic.id), text + tr("\n(click to open the notes)")));
        }
        if (topic.hasLink()) {
            String text = topic.link.startsWith("topic:") ? tr("Go to linked topic") : topic.link;
            row.getChildren().add(icon(LINK_ICON, new Hit(Hit.Kind.LINK, topic.id), text + tr("\n(click to open)")));
        }
        if (topic.importFile != null) { // this topic shows another map, read-only
            String file = com.timeron.brainstorm.io.MapImports.fileName(topic);
            Node badge = topic.importMissing
                    ? icon(MISSING_ICON, new Hit(Hit.Kind.TOPIC, topic.id), trf("Imported from %s – the file cannot be found. Right-click → Find the imported file…", topic.importFile))
                    : icon(IMPORT_ICON, new Hit(Hit.Kind.TOPIC, topic.id), trf("Imported from %s – read-only, updated whenever this map is opened.", topic.importFile));
            if (topic.importMissing && badge instanceof StackPane sp && sp.getChildren().get(0) instanceof SVGPath p) p.setStroke(Color.web("#ff6b6b"));
            row.getChildren().add(0, badge);
        }
        getChildren().add(row);

        // labels are drawn by MapCanvas, centred on the bottom edge of the topic
        restyle();
    }

    Topic topic() {
        return topic;
    }

    // ------------------------------------------------------------------ pencil outline

    private final javafx.scene.Group outline = new javafx.scene.Group();
    private double outlineRadius, outlineW = -1, outlineH = -1;

    /** Level of the topic in the tree (0 = central topic), for the pencil's line width. */
    private int level() {
        return switch (kind) {
            case ROOT -> 0;
            case MAIN, FLOATING -> 1;
            case SUMMARY -> 2;
            default -> Math.max(2, topic.depth());
        };
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (!theme.sketch) return;
        double w = getWidth(), h = getHeight();
        if (w == outlineW && h == outlineH) return;
        outlineW = w;
        outlineH = h;
        Color c = levelColored ? color.darker() : kind == Kind.ROOT ? theme.rootStroke : theme.line(color);
        outline.getChildren().setAll(Sketch.roundedRect(w, h, outlineRadius, topic.id.hashCode(), c, Sketch.width(level())));
    }

    Kind kind() {
        return kind;
    }

    String fontCss() {
        String w = switch (weight) {
            case BOLD -> "bold";
            case SEMI_BOLD -> "600";
            default -> "normal";
        };
        return String.format(Locale.ROOT, "-fx-font-family: '%s'; -fx-font-size: %.0fpx; -fx-font-weight: %s;", theme.fontFamily, fontSize, w);
    }

    void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            restyle();
        }
    }

    void setDropTarget(boolean dropTarget) {
        if (this.dropTarget != dropTarget) {
            this.dropTarget = dropTarget;
            restyle();
        }
    }

    private Color textColor() {
        return switch (kind) {
            case ROOT -> levelColored ? theme.textOn(color) : theme.rootText;
            case SUB -> levelColored && theme.solidMain ? theme.textOn(SpaceTheme.mix(color, theme.background, 0.22)) : theme.text;
            case MAIN -> theme.solidMain ? theme.textOn(color) : theme.text;
            default -> theme.text;
        };
    }

    private void restyle() {
        double radius = switch (kind) {
            case ROOT -> theme.rootRadius;
            case MAIN, FLOATING -> theme.mainRadius;
            default -> theme.subRadius;
        };
        CornerRadii r = new CornerRadii(radius);
        Paint fill;
        Paint stroke;
        double width;
        BorderStrokeStyle style = BorderStrokeStyle.SOLID;
        Effect fx = null;
        switch (kind) {
            case ROOT -> {
                if (levelColored) {
                    fill = new javafx.scene.paint.LinearGradient(0, 0, 1, 1, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
                            new javafx.scene.paint.Stop(0, SpaceTheme.mix(color, Color.WHITE, 0.82)),
                            new javafx.scene.paint.Stop(1, SpaceTheme.mix(color, Color.BLACK, 0.78)));
                    stroke = SpaceTheme.mix(color, Color.WHITE, 0.55);
                } else {
                    fill = theme.rootFill;
                    stroke = theme.rootStroke;
                }
                width = 2;
                if (theme.glow) fx = glow(levelColored ? color : Color.web("#8f6bff"), 36, 0.3);
            }
            case MAIN -> {
                fill = theme.solidMain ? color : SpaceTheme.mix(color, theme.background, 0.30);
                stroke = theme.solidMain ? Color.TRANSPARENT : color;
                width = 1.8;
                if (theme.glow) fx = glow(color, 16, 0.12);
            }
            case FLOATING -> {
                fill = SpaceTheme.mix(color, theme.background, theme.solidMain ? 0.30 : 0.18);
                stroke = color;
                width = 1.6;
                style = DASHED;
                if (theme.glow) fx = glow(color, 12, 0.1);
            }
            case SUMMARY -> {
                fill = SpaceTheme.mix(color, theme.background, 0.20);
                stroke = color;
                width = 1.4;
            }
            default -> {
                if (levelColored) { // the level's colour must be visible on every subtopic
                    fill = SpaceTheme.mix(color, theme.background, 0.22);
                    stroke = SpaceTheme.alpha(color, 0.85);
                } else {
                    fill = theme.subFill;
                    stroke = theme.subBorder ? SpaceTheme.alpha(color, 0.75) : Color.TRANSPARENT;
                }
                width = 1.2;
            }
        }
        if (theme.sketch) { // the outline is drawn by hand (see layoutChildren); paper shows through
            fill = kind == Kind.ROOT ? theme.rootFill : theme.subFill;
            if (levelColored) fill = SpaceTheme.mix(color, theme.background, kind == Kind.ROOT ? 0.22 : 0.12);
            stroke = Color.TRANSPARENT;
            style = BorderStrokeStyle.SOLID;
            fx = null;
            outlineRadius = radius;
        }
        List<BorderStroke> strokes = new ArrayList<>();
        strokes.add(new BorderStroke(stroke, style, r, new BorderWidths(width)));
        if (selected || dropTarget) {
            Color c = dropTarget ? theme.drop : theme.selection;
            // drawn outside the box (negative insets) so the layout size does not change
            strokes.add(new BorderStroke(c, BorderStrokeStyle.SOLID, new CornerRadii(radius + 4), new BorderWidths(2.2), new Insets(-5)));
            fx = theme.glow ? glow(c, 22, 0.25) : glow(c, 10, 0.1);
        }
        setBackground(new Background(new BackgroundFill(fill, r, Insets.EMPTY)));
        setBorder(new Border(strokes.toArray(BorderStroke[]::new)));
        setEffect(fx);
    }

    private static DropShadow glow(Color c, double radius, double spread) {
        return new DropShadow(BlurType.GAUSSIAN, SpaceTheme.alpha(c, 0.7), radius, spread, 0, 0);
    }

    private Node icon(String svg, Hit hit, String tip) {
        SVGPath p = new SVGPath();
        p.setContent(svg);
        p.setFill(null);
        p.setStroke(theme.iconColor);
        p.setStrokeWidth(1.3);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        StackPane box = new StackPane(p);
        box.setMinSize(18, 18);
        box.setPrefSize(18, 18);
        box.setMaxSize(18, 18);
        box.setPickOnBounds(true);
        box.setUserData(hit);
        box.setCursor(Cursor.HAND);
        Tooltip.install(box, tooltip(tip));
        return box;
    }

    private static Tooltip tooltip(String text) {
        Tooltip t = new Tooltip(text);
        t.setWrapText(true);
        t.setMaxWidth(360);
        t.setShowDelay(Duration.millis(250));
        return t;
    }
}
