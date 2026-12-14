package com.timeron.brainstorm.model;

/** An imported picture embedded in the map file (PNG, at most 50 px on the longest side). */
public class Illustration {
    public String name;
    /** Base64-encoded PNG bytes. */
    public String png;

    public Illustration() {
    }

    public Illustration(String name, String png) {
        this.name = name;
        this.png = png;
    }
}
