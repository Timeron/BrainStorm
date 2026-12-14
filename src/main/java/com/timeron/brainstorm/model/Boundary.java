package com.timeron.brainstorm.model;

import java.util.ArrayList;
import java.util.List;

/** A frame drawn around a contiguous range of sibling topics (with their subtrees). */
public class Boundary {
    public String id = Ids.next();
    public String title = "";
    public List<String> topicIds = new ArrayList<>();
    /** Decorations shown in the title tag in the top-left corner. */
    public List<String> markers = new ArrayList<>();
    public String sticker;
    public String illustration;

    public boolean hasTag() {
        return (title != null && !title.isBlank()) || !markers.isEmpty() || sticker != null || illustration != null;
    }

    public Boundary() {
    }

    public Boundary(List<String> topicIds) {
        this.topicIds = new ArrayList<>(topicIds);
    }
}
