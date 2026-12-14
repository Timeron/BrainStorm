package com.timeron.brainstorm.model;

import java.util.ArrayList;
import java.util.List;

/** A brace grouping a contiguous range of sibling topics, with its own summary topic. */
public class Summary {
    public String id = Ids.next();
    public List<String> topicIds = new ArrayList<>();
    public Topic topic = new Topic("Summary");

    public Summary() {
    }

    public Summary(List<String> topicIds) {
        this.topicIds = new ArrayList<>(topicIds);
    }
}
