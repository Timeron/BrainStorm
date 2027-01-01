package com.timeron.brainstorm;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Small user preferences kept in {@code ~/.brainstorm/settings.properties}. */
final class AppSettings {
    private static final Path FILE = Path.of(System.getProperty("user.home"), ".brainstorm", "settings.properties");
    private static final Properties PROPS = new Properties();

    static {
        if (Files.isRegularFile(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                PROPS.load(r);
            } catch (IOException ignored) {
                // defaults
            }
        }
    }

    private AppSettings() {
    }

    static boolean getBoolean(String key, boolean def) {
        String v = PROPS.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v);
    }

    static String getString(String key, String def) {
        return PROPS.getProperty(key, def);
    }

    static void setString(String key, String value) {
        PROPS.setProperty(key, value);
        save();
    }

    static double getDouble(String key, double def) {
        try {
            String v = PROPS.getProperty(key);
            return v == null ? def : Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** Sets several values and saves once. */
    static void putAll(java.util.Map<String, Object> values) {
        values.forEach((k, v) -> PROPS.setProperty(k, String.valueOf(v)));
        save();
    }

    static void setBoolean(String key, boolean value) {
        PROPS.setProperty(key, Boolean.toString(value));
        save();
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                PROPS.store(w, "BrainStorm settings");
            }
        } catch (IOException ignored) {
            // not critical
        }
    }
}
