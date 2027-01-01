package com.timeron.brainstorm.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.transform.Rotate;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Built-in space-themed stickers (vector art rendered to bitmaps). */
public final class Stickers {
    /** id → display name, in gallery order. */
    public static final Map<String, String> ALL = new LinkedHashMap<>();
    /** Category title → sticker ids, in gallery order. */
    public static final Map<String, java.util.List<String>> CATEGORIES = new LinkedHashMap<>();

    private static void category(String title, String... idAndName) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (int i = 0; i < idAndName.length; i += 2) {
            ALL.put(idAndName[i], idAndName[i + 1]);
            ids.add(idAndName[i]);
        }
        CATEGORIES.put(title, ids);
    }

    static {
        ALL.put("rocket", "Rocket");
        ALL.put("planet", "Ringed planet");
        ALL.put("earth", "Earth");
        ALL.put("moon", "Moon");
        ALL.put("sun", "Sun");
        ALL.put("star", "Star");
        ALL.put("comet", "Comet");
        ALL.put("galaxy", "Galaxy");
        ALL.put("ufo", "UFO");
        ALL.put("astronaut", "Astronaut");
        ALL.put("satellite", "Satellite");
        ALL.put("blackhole", "Black hole");
        ALL.put("constellation", "Constellation");
        ALL.put("alien", "Alien");
        CATEGORIES.put("Space", new java.util.ArrayList<>(ALL.keySet()));
        category("Emotions", "smile", "Smile", "laugh", "Laugh", "wink", "Wink", "love", "In love", "cool", "Cool",
                "surprised", "Surprised", "sad", "Sad", "angry", "Angry", "thinking", "Thinking", "sleepy", "Sleepy", "party", "Party");
        category("Animals", "cat", "Cat", "dog", "Dog", "fox", "Fox", "owl", "Owl", "fish", "Fish", "bird", "Bird",
                "bear", "Bear", "rabbit", "Rabbit", "bee", "Bee", "turtle", "Turtle");
        category("Plants", "tree", "Tree", "pine", "Spruce", "flower", "Flower", "tulip", "Tulip", "cactus", "Cactus",
                "leaf", "Leaf", "mushroom", "Mushroom", "sunflower", "Sunflower", "palm", "Palm tree", "clover", "Four-leaf clover");
        category("Buildings", "house", "House", "skyscraper", "Skyscrapers", "castle", "Castle", "factory", "Factory",
                "lighthouse", "Lighthouse", "tent", "Tent", "shop", "Shop", "school", "School");
        category("Vehicles", "car", "Car", "bus", "Bus", "bicycle", "Bicycle", "train", "Train", "plane", "Plane",
                "sailboat", "Sailboat", "truck", "Truck", "balloon", "Hot-air balloon");
        category("Objects", "bulb", "Idea", "target", "Target", "trophy", "Trophy", "gift", "Gift", "key", "Key", "lock", "Lock",
                "clock", "Clock", "calendar", "Calendar", "book", "Book", "pencil", "Pencil", "money", "Money",
                "chart", "Chart", "magnifier", "Search", "chat", "Chat", "puzzle", "Puzzle");
        category("Weather", "cloud", "Cloud", "suncloud", "Sun and cloud", "rain", "Rain", "storm", "Storm",
                "snow", "Snowflake", "rainbow", "Rainbow", "umbrella", "Umbrella");
    }

    private static final Map<String, Image> CACHE = new HashMap<>();
    /** The user's own stickers (id "u-" + hash of the picture) known in this session. */
    private static final Map<String, Image> CUSTOM = new HashMap<>();
    private static final Map<String, String> CUSTOM_NAMES = new HashMap<>();
    public static final String CUSTOM_PREFIX = "u-";

    /** Sticker id of a picture of the user's sticker library. */
    public static String customId(String libraryId) {
        return CUSTOM_PREFIX + libraryId;
    }

    public static boolean isCustom(String id) {
        return id != null && id.startsWith(CUSTOM_PREFIX);
    }

    /** Makes a user sticker drawable (from the library or from the map that embeds it). */
    public static void register(String id, String name, Image image) {
        if (image == null) return;
        CUSTOM.put(id, image);
        if (name != null && !name.isBlank()) CUSTOM_NAMES.put(id, name);
    }

    public static boolean isRegistered(String id) {
        return CUSTOM.containsKey(id);
    }

    private Stickers() {
    }

    public static String nameOf(String id) {
        if (isCustom(id)) return CUSTOM_NAMES.getOrDefault(id, com.timeron.brainstorm.I18n.tr("Sticker"));
        return com.timeron.brainstorm.I18n.tr(ALL.getOrDefault(id, id));
    }

    public static Image image(String id) {
        if (isCustom(id)) {
            Image own = CUSTOM.get(id);
            if (own != null) return own;
        }
        Image img = CACHE.get(id);
        if (img == null) {
            img = Images.render(draw(id), 64, 2);
            CACHE.put(id, img);
        }
        return img;
    }

    private static final Map<String, Image> SKETCHES = new HashMap<>();

    /** The sticker drawn in pencil with {@code ink}, or in colour when {@code ink} is null. */
    public static Image image(String id, javafx.scene.paint.Color ink) {
        if (ink == null || id == null) return image(id);
        String key = id + "|" + ink;
        Image img = SKETCHES.get(key);
        if (img == null) {
            img = Sketch.pencilDrawing(image(id), ink, id.hashCode());
            SKETCHES.put(key, img);
        }
        return img;
    }

    /** Sticker as PNG bytes (128×128), e.g. for export to other formats. */
    public static byte[] png(String id) {
        try {
            return com.timeron.brainstorm.io.ImageUtil.toPng(com.timeron.brainstorm.io.ImageUtil.fromFx(image(id)));
        } catch (java.io.IOException e) {
            return null;
        }
    }

    /** Artwork in a 64×64 box. */
    private static Node draw(String id) {
        Group g = new Group();
        switch (id) {
            case "rocket" -> {
                SVGPath flame = path("M24 44 Q32 64 40 44 Z", linear(Color.web("#fff2a8"), Color.web("#ff7a45")));
                SVGPath body = path("M32 5 C43 13 45 28 43 44 L21 44 C19 28 21 13 32 5 Z",
                        linear(Color.web("#ffffff"), Color.web("#b9c5ea")));
                body.setStroke(Color.web("#56619a"));
                body.setStrokeWidth(1.2);
                SVGPath nose = path("M32 5 C37 9 40.5 14 41.8 20 L22.2 20 C23.5 14 27 9 32 5 Z", Color.web("#ff4d6d"));
                SVGPath finL = path("M22 33 L12 47 L22 44 Z", Color.web("#ff4d6d"));
                SVGPath finR = path("M42 33 L52 47 L42 44 Z", Color.web("#ff4d6d"));
                Circle window = new Circle(32, 29, 5.2, radial(Color.web("#bfefff"), Color.web("#2f6bff")));
                window.setStroke(Color.web("#2b3a67"));
                window.setStrokeWidth(2);
                g.getChildren().addAll(flame, finL, finR, body, nose, window);
                glow(flame, Color.web("#ff9d42"), 10);
            }
            case "planet" -> {
                Ellipse ringBack = ring(29, 8.5, Color.web("#ffd9a0"));
                Circle body = new Circle(32, 32, 17, radial(Color.web("#ffd08a"), Color.web("#e8505b"), Color.web("#5b2a7a")));
                Arc ringFront = new Arc(32, 32, 29, 8.5, 180, 180);
                ringFront.setType(ArcType.OPEN);
                ringFront.setFill(null);
                ringFront.setStroke(Color.web("#ffd9a0"));
                ringFront.setStrokeWidth(3.5);
                ringFront.getTransforms().add(new Rotate(-18, 32, 32));
                g.getChildren().addAll(ringBack, body, ringFront);
                glow(body, Color.web("#ff8c42"), 10);
            }
            case "earth" -> {
                Circle ocean = new Circle(32, 32, 21, radial(Color.web("#7fd3ff"), Color.web("#2f6bff"), Color.web("#173a8a")));
                Group land = new Group(
                        path("M18 20 C24 13 33 16 31 23 C29 30 20 31 22 37 C18 35 13 27 18 20 Z", Color.web("#3ddc97")),
                        path("M37 33 C43 29 51 33 49 40 C47 47 40 50 36 46 C39 42 33 37 37 33 Z", Color.web("#3ddc97")),
                        path("M36 13 C40 12 45 15 43 19 C40 20 37 18 36 13 Z", Color.web("#3ddc97")));
                land.setClip(new Circle(32, 32, 21));
                Circle atmosphere = new Circle(32, 32, 21.5, Color.TRANSPARENT);
                atmosphere.setStroke(Color.rgb(155, 231, 255, 0.8));
                atmosphere.setStrokeWidth(1.5);
                g.getChildren().addAll(ocean, land, atmosphere);
                glow(ocean, Color.web("#4da3ff"), 12);
            }
            case "moon" -> {
                Shape crescent = Shape.subtract(new Circle(32, 32, 21), new Circle(43, 25, 17));
                crescent.setFill(radial(Color.web("#fffbe6"), Color.web("#f4e3a1"), Color.web("#c9b46a")));
                g.getChildren().addAll(crescent,
                        new Circle(20, 37, 3.2, Color.web("#d8c582")), new Circle(25, 47, 2.2, Color.web("#d8c582")),
                        new Circle(17, 27, 1.8, Color.web("#d8c582")));
                glow(crescent, Color.web("#ffe9a0"), 14);
            }
            case "sun" -> {
                Group rays = new Group();
                for (int i = 0; i < 12; i++) {
                    Polygon ray = new Polygon(32, 3, 35.5, 14, 28.5, 14);
                    ray.setFill(i % 2 == 0 ? Color.web("#ffc857") : Color.web("#ff9d42"));
                    ray.getTransforms().add(new Rotate(i * 30, 32, 32));
                    rays.getChildren().add(ray);
                }
                Circle core = new Circle(32, 32, 15, radial(Color.web("#fffbe0"), Color.web("#ffc857"), Color.web("#ff7a45")));
                g.getChildren().addAll(rays, core);
                glow(core, Color.web("#ffb000"), 18);
            }
            case "star" -> {
                Polygon star = new Polygon();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    double r = i % 2 == 0 ? 27 : 11.5;
                    star.getPoints().addAll(32 + r * Math.cos(a), 34 + r * Math.sin(a));
                }
                star.setFill(radial(Color.web("#fff6c8"), Color.web("#ffc857"), Color.web("#ff9d42")));
                star.setStroke(Color.web("#fff2b0"));
                star.setStrokeWidth(1.2);
                g.getChildren().addAll(star, sparkle(52, 10, 5), sparkle(10, 14, 3.5));
                glow(star, Color.web("#ffc857"), 14);
            }
            case "comet" -> {
                Polygon tail = new Polygon(6, 58, 38, 18, 50, 30);
                tail.setFill(new LinearGradient(1, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.rgb(155, 231, 255, 0.9)), new Stop(1, Color.rgb(124, 92, 255, 0))));
                Polygon tail2 = new Polygon(14, 60, 42, 22, 48, 30);
                tail2.setFill(new LinearGradient(1, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.rgb(255, 255, 255, 0.9)), new Stop(1, Color.rgb(255, 255, 255, 0))));
                Circle head = new Circle(45, 22, 8.5, radial(Color.WHITE, Color.web("#bff3ff"), Color.web("#00d1ff")));
                g.getChildren().addAll(tail, tail2, head);
                glow(head, Color.web("#00d1ff"), 16);
            }
            case "galaxy" -> {
                Color[] arms = {Color.web("#c77dff"), Color.web("#5b8cff")};
                for (int arm = 0; arm < 2; arm++) {
                    Polyline p = new Polyline();
                    for (double t = 0; t <= 3.4 * Math.PI; t += 0.15) {
                        double r = 2.5 + 2.6 * t;
                        double a = t + arm * Math.PI;
                        p.getPoints().addAll(32 + r * Math.cos(a), 32 + r * Math.sin(a) * 0.72);
                    }
                    p.setStroke(arms[arm]);
                    p.setStrokeWidth(3.2);
                    p.setStrokeLineCap(StrokeLineCap.ROUND);
                    p.setOpacity(0.85);
                    p.setFill(null);
                    g.getChildren().add(p);
                }
                Circle core = new Circle(32, 32, 7, radial(Color.WHITE, Color.web("#ffd6f5"), Color.rgb(199, 125, 255, 0)));
                g.getChildren().addAll(core, sparkle(10, 10, 2.5), sparkle(54, 52, 2.5), sparkle(52, 12, 2));
                glow(core, Color.web("#c77dff"), 18);
            }
            case "ufo" -> {
                Polygon beam = new Polygon(24, 40, 40, 40, 50, 62, 14, 62);
                beam.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.rgb(255, 240, 150, 0.55)), new Stop(1, Color.rgb(255, 240, 150, 0))));
                Arc dome = new Arc(32, 31, 11, 11, 0, 180);
                dome.setType(ArcType.ROUND);
                dome.setFill(radial(Color.web("#e8fbff"), Color.rgb(155, 231, 255, 0.85)));
                Ellipse saucer = new Ellipse(32, 35, 27, 8.5);
                saucer.setFill(linear(Color.web("#e1e7fb"), Color.web("#6b7699")));
                saucer.setStroke(Color.web("#3d466e"));
                g.getChildren().addAll(beam, dome, saucer);
                for (int i = 0; i < 5; i++) g.getChildren().add(new Circle(16 + i * 8, 36.5, 2, Color.web("#ffc857")));
                glow(saucer, Color.web("#9be7ff"), 10);
            }
            case "astronaut" -> {
                Rectangle collar = new Rectangle(17, 46, 30, 11);
                collar.setArcWidth(8);
                collar.setArcHeight(8);
                collar.setFill(linear(Color.web("#e8edfb"), Color.web("#9ea9cc")));
                Circle helmet = new Circle(32, 29, 20, radial(Color.WHITE, Color.web("#dfe5f7"), Color.web("#9ea9cc")));
                helmet.setStroke(Color.web("#7a86ad"));
                helmet.setStrokeWidth(1.2);
                Ellipse visor = new Ellipse(32, 30, 13.5, 10.5);
                visor.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#3a4d9a")), new Stop(0.6, Color.web("#1b2a5a")), new Stop(1, Color.web("#7c5cff"))));
                visor.setStroke(Color.web("#ffc857"));
                visor.setStrokeWidth(1.5);
                Ellipse shine = new Ellipse(26.5, 26, 4.2, 2.4);
                shine.setFill(Color.rgb(255, 255, 255, 0.75));
                shine.setRotate(-30);
                Line antenna = new Line(44, 14, 49, 6);
                antenna.setStroke(Color.web("#9ea9cc"));
                antenna.setStrokeWidth(2);
                g.getChildren().addAll(collar, antenna, new Circle(49.5, 5.5, 2.5, Color.web("#ff4d6d")), helmet, visor, shine);
                glow(helmet, Color.web("#9be7ff"), 10);
            }
            case "satellite" -> {
                Line mast = new Line(32, 24, 32, 10);
                mast.setStroke(Color.web("#c7d0ea"));
                mast.setStrokeWidth(2);
                Arc dish = new Arc(32, 12, 7, 4, 180, 180);
                dish.setType(ArcType.CHORD);
                dish.setFill(Color.web("#e1e7fb"));
                Rectangle body = new Rectangle(26, 24, 12, 16);
                body.setArcWidth(3);
                body.setArcHeight(3);
                body.setFill(linear(Color.web("#ffd38a"), Color.web("#c98b2e")));
                g.getChildren().addAll(mast, dish, panel(4), panel(41), body);
                Line strutL = new Line(23, 32, 26, 32), strutR = new Line(38, 32, 41, 32);
                strutL.setStroke(Color.web("#c7d0ea"));
                strutR.setStroke(Color.web("#c7d0ea"));
                g.getChildren().addAll(strutL, strutR);
                glow(body, Color.web("#5b8cff"), 10);
            }
            case "blackhole" -> {
                Ellipse diskBack = ring(29, 9, Color.web("#ff9d42"));
                diskBack.setStrokeWidth(5);
                Circle hole = new Circle(32, 32, 12, Color.BLACK);
                hole.setStroke(Color.web("#ffd6a0"));
                hole.setStrokeWidth(1.6);
                Arc diskFront = new Arc(32, 32, 29, 9, 180, 180);
                diskFront.setType(ArcType.OPEN);
                diskFront.setFill(null);
                diskFront.setStroke(linear(Color.web("#fff2a8"), Color.web("#ff5ca8")));
                diskFront.setStrokeWidth(5);
                diskFront.getTransforms().add(new Rotate(-15, 32, 32));
                g.getChildren().addAll(diskBack, hole, diskFront);
                glow(hole, Color.web("#ff7a45"), 16);
            }
            case "constellation" -> {
                double[][] pts = {{8, 44}, {20, 30}, {32, 36}, {42, 18}, {55, 14}, {50, 46}};
                int[][] links = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {2, 5}};
                for (int[] l : links) {
                    Line line = new Line(pts[l[0]][0], pts[l[0]][1], pts[l[1]][0], pts[l[1]][1]);
                    line.setStroke(Color.rgb(155, 231, 255, 0.7));
                    line.setStrokeWidth(1.4);
                    g.getChildren().add(line);
                }
                for (int i = 0; i < pts.length; i++) {
                    g.getChildren().add(sparkle(pts[i][0], pts[i][1], i % 2 == 0 ? 4.5 : 3.5));
                }
                glow(g, Color.web("#9be7ff"), 8);
            }
            case "alien" -> {
                SVGPath head = path("M32 8 C49 8 54 24 49 38 C45 50 38 57 32 57 C26 57 19 50 15 38 C10 24 15 8 32 8 Z",
                        radial(Color.web("#b6ffd9"), Color.web("#3ddc97"), Color.web("#1d8a5c")));
                Ellipse eyeL = new Ellipse(23.5, 33, 6, 9.5);
                eyeL.setRotate(28);
                Ellipse eyeR = new Ellipse(40.5, 33, 6, 9.5);
                eyeR.setRotate(-28);
                eyeL.setFill(Color.web("#0b1024"));
                eyeR.setFill(Color.web("#0b1024"));
                g.getChildren().addAll(head, eyeL, eyeR,
                        new Circle(21.5, 29.5, 1.8, Color.rgb(255, 255, 255, 0.85)),
                        new Circle(38.5, 29.5, 1.8, Color.rgb(255, 255, 255, 0.85)));
                glow(head, Color.web("#3ddc97"), 12);
            }
            default -> {
                Node art = StickerArt.draw(id);
                if (art != null) return art;
                g.getChildren().add(new Circle(32, 32, 20, Color.GRAY));
            }
        }
        return g;
    }

    // ------------------------------------------------------------------ helpers

    private static Group panel(double x) {
        Rectangle r = new Rectangle(x, 27, 19, 10);
        r.setFill(linear(Color.web("#5b8cff"), Color.web("#1e3a99")));
        r.setStroke(Color.web("#9be7ff"));
        r.setStrokeWidth(0.8);
        Group grp = new Group(r);
        for (int i = 1; i < 4; i++) {
            Line l = new Line(x + i * 19 / 4.0, 27, x + i * 19 / 4.0, 37);
            l.setStroke(Color.rgb(155, 231, 255, 0.6));
            l.setStrokeWidth(0.6);
            grp.getChildren().add(l);
        }
        return grp;
    }

    private static Ellipse ring(double rx, double ry, Color c) {
        Ellipse e = new Ellipse(32, 32, rx, ry);
        e.setFill(null);
        e.setStroke(c);
        e.setStrokeWidth(3.5);
        e.setOpacity(0.85);
        e.getTransforms().add(new Rotate(-18, 32, 32));
        return e;
    }

    private static Polygon sparkle(double cx, double cy, double r) {
        Polygon p = new Polygon(cx, cy - r, cx + r * 0.28, cy - r * 0.28, cx + r, cy, cx + r * 0.28, cy + r * 0.28,
                cx, cy + r, cx - r * 0.28, cy + r * 0.28, cx - r, cy, cx - r * 0.28, cy - r * 0.28);
        p.setFill(Color.WHITE);
        return p;
    }

    private static SVGPath path(String d, Paint fill) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        p.setFill(fill);
        return p;
    }

    private static LinearGradient linear(Color top, Color bottom) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, top), new Stop(1, bottom));
    }

    private static RadialGradient radial(Color... colors) {
        Stop[] stops = new Stop[colors.length];
        for (int i = 0; i < colors.length; i++) stops[i] = new Stop(colors.length == 1 ? 0 : (double) i / (colors.length - 1), colors[i]);
        return new RadialGradient(0, 0, 0.35, 0.32, 0.85, true, CycleMethod.NO_CYCLE, stops);
    }

    private static void glow(Node n, Color c, double radius) {
        n.setEffect(new DropShadow(BlurType.GAUSSIAN, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0.75), radius, 0.2, 0, 0));
    }
}
