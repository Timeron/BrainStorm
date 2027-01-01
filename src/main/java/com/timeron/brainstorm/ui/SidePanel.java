package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.io.IllustrationLibrary;
import com.timeron.brainstorm.model.Boundary;
import com.timeron.brainstorm.model.Relationship;
import com.timeron.brainstorm.model.Topic;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Right-hand inspector: topic properties (notes, labels, link, image), markers, stickers and illustrations. */
public class SidePanel extends VBox {
    private final MapCanvas canvas;
    private final IllustrationLibrary library;
    private final IllustrationLibrary stickerLibrary;
    private final TilePane ownStickers = new TilePane(8, 8);
    private final Label noOwnStickers = new Label();
    private final Label lockedInfo = new Label();
    private final Label ownStickersTitle = new Label();
    private static final String STYLE_AUTO = "auto";
    private final javafx.scene.control.ComboBox<String> stickerStyle = new javafx.scene.control.ComboBox<>();
    private boolean syncingStickerStyle;
    /** Pencil colour the sticker buttons are drawn with (null = colour), to redraw them when it changes. */
    private javafx.scene.paint.Color shownInk;
    private boolean stickerInkShown;
    private final TextField stickerSearch = new TextField();
    private final Label noStickerMatch = new Label();
    /** Section title → its tiles, for hiding sections without matches. */
    private final Map<Label, TilePane> stickerSections = new java.util.LinkedHashMap<>();

    private final TabPane tabs = new TabPane();
    private final Tab topicTab = new Tab(tr("Topic"));
    private final Tab markersTab = new Tab(tr("Markers"));
    private final Tab stickersTab = new Tab(tr("Stickers"));
    private final Tab illustrationsTab = new Tab(tr("Illustrations"));

    private final Label header = new Label();
    private final TextField titleField = new TextField();
    private final TextArea notesArea = new TextArea();
    private final FlowPane labelChips = new FlowPane(6, 6);
    private final TextField labelField = new TextField();
    private final Label notesInfo = new Label();
    private final TextField linkField = new TextField();
    private final Label linkInfo = new Label();
    private final StackPane imagePreview = new StackPane();
    private final Label imageName = new Label();
    private final Button removeImage = new Button(tr("Remove image"));
    private final VBox topicForm = new VBox(8);
    private final Label noSelection = new Label(tr("Select a topic on the map to edit its notes, labels, link and image."));

    private final Map<String, Button> markerButtons = new HashMap<>();
    private final Map<String, Button> stickerButtons = new HashMap<>();
    private final ListView<IllustrationLibrary.Entry> illustrationList = new ListView<>();
    private final TextField illustrationSearch = new TextField();

    private String currentId;

    // ---- relationship style ----
    private final VBox relationForm = new VBox(8);
    private final Map<String, Button> relColorButtons = new java.util.LinkedHashMap<>();
    private final javafx.scene.control.ColorPicker relColorPicker = new javafx.scene.control.ColorPicker();
    private final javafx.scene.control.Slider relOpacity = new javafx.scene.control.Slider(10, 100, 100);
    private final Label relOpacityValue = new Label("100 %");
    private final Map<String, Button> relPatternButtons = new java.util.LinkedHashMap<>();
    private final Map<Double, Button> relWidthButtons = new java.util.LinkedHashMap<>();
    private final Map<String, Button> relArrowButtons = new java.util.LinkedHashMap<>();
    private boolean opacityNewStep = true;
    private boolean updating;
    private boolean titleEdited, notesEdited;

    public SidePanel(MapCanvas canvas, IllustrationLibrary library, IllustrationLibrary stickerLibrary) {
        this.canvas = canvas;
        this.library = library;
        this.stickerLibrary = stickerLibrary;
        getStyleClass().add("side-panel");
        setPrefWidth(330);
        setMinWidth(280);

        header.getStyleClass().add("panel-header");
        header.setMaxWidth(Double.MAX_VALUE);
        header.setWrapText(true);

        for (Tab t : List.of(topicTab, markersTab, stickersTab, illustrationsTab)) t.setClosable(false);
        topicTab.setContent(scroll(buildTopicTab()));
        markersTab.setContent(scroll(buildMarkersTab()));
        stickersTab.setContent(scroll(buildStickersTab()));
        illustrationsTab.setContent(buildIllustrationsTab());
        tabs.getTabs().addAll(topicTab, markersTab, stickersTab, illustrationsTab);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        getChildren().addAll(header, tabs);

        update();
    }

    // =====================================================================================  public

    /** Re-reads the selected topic; first commits pending text edits of the previously shown topic. */
    public void update() {
        if (updating) return;
        updating = true;
        try {
            commitPending();
            syncStickerStyle();
            show(canvas.getPrimaryTopic());
        } finally {
            updating = false;
        }
    }

    /** Shows the map's sticker style and redraws the sticker buttons when it (or the theme) changed. */
    public void syncStickerStyle() {
        if (canvas.getMap() == null) return;
        String s = canvas.getStickerStyle();
        syncingStickerStyle = true;
        try {
            stickerStyle.setValue(s == null ? STYLE_AUTO : s);
        } finally {
            syncingStickerStyle = false;
        }
        javafx.scene.paint.Color ink = canvas.stickerPanelInk();
        if (stickerInkShown && java.util.Objects.equals(ink, shownInk)) return;
        stickerInkShown = true;
        shownInk = ink;
        for (Map.Entry<String, Button> e : stickerButtons.entrySet()) {
            ImageView iv = findImage(e.getValue().getGraphic());
            if (iv != null) iv.setImage(canvas.stickerPanelImage(e.getKey()));
        }
        Topic t = canvas.getPrimaryTopic();
        ImageView preview = findImage(imagePreview);
        if (t != null && t.sticker != null && preview != null) preview.setImage(canvas.stickerPanelImage(t.sticker));
    }

