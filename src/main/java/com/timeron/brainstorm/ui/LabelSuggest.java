package com.timeron.brainstorm.ui;

import javafx.geometry.Bounds;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Popup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Suggests labels that already exist in the map while typing comma separated labels into a text field.
 * The suggestion list never takes the keyboard focus: ↓/↑ choose, Enter or Tab accept, Esc closes the list,
 * a click on a suggestion accepts it. With no suggestion highlighted, Enter keeps its normal meaning.
 */
final class LabelSuggest {
    private static final int MAX_ITEMS = 8;

    private final TextField field;
    private final Supplier<List<String>> labels;
    private final Popup popup = new Popup();
    private final ListView<String> list = new ListView<>();
    private boolean applying;

    private LabelSuggest(TextField field, Supplier<List<String>> labels) {
        this.field = field;
        this.labels = labels;
        list.getStyleClass().add("suggest-list");
        list.setFocusTraversable(false);
        list.setPrefWidth(220);
        list.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });
        list.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            javafx.scene.Node n = (javafx.scene.Node) e.getPickResult().getIntersectedNode();
            while (n != null && !(n instanceof ListCell<?>)) n = n.getParent();
            if (n instanceof ListCell<?> cell && !cell.isEmpty()) accept((String) cell.getItem());
            e.consume();
        });
        popup.getContent().add(list);
        popup.setAutoHide(true);
        popup.setHideOnEscape(false);

        field.textProperty().addListener((o, a, b) -> {
            if (!applying) update();
        });
        field.caretPositionProperty().addListener((o, a, b) -> {
            if (!applying && popup.isShowing()) update();
        });
        field.focusedProperty().addListener((o, a, now) -> {
            if (!now) popup.hide();
        });
        field.sceneProperty().addListener((o, a, s) -> {
            if (s == null) popup.hide();
        });
        field.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
    }

    /** Adds label suggestions to a field. */
    static LabelSuggest attach(TextField field, Supplier<List<String>> labels) {
        return new LabelSuggest(field, labels);
    }

    /** Shows the suggestions for the current text right away (e.g. when an editor opens). */
    void showNow() {
        javafx.application.Platform.runLater(this::update);
    }

    private void onKey(KeyEvent e) {
        if (!popup.isShowing()) {
            if (e.getCode() == KeyCode.DOWN || (e.getCode() == KeyCode.SPACE && e.isControlDown())) {
                update();
                if (popup.isShowing()) list.getSelectionModel().selectFirst();
                e.consume();
            }
            return;
        }
        int n = list.getItems().size(), i = list.getSelectionModel().getSelectedIndex();
        switch (e.getCode()) {
            case DOWN -> {
                list.getSelectionModel().select(i < 0 ? 0 : Math.min(n - 1, i + 1));
                list.scrollTo(list.getSelectionModel().getSelectedIndex());
                e.consume();
            }
            case UP -> {
                if (i <= 0) list.getSelectionModel().clearSelection();
                else list.getSelectionModel().select(i - 1);
                e.consume();
            }
            case ENTER -> {
                if (i >= 0) {
                    accept(list.getItems().get(i));
                    e.consume();
                } else {
                    popup.hide();
                }
            }
            case TAB -> {
                accept(list.getItems().get(Math.max(0, i)));
                e.consume();
            }
            case ESCAPE -> {
                popup.hide();
                e.consume();
            }
            default -> { }
        }
    }

    /** The label being typed: text between the previous comma and the caret. */
    private int tokenStart() {
        String t = field.getText() == null ? "" : field.getText();
        int caret = Math.min(field.getCaretPosition(), t.length());
        return t.lastIndexOf(',', caret - 1) + 1;
    }

    private void update() {
        String t = field.getText() == null ? "" : field.getText();
        int caret = Math.min(field.getCaretPosition(), t.length()), start = tokenStart();
        String typed = t.substring(start, caret).strip().toLowerCase(Locale.ROOT);
        Set<String> present = new HashSet<>();
        for (String s : t.split(",")) present.add(s.strip().toLowerCase(Locale.ROOT));

        List<String> starts = new ArrayList<>(), contains = new ArrayList<>();
        for (String l : labels.get()) {
            String low = l.toLowerCase(Locale.ROOT);
            if (present.contains(low) && !low.equals(typed)) continue; // already in the field
            if (low.equals(typed)) continue;                          // fully typed already
            if (typed.isEmpty() || low.startsWith(typed)) starts.add(l);
            else if (low.contains(typed)) contains.add(l);
        }
        starts.addAll(contains);
        List<String> items = starts.subList(0, Math.min(MAX_ITEMS, starts.size()));
        if (items.isEmpty() || !field.isFocused() || field.getScene() == null) {
            popup.hide();
            return;
        }
        list.getStylesheets().setAll(SpaceTheme.stylesheets()); // the popup has its own scene
        list.getItems().setAll(items);
        list.getSelectionModel().clearSelection();
        list.setPrefHeight(Math.min(items.size(), MAX_ITEMS) * 26 + 10); // cells + padding + border: no scroll bar
        Bounds b = field.localToScreen(field.getBoundsInLocal());
        if (b == null) return;
        list.setPrefWidth(Math.max(180, Math.min(320, b.getWidth())));
        if (!popup.isShowing()) popup.show(field, b.getMinX(), b.getMaxY() + 2);
        else {
            popup.setX(b.getMinX());
            popup.setY(b.getMaxY() + 2);
        }
    }

    private void accept(String label) {
        String t = field.getText() == null ? "" : field.getText();
        int caret = Math.min(field.getCaretPosition(), t.length()), start = tokenStart();
        int end = t.indexOf(',', caret);
        String before = t.substring(0, start).stripTrailing();
        String after = end < 0 ? "" : t.substring(end + 1).strip();
        String head = (before.isEmpty() ? "" : before + " ") + label;
        String text = head + ", " + (after.isEmpty() ? "" : after);
        applying = true;
        try {
            field.setText(text);
            field.positionCaret(head.length() + 2);
        } finally {
            applying = false;
        }
        popup.hide();
    }
}
