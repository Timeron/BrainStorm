package com.timeron.brainstorm.ui;

import javafx.scene.Group;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.util.Locale;
import java.util.Random;

/**
 * Hand-drawn pencil look: outlines and connectors drawn as two slightly wobbly graphite strokes that overshoot
 * where they close, like a quick sketch. The wobble is seeded (by topic id), so a shape does not change when the
 * map is redrawn.
 */
final class Sketch {
    private Sketch() {
    }

    /** Pencil line width for a topic at {@code depth} (0 = central topic): every level is drawn thinner. */
    static double width(int depth) {
        double[] w = {3.0, 2.3, 1.7, 1.25, 0.95};
        return depth < 0 ? w[0] : depth < w.length ? w[depth] : 0.75;
    }

    /** Two pencil strokes around a rounded rectangle (0,0)–(w,h). */
    static Group roundedRect(double w, double h, double r, long seed, Color color, double width) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        Group g = new Group(
                stroke(rectPath(w, h, r, seed, 1.1, 9), color, width, 0.9),
                stroke(rectPath(w, h, r, seed * 31 + 7, 1.5, 14), color, Math.max(0.5, width * 0.55), 0.45));
        g.setMouseTransparent(true);
        return g;
    }

    /** Two pencil strokes along a cubic curve. */
    static Group curve(double sx, double sy, double c1x, double c1y, double c2x, double c2y, double ex, double ey,
                       long seed, Color color, double width) {
        Group g = new Group(
                stroke(curvePath(sx, sy, c1x, c1y, c2x, c2y, ex, ey, seed, 0.9), color, width, 0.85),
                stroke(curvePath(sx, sy, c1x, c1y, c2x, c2y, ex, ey, seed * 17 + 3, 1.3), color, Math.max(0.5, width * 0.5), 0.4));
        g.setMouseTransparent(true);
        return g;
    }

    private static SVGPath stroke(String d, Color color, double width, double opacity) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        p.setFill(null);
        p.setStroke(color);
        p.setStrokeWidth(width);
        p.setOpacity(opacity);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return p;
    }

    // ------------------------------------------------------------------ geometry

    /** Smooth wobble along the stroke (sum of two sines with random phases). */
    private record Wobble(double p1, double p2, double p3, double amp) {
        static Wobble of(Random rnd, double amp) {
            return new Wobble(rnd.nextDouble() * 6.3, rnd.nextDouble() * 6.3, rnd.nextDouble() * 6.3, amp);
        }

        double at(double s) {
            return amp * (0.55 * Math.sin(s / 31 + p1) + 0.3 * Math.sin(s / 11.3 + p2) + 0.15 * Math.sin(s / 4.7 + p3));
        }
    }

    private static String rectPath(double w, double h, double r, long seed, double amp, double overshoot) {
        Random rnd = new Random(seed);
        Wobble wob = Wobble.of(rnd, amp);
        double straightW = w - 2 * r, straightH = h - 2 * r, arc = Math.PI * r / 2;
        double per = 2 * straightW + 2 * straightH + 4 * arc;
        if (per <= 1) return "";
        double start = rnd.nextDouble() * per;
        double total = per + overshoot;
        StringBuilder sb = new StringBuilder();
        int steps = (int) Math.max(12, total / 3.5);
        for (int i = 0; i <= steps; i++) {
            double s = i * total / steps;
            double[] pn = rectPoint((start + s) % per, w, h, r, straightW, straightH, arc);
            double off = wob.at(s);
            if (s > per - overshoot) off += (s - (per - overshoot)) / overshoot * 1.6; // the pencil drifts off where it closes
            double x = pn[0] + pn[2] * off, y = pn[1] + pn[3] * off;
            sb.append(i == 0 ? "M" : "L").append(fmt(x)).append(' ').append(fmt(y)).append(' ');
        }
        return sb.toString();
    }

    /** Point on the rounded rectangle at arc length {@code s} (clockwise from the top-left end of the top edge) and its outward normal. */
    private static double[] rectPoint(double s, double w, double h, double r, double sw, double sh, double arc) {
        if (s < sw) return new double[]{r + s, 0, 0, -1};
        s -= sw;
        if (s < arc) return corner(w - r, r, -Math.PI / 2 + s / Math.max(r, 1e-6), r);
        s -= arc;
        if (s < sh) return new double[]{w, r + s, 1, 0};
        s -= sh;
        if (s < arc) return corner(w - r, h - r, s / Math.max(r, 1e-6), r);
        s -= arc;
        if (s < sw) return new double[]{w - r - s, h, 0, 1};
        s -= sw;
        if (s < arc) return corner(r, h - r, Math.PI / 2 + s / Math.max(r, 1e-6), r);
        s -= arc;
        if (s < sh) return new double[]{0, h - r - s, -1, 0};
        s -= sh;
        return corner(r, r, Math.PI + s / Math.max(r, 1e-6), r);
    }

    private static double[] corner(double cx, double cy, double a, double r) {
        double nx = Math.cos(a), ny = Math.sin(a);
        return new double[]{cx + r * nx, cy + r * ny, nx, ny};
    }

    private static String curvePath(double sx, double sy, double c1x, double c1y, double c2x, double c2y, double ex, double ey,
                                    long seed, double amp) {
        Random rnd = new Random(seed);
        Wobble wob = Wobble.of(rnd, amp);
        double len = Math.hypot(ex - sx, ey - sy) + Math.hypot(c1x - sx, c1y - sy) * 0.3 + Math.hypot(ex - c2x, ey - c2y) * 0.3;
        int steps = (int) Math.max(8, len / 4);
        StringBuilder sb = new StringBuilder();
        double px = sx, py = sy;
        double s = 0;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps, u = 1 - t;
            double x = u * u * u * sx + 3 * u * u * t * c1x + 3 * u * t * t * c2x + t * t * t * ex;
            double y = u * u * u * sy + 3 * u * u * t * c1y + 3 * u * t * t * c2y + t * t * t * ey;
            // tangent -> normal
            double dx = 3 * u * u * (c1x - sx) + 6 * u * t * (c2x - c1x) + 3 * t * t * (ex - c2x);
            double dy = 3 * u * u * (c1y - sy) + 6 * u * t * (c2y - c1y) + 3 * t * t * (ey - c2y);
            double dl = Math.hypot(dx, dy);
            double nx = dl < 1e-6 ? 0 : -dy / dl, ny = dl < 1e-6 ? 0 : dx / dl;
            s += Math.hypot(x - px, y - py);
            px = x;
            py = y;
            double fade = Math.min(1, Math.min(t, 1 - t) * 6); // ends stay on the topics
            double off = wob.at(s) * fade;
            sb.append(i == 0 ? "M" : "L").append(fmt(x + nx * off)).append(' ').append(fmt(y + ny * off)).append(' ');
        }
        return sb.toString();
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    // ------------------------------------------------------------------ stickers

    /**
     * Pencil drawing of a picture: its outline and the borders between its colours become graphite lines, dark
     * areas get hatching (cross-hatching where they are darkest), with a little grain. Transparent elsewhere.
     */
    static Image pencilDrawing(Image src, Color ink, long seed) {
        int w = (int) src.getWidth(), h = (int) src.getHeight();
        if (w < 3 || h < 3) return src;
        PixelReader pr = src.getPixelReader();
        double[] a = new double[w * h], l = new double[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = pr.getArgb(x, y);
                int i = y * w + x;
                a[i] = (argb >>> 24) / 255.0;
                double r = (argb >> 16 & 255) / 255.0, g = (argb >> 8 & 255) / 255.0, b = (argb & 255) / 255.0;
                l[i] = 0.2126 * r + 0.7152 * g + 0.0722 * b;
            }
        }
        // the colours, seen through the alpha: edges between colours and the silhouette alike
        double[] v = new double[w * h];
        for (int i = 0; i < v.length; i++) v[i] = a[i] * (0.35 + 0.65 * l[i]);
        double scale = w / 128.0;
        double spacing = Math.max(3, 5.5 * scale);
        Random rnd = new Random(seed);
        WritableImage out = new WritableImage(w, h);
        PixelWriter pw = out.getPixelWriter();
        int ir = (int) Math.round(ink.getRed() * 255), ig = (int) Math.round(ink.getGreen() * 255), ib = (int) Math.round(ink.getBlue() * 255);
        double ph = rnd.nextDouble() * spacing;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                double eA = sobel(a, w, h, x, y), eV = sobel(v, w, h, x, y);
                double line = smooth(0.35, 1.3, eA) * 0.95 + smooth(0.18, 0.8, eV) * 0.75;
                double dark = a[i] * (1 - l[i]);
                double hatch = 0;
                if (a[i] > 0.5) {
                    double wob = Math.sin(y * 0.35 + seed % 7) * 0.6;
                    if (dark > 0.32 && mod(x + y + ph + wob, spacing) < 1.1) hatch = 0.35 + 0.3 * dark;
                    if (dark > 0.58 && mod(x - y + ph - wob, spacing) < 1.0) hatch = Math.max(hatch, 0.4 + 0.3 * dark);
                    if (dark > 0.8 && mod(x + ph, spacing * 0.9) < 0.9) hatch = Math.max(hatch, 0.35);
                }
                double alpha = Math.min(1, Math.max(line, hatch)) * (0.72 + 0.28 * rnd.nextDouble());
                if (alpha < 0.04) alpha = 0;
                pw.setArgb(x, y, (int) Math.round(alpha * 255) << 24 | ir << 16 | ig << 8 | ib);
            }
        }
        return out;
    }

    private static double sobel(double[] f, int w, int h, int x, int y) {
        int x0 = Math.max(0, x - 1), x1 = Math.min(w - 1, x + 1), y0 = Math.max(0, y - 1), y1 = Math.min(h - 1, y + 1);
        double gx = f[y0 * w + x1] + 2 * f[y * w + x1] + f[y1 * w + x1] - f[y0 * w + x0] - 2 * f[y * w + x0] - f[y1 * w + x0];
        double gy = f[y1 * w + x0] + 2 * f[y1 * w + x] + f[y1 * w + x1] - f[y0 * w + x0] - 2 * f[y0 * w + x] - f[y0 * w + x1];
        return Math.hypot(gx, gy);
    }

    private static double smooth(double lo, double hi, double v) {
        double t = Math.max(0, Math.min(1, (v - lo) / (hi - lo)));
        return t * t * (3 - 2 * t);
    }

    private static double mod(double v, double m) {
        double r = v % m;
        return r < 0 ? r + m : r;
    }

    // ------------------------------------------------------------------ paper

    /** Sketchbook paper: a warm tone with fine grain and a few fibres that move with the map. */
    static void paper(GraphicsContext g, Color paper, double w, double h, double panX, double panY) {
        g.setFill(paper);
        g.fillRect(0, 0, w, h);
        final int tile = 220;
        int tx0 = (int) Math.floor(-panX / tile) - 1, ty0 = (int) Math.floor(-panY / tile) - 1;
        int tx1 = (int) Math.ceil((w - panX) / tile), ty1 = (int) Math.ceil((h - panY) / tile);
        for (int tx = tx0; tx <= tx1; tx++) {
            for (int ty = ty0; ty <= ty1; ty++) {
                Random rnd = new Random(tx * 73_856_093L ^ ty * 19_349_663L);
                double ox = tx * tile + panX, oy = ty * tile + panY;
                for (int i = 0; i < 90; i++) {
                    double x = ox + rnd.nextDouble() * tile, y = oy + rnd.nextDouble() * tile;
                    double s = 0.5 + rnd.nextDouble() * 1.1;
                    g.setFill(Color.rgb(90, 80, 60, 0.05 + rnd.nextDouble() * 0.08));
                    g.fillOval(x, y, s, s);
                }
                g.setLineWidth(0.6);
                for (int i = 0; i < 4; i++) {
                    double x = ox + rnd.nextDouble() * tile, y = oy + rnd.nextDouble() * tile;
                    double a = rnd.nextDouble() * Math.PI, l = 6 + rnd.nextDouble() * 14;
                    g.setStroke(Color.rgb(120, 105, 80, 0.06 + rnd.nextDouble() * 0.05));
                    g.strokeLine(x, y, x + Math.cos(a) * l, y + Math.sin(a) * l);
                }
            }
        }
    }
}
