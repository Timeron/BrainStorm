package com.timeron.brainstorm.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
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
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;

import java.util.Locale;

/**
 * Artwork of the themed sticker sets (emotions, animals, plants, buildings, vehicles, objects, weather),
 * drawn as vectors in a 64×64 box like the space stickers.
 */
final class StickerArt {
    private StickerArt() {
    }

    /** The artwork, or {@code null} for an id this class does not draw. */
    static Node draw(String id) {
        Group g = new Group();
        switch (id) {
            // ============================================================ emotions
            case "smile" -> {
                face(g, yellow());
                eyes(g);
                g.getChildren().add(stroke("M20 38 Q32 50 44 38", "#5c3a0a", 3));
            }
            case "laugh" -> {
                face(g, yellow());
                g.getChildren().addAll(stroke("M18 28 Q23 21 28 28", "#5c3a0a", 3), stroke("M36 28 Q41 21 46 28", "#5c3a0a", 3),
                        p("M17 36 Q32 38 47 36 Q45 55 32 55 Q19 55 17 36 Z", k("#6b1d1d")),
                        p("M24 48 Q32 42 40 48 Q37 55 32 55 Q27 55 24 48 Z", k("#ff6b81")),
                        p("M19 37 Q32 39 45 37 L44 41 Q32 43 20 41 Z", k("#ffffff")));
            }
            case "wink" -> {
                face(g, yellow());
                g.getChildren().addAll(e(23, 27, 3, 4.5, k("#5c3a0a")), stroke("M36 28 Q41 23 46 28", "#5c3a0a", 3),
                        stroke("M20 38 Q32 50 44 38", "#5c3a0a", 3), p("M36 44 Q40 52 44 44 Z", k("#ff6b81")));
            }
            case "love" -> {
                face(g, yellow());
                g.getChildren().addAll(p(heart(23, 26, 7), red()), p(heart(41, 26, 7), red()),
                        p("M20 38 Q32 52 44 38 Q32 43 20 38 Z", k("#6b1d1d")));
            }
            case "cool" -> {
                face(g, yellow());
                g.getChildren().addAll(
                        p("M12 21 H52 V25 Q51 35 42 35 Q35 35 34 27 H30 Q29 35 22 35 Q13 35 12 25 Z", lin("#3b4270", "#0d1024")),
                        p("M16 24 L22 24 L18 30 Z", Color.rgb(255, 255, 255, 0.35)), p("M38 24 L44 24 L40 30 Z", Color.rgb(255, 255, 255, 0.35)),
                        stroke("M23 44 Q34 50 43 40", "#5c3a0a", 3));
            }
            case "surprised" -> {
                face(g, yellow());
                g.getChildren().addAll(c(23, 27, 4, k("#5c3a0a")), c(41, 27, 4, k("#5c3a0a")),
                        stroke("M17 18 Q22 14 28 17", "#5c3a0a", 2.4), stroke("M36 17 Q42 14 47 18", "#5c3a0a", 2.4),
                        e(32, 44, 5.5, 7, k("#6b1d1d")));
            }
            case "sad" -> {
                face(g, lin("#fff3b0", "#f5c542"));
                eyes(g);
                g.getChildren().addAll(stroke("M17 20 Q22 17 27 21", "#5c3a0a", 2.2), stroke("M37 21 Q42 17 47 20", "#5c3a0a", 2.2),
                        stroke("M21 46 Q32 37 43 46", "#5c3a0a", 3), p("M45 31 Q49 38 45 41 Q41 38 45 31 Z", lin("#d0f4ff", "#4dabf7")));
            }
            case "angry" -> {
                face(g, rad("#ffc2b3", "#ff6b5a", "#d63a2f"));
                g.getChildren().addAll(stroke("M16 20 L28 25", "#5c1a0a", 3.4), stroke("M48 20 L36 25", "#5c1a0a", 3.4),
                        e(23, 30, 3, 3.5, k("#5c1a0a")), e(41, 30, 3, 3.5, k("#5c1a0a")),
                        stroke("M22 46 Q32 38 42 46", "#5c1a0a", 3));
            }
            case "thinking" -> {
                face(g, yellow());
                g.getChildren().addAll(c(23, 27, 4.2, k("#ffffff")), c(41, 27, 4.2, k("#ffffff")),
                        c(24.5, 25.5, 2.4, k("#5c3a0a")), c(42.5, 25.5, 2.4, k("#5c3a0a")),
                        stroke("M17 19 Q22 17 28 19", "#5c3a0a", 2.2), stroke("M36 16 Q42 12 47 16", "#5c3a0a", 2.2),
                        stroke("M25 44 L39 41", "#5c3a0a", 3),
                        p("M14 52 Q14 44 22 44 L30 46 Q32 50 28 51 L24 51 Q24 58 18 58 Q14 58 14 52 Z", lin("#ffe066", "#f59f00")));
            }
            case "sleepy" -> {
                face(g, yellow());
                g.getChildren().addAll(stroke("M18 28 Q23 32 28 28", "#5c3a0a", 3), stroke("M36 28 Q41 32 46 28", "#5c3a0a", 3),
                        e(32, 44, 3.5, 4, k("#6b1d1d")),
                        stroke("M42 4 H50 L42 12 H50", "#7c5cff", 2.6), stroke("M52 14 H57 L52 19 H57", "#7c5cff", 2));
            }
            case "party" -> {
                face(g, yellow());
                eyes(g);
                g.getChildren().addAll(stroke("M20 38 Q32 50 44 38", "#5c3a0a", 3),
                        p("M38 15 L55 6 L52 24 Z", lin("#b197fc", "#7048e8")), stroke("M41 16 L53 13 M44 20 L52 18", "#ffd43b", 1.6),
                        c(55, 6, 3, k("#ffd43b")),
                        c(8, 10, 2, k("#ff6b81")), c(14, 4, 1.6, k("#4dabf7")), c(6, 20, 1.6, k("#51cf66")));
            }

            // ============================================================ animals
            case "cat" -> {
                Paint fur = lin("#ffc078", "#f76707");
                g.getChildren().addAll(p("M12 30 L14 6 L30 18 Z", fur), p("M52 30 L50 6 L34 18 Z", fur),
                        p("M17 22 L18 12 L26 18 Z", k("#ffa8a8")), p("M47 22 L46 12 L38 18 Z", k("#ffa8a8")),
                        e(32, 36, 23, 20, fur),
                        e(24, 33, 4, 5, k("#8ce99a")), e(40, 33, 4, 5, k("#8ce99a")),
                        e(24, 33, 1.3, 4, k("#1b1f3a")), e(40, 33, 1.3, 4, k("#1b1f3a")),
                        p("M29 41 H35 L32 44 Z", k("#e64980")), stroke("M32 44 Q28 49 25 46 M32 44 Q36 49 39 46", "#7a3306", 1.6),
                        stroke("M4 40 L20 42 M4 46 L20 45 M60 40 L44 42 M60 46 L44 45", "#ffe8cc", 1.2));
            }
            case "dog" -> {
                g.getChildren().addAll(e(32, 35, 19, 20, lin("#e0b07a", "#a0672f")),
                        p("M15 16 Q3 20 7 40 Q13 45 18 34 Z", k("#6d4423")), p("M49 16 Q61 20 57 40 Q51 45 46 34 Z", k("#6d4423")),
                        e(32, 43, 11, 9, k("#f6e2c4")), e(32, 38.5, 4.5, 3.2, k("#1b1f3a")),
                        c(25, 29, 2.8, k("#1b1f3a")), c(39, 29, 2.8, k("#1b1f3a")), c(26, 28, 0.9, k("#ffffff")), c(40, 28, 0.9, k("#ffffff")),
                        p("M28.5 47 Q32 56 35.5 47 Z", k("#ff6b81")), stroke("M27 45 Q32 48 37 45", "#5a3716", 1.6));
            }
            case "fox" -> {
                g.getChildren().addAll(p("M7 10 L22 22 L42 22 L57 10 L51 36 Q43 52 32 55 Q21 52 13 36 Z", lin("#ffa94d", "#e8590c")),
                        p("M11 15 L20 22 L15 29 Z", k("#5c2a0a")), p("M53 15 L44 22 L49 29 Z", k("#5c2a0a")),
                        p("M13 36 Q24 40 32 55 Q19 51 13 36 Z", k("#fff4e6")), p("M51 36 Q40 40 32 55 Q45 51 51 36 Z", k("#fff4e6")),
                        e(24, 32, 2.6, 3.6, k("#1b1f3a")), e(40, 32, 2.6, 3.6, k("#1b1f3a")), c(32, 51, 3, k("#1b1f3a")));
            }
            case "owl" -> {
                Paint body = lin("#b08155", "#6f4a2f");
                g.getChildren().addAll(p("M12 10 L24 18 L14 24 Z", body), p("M52 10 L40 18 L50 24 Z", body),
                        e(32, 37, 21, 24, body), e(32, 45, 12, 14, k("#ecd9b8")),
                        stroke("M26 42 Q28 44 30 42 M34 42 Q36 44 38 42 M28 48 Q30 50 32 48 M32 48 Q34 50 36 48", "#b08155", 1.2),
                        c(23, 28, 8.5, k("#fff9db")), c(41, 28, 8.5, k("#fff9db")),
                        c(23, 28, 4.5, k("#1b1f3a")), c(41, 28, 4.5, k("#1b1f3a")), c(24.5, 26.5, 1.4, k("#ffffff")), c(42.5, 26.5, 1.4, k("#ffffff")),
                        p("M29 34 H35 L32 40 Z", k("#fab005")));
            }
            case "fish" -> {
                Paint sc = lin("#99e9f2", "#1c7ed6");
                g.getChildren().addAll(p("M43 32 L59 18 Q55 32 59 46 Z", sc), p("M26 18 Q30 10 38 16 L34 21 Z", sc),
                        p("M5 32 Q22 11 46 32 Q22 53 5 32 Z", sc),
                        stroke("M25 22 Q30 32 25 42 M32 24 Q36 32 32 40", "#d0ebff", 1.6),
                        c(16, 29, 3.6, k("#ffffff")), c(16.5, 29, 1.9, k("#1b1f3a")),
                        c(56, 10, 2.5, Color.rgb(208, 235, 255, 0.8)), c(50, 5, 1.6, Color.rgb(208, 235, 255, 0.8)));
            }
            case "bird" -> {
                Paint blue = lin("#74c0fc", "#1971c2");
                g.getChildren().addAll(p("M16 38 L3 32 L7 46 Z", blue), c(31, 36, 18, blue), e(33, 43, 11, 9, k("#d0ebff")),
                        p("M19 35 Q30 26 41 37 Q30 45 19 35 Z", k("#1864ab")),
                        c(38, 28, 2.8, k("#1b1f3a")), c(39, 27, 0.9, k("#ffffff")), p("M47 29 L57 33 L47 37 Z", k("#fab005")),
                        stroke("M27 53 V60 M35 53 V60", "#f08c00", 2.4));
            }
            case "bear" -> {
                Paint fur = lin("#b5835c", "#7b5034");
                g.getChildren().addAll(c(14, 16, 8.5, fur), c(50, 16, 8.5, fur), c(14, 16, 4, k("#e3c19a")), c(50, 16, 4, k("#e3c19a")),
                        c(32, 36, 23, fur), e(32, 44, 11, 9, k("#ecd3b0")), e(32, 39.5, 4.5, 3.3, k("#2b1a0e")),
                        c(23, 31, 2.8, k("#2b1a0e")), c(41, 31, 2.8, k("#2b1a0e")),
                        stroke("M27 47 Q32 51 37 47", "#2b1a0e", 1.8));
            }
            case "rabbit" -> {
                Paint fur = lin("#ffffff", "#ced4da");
                g.getChildren().addAll(e(23, 16, 5.5, 15, fur), e(41, 16, 5.5, 15, fur), e(23, 17, 2.5, 10, k("#ffc9d6")), e(41, 17, 2.5, 10, k("#ffc9d6")),
                        c(32, 41, 18, fur), c(25, 38, 2.6, k("#1b1f3a")), c(39, 38, 2.6, k("#1b1f3a")),
                        p("M29.5 43 H34.5 L32 46 Z", k("#f783ac")), stroke("M32 46 V49 M32 49 Q29 52 27 50 M32 49 Q35 52 37 50", "#868e96", 1.4),
                        c(21, 46, 3.5, Color.rgb(255, 135, 170, 0.35)), c(43, 46, 3.5, Color.rgb(255, 135, 170, 0.35)));
            }
            case "bee" -> {
                Ellipse bodyShape = new Ellipse(34, 38, 19, 13);
                bodyShape.setFill(lin("#ffe066", "#f59f00"));
                Shape s1 = Shape.intersect(new Ellipse(34, 38, 19, 13), new Rectangle(30, 20, 5, 36));
                Shape s2 = Shape.intersect(new Ellipse(34, 38, 19, 13), new Rectangle(40, 20, 5, 36));
                s1.setFill(k("#343a40"));
                s2.setFill(k("#343a40"));
                Ellipse w1 = e(28, 22, 7, 11, Color.rgb(231, 245, 255, 0.85));
                Ellipse w2 = e(40, 22, 7, 11, Color.rgb(231, 245, 255, 0.85));
                w1.setRotate(-20);
                w2.setRotate(20);
                w1.setStroke(k("#a5d8ff"));
                w2.setStroke(k("#a5d8ff"));
                g.getChildren().addAll(w1, w2, p("M52 36 L60 38 L52 41 Z", k("#343a40")), bodyShape, s1, s2,
                        c(15, 38, 9, k("#343a40")), c(12, 36, 2, k("#ffffff")),
                        stroke("M12 30 Q8 22 4 22 M16 30 Q16 22 12 18", "#343a40", 1.6));
            }
            case "turtle" -> {
                Paint skin = lin("#b2f2bb", "#51cf66");
                g.getChildren().addAll(e(16, 45, 5, 4, skin), e(40, 45, 5, 4, skin), c(55, 36, 7.5, skin), c(57, 34, 1.6, k("#1b1f3a")),
                        p("M6 43 Q8 16 29 16 Q50 16 52 43 Z", lin("#69db7c", "#2b8a3e")),
                        stroke("M18 43 L21 29 L29 23 L37 29 L40 43 M21 29 L9 33 M37 29 L49 33 M29 23 V16", "#1b5e20", 1.4),
                        r(5, 41, 48, 4, 4, k("#2b8a3e")));
            }

            // ============================================================ plants
            case "tree" -> {
                Paint leaves = rad("#b2f2bb", "#51cf66", "#2b8a3e");
                g.getChildren().addAll(p("M28 60 L29 38 H35 L36 60 Z", lin("#a47148", "#6f4a2f")),
                        c(19, 31, 12, leaves), c(45, 31, 12, leaves), c(32, 22, 16, leaves), c(32, 36, 12, leaves));
            }
            case "pine" -> {
                Paint green = lin("#40c057", "#1b5e20");
                g.getChildren().addAll(r(29, 50, 6, 11, 0, k("#6f4a2f")),
                        p("M32 24 L55 52 H9 Z", green), p("M32 13 L50 38 H14 Z", green), p("M32 3 L45 24 H19 Z", green),
                        c(24, 44, 1.8, k("#ffd43b")), c(40, 32, 1.8, k("#ff6b6b")), c(30, 20, 1.6, k("#74c0fc")));
            }
            case "flower" -> {
                g.getChildren().addAll(stroke("M32 34 Q29 48 32 61", "#2f9e44", 3), p("M31 51 Q41 40 48 44 Q41 55 31 51 Z", k("#51cf66")));
                for (int i = 0; i < 6; i++) {
                    Ellipse petal = e(32, 13, 6.5, 10, rad("#ffdeeb", "#f783ac", "#d6336c"));
                    petal.getTransforms().add(new Rotate(i * 60, 32, 23));
                    g.getChildren().add(petal);
                }
                g.getChildren().add(c(32, 23, 6.5, rad("#fff3bf", "#fab005")));
            }
            case "tulip" -> {
                g.getChildren().addAll(stroke("M32 34 V61", "#2f9e44", 3), p("M31 60 Q16 50 18 36 Q28 44 31 60 Z", k("#51cf66")),
                        p("M33 60 Q48 50 46 38 Q36 46 33 60 Z", k("#40c057")),
                        p("M20 8 L26 18 L32 6 L38 18 L44 8 Q47 30 32 36 Q17 30 20 8 Z", lin("#ff8787", "#c92a2a")));
            }
            case "cactus" -> {
                Paint green = lin("#8ce99a", "#2f9e44");
                g.getChildren().addAll(r(11, 20, 9, 20, 9, green), r(11, 32, 18, 8, 8, green), r(44, 14, 9, 20, 9, green), r(36, 26, 17, 8, 8, green),
                        r(25, 10, 14, 46, 14, green),
                        stroke("M29 18 L27 17 M35 24 L37 23 M29 32 L27 31 M35 40 L37 39 M15 26 L13 25 M49 20 L51 19", "#ebfbee", 1.2),
                        c(32, 10, 3, k("#f783ac")),
                        p("M17 50 H47 L43 62 H21 Z", lin("#ff922b", "#c2410c")), r(15, 48, 34, 6, 2, k("#e8590c")));
            }
            case "leaf" -> {
                g.getChildren().addAll(p("M9 55 Q6 17 55 9 Q51 51 9 55 Z", lin("#8ce99a", "#2b8a3e")),
                        stroke("M11 53 Q30 35 52 12", "#d3f9d8", 2),
                        stroke("M22 42 L20 30 M30 34 L29 22 M38 26 L38 16 M22 42 L34 44 M30 34 L42 36 M38 26 L48 28", "#b2f2bb", 1.2),
                        stroke("M9 55 L4 60", "#2b8a3e", 2.4));
            }
            case "mushroom" -> {
                g.getChildren().addAll(p("M24 32 Q21 56 26 59 H38 Q43 56 40 32 Z", lin("#fff9db", "#e9d8a6")),
                        p("M6 33 Q8 7 32 7 Q56 7 58 33 Q32 39 6 33 Z", lin("#ff6b6b", "#c92a2a")),
                        e(22, 17, 4.5, 3.5, k("#ffffff")), e(39, 14, 3.5, 2.8, k("#ffffff")), e(47, 26, 3.5, 3, k("#ffffff")),
                        e(31, 27, 3, 2.4, k("#ffffff")), e(14, 27, 2.6, 2.2, k("#ffffff")));
            }
            case "sunflower" -> {
                g.getChildren().addAll(stroke("M32 40 V62", "#2f9e44", 3), p("M32 54 Q42 44 50 48 Q42 58 32 54 Z", k("#51cf66")));
                for (int i = 0; i < 12; i++) {
                    Ellipse petal = e(32, 10, 4.5, 9, lin("#ffe066", "#f59f00"));
                    petal.getTransforms().add(new Rotate(i * 30, 32, 24));
                    g.getChildren().add(petal);
                }
                g.getChildren().add(c(32, 24, 10, rad("#a0522d", "#5c3317")));
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(i * 60);
                    g.getChildren().add(c(32 + 5 * Math.cos(a), 24 + 5 * Math.sin(a), 1.2, k("#d9a066")));
                }
            }
            case "palm" -> {
                Paint frond = lin("#69db7c", "#2b8a3e");
                g.getChildren().addAll(p("M28 62 Q34 42 29 22 L34 22 Q40 42 36 62 Z", lin("#c08a5a", "#8a5a34")),
                        stroke("M31 30 L37 29 M32 38 L38 37 M33 46 L39 45 M33 54 L39 53", "#6f4a2f", 1.2),
                        p("M32 20 Q18 6 3 16 Q18 14 32 23 Z", frond), p("M32 20 Q46 6 61 16 Q46 14 32 23 Z", frond),
                        p("M32 21 Q14 18 8 34 Q18 24 32 23 Z", frond), p("M32 21 Q50 18 56 34 Q46 24 32 23 Z", frond),
                        p("M32 21 Q30 8 38 4 Q34 12 33 22 Z", frond),
                        c(29, 25, 3.2, k("#8a5a34")), c(35, 25, 3.2, k("#6f4a2f")));
            }
            case "clover" -> {
                g.getChildren().add(stroke("M32 32 Q36 48 46 60", "#2b8a3e", 3));
                for (int i = 0; i < 4; i++) {
                    SVGPath leaf = p(heart(32, 21, 10), lin("#69db7c", "#2b8a3e"));
                    leaf.getTransforms().add(new Rotate(45 + i * 90, 32, 31));
                    g.getChildren().add(leaf);
                }
                g.getChildren().add(c(32, 31, 2, k("#d3f9d8")));
            }

            // ============================================================ buildings
            case "house" -> {
                g.getChildren().addAll(r(41, 12, 7, 16, 0, k("#a63c06")), r(13, 30, 38, 28, 0, lin("#fff4e6", "#ffc078")),
                        p("M6 33 L32 9 L58 33 Z", lin("#ff8787", "#c92a2a")),
                        r(27, 41, 10, 17, 2, lin("#a47148", "#6f4a2f")), c(34.5, 50, 1, k("#ffd43b")),
                        r(16, 37, 8, 8, 1, lin("#d0ebff", "#74c0fc")), r(40, 37, 8, 8, 1, lin("#d0ebff", "#74c0fc")),
                        r(4, 57, 56, 3, 1.5, k("#51cf66")));
            }
            case "skyscraper" -> {
                g.getChildren().addAll(stroke("M27 2 V7", "#adb5bd", 1.6), r(16, 7, 24, 53, 0, lin("#a5d8ff", "#1c7ed6")),
                        r(38, 24, 18, 36, 0, lin("#74c0fc", "#1864ab")), r(6, 36, 12, 24, 0, lin("#91a7ff", "#364fc7")));
                for (int y = 11; y < 56; y += 6) {
                    for (int x = 19; x < 38; x += 6) g.getChildren().add(r(x, y, 3.5, 3.5, 0, Color.rgb(255, 244, 196, (x + y) % 4 == 0 ? 0.95 : 0.45)));
                }
                for (int y = 28; y < 56; y += 6) {
                    g.getChildren().addAll(r(41, y, 4, 3, 0, Color.rgb(255, 255, 255, 0.5)), r(48, y, 4, 3, 0, Color.rgb(255, 255, 255, 0.5)));
                }
                g.getChildren().add(r(4, 59, 56, 2, 1, k("#868e96")));
            }
            case "castle" -> {
                Paint stone = lin("#e9ecef", "#868e96");
                g.getChildren().addAll(r(13, 26, 38, 32, 0, stone), r(6, 18, 13, 40, 0, stone), r(45, 18, 13, 40, 0, stone));
                for (int x = 6; x < 19; x += 5) g.getChildren().add(r(x, 14, 3, 5, 0, k("#ced4da")));
                for (int x = 45; x < 58; x += 5) g.getChildren().add(r(x, 14, 3, 5, 0, k("#ced4da")));
                for (int x = 21; x < 44; x += 6) g.getChildren().add(r(x, 22, 4, 5, 0, k("#dee2e6")));
                g.getChildren().addAll(p("M25 58 V45 Q32 36 39 45 V58 Z", k("#495057")),
                        r(10, 28, 4, 7, 2, k("#495057")), r(50, 28, 4, 7, 2, k("#495057")),
                        stroke("M12 14 V3", "#495057", 1.5), p("M12 3 L21 6 L12 9 Z", k("#f03e3e")),
                        stroke("M52 14 V5", "#495057", 1.5), p("M52 5 L60 7.5 L52 10 Z", k("#4dabf7")));
            }
            case "factory" -> {
                g.getChildren().addAll(c(50, 8, 4, Color.rgb(173, 181, 189, 0.6)), c(56, 4, 3, Color.rgb(173, 181, 189, 0.45)),
                        r(45, 10, 8, 24, 0, lin("#ff8787", "#c92a2a")),
                        p("M5 34 L17 22 V34 L29 22 V34 L41 22 V34 Z", k("#868e96")),
                        r(5, 33, 54, 25, 0, lin("#dee2e6", "#868e96")),
                        r(10, 40, 8, 7, 1, k("#ffd43b")), r(23, 40, 8, 7, 1, k("#ffd43b")), r(36, 40, 8, 7, 1, k("#ffe066")),
                        r(48, 44, 7, 14, 1, k("#495057")), r(3, 57, 58, 3, 1.5, k("#495057")));
            }
            case "lighthouse" -> {
                SVGPath tower = p("M23 57 L27 20 H37 L41 57 Z", k("#ffffff"));
                Shape s1 = Shape.intersect(p("M23 57 L27 20 H37 L41 57 Z", k("#ffffff")), new Rectangle(0, 26, 64, 8));
                Shape s2 = Shape.intersect(p("M23 57 L27 20 H37 L41 57 Z", k("#ffffff")), new Rectangle(0, 42, 64, 8));
                s1.setFill(k("#f03e3e"));
                s2.setFill(k("#f03e3e"));
                g.getChildren().addAll(p("M37 14 L62 6 V24 Z", Color.rgb(255, 236, 153, 0.45)), p("M27 14 L2 6 V24 Z", Color.rgb(255, 236, 153, 0.45)),
                        tower, s1, s2, r(26, 11, 12, 9, 1, rad("#ffffff", "#ffe066", "#fab005")), r(25, 19, 14, 2, 1, k("#495057")),
                        p("M24 11 L32 3 L40 11 Z", k("#c92a2a")), r(18, 56, 28, 5, 2, k("#495057")),
                        stroke("M2 62 Q8 59 14 62 T26 62 M38 62 Q44 59 50 62 T62 62", "#4dabf7", 1.6));
                glow(g.getChildren().get(5), "#ffd43b", 8);
            }
            case "tent" -> {
                g.getChildren().addAll(p("M5 56 L32 9 L59 56 Z", lin("#ffa94d", "#e8590c")),
                        p("M32 9 L59 56 H44 Z", Color.rgb(0, 0, 0, 0.12)),
                        p("M32 24 L24 56 H40 Z", k("#5c2a0a")),
                        stroke("M32 9 L28 3 M32 9 L36 3", "#6f4a2f", 1.8), r(2, 55, 60, 3, 1.5, k("#51cf66")));
            }
            case "shop" -> {
                g.getChildren().addAll(r(9, 26, 46, 32, 0, lin("#fff9db", "#e9d8a6")));
                for (int i = 0; i < 6; i++) {
                    Paint f = i % 2 == 0 ? k("#f03e3e") : k("#ffffff");
                    g.getChildren().addAll(r(7 + i * 50 / 6.0, 16, 50 / 6.0 + 0.3, 10, 0, f), c(7 + i * 50 / 6.0 + 50 / 12.0, 26, 50 / 12.0, f));
                }
                g.getChildren().addAll(r(12, 10, 40, 7, 2, k("#364fc7")),
                        r(14, 36, 16, 12, 1, lin("#d0ebff", "#74c0fc")), r(36, 36, 13, 22, 1, lin("#a47148", "#6f4a2f")),
                        c(46, 47, 1, k("#ffd43b")), r(5, 57, 54, 3, 1.5, k("#868e96")));
            }
            case "school" -> {
                g.getChildren().addAll(r(6, 30, 52, 28, 0, lin("#ffe8cc", "#ffc078")),
                        r(23, 18, 18, 40, 0, lin("#fff4e6", "#ffd8a8")), p("M20 19 L32 7 L44 19 Z", lin("#ff8787", "#c92a2a")),
                        c(32, 26, 4.5, k("#ffffff")), stroke("M32 26 V23.5 M32 26 H34", "#495057", 1.2),
                        r(28, 42, 8, 16, 1, lin("#a47148", "#6f4a2f")),
                        r(10, 36, 8, 7, 1, lin("#d0ebff", "#74c0fc")), r(46, 36, 8, 7, 1, lin("#d0ebff", "#74c0fc")),
                        r(10, 47, 8, 7, 1, lin("#d0ebff", "#74c0fc")), r(46, 47, 8, 7, 1, lin("#d0ebff", "#74c0fc")),
                        stroke("M32 7 V1", "#495057", 1.2), p("M32 1 L38 3 L32 5 Z", k("#4dabf7")), r(3, 57, 58, 3, 1.5, k("#51cf66")));
            }

            // ============================================================ vehicles
            case "car" -> {
                g.getChildren().addAll(p("M5 43 Q5 34 14 33 L20 24 Q22 21 26 21 H40 Q44 21 47 25 L53 33 Q59 34 59 43 V47 H5 Z", lin("#ff8787", "#c92a2a")),
                        p("M23 25 H31 V33 H18 Z", lin("#e7f5ff", "#74c0fc")), p("M34 25 H40 Q42 25 44 27 L48 33 H34 Z", lin("#e7f5ff", "#74c0fc")),
                        r(54, 37, 5, 3, 1.5, k("#ffe066")), r(5, 38, 4, 3, 1.5, k("#ffa8a8")),
                        c(18, 47, 7.5, k("#212529")), c(46, 47, 7.5, k("#212529")), c(18, 47, 3.2, k("#adb5bd")), c(46, 47, 3.2, k("#adb5bd")));
            }
            case "bus" -> {
                g.getChildren().addAll(r(5, 12, 54, 38, 9, lin("#ffe066", "#f59f00")),
                        r(9, 17, 10, 13, 2, lin("#e7f5ff", "#74c0fc")), r(21, 17, 10, 13, 2, lin("#e7f5ff", "#74c0fc")),
                        r(33, 17, 10, 13, 2, lin("#e7f5ff", "#74c0fc")), r(45, 17, 10, 13, 2, lin("#e7f5ff", "#74c0fc")),
                        r(5, 35, 54, 3, 0, k("#e67700")), r(52, 40, 5, 4, 2, k("#fff9db")),
                        c(17, 50, 6.5, k("#212529")), c(47, 50, 6.5, k("#212529")), c(17, 50, 2.6, k("#adb5bd")), c(47, 50, 2.6, k("#adb5bd")));
            }
            case "bicycle" -> {
                Circle w1 = c(15, 42, 11, null);
                Circle w2 = c(49, 42, 11, null);
                for (Circle w : new Circle[]{w1, w2}) {
                    w.setStroke(k("#343a40"));
                    w.setStrokeWidth(3.2);
                }
                g.getChildren().addAll(w1, w2, c(15, 42, 2, k("#868e96")), c(49, 42, 2, k("#868e96")),
                        stroke("M15 42 L25 25 H45 L49 42 M25 25 L32 42 L45 25 M32 42 H15", "#12b886", 3),
                        stroke("M22 21 H30", "#343a40", 3.2), stroke("M25 25 L24 21", "#343a40", 2),
                        stroke("M45 25 L43 17 H49", "#343a40", 2.6), c(32, 42, 3, k("#343a40")));
            }
            case "train" -> {
                g.getChildren().addAll(stroke("M12 61 L19 51 M52 61 L45 51 M14 58 H50", "#868e96", 2),
                        r(12, 6, 40, 46, 12, lin("#74c0fc", "#1864ab")), r(18, 12, 28, 15, 4, lin("#e7f5ff", "#a5d8ff")),
                        r(12, 32, 40, 4, 0, k("#ffffff")), c(21, 43, 3.5, k("#ffe066")), c(43, 43, 3.5, k("#ffe066")),
                        r(27, 41, 10, 4, 2, k("#1864ab")));
            }
            case "plane" -> {
                Paint white = lin("#ffffff", "#adb5bd");
                SVGPath body = p("M5 33 Q6 28 14 28 H50 Q59 30 60 32 Q59 34 50 36 H14 Q6 36 5 33 Z", white);
                body.setStroke(k("#868e96"));
                body.setStrokeWidth(0.8);
                g.getChildren().addAll(p("M26 31 L18 8 H25 L40 31 Z", lin("#74c0fc", "#1c7ed6")), p("M26 33 L18 56 H25 L40 33 Z", lin("#1c7ed6", "#74c0fc")),
                        p("M9 30 L5 18 H10 L18 30 Z", lin("#ff8787", "#c92a2a")), body,
                        p("M52 29.5 Q56 30.5 57 32 H52 Z", k("#1864ab")));
                for (int x = 20; x <= 46; x += 5) g.getChildren().add(c(x, 31, 1.1, k("#1c7ed6")));
            }
            case "sailboat" -> {
                g.getChildren().addAll(stroke("M32 6 V45", "#6f4a2f", 2),
                        p("M34 8 L34 41 H55 Z", lin("#ffffff", "#dee2e6")), p("M30 14 L30 41 H12 Z", lin("#ff8787", "#f03e3e")),
                        p("M7 44 H57 L48 55 H16 Z", lin("#a47148", "#6f4a2f")),
                        stroke("M2 58 Q8 54 14 58 T26 58 T38 58 T50 58 T62 58", "#4dabf7", 2.2));
            }
            case "truck" -> {
                g.getChildren().addAll(r(3, 16, 37, 30, 3, lin("#69db7c", "#2b8a3e")), p("M40 24 H51 L60 35 V46 H40 Z", lin("#74c0fc", "#1c7ed6")),
                        p("M43 27 H50 L55 34 H43 Z", lin("#e7f5ff", "#a5d8ff")), r(56, 39, 4, 3, 1.5, k("#ffe066")),
                        r(3, 44, 57, 4, 1, k("#495057")),
                        c(14, 48, 6.5, k("#212529")), c(49, 48, 6.5, k("#212529")), c(14, 48, 2.6, k("#adb5bd")), c(49, 48, 2.6, k("#adb5bd")));
            }
            case "balloon" -> {
                Paint stripes = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                        new Stop(0, k("#f03e3e")), new Stop(0.2, k("#f03e3e")), new Stop(0.2, k("#ffd43b")), new Stop(0.4, k("#ffd43b")),
                        new Stop(0.4, k("#4dabf7")), new Stop(0.6, k("#4dabf7")), new Stop(0.6, k("#ffd43b")), new Stop(0.8, k("#ffd43b")),
                        new Stop(0.8, k("#f03e3e")), new Stop(1, k("#f03e3e")));
                g.getChildren().addAll(p("M32 3 Q57 3 55 27 Q53 39 39 46 H25 Q11 39 9 27 Q7 3 32 3 Z", stripes),
                        p("M32 3 Q57 3 55 27 Q53 39 39 46 H25 Q11 39 9 27 Q7 3 32 3 Z", rad("#ffffff55", "#ffffff00", "#00000033")),
                        stroke("M26 46 L28 52 M38 46 L36 52", "#6f4a2f", 1.2), r(26, 52, 12, 9, 2, lin("#c08a5a", "#8a5a34")));
            }

