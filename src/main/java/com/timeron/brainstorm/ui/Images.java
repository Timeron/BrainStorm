package com.timeron.brainstorm.ui;

import com.timeron.brainstorm.model.Illustration;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

final class Images {
    private static final Map<String, Image> ILLUSTRATIONS = new HashMap<>();

    private Images() {
    }

    /** Renders vector artwork drawn in a {@code size}×{@code size} box into a crisp bitmap. */
    static Image render(Node art, double size, double scale) {
        Rectangle pin = new Rectangle(size, size, Color.TRANSPARENT);
        Group g = new Group(pin, art);
        g.setClip(new Rectangle(size, size));
        SnapshotParameters p = new SnapshotParameters();
        p.setFill(Color.TRANSPARENT);
        p.setTransform(new Scale(scale, scale));
        return g.snapshot(p, null);
    }

    /** Decodes an embedded illustration (ids are content hashes, so caching by id is safe). */
    static Image illustration(String id, Illustration ill) {
        if (id == null || ill == null || ill.png == null) return null;
        return ILLUSTRATIONS.computeIfAbsent(id, k -> {
            try {
                return new Image(new ByteArrayInputStream(Base64.getDecoder().decode(ill.png)));
            } catch (IllegalArgumentException ex) {
                return null;
            }
        });
    }
}
