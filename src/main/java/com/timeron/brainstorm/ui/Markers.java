package com.timeron.brainstorm.ui;

import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Small status icons attached to topics. A topic holds at most one marker per category. */
public final class Markers {
    public record Category(String key, String title, List<String> ids) {
    }

    private static final String[] COLOR_KEYS = {"red", "orange", "yellow", "green", "blue", "purple"};
    private static final Color[] COLORS = {
            Color.web("#ff4d6d"), Color.web("#ff8c42"), Color.web("#ffc857"),
            Color.web("#3ddc97"), Color.web("#4da3ff"), Color.web("#a07cff")
    };

    public static final List<Category> CATEGORIES = List.of(
            new Category("priority", "Priority", ids("priority", "1", "2", "3", "4", "5", "6")),
            new Category("progress", "Task progress", ids("progress", "0", "25", "50", "75", "100")),
            new Category("flag", "Flag", ids("flag", COLOR_KEYS)),
            new Category("star", "Star", ids("star", COLOR_KEYS)),
            new Category("symbol", "Symbol", ids("symbol", "check", "cross", "question", "exclaim", "info", "heart"))
    );

    private static final Map<String, Image> CACHE = new HashMap<>();

    private Markers() {
    }

    private static List<String> ids(String prefix, String... keys) {
        List<String> out = new ArrayList<>();
        for (String k : keys) out.add(prefix + "-" + k);
        return out;
    }

    public static String categoryOf(String id) {
        int i = id.indexOf('-');
        return i < 0 ? id : id.substring(0, i);
    }

    public static int order(String id) {
        String cat = categoryOf(id);
        for (int i = 0; i < CATEGORIES.size(); i++) {
            Category c = CATEGORIES.get(i);
            if (c.key().equals(cat)) return i * 100 + Math.max(0, c.ids().indexOf(id));
        }
        return 10_000;
    }

    public static Category category(String key) {
        for (Category c : CATEGORIES) if (c.key().equals(key)) return c;
        return null;
    }

