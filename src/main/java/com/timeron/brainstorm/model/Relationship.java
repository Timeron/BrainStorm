package com.timeron.brainstorm.model;

/** A free connection (curved dashed arrow) between any two topics. */
public class Relationship {
    public String id = Ids.next();
    public String fromId;
    public String toId;
    public String title = "";
    /** Legacy single bend (perpendicular offset); used only when no control vectors are set. */
    public Double offset;
    /**
     * Control vectors of the cubic curve: (c1x, c1y) is relative to the centre of the start topic,
     * (c2x, c2y) relative to the centre of the end topic. Null = automatic curve.
     */
    public Double c1x, c1y, c2x, c2y;

    public boolean hasControls() {
        return c1x != null && c1y != null && c2x != null && c2y != null;
    }

    public void clearControls() {
        c1x = c1y = c2x = c2y = null;
        offset = null;
    }

    public Relationship() {
    }

    public Relationship(String fromId, String toId) {
        this.fromId = fromId;
        this.toId = toId;
    }
}
