package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.AppInfo;
import com.timeron.brainstorm.io.ImageUtil;
import com.timeron.brainstorm.model.Illustration;
import com.timeron.brainstorm.model.Topic;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Notes of one topic in their own window: free text plus pictures (from files, the clipboard
 * or dropped from Explorer). Saved when the window is closed or with Save; Cancel discards.
 */
final class NotesWindow {
    /** Longest side of a picture stored in the notes. */
    static final int MAX_SIDE = 1200;
    private static final double THUMB = 170;

    /** What the window hands back: text, picture ids in order and the pictures that are new to the map. */
    record Result(String text, List<String> imageIds, Map<String, Illustration> added) {
    }

    private final Stage stage = new Stage();
    private final TextArea text = new TextArea();
    private final FlowPane gallery = new FlowPane(10, 10);
    private final Label galleryHint = new Label();
    private final List<String> imageIds;
    private final Map<String, Illustration> added = new LinkedHashMap<>();
    private final Function<String, Illustration> lookup;
    private final java.util.function.Consumer<Result> onSave;
    private final String originalText;
    private final List<String> originalIds;
    private boolean finished;

    NotesWindow(Window owner, Topic topic, Function<String, Illustration> lookup, java.util.function.Consumer<Result> onSave) {
        this.lookup = lookup;
        this.onSave = onSave;
        this.originalText = topic.notes == null ? "" : topic.notes;
        this.originalIds = List.copyOf(topic.noteImages);
        this.imageIds = new ArrayList<>(topic.noteImages);

        stage.initOwner(owner);
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setTitle(trf("Notes – %s", topic.title == null || topic.title.isBlank() ? tr("(untitled)") : topic.title));
        if (AppInfo.icon() != null) stage.getIcons().add(AppInfo.icon());
        WindowChrome chrome = new WindowChrome(stage, null, this::close);

        text.setText(originalText);
        text.setWrapText(true);
        text.setPromptText(tr("Write notes for this topic…  (Ctrl+V pastes a copied picture)"));
        text.setStyle("-fx-font-size: 13.5px;");
        VBox.setVgrow(text, Priority.ALWAYS);

        Label pics = new Label("PICTURES");
        pics.getStyleClass().add("section-title");
        galleryHint.getStyleClass().add("hint");
        gallery.setPadding(new Insets(4));
        ScrollPane galleryScroll = new ScrollPane(gallery);
        galleryScroll.setFitToWidth(true);
        galleryScroll.setPrefViewportHeight(THUMB + 30);
        galleryScroll.setMinHeight(90);
        galleryScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        addImage = new Button(tr("Add picture…"));
        addImage.setOnAction(e -> chooseImages());
        addImage.setTooltip(new Tooltip(tr("Add pictures from files (also: drop files here, Ctrl+V)")));
        paste = new Button(tr("Paste picture"));
        paste.setOnAction(e -> pasteImage());
        paste.setTooltip(new Tooltip(tr("Paste a picture from the clipboard (Ctrl+V)")));
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        cancel = new Button(tr("Cancel"));
        cancel.setOnAction(e -> finish(false));
        save = new Button(tr("Save"));
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> finish(true));
        save.setTooltip(new Tooltip(tr("Save notes (Ctrl+S or Ctrl+Enter); closing the window also saves")));
        HBox buttons = new HBox(8, addImage, paste, gap, cancel, save);
        buttons.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(8, text, new HBox(8, pics, galleryHint), galleryScroll, buttons);
        body.setPadding(new Insets(12));
        body.getStyleClass().add("side-panel");

