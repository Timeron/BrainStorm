package com.timeron.brainstorm.model;

/**
 * Custom background of a map. A map without one ({@code MindMap.background == null}) uses its theme's
 * background (the starry sky of "Space", the plain colour of "Blue").
 */
public class MapBackground {
    public static final String SOLID = "solid", GRADIENT = "gradient";

    /** {@link #SOLID} or {@link #GRADIENT}. */
    public String mode = SOLID;
    /** Solid colour, or the start colour of the gradient (#RRGGBB). */
    public String color1 = "#0b1024";
    /** End colour of the gradient (#RRGGBB). */
    public String color2 = "#1b1550";
    /** Direction of the gradient axis in degrees: 0 = left → right, 90 = top → bottom. */
    public double angle = 90;
    /** Shift of the gradient's middle along its axis, in percent of the half-length (-100 … 100). */
    public double offset = 0;
    /** Draw the theme's stars over the colours. */
    public boolean stars;

    public boolean isGradient() {
        return GRADIENT.equals(mode);
    }

    public MapBackground copy() {
        MapBackground b = new MapBackground();
        b.mode = mode;
        b.color1 = color1;
        b.color2 = color2;
        b.angle = angle;
        b.offset = offset;
        b.stars = stars;
        return b;
    }

    /** Keeps values in range after loading a file. */
    public void repair() {
        if (!GRADIENT.equals(mode)) mode = SOLID;
        if (color1 == null || !color1.matches("#[0-9a-fA-F]{6}")) color1 = "#0b1024";
        if (color2 == null || !color2.matches("#[0-9a-fA-F]{6}")) color2 = "#1b1550";
        angle = ((angle % 360) + 360) % 360;
        offset = Math.max(-100, Math.min(100, offset));
    }
}
