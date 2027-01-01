package com.timeron.brainstorm.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;

import java.util.List;

/** Colour theme of a map. Stored in the map file as {@code MindMap.theme} (its id). */
public final class MapTheme {
    public enum Connector { CURVE, ELBOW }

    public final String id;
    public final String name;

    // canvas
    boolean starfield;
    Color background;
    /** Optional extra stylesheet for the application chrome (resource path), applied after space.css. */
    String stylesheet;

    // branches
    Color[] branches;
    Color rootLine;
    Color floating;
    Connector subConnector;
    boolean glow;

    // central topic
    Paint rootFill;
    Color rootStroke;
    Color rootText;
    double rootFontSize;
    double rootRadius;

    // other topics
    /** true: main topics are filled with their branch colour (Blue); false: dark fill tinted by the branch (Space). */
    boolean solidMain;
    double mainRadius;
    double subRadius;
    Paint subFill;
    boolean subBorder;
    Color text;
    Color darkText;

    // hand-drawn look
    /** true: topics and connectors are drawn as wobbly pencil strokes, thinner with every level (see {@link Sketch}). */
    boolean sketch;
    /** Paper grain on the background. */
    boolean paper;
    /** Font of the topic titles. */
    String fontFamily = "Segoe UI";
    /** Colour of the small icons on topics (notes, link, import). */
    Color iconColor = Color.web("#bcd0ff");

    // decorations
    Color relationship;
    Color selection;
    Color drop;

    /** The default colour of relationships in this theme. */
    public Color relationshipColor() {
        return relationship;
    }