    private static ImageView findImage(Node n) {
        if (n instanceof ImageView iv) return iv;
        if (n instanceof javafx.scene.Parent p) {
            for (Node c : p.getChildrenUnmodifiable()) {
                ImageView iv = findImage(c);
                if (iv != null) return iv;
            }
        }
        return null;
    }

    /** Saves text typed into the notes/title fields that has not been committed yet. */
    public void commitPending() {
        boolean was = updating;
        updating = false;
        try {
            commitNotes();
            commitTitle();
        } finally {
            updating = was;
        }
    }

    /** Opens a section: notes, label, link, markers, stickers or illustrations. */
    public void focus(String what) {
        switch (what) {
            case "notes" -> {
                tabs.getSelectionModel().select(topicTab);
                notesArea.requestFocus();
            }
            case "label" -> {
                tabs.getSelectionModel().select(topicTab);
                labelField.requestFocus();
            }
            case "link" -> {
                tabs.getSelectionModel().select(topicTab);
                linkField.requestFocus();
                linkField.selectAll();
            }
            case "relationship" -> {
                tabs.getSelectionModel().select(topicTab);
                relColorPicker.requestFocus();
                relColorPicker.show();
            }
            case "markers" -> tabs.getSelectionModel().select(markersTab);
            case "stickers" -> tabs.getSelectionModel().select(stickersTab);
            case "illustrations" -> tabs.getSelectionModel().select(illustrationsTab);
            default -> { }
        }
    }