        BorderPane root = new BorderPane(body);
        root.setTop(chrome.bar());
        root.getStyleClass().add("window-frame");
        Scene scene = new Scene(root, 720, 560, SpaceTheme.BG);
        scene.getStylesheets().setAll(SpaceTheme.stylesheets());
        stage.setScene(scene);
        chrome.installResize(scene);
        stage.setMinWidth(420);
        stage.setMinHeight(320);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.isShortcutDown() && (e.getCode() == KeyCode.S || e.getCode() == KeyCode.ENTER)) {
                finish(true);
                e.consume();
            } else if (e.isShortcutDown() && e.getCode() == KeyCode.V && !readOnly
                    && Clipboard.getSystemClipboard().hasImage() && !Clipboard.getSystemClipboard().hasString()) {
                pasteImage();
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE && !changed()) {
                finish(false);
                e.consume();
            }
        });
        scene.setOnDragOver(e -> {
            if (!readOnly && (e.getDragboard().hasFiles() || e.getDragboard().hasImage())) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        scene.setOnDragDropped(e -> {
            boolean ok = false;
            if (e.getDragboard().hasFiles()) {
                addFiles(e.getDragboard().getFiles());
                ok = true;
            } else if (e.getDragboard().hasImage()) {
                addFxImage(e.getDragboard().getImage(), tr("Dropped picture"));
                ok = true;
            }
            e.setDropCompleted(ok);
            e.consume();
        });
        stage.setOnCloseRequest(e -> {
            e.consume();
            close();
        });
        rebuildGallery();
    }

    void show() {
        stage.show();
        text.requestFocus();
        text.positionCaret(text.getLength());
    }

    void toFront() {
        if (stage.isIconified()) stage.setIconified(false);
        stage.toFront();
        stage.requestFocus();
    }

    boolean isShowing() {
        return stage.isShowing();
    }

    void setOnHidden(Runnable r) {
        stage.setOnHidden(e -> r.run());
    }

    /** Closing the window saves the notes. */
    private Button addImage, paste, cancel, save;
    private boolean readOnly;

    /** For topics of an imported map: the notes can be read, not changed. */
    void setReadOnly(String why) {
        readOnly = true;
        text.setEditable(false);
        for (Button b : new Button[]{addImage, paste, cancel}) {
            b.setVisible(false);
            b.setManaged(false);
        }
        save.setText(tr("Close"));
        save.setTooltip(new Tooltip(why));
        rebuildGallery();
    }

    private void close() {
        finish(true);
    }

    private boolean changed() {
        return !text.getText().equals(originalText) || !imageIds.equals(originalIds);
    }

    private void finish(boolean save) {
        if (finished) return;
        finished = true;
        if (save && !readOnly && changed()) {
            String t = text.getText();
            onSave.accept(new Result(t == null || t.isBlank() ? null : t, List.copyOf(imageIds), Map.copyOf(added)));
        }
        stage.hide();
    }

    // ------------------------------------------------------------------ pictures

    private void chooseImages() {
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Add pictures to the notes"));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tr("Images"), "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.tif", "*.tiff"));
        List<File> files = fc.showOpenMultipleDialog(stage);
        if (files != null) addFiles(files);
    }

    private void addFiles(List<File> files) {
        List<String> errors = new ArrayList<>();
        for (File f : files) {
            try {
                addPng(ImageUtil.loadScaledPng(f, MAX_SIDE), stripExtension(f.getName()));
            } catch (Exception ex) {
                errors.add(f.getName() + ": " + ex.getMessage());
            }
        }
        if (!errors.isEmpty()) galleryHint.setText(trf("Could not add: %s", String.join("; ", errors)));
    }

    private void pasteImage() {
        Clipboard cb = Clipboard.getSystemClipboard();
        if (cb.hasImage()) {
            addFxImage(cb.getImage(), tr("Pasted picture"));
        } else if (cb.hasFiles()) {
            addFiles(cb.getFiles());
        } else {
            galleryHint.setText(tr("The clipboard holds no picture."));
        }
    }

    private void addFxImage(Image img, String name) {
        try {
            addPng(ImageUtil.toPng(ImageUtil.scaleToFit(ImageUtil.fromFx(img), MAX_SIDE)), name);
        } catch (Exception ex) {
            galleryHint.setText(trf("Could not add the picture: %s", ex.getMessage()));
        }
    }

    private void addPng(byte[] png, String name) {
        String id = ImageUtil.hash(png);
        if (lookup.apply(id) == null && !added.containsKey(id)) {
            added.put(id, new Illustration(name, Base64.getEncoder().encodeToString(png)));
        }
        if (!imageIds.contains(id)) imageIds.add(id);
        rebuildGallery();
    }

    private Illustration picture(String id) {
        Illustration ill = added.get(id);
        return ill != null ? ill : lookup.apply(id);
    }

    private static Image decode(Illustration ill) {
        if (ill == null || ill.png == null) return null;
        try {
            return new Image(new ByteArrayInputStream(Base64.getDecoder().decode(ill.png)));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void rebuildGallery() {
        gallery.getChildren().clear();
        for (String id : imageIds) {
            Illustration ill = picture(id);
            Image img = decode(ill);
            if (img == null) continue;
            ImageView iv = new ImageView(img);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            if (img.getWidth() > THUMB || img.getHeight() > THUMB) {
                if (img.getWidth() >= img.getHeight()) iv.setFitWidth(THUMB);
                else iv.setFitHeight(THUMB);
            }
            Button remove = new Button("✕");
            remove.setVisible(!readOnly);
            remove.getStyleClass().add("small-button");
            remove.setTooltip(new Tooltip(tr("Remove this picture from the notes")));
            remove.setOnAction(e -> {
                imageIds.remove(id);
                rebuildGallery();
            });
            StackPane.setAlignment(remove, Pos.TOP_RIGHT);
            StackPane card = new StackPane(iv, remove);
            card.setPadding(new Insets(4));
            card.setStyle("-fx-background-color: #0e1530; -fx-background-radius: 8; -fx-border-color: #2a3570; -fx-border-radius: 8;");
            card.setCursor(Cursor.HAND);
            Tooltip.install(card, new Tooltip((ill.name == null ? tr("Picture") : ill.name)
                    + "  (" + (int) img.getWidth() + "×" + (int) img.getHeight() + ")\n" + tr("Click to view full size")));
            card.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getTarget() != remove) viewFull(img, ill.name);
            });
            gallery.getChildren().add(card);
        }
        galleryHint.setText(imageIds.isEmpty()
                ? tr("No pictures yet – use “Add picture…”, drop image files here or paste one (Ctrl+V).")
                : trf("%s – click to view, ✕ to remove", com.timeron.brainstorm.I18n.plural(imageIds.size(), "%d picture", "%d pictures")));
    }

    private void viewFull(Image img, String name) {
        Stage v = new Stage();
        v.initOwner(stage);
        v.setTitle(name == null ? tr("Picture") : name);
        if (AppInfo.icon() != null) v.getIcons().add(AppInfo.icon());
        ImageView iv = new ImageView(img);
        ScrollPane sp = new ScrollPane(new StackPane(iv));
        sp.setFitToWidth(true);
        sp.setFitToHeight(true);
        sp.setStyle("-fx-background: #070b1d;");
        Scene sc = new Scene(sp, Math.min(img.getWidth() + 24, 1200), Math.min(img.getHeight() + 24, 860), SpaceTheme.BG);
        sc.getStylesheets().setAll(SpaceTheme.stylesheets());
        sc.setOnKeyPressed(k -> {
            if (k.getCode() == KeyCode.ESCAPE) v.close();
        });
        v.setScene(sc);
        v.show();
    }

    private static String stripExtension(String n) {
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }
}
