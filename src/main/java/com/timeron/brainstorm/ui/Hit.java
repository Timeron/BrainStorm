package com.timeron.brainstorm.ui;

/** Tag stored in a node's userData so mouse events can tell what was clicked. */
record Hit(Kind kind, String id) {
    enum Kind { TOPIC, LINK, NOTES, MARKER, LABELS, RELATIONSHIP, REL_HANDLE, BOUNDARY, SUMMARY, EDITOR }
}
