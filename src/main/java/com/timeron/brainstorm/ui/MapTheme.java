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
    public static final List<MapTheme> ALL = List.of(SPACE, BLUE);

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
        } else {
            g.setFill(background);
            g.fillRect(0, 0, w, h);
        }
    }

    public Color background() {
        return background;
    }

    public String stylesheet() {
        return stylesheet;
    }

    @Override
    public String toString() {
        return name;
    }
}
