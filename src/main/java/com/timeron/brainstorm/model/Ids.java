package com.timeron.brainstorm.model;

import java.util.UUID;

public final class Ids {
    private Ids() {
    }

    public static String next() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