    /** "Illustration": choose pictures, scale them to 50 px, add them to the library and to the selected topic. */
    public void importIllustrations() {
        tabs.getSelectionModel().select(illustrationsTab);
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Import illustrations"));
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(tr("Images"), "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.tif", "*.tiff", "*.wbmp"),
                new FileChooser.ExtensionFilter(tr("All files"), "*.*"));
        List<File> files = fc.showOpenMultipleDialog(window());
        if (files == null || files.isEmpty()) return;
        importFiles(files);
    }

    private void importFiles(List<File> files) {
        List<String> errors = canvas.importIllustrations(files, true);
        if (!library.entries().isEmpty()) illustrationList.getSelectionModel().select(0);
        if (!errors.isEmpty()) {
            Alert a = SpaceTheme.style(new Alert(Alert.AlertType.WARNING, String.join("\n", errors), ButtonType.OK));
            a.setHeaderText(tr("Some files could not be imported"));
            a.initOwner(window());
            a.showAndWait();
        }
    }

    // =====================================================================================  topic tab

    private Node notesRow() {
        Button open = small(tr("Open in window…"), tr("Open the notes in their own window – there you can also add pictures"),
                () -> {
                    commitNotes();
                    if (currentId != null) canvas.openNotes(currentId);
                });
        notesInfo.getStyleClass().add("hint");
        HBox row = new HBox(8, open, notesInfo);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Node buildTopicTab() {
        titleField.setPromptText(tr("Title"));
        titleField.setOnAction(e -> commitTitle());
        titleField.textProperty().addListener((o, a, b) -> { if (!updating) titleEdited = true; });
        titleField.focusedProperty().addListener((o, a, now) -> { if (!now) commitTitle(); });

        notesArea.setPromptText(tr("Write notes for this topic…"));
        notesArea.setWrapText(true);
        notesArea.setPrefRowCount(8);
        notesArea.focusedProperty().addListener((o, a, now) -> { if (!now) commitNotes(); });
        notesArea.textProperty().addListener((o, a, b) -> { if (!updating) notesEdited = true; });

        labelField.setPromptText(tr("Add label and press Enter (comma separates)"));
        labelField.setOnAction(e -> addLabels());
        LabelSuggest.attach(labelField, canvas::allLabels);

        linkField.setPromptText(tr("https://…  or a file path"));
        linkField.setOnAction(e -> commitLink());
        Button setLink = small(tr("Set"), tr("Save the link"), this::commitLink);
        Button fileLink = small(tr("File…"), tr("Link to a file on disk"), this::chooseFileLink);
        Button topicLink = small(tr("Topic…"), tr("Link to another topic of this map"), this::chooseTopicLink);
        Button openLink = small(tr("Open"), tr("Open the link"), () -> {
            Topic t = current();
            if (t != null) canvas.openLink(t);
        });
        Button clearLink = small("✕", tr("Remove the link"), () -> {
            if (currentId != null) canvas.modifyTopic(currentId, t -> t.link = null);
        });
        HBox linkButtons = new HBox(6, setLink, fileLink, topicLink, openLink, clearLink);
        linkInfo.getStyleClass().add("hint");
        linkInfo.setWrapText(true);

        imagePreview.setMinSize(64, 64);
        imagePreview.setPrefSize(64, 64);
        imagePreview.setMaxSize(64, 64);
        imagePreview.getStyleClass().add("image-well");
        imageName.setWrapText(true);
        removeImage.setOnAction(e -> canvas.removeImage());
        Button pickSticker = small(tr("Sticker…"), tr("Choose a sticker"), () -> focus("stickers"));
        Button pickIllustration = small(tr("Illustration…"), tr("Choose or import an illustration"), () -> focus("illustrations"));
        VBox imageSide = new VBox(6, imageName, new HBox(6, pickSticker, pickIllustration), removeImage);
        HBox imageRow = new HBox(12, imagePreview, imageSide);
        imageRow.setAlignment(Pos.CENTER_LEFT);

        lockedInfo.getStyleClass().add("hint");
        lockedInfo.getStyleClass().add("locked-info");
        lockedInfo.setWrapText(true);
        lockedInfo.setMinHeight(Region.USE_PREF_SIZE);
        lockedInfo.setVisible(false);
        lockedInfo.setManaged(false);
        topicForm.getChildren().addAll(
                lockedInfo,
                section(tr("Title")), titleField,
                section(tr("Notes")), notesArea, notesRow(),
                section(tr("Labels")), labelChips, labelField,
                section(tr("Link")), linkField, linkButtons, linkInfo,
                section(tr("Image")), imageRow);
        noSelection.getStyleClass().add("hint");
        noSelection.setWrapText(true);
        buildRelationForm();
        VBox box = new VBox(8, noSelection, topicForm, relationForm);
        box.setPadding(new Insets(12));
        return box;
    }

    /** Colour, opacity, line style, width and arrow heads of the selected relationship. */
    private void buildRelationForm() {
        FlowPane colors = new FlowPane(6, 6);
        Button auto = new Button(tr("Auto"));
        auto.getStyleClass().addAll("small-button", "rel-swatch-auto");
        auto.setTooltip(new Tooltip(tr("Theme colour")));
        auto.setOnAction(e -> canvas.modifyRelationship(r -> r.color = null, true));
        relColorButtons.put("", auto);
        colors.getChildren().add(auto);
        for (String[] c : MapCanvas.RELATIONSHIP_COLORS) {
            Button b = new Button();
            b.getStyleClass().add("rel-swatch");
            b.setStyle("-fx-background-color: " + c[1] + ";");
            b.setTooltip(new Tooltip(tr(c[0])));
            b.setOnAction(e -> canvas.modifyRelationship(r -> r.color = c[1], true));
            relColorButtons.put(c[1].toLowerCase(), b);
            colors.getChildren().add(b);
        }
        relColorPicker.getStyleClass().add("rel-color-picker");
        relColorPicker.setTooltip(new Tooltip(tr("Any colour")));
        relColorPicker.setOnAction(e -> {
            if (updating) return;
            javafx.scene.paint.Color c = relColorPicker.getValue();
            if (c != null) canvas.modifyRelationship(r -> r.color = SpaceTheme.hex(c), true);
        });
        HBox customColor = new HBox(8, new Label(tr("Custom:")), relColorPicker);
        customColor.setAlignment(Pos.CENTER_LEFT);

        relOpacity.setMajorTickUnit(10);
        relOpacity.setBlockIncrement(10);
        HBox.setHgrow(relOpacity, Priority.ALWAYS);
        relOpacityValue.setMinWidth(44);
        relOpacity.valueProperty().addListener((o, a, v) -> {
            relOpacityValue.setText(Math.round(v.doubleValue()) + " %");
            if (updating) return;
            double val = Math.round(v.doubleValue()) / 100.0;
            canvas.modifyRelationship(r -> r.opacity = val >= 0.995 ? null : val, opacityNewStep);
            opacityNewStep = !relOpacity.isValueChanging(); // one undo step per drag
        });
        relOpacity.valueChangingProperty().addListener((o, a, ch) -> {
            if (!ch) opacityNewStep = true;
        });
        HBox opacityRow = new HBox(8, relOpacity, relOpacityValue);
        opacityRow.setAlignment(Pos.CENTER_LEFT);

        HBox patterns = new HBox(6);
        for (String p : Relationship.PATTERNS) {
            Button b = styleButton(linePreview(p, 2.0), MapCanvas.patternName(p),
                    () -> canvas.modifyRelationship(r -> r.pattern = Relationship.DASHED.equals(p) ? null : p, true));
            relPatternButtons.put(p, b);
            patterns.getChildren().add(b);
        }
        HBox widths = new HBox(6);
        for (int i = 0; i < MapCanvas.RELATIONSHIP_WIDTHS.length; i++) {
            double w = MapCanvas.RELATIONSHIP_WIDTHS[i];
            Button b = styleButton(linePreview(Relationship.SOLID, w), tr(MapCanvas.RELATIONSHIP_WIDTH_NAMES[i]),
                    () -> canvas.modifyRelationship(r -> r.width = w == Relationship.DEFAULT_WIDTH ? null : w, true));
            relWidthButtons.put(w, b);
            widths.getChildren().add(b);
        }
        HBox arrows = new HBox(6);
        for (String a : Relationship.ARROWS) {
            String name = MapCanvas.arrowName(a);
            Label glyph = new Label(name.substring(0, 1));
            glyph.getStyleClass().add("rel-arrow-glyph");
            Button b = styleButton(glyph, name.substring(2),
                    () -> canvas.modifyRelationship(r -> r.arrows = Relationship.ARROW_END.equals(a) ? null : a, true));
            relArrowButtons.put(a, b);
            arrows.getChildren().add(b);
        }
        Button reset = small(tr("Reset style"), tr("Theme colour, full opacity, dashed, normal width, arrow at the end"),
                () -> canvas.modifyRelationship(MapCanvas::resetStyle, true));
        Label hint = new Label(tr("Double-click the relationship to edit its description; drag the two vector handles to shape the curve. Right-click for more."));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        relationForm.getChildren().addAll(
                section(tr("Color")), colors, customColor,
                section(tr("Opacity")), opacityRow,
                section(tr("Line style")), patterns,
                section(tr("Width")), widths,
                section(tr("Arrows")), arrows,
                reset, hint);
    }

    private static Button styleButton(Node graphic, String tip, Runnable action) {
        Button b = new Button(null, graphic);
        b.getStyleClass().addAll("marker-btn", "rel-style-btn");
        b.setTooltip(new Tooltip(tip));
        b.setFocusTraversable(false);
        b.setOnAction(e -> action.run());
        return b;
    }

    private static Node linePreview(String pattern, double w) {
        javafx.scene.shape.Line l = new javafx.scene.shape.Line(0, 0, 34, 0);
        l.setStroke(javafx.scene.paint.Color.web("#cbd6ff"));
        l.setStrokeWidth(w);
        switch (pattern) {
            case Relationship.DASHED -> l.getStrokeDashArray().addAll(6.0, 4.0);
            case Relationship.DOTTED -> {
                l.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
                l.getStrokeDashArray().addAll(0.1, 5.0);
            }
            case Relationship.DASH_DOT -> {
                l.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
                l.getStrokeDashArray().addAll(8.0, 4.0, 0.1, 4.0);
            }
            default -> { }
        }
        StackPane p = new StackPane(l);
        p.setMinSize(36, 14);
        return p;
    }

    private void showRelationship(Relationship rel) {
        String color = rel.color == null ? "" : rel.color.toLowerCase();
        for (Map.Entry<String, Button> e : relColorButtons.entrySet()) setActive(e.getValue(), e.getKey().equals(color));
        try {
            relColorPicker.setValue(rel.color == null ? canvas.getTheme().relationshipColor() : javafx.scene.paint.Color.web(rel.color));
        } catch (IllegalArgumentException ignored) {
            // keep the previous value
        }
        if (!relOpacity.isValueChanging()) relOpacity.setValue(Math.round(rel.opacityOrDefault() * 100));
        relOpacityValue.setText(Math.round(rel.opacityOrDefault() * 100) + " %");
        for (Map.Entry<String, Button> e : relPatternButtons.entrySet()) setActive(e.getValue(), e.getKey().equals(rel.patternOrDefault()));
        for (Map.Entry<Double, Button> e : relWidthButtons.entrySet()) setActive(e.getValue(), Math.abs(e.getKey() - rel.widthOrDefault()) < 0.01);
        for (Map.Entry<String, Button> e : relArrowButtons.entrySet()) setActive(e.getValue(), e.getKey().equals(rel.arrowsOrDefault()));
    }

    private void commitTitle() {
        if (updating || currentId == null || !titleEdited) return;
        titleEdited = false;
        Topic t = current();
        String v = titleField.getText() == null ? "" : titleField.getText().strip();
        if (t != null && !v.equals(t.title)) canvas.modifyTopic(currentId, x -> x.title = v);
    }

    private void commitNotes() {
        if (updating || currentId == null || !notesEdited) return;
        notesEdited = false;
        Topic t = current();
        if (t == null) return;
        String v = notesArea.getText() == null || notesArea.getText().isBlank() ? null : notesArea.getText();
        if (!Objects.equals(v, t.hasNotes() ? t.notes : null)) canvas.modifyTopic(currentId, x -> x.notes = v);
    }

    private void addLabels() {
        // always target the topic selected on the map (the panel may lag behind a selection change)
        Topic primary = canvas.getPrimaryTopic();
        if (primary != null && !primary.id.equals(currentId)) update();
        if (currentId == null) return;
        String text = labelField.getText();
        if (text == null || text.isBlank()) return;
        List<String> add = new ArrayList<>();
        for (String s : text.split(",")) if (!s.isBlank()) add.add(s.strip());
        labelField.clear();
        canvas.modifyTopic(currentId, t -> {
            for (String s : add) if (!t.labels.contains(s)) t.labels.add(s);
        });
        labelField.requestFocus();
    }

    private void commitLink() {
        if (currentId == null) return;
        String v = linkField.getText() == null ? "" : linkField.getText().strip();
        Topic t = current();
        if (t == null) return;
        if (v.isEmpty() && t.link != null && t.link.startsWith("topic:")) return; // topic links are shown in the info line
        String link = v.isEmpty() ? null : v;
        if (!Objects.equals(link, t.link)) canvas.modifyTopic(currentId, x -> x.link = link);
    }

    private void chooseFileLink() {
        if (currentId == null) return;
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Link to file"));
        File f = fc.showOpenDialog(window());
        if (f != null) canvas.modifyTopic(currentId, t -> t.link = f.toURI().toString());
    }

    private record TopicChoice(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private void chooseTopicLink() {
        if (currentId == null) return;
        List<TopicChoice> choices = new ArrayList<>();
        for (Topic t : canvas.allTopicsInOrder()) {
            if (t.id.equals(currentId)) continue;
            String indent = "  ".repeat(Math.min(6, t.depth()));
            choices.add(new TopicChoice(t.id, indent + (t.title.isBlank() ? tr("(untitled)") : t.title)));
        }
        if (choices.isEmpty()) return;
        ChoiceDialog<TopicChoice> d = SpaceTheme.style(new ChoiceDialog<>(choices.get(0), choices));
        d.setTitle(tr("Link to topic"));
        d.setHeaderText(tr("Choose the topic to link to"));
        d.initOwner(window());
        d.showAndWait().ifPresent(c -> canvas.modifyTopic(currentId, t -> t.link = "topic:" + c.id()));
    }

    // =====================================================================================  markers tab

    private Node buildMarkersTab() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));
        Label hint = new Label(tr("Click to add or remove. One marker per group; picking another replaces it. Click a marker on the map to change it quickly."));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        box.getChildren().add(hint);
        for (Markers.Category c : Markers.CATEGORIES) {
            FlowPane row = new FlowPane(6, 6);
            for (String id : c.ids()) {
                ImageView iv = new ImageView(Markers.image(id));
                iv.setFitWidth(24);
                iv.setFitHeight(24);
                iv.setSmooth(true);
                Button b = new Button(null, iv);
                b.getStyleClass().add("marker-btn");
                b.setTooltip(new Tooltip(Markers.nameOf(id)));
                b.setOnAction(e -> canvas.toggleMarker(id));
                markerButtons.put(id, b);
                row.getChildren().add(b);
            }
            box.getChildren().addAll(section(tr(c.title())), row);
        }
        Button clear = new Button(tr("Remove all markers"));
        clear.setOnAction(e -> canvas.clearMarkers());
        box.getChildren().addAll(new Region(), clear);
        return box;
    }

    // =====================================================================================  stickers tab

    private Node buildStickersTab() {
        VBox grid = new VBox(8);
        for (Map.Entry<String, List<String>> cat : Stickers.CATEGORIES.entrySet()) {
            TilePane tiles = new TilePane(8, 8);
            tiles.setPrefColumns(4);
            Label title = section(tr(cat.getKey()));
            stickerSections.put(title, tiles);
            grid.getChildren().addAll(title, tiles);
            String categoryWords = tr(cat.getKey()) + " " + cat.getKey();
            for (String sid : cat.getValue()) {
                Map.Entry<String, String> s = Map.entry(sid, Stickers.ALL.get(sid));
            ImageView iv = new ImageView(canvas.stickerPanelImage(s.getKey()));
            iv.setFitWidth(52);
            iv.setFitHeight(52);
            iv.setSmooth(true);
            Button b = new Button(null, iv);
            b.getStyleClass().add("sticker-btn");
            b.setTooltip(new Tooltip(tr(s.getValue())));
            b.setUserData(searchKey(tr(s.getValue()) + " " + s.getValue() + " " + categoryWords));
            b.setOnAction(e -> canvas.applySticker(s.getKey()));
            stickerButtons.put(s.getKey(), b);
            tiles.getChildren().add(b);
            }
        }
        Label hint = new Label(tr("Click a sticker to put it on the selected topics or boundary."));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        stickerSearch.setPromptText(tr("Search stickers by name…"));
        stickerSearch.setTooltip(new Tooltip(tr("Type a name (e.g. cat, rain) or a theme (e.g. animals); Esc clears the search.")));
        stickerSearch.textProperty().addListener((o, a, q) -> filterStickers());
        stickerSearch.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE && !stickerSearch.getText().isEmpty()) {
                stickerSearch.clear();
                e.consume();
            }
        });
        noStickerMatch.getStyleClass().add("hint");
        noStickerMatch.setWrapText(true);
        noStickerMatch.setVisible(false);
        noStickerMatch.setManaged(false);
        ownStickersTitle.setText(tr("My stickers").toUpperCase());
        ownStickersTitle.getStyleClass().add("section-title");

        // the user's own stickers
        ownStickers.setPrefColumns(4);
        noOwnStickers.setText(tr("No stickers of your own yet. Add pictures – a PNG with a transparent background looks best – or drop image files here."));
        noOwnStickers.getStyleClass().add("hint");
        noOwnStickers.setWrapText(true);
        stickerLibrary.entries().addListener((javafx.collections.ListChangeListener<IllustrationLibrary.Entry>) c -> rebuildOwnStickers());
        rebuildOwnStickers();
        Button add = new Button(tr("Add stickers…"));
        add.getStyleClass().add("primary-button");
        add.setTooltip(new Tooltip(trf("Pictures are scaled down to max %d px and kept for all your maps. Right-click a sticker to rename or delete it.", stickerLibrary.maxSize())));
        add.setOnAction(e -> addStickers());

        Button remove = new Button(tr("Remove sticker / image"));
        remove.setOnAction(e -> canvas.removeImage());
        stickerStyle.getItems().setAll(STYLE_AUTO, MapCanvas.STICKERS_COLOR, MapCanvas.STICKERS_SKETCH);
        stickerStyle.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(String s) {
                if (s == null) return "";
                return switch (s) {
                    case MapCanvas.STICKERS_COLOR -> tr("Colour");
                    case MapCanvas.STICKERS_SKETCH -> tr("Sketch (pencil)");
                    default -> tr("As the theme says");
                };
            }

            @Override
            public String fromString(String s) {
                return s;
            }
        });
        stickerStyle.setMaxWidth(Double.MAX_VALUE);
        stickerStyle.setTooltip(new Tooltip(tr("How the stickers of this map are drawn: in colour or as a pencil sketch. 'As the theme says' sketches them in the Pencil theme and colours them elsewhere.")));
        stickerStyle.valueProperty().addListener((o, a, v) -> {
            if (!syncingStickerStyle && v != null) canvas.setStickerStyle(STYLE_AUTO.equals(v) ? null : v);
        });
        Label styleLabel = new Label(tr("Style"));
        HBox styleRow = new HBox(8, styleLabel, stickerStyle);
        styleRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(stickerStyle, javafx.scene.layout.Priority.ALWAYS);
        VBox box = new VBox(10, hint, styleRow, stickerSearch, noStickerMatch, grid, ownStickersTitle, noOwnStickers, ownStickers, add, remove);
        box.setPadding(new Insets(12));
        box.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        box.setOnDragDropped(e -> {
            boolean ok = e.getDragboard().hasFiles();
            if (ok) importStickers(e.getDragboard().getFiles());
            e.setDropCompleted(ok);
            e.consume();
        });
        return box;
    }

    private void rebuildOwnStickers() {
        stickerButtons.keySet().removeIf(Stickers::isCustom);
        ownStickers.getChildren().clear();
        for (IllustrationLibrary.Entry en : stickerLibrary.entries()) {
            String id = Stickers.customId(en.id);
            Stickers.register(id, en.name, en.image());
            ImageView iv = new ImageView(canvas.stickerPanelImage(id));
            iv.setFitWidth(52);
            iv.setFitHeight(52);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            StackPane cell = new StackPane(iv);
            cell.setPrefSize(52, 52);
            Button b = new Button(null, cell);
            b.getStyleClass().add("sticker-btn");
            b.setTooltip(new Tooltip(en.name));
            b.setUserData(searchKey(en.name + " " + tr("My stickers") + " my stickers"));
            b.setOnAction(e -> canvas.applyCustomSticker(en));
            MenuItem rename = new MenuItem(tr("Rename…"));
            rename.setOnAction(e -> renameSticker(en));
            MenuItem delete = new MenuItem(tr("Delete from list"));
            delete.setOnAction(e -> deleteSticker(en));
            b.setContextMenu(new ContextMenu(rename, delete));
            stickerButtons.put(id, b);
            ownStickers.getChildren().add(b);
        }
        filterStickers();
        if (canvas.getMap() != null) update();
    }

    /** Shows only the stickers whose name (or theme) contains the search text; hides sections left empty. */
    private void filterStickers() {
        String q = searchKey(stickerSearch.getText()).strip();
        boolean searching = !q.isEmpty();
        int shown = 0;
        for (Map.Entry<Label, TilePane> sec : stickerSections.entrySet()) {
            int n = filterTiles(sec.getValue(), q);
            shown += n;
            show(sec.getKey(), n > 0);
            show(sec.getValue(), n > 0);
        }
        int own = filterTiles(ownStickers, q);
        shown += own;
        boolean noOwn = stickerLibrary.entries().isEmpty();
        show(ownStickersTitle, !searching || own > 0);
        show(noOwnStickers, noOwn && !searching);
        show(ownStickers, own > 0);
        noStickerMatch.setText(trf("No sticker matches “%s”.", stickerSearch.getText().strip()));
        show(noStickerMatch, searching && shown == 0);
    }

    private static int filterTiles(TilePane tiles, String q) {
        int n = 0;
        for (Node b : tiles.getChildren()) {
            boolean match = q.isEmpty();
            if (!match && b.getUserData() instanceof String key) {
                match = true;
                for (String word : q.split("\\s+")) match &= key.contains(word);
            }
            show(b, match);
            if (match) n++;
        }
        return n;
    }

    private static void show(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }

    /** Lower case without diacritics, so "zolw" finds "Żółw". */
    private static String searchKey(String s) {
        if (s == null) return "";
        String d = java.text.Normalizer.normalize(s.toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD);
        return d.replaceAll("\\p{M}", "").replace('ł', 'l');
    }

    private void addStickers() {
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Add stickers"));
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(tr("Images"), "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.tif", "*.tiff", "*.wbmp"),
                new FileChooser.ExtensionFilter(tr("All files"), "*.*"));
        List<File> files = fc.showOpenMultipleDialog(window());
        if (files != null && !files.isEmpty()) importStickers(files);
    }

    private void importStickers(List<File> files) {
        List<String> errors = new ArrayList<>();
        for (File f : files) {
            try {
                stickerLibrary.importFile(f);
            } catch (Exception ex) {
                errors.add(f.getName() + ": " + (ex.getMessage() == null ? ex.toString() : ex.getMessage()));
            }
        }
        if (!errors.isEmpty()) {
            Alert a = SpaceTheme.style(new Alert(Alert.AlertType.WARNING, String.join("\n", errors), ButtonType.OK));
            a.setHeaderText(tr("Some files could not be imported"));
            a.initOwner(window());
            a.showAndWait();
        }
    }

    private void renameSticker(IllustrationLibrary.Entry en) {
        TextInputDialog d = SpaceTheme.style(new TextInputDialog(en.name));
        d.setTitle(tr("Rename sticker"));
        d.setHeaderText(null);
        d.setContentText(tr("Name:"));
        d.initOwner(window());
        d.showAndWait().map(String::strip).filter(s -> !s.isEmpty()).ifPresent(s -> {
            stickerLibrary.rename(en, s);
            Stickers.register(Stickers.customId(en.id), s, en.image());
            rebuildOwnStickers();
        });
    }

    private void deleteSticker(IllustrationLibrary.Entry en) {
        Alert a = SpaceTheme.style(new Alert(Alert.AlertType.CONFIRMATION,
                trf("Remove “%s” from your stickers?\nTopics that already use it keep their sticker.", en.name), ButtonType.OK, ButtonType.CANCEL));
        a.setHeaderText(null);
        a.initOwner(window());
        if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) stickerLibrary.remove(en);
    }

    // =====================================================================================  illustrations tab

    private Node buildIllustrationsTab() {
        Button importBtn = new Button(tr("Import images…"));
        importBtn.getStyleClass().add("primary-button");
        importBtn.setMaxWidth(Double.MAX_VALUE);
        importBtn.setOnAction(e -> importIllustrations());
        Label hint = new Label(trf("Any picture (PNG, JPG, GIF, BMP, TIFF) is scaled down to max %d px on its longest side, added to the selected topic and kept in this list for later. You can also drop image files here or onto a topic.", IllustrationLibrary.MAX_SIZE));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        illustrationSearch.setPromptText(tr("Search…"));
        FilteredList<IllustrationLibrary.Entry> filtered = new FilteredList<>(library.entries(), x -> true);
        illustrationSearch.textProperty().addListener((o, a, q) -> {
            String s = q == null ? "" : q.strip().toLowerCase();
            filtered.setPredicate(en -> s.isEmpty() || en.name.toLowerCase().contains(s));
        });
        illustrationList.setItems(filtered);
        illustrationList.setPlaceholder(new Label(tr("No illustrations yet.\nUse “Import images…”.")));
        illustrationList.setCellFactory(v -> new IllustrationCell());
        illustrationList.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) applySelectedIllustration();
        });
        illustrationList.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        illustrationList.setOnDragDropped(e -> {
            boolean ok = e.getDragboard().hasFiles();
            if (ok) importFiles(e.getDragboard().getFiles());
            e.setDropCompleted(ok);
            e.consume();
        });
        MenuItem apply = new MenuItem(tr("Add to selected topic / boundary"));
        apply.setOnAction(e -> applySelectedIllustration());
        MenuItem rename = new MenuItem(tr("Rename…"));
        rename.setOnAction(e -> renameIllustration());
        MenuItem delete = new MenuItem(tr("Delete from list"));
        delete.setOnAction(e -> deleteIllustration());
        illustrationList.setContextMenu(new ContextMenu(apply, rename, delete));
        VBox.setVgrow(illustrationList, Priority.ALWAYS);

        Button applyBtn = new Button(tr("Add to topic"));
        applyBtn.setOnAction(e -> applySelectedIllustration());
        Button renameBtn = new Button(tr("Rename"));
        renameBtn.setOnAction(e -> renameIllustration());
        Button deleteBtn = new Button(tr("Delete"));
        deleteBtn.setOnAction(e -> deleteIllustration());
        HBox actions = new HBox(6, applyBtn, renameBtn, deleteBtn);

        VBox box = new VBox(8, importBtn, hint, illustrationSearch, illustrationList, actions);
        box.setPadding(new Insets(12));
        return box;
    }

    private void applySelectedIllustration() {
        IllustrationLibrary.Entry e = illustrationList.getSelectionModel().getSelectedItem();
        if (e != null) canvas.applyIllustration(e);
    }

    private void renameIllustration() {
        IllustrationLibrary.Entry e = illustrationList.getSelectionModel().getSelectedItem();
        if (e == null) return;
        TextInputDialog d = SpaceTheme.style(new TextInputDialog(e.name));
        d.setTitle(tr("Rename illustration"));
        d.setHeaderText(null);
        d.setContentText(tr("Name:"));
        d.initOwner(window());
        d.showAndWait().map(String::strip).filter(s -> !s.isEmpty()).ifPresent(s -> library.rename(e, s));
    }

    private void deleteIllustration() {
        IllustrationLibrary.Entry e = illustrationList.getSelectionModel().getSelectedItem();
        if (e == null) return;
        Alert a = SpaceTheme.style(new Alert(Alert.AlertType.CONFIRMATION,
                trf("Remove “%s” from the illustration list?\nTopics that already use it keep their picture.", e.name),
                ButtonType.OK, ButtonType.CANCEL));
        a.setHeaderText(null);
        a.initOwner(window());
        if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) library.remove(e);
    }

    private static final class IllustrationCell extends ListCell<IllustrationLibrary.Entry> {
        private final ImageView image = new ImageView();
        private final StackPane well = new StackPane(image);
        private final Label name = new Label();
        private final Label meta = new Label();
        private final HBox root = new HBox(10, well, new VBox(2, name, meta));

        IllustrationCell() {
            well.setMinSize(56, 56);
            well.setPrefSize(56, 56);
            well.setMaxSize(56, 56);
            well.getStyleClass().add("image-well");
            meta.getStyleClass().add("hint");
            root.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(IllustrationLibrary.Entry item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            image.setImage(item.image());
            name.setText(item.name);
            meta.setText(item.image() == null ? "" : (int) item.image().getWidth() + " × " + (int) item.image().getHeight() + " px");
            setText(null);
            setGraphic(root);
        }
    }

    // =====================================================================================  state

    private void show(Topic t) {
        currentId = t == null ? null : t.id;
        titleEdited = false;
        notesEdited = false;
        boolean has = t != null;
        topicForm.setVisible(has);
        topicForm.setManaged(has);
        noSelection.setVisible(!has);
        noSelection.setManaged(!has);
        int count = canvas.getSelectedTopics().size();
        Boundary boundary = has ? null : canvas.getSelectedBoundary();
        Relationship rel = has || boundary != null ? null : canvas.getSelectedRelationship();
        relationForm.setVisible(rel != null);
        relationForm.setManaged(rel != null);
        if (rel != null) {
            noSelection.setVisible(false);
            noSelection.setManaged(false);
            showRelationship(rel);
        }
        header.setText(rel != null ? tr("Relationship") + (rel.title == null || rel.title.isBlank() ? "" : ": " + rel.title)
                : boundary != null ? tr("Boundary") + (boundary.title.isBlank() ? "" : ": " + boundary.title)
                : !has ? tr("Nothing selected")
                : (count > 1 ? com.timeron.brainstorm.I18n.plural(count, "%d topic selected", "%d topics selected") : (t.title.isBlank() ? tr("(untitled)") : t.title)));
        noSelection.setText(boundary != null
                ? tr("Boundary selected: double-click it to edit its description; use the Markers, Stickers and Illustrations tabs to decorate its tag.")
                : tr("Select a topic on the map to edit its notes, labels, link and image."));

        List<String> markers = has ? t.markers : boundary != null ? boundary.markers : List.of();
        String sticker = has ? t.sticker : boundary != null ? boundary.sticker : null;
        boolean enabled = has || boundary != null;
        for (Map.Entry<String, Button> e : markerButtons.entrySet()) {
            setActive(e.getValue(), markers.contains(e.getKey()));
            e.getValue().setDisable(!enabled);
        }
        for (Map.Entry<String, Button> e : stickerButtons.entrySet()) {
            setActive(e.getValue(), e.getKey().equals(sticker));
            e.getValue().setDisable(!enabled);
        }
        boolean locked = has && canvas.isLocked(t);
        if (locked) {
            for (Map.Entry<String, Button> e : markerButtons.entrySet()) e.getValue().setDisable(true);
            for (Map.Entry<String, Button> e : stickerButtons.entrySet()) e.getValue().setDisable(true);
        }
        Topic importRoot = locked ? canvas.importRootOf(t.id) : null;
        lockedInfo.setText(!locked ? "" : trf("Imported from %s – read-only. Right-click the topic → Open the imported map to change it.",
                importRoot == null ? "?" : com.timeron.brainstorm.io.MapImports.fileName(importRoot)));
        lockedInfo.setVisible(locked);
        lockedInfo.setManaged(locked);
        titleField.setEditable(!locked);
        notesArea.setEditable(!locked);
        for (Node n : topicForm.lookupAll(".button")) n.setDisable(locked);
        for (Node n : topicForm.lookupAll(".text-field")) if (n != titleField) n.setDisable(locked);
        if (!has) return;

        titleField.setText(t.title);
        notesArea.setText(t.notes == null ? "" : t.notes);
        int pics = t.noteImages.size();
        notesInfo.setText(pics == 0 ? "" : com.timeron.brainstorm.I18n.plural(pics, "%d picture in the notes", "%d pictures in the notes"));

        labelChips.getChildren().clear();
        for (String l : t.labels) {
            Label text = new Label(l);
            Button x = new Button("✕");
            x.setOnAction(e -> canvas.modifyTopic(currentId, tt -> tt.labels.remove(l)));
            x.setDisable(locked);
            HBox chip = new HBox(2, text, x);
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.getStyleClass().add("chip");
            labelChips.getChildren().add(chip);
        }

        if (t.link != null && t.link.startsWith("topic:")) {
            Topic target = canvas.getMap().find(t.link.substring(6));
            linkField.setText("");
            linkInfo.setText(trf("Linked to topic: %s", target == null ? tr("(missing)") : target.title));
        } else {
            linkField.setText(t.link == null ? "" : t.link);
            linkInfo.setText(t.hasLink() ? tr("Click the link icon on the topic to open it.") : "");
        }

        imagePreview.getChildren().clear();
        if (t.sticker != null) {
            ImageView iv = new ImageView(canvas.stickerPanelImage(t.sticker));
            iv.setFitWidth(52);
            iv.setFitHeight(52);
            imagePreview.getChildren().add(iv);
            imageName.setText(trf("Sticker: %s", Stickers.nameOf(t.sticker)));
        } else if (t.illustration != null) {
            var ill = canvas.getMap().illustrations.get(t.illustration);
            var img = Images.illustration(t.illustration, ill);
            if (img != null) imagePreview.getChildren().add(new ImageView(img));
            imageName.setText(trf("Illustration: %s", ill == null ? t.illustration : ill.name));
        } else {
            imageName.setText(tr("No image"));
        }
        removeImage.setDisable(t.sticker == null && t.illustration == null);
    }

    private Topic current() {
        return currentId == null || canvas.getMap() == null ? null : canvas.getMap().find(currentId);
    }

    private static void setActive(Button b, boolean active) {
        if (active) {
            if (!b.getStyleClass().contains("active")) b.getStyleClass().add("active");
        } else {
            b.getStyleClass().remove("active");
        }
    }

    private static Label section(String text) {
        Label l = new Label(text.toUpperCase());
        l.getStyleClass().add("section-title");
        return l;
    }

    private static Button small(String text, String tip, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("small-button");
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }

    private static ScrollPane scroll(Node n) {
        ScrollPane sp = new ScrollPane(n);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }

    private Window window() {
        return getScene() == null ? null : getScene().getWindow();
    }
}