    private MapTheme(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public static final MapTheme SPACE = space();
    public static final MapTheme BLUE = blue();
    public static final MapTheme PENCIL = pencil();
    public static final List<MapTheme> ALL = List.of(SPACE, BLUE, PENCIL);

    public static MapTheme byId(String id) {
        for (MapTheme t : ALL) if (t.id.equals(id)) return t;
        return SPACE;
    }

    private static MapTheme space() {
        MapTheme t = new MapTheme("space", "Space");
        t.starfield = true;
        t.background = SpaceTheme.BG;
        t.stylesheet = null;
        t.branches = SpaceTheme.BRANCHES;
        t.rootLine = SpaceTheme.ROOT;
        t.floating = SpaceTheme.FLOATING;
        t.subConnector = Connector.CURVE;
        t.glow = true;
        t.rootFill = new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#7b4dff")), new Stop(0.55, Color.web("#4a3fe0")), new Stop(1, Color.web("#1e7bff")));
        t.rootStroke = Color.web("#cdbeff");
        t.rootText = Color.WHITE;
        t.rootFontSize = 22;
        t.rootRadius = 30;
        t.solidMain = false;
        t.mainRadius = 12;
        t.subRadius = 8;
        t.subFill = Color.rgb(12, 18, 44, 0.9);
        t.subBorder = true;
        t.text = SpaceTheme.TEXT;
        t.darkText = Color.web("#0b1024");
        t.relationship = SpaceTheme.RELATIONSHIP;
        t.selection = SpaceTheme.SELECTION;
        t.drop = SpaceTheme.DROP;
        return t;
    }

    /** Flat deep-teal background, solid blue topics, elbow connectors – like XMind's blue dark theme. */
    private static MapTheme blue() {
        MapTheme t = new MapTheme("blue", "Blue");
        t.starfield = false;
        t.background = Color.web("#0d2d42");
        t.stylesheet = "/com/timeron/brainstorm/blue.css";
        t.branches = new Color[]{
                Color.web("#85c5da"), Color.web("#2f6d96"), Color.web("#3b80ad"),
                Color.web("#1e4d6c"), Color.web("#5ba6c9"), Color.web("#27608a")
        };
        t.rootLine = Color.web("#3f82ad");
        t.floating = Color.web("#5ba6c9");
        t.subConnector = Connector.ELBOW;
        t.glow = false;
        t.rootFill = Color.web("#0d2d42");
        t.rootStroke = Color.web("#2ab3f0");
        t.rootText = Color.web("#d5dee6");
        t.rootFontSize = 28;
        t.rootRadius = 4;
        t.solidMain = true;
        t.mainRadius = 6;
        t.subRadius = 6;
        t.subFill = Color.web("#1e4560");
        t.subBorder = false;
        t.text = Color.web("#eef3f7");
        t.darkText = Color.web("#0d2d42");
        t.relationship = Color.web("#3f86b8");
        t.selection = Color.web("#ffb547");
        t.drop = Color.web("#3ddc97");
        return t;
    }

    /** Sketchbook: warm paper, graphite outlines drawn by hand (thinner for every level), handwriting font. */
    private static MapTheme pencil() {
        MapTheme t = new MapTheme("pencil", "Pencil");
        t.starfield = false;
        t.paper = true;
        t.sketch = true;
        t.background = Color.web("#f3eee2");
        t.stylesheet = null;
        t.branches = new Color[]{ // graphite with a faint tint, so branches still differ a little
                Color.web("#3a3a3a"), Color.web("#4a4038"), Color.web("#38434f"),
                Color.web("#3f4a3c"), Color.web("#4d3b45"), Color.web("#46423a")
        };
        t.rootLine = Color.web("#333333");
        t.floating = Color.web("#555555");
        t.subConnector = Connector.CURVE;
        t.glow = false;
        t.rootFill = Color.web("#faf7ef");
        t.rootStroke = Color.web("#2b2b2b");
        t.rootText = Color.web("#222222");
        t.rootFontSize = 24;
        t.rootRadius = 24;
        t.solidMain = false;
        t.mainRadius = 12;
        t.subRadius = 9;
        t.subFill = Color.web("#faf7ef");
        t.subBorder = true;
        t.text = Color.web("#262626");
        t.darkText = Color.web("#262626");
        t.fontFamily = "Segoe Print";
        t.iconColor = Color.web("#4a4a4a");
        t.relationship = Color.web("#6a6a6a");
        t.selection = Color.web("#e8590c");
        t.drop = Color.web("#2f9e44");
        return t;
    }

    // ------------------------------------------------------------------ helpers

    /** Readable text colour on the given fill. */
    Color textOn(Color fill) {
        double lum = 0.2126 * fill.getRed() + 0.7152 * fill.getGreen() + 0.0722 * fill.getBlue();
        return lum > 0.55 ? darkText : text;
    }

    /** Colour of the connector line leading to a topic of the given branch colour. */
    Color line(Color branch) {
        if (solidMain) {
            double lum = 0.2126 * branch.getRed() + 0.7152 * branch.getGreen() + 0.0722 * branch.getBlue();
            return lum < 0.3 ? SpaceTheme.mix(branch, Color.WHITE, 0.82) : branch;
        }
        return branch;
    }

    void paintBackground(Starfield stars, GraphicsContext g, double w, double h, double panX, double panY) {
        if (starfield) {
            stars.draw(g, w, h, panX, panY);
        } else if (paper) {
            Sketch.paper(g, background, w, h, panX, panY);
        } else {
            g.setFill(background);
            g.fillRect(0, 0, w, h);
        }
    }

    /** Pencil colour for sketched stickers: graphite on light backgrounds, chalk on dark ones. */
    Color sketchInk() {
        double lum = 0.2126 * background.getRed() + 0.7152 * background.getGreen() + 0.0722 * background.getBlue();
        return lum > 0.5 ? Color.web("#2e2e2e") : Color.web("#e9e4d8");
    }

    /** Whether the application looks best with light colours in this theme (offered when the theme is chosen). */
    public boolean prefersLightInterface() {
        return paper;
    }

    /** Whether stickers are sketched in this theme when the map does not say otherwise. */
    public boolean sketchesStickers() {
        return sketch;
    }

    public Color background() {
        return background;
    }

    public String stylesheet() {
        return stylesheet;
    }

    /** The name shown to the user (translated). */
    @Override
    public String toString() {
        return com.timeron.brainstorm.I18n.tr(name);
    }
}