            // ============================================================ objects
            case "bulb" -> {
                Circle glass = c(32, 24, 17, rad("#ffffff", "#fff3bf", "#fcc419"));
                glow(glass, "#ffd43b", 14);
                g.getChildren().addAll(glass, stroke("M27 36 L29 24 L32 29 L35 24 L37 36", "#e67700", 1.6),
                        r(25, 39, 14, 5, 2, k("#ced4da")), r(26, 45, 12, 4, 2, k("#adb5bd")), r(27, 50, 10, 4, 2, k("#ced4da")),
                        p("M29 54 H35 L33 58 H31 Z", k("#868e96")), stroke("M19 18 Q20 12 26 10", "#ffffff", 2));
            }
            case "target" -> {
                g.getChildren().addAll(c(30, 34, 25, k("#f03e3e")), c(30, 34, 19, k("#ffffff")), c(30, 34, 13, k("#f03e3e")),
                        c(30, 34, 7, k("#ffffff")), c(30, 34, 3, k("#f03e3e")),
                        stroke("M31 33 L55 9", "#495057", 2.6), p("M52 6 L60 4 L58 12 L55 9 Z", k("#4dabf7")));
            }
            case "trophy" -> {
                Paint gold = lin("#fff3bf", "#fab005");
                g.getChildren().addAll(stroke("M18 12 H9 Q9 28 21 30 M46 12 H55 Q55 28 43 30", "#f59f00", 3.4),
                        p("M17 6 H47 V20 Q47 38 32 40 Q17 38 17 20 Z", gold), r(29, 39, 6, 9, 0, k("#f59f00")),
                        r(20, 47, 24, 10, 2, lin("#a47148", "#6f4a2f")), r(25, 50, 14, 4, 1, k("#ffd43b")),
                        p(starPath(32, 21, 7, 3), k("#fff9db")));
            }
            case "gift" -> {
                Paint red = lin("#ff8787", "#c92a2a");
                Ellipse b1 = e(25, 15, 8, 5, k("#ffd43b"));
                Ellipse b2 = e(39, 15, 8, 5, k("#ffd43b"));
                b1.setRotate(25);
                b2.setRotate(-25);
                g.getChildren().addAll(b1, b2, r(10, 27, 44, 31, 2, red), r(7, 19, 50, 10, 2, lin("#ffa8a8", "#e03131")),
                        r(28, 19, 8, 39, 0, lin("#ffe066", "#f59f00")), c(32, 19, 4, k("#fab005")));
            }
            case "key" -> {
                Circle ringShape = c(18, 32, 10, null);
                ringShape.setStroke(lin("#fff3bf", "#f59f00"));
                ringShape.setStrokeWidth(6);
                g.getChildren().addAll(ringShape, r(27, 29, 31, 6, 2, lin("#ffe066", "#f59f00")),
                        r(46, 34, 4, 8, 0, k("#f59f00")), r(53, 34, 4, 6, 0, k("#f59f00")));
            }
            case "lock" -> {
                g.getChildren().addAll(stroke("M21 30 V20 Q21 8 32 8 Q43 8 43 20 V30", "#adb5bd", 5.5),
                        r(13, 28, 38, 30, 6, lin("#ffe066", "#f59f00")), c(32, 40, 4.5, k("#5c3a0a")), p("M30 41 H34 L35 50 H29 Z", k("#5c3a0a")));
            }
            case "clock" -> {
                Circle dial = c(32, 32, 26, rad("#ffffff", "#f1f3f5", "#ced4da"));
                dial.setStroke(k("#364fc7"));
                dial.setStrokeWidth(4);
                g.getChildren().add(dial);
                for (int i = 0; i < 12; i++) {
                    double a = Math.toRadians(i * 30);
                    double r1 = i % 3 == 0 ? 17 : 19.5;
                    Line l = new Line(32 + r1 * Math.sin(a), 32 - r1 * Math.cos(a), 32 + 22 * Math.sin(a), 32 - 22 * Math.cos(a));
                    l.setStroke(k("#495057"));
                    l.setStrokeWidth(i % 3 == 0 ? 2.2 : 1.2);
                    g.getChildren().add(l);
                }
                g.getChildren().addAll(stroke("M32 32 V16", "#212529", 3), stroke("M32 32 L43 38", "#212529", 2.4), c(32, 32, 2.5, k("#f03e3e")));
            }
            case "calendar" -> {
                g.getChildren().addAll(r(9, 11, 46, 48, 8, lin("#ffffff", "#e9ecef")), r(9, 11, 46, 14, 8, k("#f03e3e")), r(9, 19, 46, 6, 0, k("#f03e3e")),
                        r(19, 6, 5, 11, 2.5, k("#495057")), r(40, 6, 5, 11, 2.5, k("#495057")));
                Text day = new Text("31");
                day.setFont(Font.font("System", FontWeight.BOLD, 24));
                day.setFill(k("#343a40"));
                day.setX(32 - day.getLayoutBounds().getWidth() / 2);
                day.setY(52);
                g.getChildren().add(day);
            }
            case "book" -> {
                g.getChildren().addAll(p("M5 15 Q19 10 32 17 Q45 10 59 15 V56 Q45 51 32 58 Q19 51 5 56 Z", lin("#4dabf7", "#1864ab")),
                        p("M8 14 Q20 9 31 15 V53 Q20 47 8 52 Z", lin("#ffffff", "#e9ecef")),
                        p("M33 15 Q44 9 56 14 V52 Q44 47 33 53 Z", lin("#ffffff", "#dee2e6")),
                        stroke("M12 20 Q20 17 27 20 M12 26 Q20 23 27 26 M12 32 Q20 29 27 32 M37 20 Q44 17 52 20 M37 26 Q44 23 52 26 M37 32 Q44 29 52 32",
                                "#adb5bd", 1.2));
            }
            case "pencil" -> {
                Group pencil = new Group(r(12, 26, 34, 12, 0, lin("#ffe066", "#f59f00")), r(12, 30, 34, 4, 0, k("#fab005")),
                        p("M46 26 L58 32 L46 38 Z", k("#f4d8a8")), p("M54 30 L58 32 L54 34 Z", k("#343a40")),
                        r(5, 26, 7, 12, 3, k("#f783ac")), r(10, 26, 4, 12, 0, k("#adb5bd")));
                pencil.getTransforms().add(new Rotate(-45, 32, 32));
                g.getChildren().add(pencil);
            }
            case "money" -> {
                g.getChildren().addAll(p("M22 17 Q13 25 11 39 Q9 58 32 58 Q55 58 53 39 Q51 25 42 17 Z", lin("#ffe8a3", "#d4a017")),
                        p("M22 17 L25 7 L32 11 L39 7 L42 17 Z", lin("#ffe8a3", "#d4a017")), r(21, 16, 22, 4, 2, k("#8a5a34")));
                Text dollar = new Text("$");
                dollar.setFont(Font.font("System", FontWeight.BOLD, 24));
                dollar.setFill(k("#2b8a3e"));
                dollar.setX(32 - dollar.getLayoutBounds().getWidth() / 2);
                dollar.setY(49);
                g.getChildren().add(dollar);
            }
            case "chart" -> {
                g.getChildren().addAll(r(11, 38, 9, 18, 2, lin("#ffa8a8", "#f03e3e")), r(24, 28, 9, 28, 2, lin("#ffe066", "#f59f00")),
                        r(37, 20, 9, 36, 2, lin("#8ce99a", "#2f9e44")), r(50, 10, 9, 46, 2, lin("#a5d8ff", "#1c7ed6")),
                        stroke("M6 4 V58 H62", "#495057", 2.4), stroke("M12 30 L26 20 L38 24 L52 6", "#7048e8", 2.4));
            }
            case "magnifier" -> {
                Circle lens = c(26, 26, 16, rad("#ffffff", "#d0ebff", "#74c0fc"));
                lens.setStroke(k("#495057"));
                lens.setStrokeWidth(5);
                lens.setOpacity(0.95);
                g.getChildren().addAll(stroke("M38 38 L56 56", "#8a5a34", 8), lens, stroke("M17 20 Q19 14 25 13", "#ffffff", 2.4));
            }
            case "chat" -> {
                g.getChildren().addAll(p("M7 13 Q7 7 13 7 H51 Q57 7 57 13 V38 Q57 44 51 44 H27 L14 55 V44 H13 Q7 44 7 38 Z", lin("#91a7ff", "#4c6ef5")),
                        c(21, 26, 3.5, k("#ffffff")), c(32, 26, 3.5, k("#ffffff")), c(43, 26, 3.5, k("#ffffff")));
            }
            case "puzzle" -> {
                g.getChildren().add(p("M10 18 H24 Q22 8 30 8 Q38 8 36 18 H50 V30 Q60 28 60 36 Q60 44 50 42 V56 H36 Q38 48 30 48 Q22 48 24 56 H10 V42"
                        + " Q18 44 18 36 Q18 28 10 30 Z", lin("#b197fc", "#7048e8")));
            }

