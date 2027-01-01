package com.timeron.brainstorm.ui;

import com.timeron.brainstorm.model.MapBackground;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;

/** Paints a custom map background: a solid colour or a linear gradient with an angle and an offset. */
final class BackgroundPainter {
    private BackgroundPainter() {
    }

    static void paint(MapBackground b, Starfield stars, GraphicsContext g, double w, double h, double panX, double panY) {
        if (w <= 0 || h <= 0) return;
        g.setFill(paint(b, w, h));
        g.fillRect(0, 0, w, h);
        if (b.stars) stars.drawStars(g, w, h, panX, panY);
    }

    /**
     * The fill for a w × h area. The gradient axis goes through the centre at {@code angle} degrees and spans
     * the whole area (corner to corner along the axis); {@code offset} moves the middle of the transition along
     * the axis by a percentage of its half-length, so one colour takes more of the area.
     */
    static Paint paint(MapBackground b, double w, double h) {
        Color c1 = color(b.color1, Color.web("#0b1024"));
        if (!b.isGradient()) return c1;
        Color c2 = color(b.color2, Color.web("#1b1550"));
        double a = Math.toRadians(b.angle);
        double dx = Math.cos(a), dy = Math.sin(a);
        double half = (Math.abs(w * dx) + Math.abs(h * dy)) / 2; // half-length of the axis inside the area
        double cx = w / 2, cy = h / 2;
        double mid = 0.5 + Math.max(-1, Math.min(1, b.offset / 100.0)) * 0.5; // where the colours meet (0…1)
        Color middle = c1.interpolate(c2, 0.5);
        return new LinearGradient(cx - dx * half, cy - dy * half, cx + dx * half, cy + dy * half, false,
                CycleMethod.NO_CYCLE,
                new Stop(0, c1), new Stop(Math.max(0.001, Math.min(0.999, mid)), middle), new Stop(1, c2));
    }

    static Color color(String hex, Color fallback) {
        try {
            return hex == null ? fallback : Color.web(hex);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
