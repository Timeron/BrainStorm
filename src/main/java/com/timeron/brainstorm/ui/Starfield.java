package com.timeron.brainstorm.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

import java.util.Random;

/** Night-sky background: gradient, soft nebulae and three parallax layers of stars. */
final class Starfield {
    private static final double TILE = 1400;
    private static final double[] PARALLAX = {0.04, 0.10, 0.20};
    private static final Color[] TINTS = {Color.WHITE, Color.web("#cfe0ff"), Color.web("#ffe8c2"), Color.web("#c9b8ff"), Color.web("#9be7ff")};

    private final double[] xs, ys, radii, alphas;
    private final int[] layers;
    private final Color[] colors;

    Starfield(long seed) {
        Random r = new Random(seed);
        int n = 560;
        xs = new double[n];
        ys = new double[n];
        radii = new double[n];
        alphas = new double[n];
        layers = new int[n];
        colors = new Color[n];
        for (int i = 0; i < n; i++) {
            xs[i] = r.nextDouble() * TILE;
            ys[i] = r.nextDouble() * TILE;
            int layer = r.nextDouble() < 0.55 ? 0 : (r.nextDouble() < 0.7 ? 1 : 2);
            layers[i] = layer;
            radii[i] = switch (layer) {
                case 0 -> 0.35 + r.nextDouble() * 0.5;
                case 1 -> 0.6 + r.nextDouble() * 0.8;
                default -> 0.9 + r.nextDouble() * 1.4;
            };
            alphas[i] = 0.3 + r.nextDouble() * 0.65;
            colors[i] = TINTS[r.nextInt(TINTS.length)];
        }
    }

    void draw(GraphicsContext g, double w, double h, double panX, double panY) {
        if (w <= 0 || h <= 0) return;
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#070b22")), new Stop(0.6, Color.web("#050818")), new Stop(1, Color.web("#03040d"))));
        g.fillRect(0, 0, w, h);

        double big = Math.max(w, h);
        nebula(g, w * 0.18 + panX * 0.02, h * 0.28 + panY * 0.02, big * 0.45, Color.rgb(124, 92, 255, 0.17));
        nebula(g, w * 0.86 + panX * 0.02, h * 0.78 + panY * 0.02, big * 0.50, Color.rgb(0, 209, 255, 0.09));
        nebula(g, w * 0.66 + panX * 0.03, h * 0.08 + panY * 0.03, big * 0.32, Color.rgb(255, 92, 168, 0.08));
        nebula(g, w * 0.40 + panX * 0.015, h * 0.95 + panY * 0.015, big * 0.30, Color.rgb(61, 220, 151, 0.05));
        drawStars(g, w, h, panX, panY);
    }

    /** Only the stars (used over a custom background). */
    void drawStars(GraphicsContext g, double w, double h, double panX, double panY) {
        for (int i = 0; i < xs.length; i++) {
            double f = PARALLAX[layers[i]];
            double x0 = mod(xs[i] + panX * f, TILE);
            double y0 = mod(ys[i] + panY * f, TILE);
            double r = radii[i];
            Color c = colors[i];
            for (double x = x0; x < w; x += TILE) {
                for (double y = y0; y < h; y += TILE) {
                    g.setFill(new Color(c.getRed(), c.getGreen(), c.getBlue(), alphas[i]));
                    g.fillOval(x - r, y - r, 2 * r, 2 * r);
                    if (r > 1.75) { // bright star: little diffraction cross
                        g.setStroke(new Color(c.getRed(), c.getGreen(), c.getBlue(), alphas[i] * 0.45));
                        g.setLineWidth(0.7);
                        g.strokeLine(x - r * 3.2, y, x + r * 3.2, y);
                        g.strokeLine(x, y - r * 3.2, x, y + r * 3.2);
                    }
                }
            }
        }
    }

    private static void nebula(GraphicsContext g, double cx, double cy, double r, Color c) {
        g.setFill(new RadialGradient(0, 0, cx, cy, r, false, CycleMethod.NO_CYCLE,
                new Stop(0, c), new Stop(1, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0))));
        g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
    }

    private static double mod(double v, double m) {
        double r = v % m;
        return r < 0 ? r + m : r;
    }
}
