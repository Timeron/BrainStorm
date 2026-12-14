package com.timeron.brainstorm.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.timeron.brainstorm.model.MindMap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads and writes .bstorm files (JSON, illustrations embedded as Base64 PNG). */
public final class MapStorage {
    public static final String EXTENSION = "bstorm";

    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private MapStorage() {
    }

    public static String toJson(MindMap map) {
        return COMPACT.toJson(map);
    }

    public static MindMap fromJson(String json) {
        MindMap map = COMPACT.fromJson(json, MindMap.class);
        if (map == null) map = MindMap.createDefault();
        map.repair();
        return map;
    }

    public static void save(MindMap map, Path file) throws IOException {
        map.pruneIllustrations();
        Files.writeString(file, PRETTY.toJson(map), StandardCharsets.UTF_8);
    }

    public static MindMap load(Path file) throws IOException {
        try {
            return fromJson(Files.readString(file, StandardCharsets.UTF_8));
        } catch (JsonParseException | IllegalStateException ex) {
            throw new IOException("Not a valid BrainStorm file: " + ex.getMessage(), ex);
        }
    }
}