            // ============================================================ weather
            case "cloud" -> g.getChildren().add(cloud(0, 0, 1, lin("#ffffff", "#ced4da")));
            case "suncloud" -> {
                Group sun = new Group();
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    Line ray = new Line(42 + 14 * Math.cos(a), 20 + 14 * Math.sin(a), 42 + 19 * Math.cos(a), 20 + 19 * Math.sin(a));
                    ray.setStroke(k("#fab005"));
                    ray.setStrokeWidth(3);
                    ray.setStrokeLineCap(StrokeLineCap.ROUND);
                    sun.getChildren().add(ray);
                }
                sun.getChildren().add(c(42, 20, 11, rad("#fff3bf", "#ffd43b", "#f59f00")));
                g.getChildren().addAll(sun, cloud(-4, 10, 0.9, lin("#ffffff", "#ced4da")));
            }
            case "rain" -> {
                g.getChildren().add(cloud(0, -8, 1, lin("#dee2e6", "#868e96")));
                for (double[] d : new double[][]{{18, 46}, {30, 50}, {42, 46}, {24, 56}, {38, 58}}) {
                    g.getChildren().add(p(String.format(Locale.ROOT, "M%.1f %.1f Q%.1f %.1f %.1f %.1f Q%.1f %.1f %.1f %.1f Z",
                            d[0], d[1] - 6, d[0] + 3.5, d[1], d[0], d[1] + 2, d[0] - 3.5, d[1], d[0], d[1] - 6), lin("#a5d8ff", "#1c7ed6")));
                }
            }
            case "storm" -> {
                g.getChildren().addAll(cloud(0, -8, 1, lin("#868e96", "#343a40")),
                        p("M34 34 L22 50 H31 L26 63 L44 43 H34 L40 34 Z", lin("#fff3bf", "#fab005")));
                glow(g.getChildren().get(1), "#ffd43b", 8);
            }
            case "snow" -> {
                for (int i = 0; i < 3; i++) {
                    Group arm = new Group(stroke("M32 6 V58", "#74c0fc", 3.4),
                            stroke("M26 10 L32 16 L38 10 M26 54 L32 48 L38 54", "#74c0fc", 2.6));
                    arm.getTransforms().add(new Rotate(i * 60, 32, 32));
                    g.getChildren().add(arm);
                }
                g.getChildren().add(c(32, 32, 4, k("#e7f5ff")));
                glow(g, "#a5d8ff", 6);
            }
            case "rainbow" -> {
                String[] colors = {"#f03e3e", "#fd7e14", "#ffd43b", "#51cf66", "#339af0", "#845ef7"};
                for (int i = 0; i < colors.length; i++) {
                    Arc a = new Arc(32, 48, 28 - i * 4, 28 - i * 4, 0, 180);
                    a.setType(ArcType.OPEN);
                    a.setFill(null);
                    a.setStroke(k(colors[i]));
                    a.setStrokeWidth(4.2);
                    g.getChildren().add(a);
                }
                g.getChildren().addAll(cloud(-18, 22, 0.55, lin("#ffffff", "#dee2e6")), cloud(26, 22, 0.55, lin("#ffffff", "#dee2e6")));
            }
            case "umbrella" -> {
                g.getChildren().addAll(stroke("M32 30 V52 Q32 59 26 59 Q21 59 21 54", "#495057", 3),
                        p("M5 31 Q7 6 32 6 Q57 6 59 31 Q52 26 45.5 31 Q39 26 32 31 Q25 26 18.5 31 Q12 26 5 31 Z",
                                new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, new Stop(0, k("#e64980")), new Stop(0.25, k("#e64980")),
                                        new Stop(0.25, k("#ffffff")), new Stop(0.5, k("#ffffff")), new Stop(0.5, k("#e64980")),
                                        new Stop(0.75, k("#e64980")), new Stop(0.75, k("#ffffff")), new Stop(1, k("#ffffff")))),
                        stroke("M32 6 V3", "#495057", 2.4),
                        p("M5 31 Q7 6 32 6 Q57 6 59 31 Q52 26 45.5 31 Q39 26 32 31 Q25 26 18.5 31 Q12 26 5 31 Z", rad("#ffffff00", "#00000022")));
            }
            default -> {
                return null;
            }
        }
        g.setEffect(new DropShadow(BlurType.GAUSSIAN, Color.rgb(0, 0, 0, 0.35), 4, 0, 0, 1.5));
        return g;
    }

    // ------------------------------------------------------------------ helpers

    private static void face(Group g, Paint fill) {
        Circle head = c(32, 32, 27, fill);
        head.setStroke(k("#c77d12"));
        head.setStrokeWidth(1.2);
        g.getChildren().addAll(head, e(25, 14, 9, 4, Color.rgb(255, 255, 255, 0.35)));
    }

    private static void eyes(Group g) {
        g.getChildren().addAll(e(23, 27, 3, 4.5, k("#5c3a0a")), e(41, 27, 3, 4.5, k("#5c3a0a")),
                c(24, 25.5, 1, k("#ffffff")), c(42, 25.5, 1, k("#ffffff")));
    }

    private static Paint yellow() {
        return rad("#fff7c2", "#ffd43b", "#f59f00");
    }

    private static Paint red() {
        return lin("#ff8787", "#e03131");
    }

    /** A cloud, drawn in the 64 box and moved / scaled. */
    private static SVGPath cloud(double dx, double dy, double scale, Paint fill) {
        SVGPath s = p("M16 46 Q5 46 5 37 Q5 27 16 28 Q18 15 31 15 Q42 15 45 26 Q58 24 59 35 Q59 46 48 46 Z", fill);
        s.getTransforms().addAll(new javafx.scene.transform.Translate(dx, dy), new javafx.scene.transform.Scale(scale, scale, 32, 32));
        return s;
    }

    private static String heart(double cx, double cy, double s) {
        return String.format(Locale.ROOT, "M%.2f %.2f C%.2f %.2f %.2f %.2f %.2f %.2f C%.2f %.2f %.2f %.2f %.2f %.2f Z",
                cx, cy + s * 0.9, cx - s * 1.7, cy - s * 0.2, cx - s * 0.7, cy - s * 1.4, cx, cy - s * 0.45,
                cx + s * 0.7, cy - s * 1.4, cx + s * 1.7, cy - s * 0.2, cx, cy + s * 0.9);
    }

    private static String starPath(double cx, double cy, double outer, double inner) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(-90 + i * 36);
            double r = i % 2 == 0 ? outer : inner;
            sb.append(i == 0 ? "M" : "L").append(String.format(Locale.ROOT, "%.2f %.2f ", cx + r * Math.cos(a), cy + r * Math.sin(a)));
        }
        return sb.append("Z").toString();
    }

    private static SVGPath p(String d, Paint fill) {
        SVGPath s = new SVGPath();
        s.setContent(d);
        s.setFill(fill);
        return s;
    }

    /** A stroked (not filled) path with round ends. */
    private static SVGPath stroke(String d, String color, double width) {
        SVGPath s = new SVGPath();
        s.setContent(d);
        s.setFill(null);
        s.setStroke(k(color));
        s.setStrokeWidth(width);
        s.setStrokeLineCap(StrokeLineCap.ROUND);
        s.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return s;
    }

    private static Circle c(double x, double y, double r, Paint fill) {
        Circle c = new Circle(x, y, r);
        c.setFill(fill);
        return c;
    }

    private static Ellipse e(double x, double y, double rx, double ry, Paint fill) {
        Ellipse e = new Ellipse(x, y, rx, ry);
        e.setFill(fill);
        return e;
    }

    private static Rectangle r(double x, double y, double w, double h, double arc, Paint fill) {
        Rectangle r = new Rectangle(x, y, w, h);
        r.setArcWidth(arc);
        r.setArcHeight(arc);
        r.setFill(fill);
        return r;
    }

    private static Color k(String web) {
        return Color.web(web);
    }

    private static LinearGradient lin(String top, String bottom) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, k(top)), new Stop(1, k(bottom)));
    }

    private static RadialGradient rad(String... colors) {
        Stop[] stops = new Stop[colors.length];
        for (int i = 0; i < colors.length; i++) stops[i] = new Stop(colors.length == 1 ? 0 : (double) i / (colors.length - 1), k(colors[i]));
        return new RadialGradient(0, 0, 0.35, 0.32, 0.85, true, CycleMethod.NO_CYCLE, stops);
    }

    private static void glow(Node n, String color, double radius) {
        Color c = k(color);
        n.setEffect(new DropShadow(BlurType.GAUSSIAN, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0.75), radius, 0.2, 0, 0));
    }
}