    public static String nameOf(String id) {
        String cat = categoryOf(id);
        String key = id.substring(Math.min(id.length(), cat.length() + 1));
        return switch (cat) {
            case "priority" -> com.timeron.brainstorm.I18n.trf("Priority %s", key);
            case "progress" -> com.timeron.brainstorm.I18n.trf("Progress %s%%", key);
            case "flag" -> com.timeron.brainstorm.I18n.tr(capital(key) + " flag");
            case "star" -> com.timeron.brainstorm.I18n.tr(capital(key) + " star");
            case "symbol" -> switch (key) {
                case "check" -> com.timeron.brainstorm.I18n.tr("Done");
                case "cross" -> com.timeron.brainstorm.I18n.tr("Rejected");
                case "question" -> com.timeron.brainstorm.I18n.tr("Question");
                case "exclaim" -> com.timeron.brainstorm.I18n.tr("Important");
                case "info" -> com.timeron.brainstorm.I18n.tr("Information");
                case "heart" -> com.timeron.brainstorm.I18n.tr("Favourite");
                default -> capital(key);
            };
            default -> id;
        };
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static Image image(String id) {
        Image img = CACHE.get(id);
        if (img == null) {
            img = Images.render(draw(id), 32, 2);
            CACHE.put(id, img);
        }
        return img;
    }

    private static Color colorFor(String key) {
        for (int i = 0; i < COLOR_KEYS.length; i++) if (COLOR_KEYS[i].equals(key)) return COLORS[i];
        return COLORS[0];
    }

    /** Artwork in a 32×32 box. */
    private static Node draw(String id) {
        String cat = categoryOf(id);
        String key = id.substring(Math.min(id.length(), cat.length() + 1));
        Group g = new Group();
        switch (cat) {
            case "priority" -> {
                int n = parseInt(key, 1);
                Circle c = new Circle(16, 16, 14, COLORS[Math.max(0, Math.min(COLORS.length - 1, n - 1))]);
                c.setStroke(Color.rgb(255, 255, 255, 0.85));
                c.setStrokeWidth(1.5);
                g.getChildren().addAll(c, centered(key, 17, Color.WHITE));
            }
            case "progress" -> {
                int p = parseInt(key, 0);
                Circle back = new Circle(16, 16, 13.5, Color.web("#0b1024"));
                back.setStroke(Color.web("#3ddc97"));
                back.setStrokeWidth(2.5);
                g.getChildren().add(back);
                if (p > 0 && p < 100) {
                    Arc pie = new Arc(16, 16, 10.5, 10.5, 90, -360.0 * p / 100);
                    pie.setType(ArcType.ROUND);
                    pie.setFill(Color.web("#3ddc97"));
                    g.getChildren().add(pie);
                } else if (p >= 100) {
                    back.setFill(Color.web("#3ddc97"));
                    g.getChildren().add(check(Color.web("#06301f")));
                }
            }
            case "flag" -> {
                Line pole = new Line(8, 4, 8, 29);
                pole.setStroke(Color.web("#dfe6ff"));
                pole.setStrokeWidth(2.5);
                pole.setStrokeLineCap(StrokeLineCap.ROUND);
                Polygon flag = new Polygon(9, 5, 28, 5, 23.5, 11.5, 28, 18, 9, 18);
                flag.setFill(colorFor(key));
                flag.setStroke(colorFor(key).darker());
                flag.setStrokeLineJoin(StrokeLineJoin.ROUND);
                g.getChildren().addAll(pole, flag);
            }
            case "star" -> {
                Polygon star = new Polygon();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    double r = i % 2 == 0 ? 14.5 : 6.2;
                    star.getPoints().addAll(16 + r * Math.cos(a), 16.8 + r * Math.sin(a));
                }
                star.setFill(colorFor(key));
                star.setStroke(colorFor(key).brighter());
                star.setStrokeLineJoin(StrokeLineJoin.ROUND);
                g.getChildren().add(star);
            }
            case "symbol" -> {
                switch (key) {
                    case "check" -> g.getChildren().addAll(disc(Color.web("#3ddc97")), check(Color.WHITE));
                    case "cross" -> {
                        Line a = whiteLine(10, 10, 22, 22), b = whiteLine(22, 10, 10, 22);
                        g.getChildren().addAll(disc(Color.web("#ff4d6d")), a, b);
                    }
                    case "question" -> g.getChildren().addAll(disc(Color.web("#4da3ff")), centered("?", 19, Color.WHITE));
                    case "exclaim" -> g.getChildren().addAll(disc(Color.web("#ff8c42")), centered("!", 19, Color.WHITE));
                    case "info" -> g.getChildren().addAll(disc(Color.web("#00d1ff")), centered("i", 19, Color.WHITE));
                    case "heart" -> {
                        SVGPath heart = new SVGPath();
                        heart.setContent("M16 28 C6 20 2 15 2 10 C2 5.5 5.5 3 9 3 C12 3 14.5 5 16 7.5 C17.5 5 20 3 23 3 C26.5 3 30 5.5 30 10 C30 15 26 20 16 28 Z");
                        heart.setFill(Color.web("#ff5ca8"));
                        heart.setStroke(Color.web("#ffb3d4"));
                        g.getChildren().add(heart);
                    }
                    default -> g.getChildren().add(disc(Color.GRAY));
                }
            }
            default -> g.getChildren().add(disc(Color.GRAY));
        }
        return g;
    }

    private static Circle disc(Color c) {
        Circle d = new Circle(16, 16, 14, c);
        d.setStroke(Color.rgb(255, 255, 255, 0.8));
        d.setStrokeWidth(1.5);
        return d;
    }

    private static Polyline check(Color c) {
        Polyline p = new Polyline(9, 16.5, 14, 21.5, 23.5, 11);
        p.setStroke(c);
        p.setStrokeWidth(3.2);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        p.setFill(null);
        return p;
    }

    private static Line whiteLine(double x1, double y1, double x2, double y2) {
        Line l = new Line(x1, y1, x2, y2);
        l.setStroke(Color.WHITE);
        l.setStrokeWidth(3.2);
        l.setStrokeLineCap(StrokeLineCap.ROUND);
        return l;
    }

    private static Text centered(String s, double size, Color c) {
        Text t = new Text(s);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, size));
        t.setFill(c);
        t.setTextOrigin(VPos.CENTER);
        t.setX(16 - t.getLayoutBounds().getWidth() / 2);
        t.setY(16);
        return t;
    }

    private static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
