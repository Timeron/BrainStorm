package com.timeron.brainstorm;

import javafx.scene.image.Image;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Application name, version (from the Maven build) and icon. */
public final class AppInfo {
    public static final String NAME;
    public static final String VERSION;

    static {
        Properties p = new Properties();
        try (InputStream in = AppInfo.class.getResourceAsStream("/com/timeron/brainstorm/version.properties")) {
            if (in != null) p.load(in);
        } catch (IOException ignored) {
            // fall back to defaults below
        }
        String v = p.getProperty("version", "");
        VERSION = v.isBlank() || v.startsWith("${") ? "dev" : v;
        String n = p.getProperty("name", "");
        NAME = n.isBlank() || n.startsWith("${") ? "BrainStorm" : n;
    }

    private AppInfo() {
    }

    /** The application icon, or null when it is missing. */
    public static Image icon() {
        InputStream in = AppInfo.class.getResourceAsStream("/com/timeron/brainstorm/icon.png");
        return in == null ? null : new Image(in);
    }
}
