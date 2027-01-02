package com.timeron.brainstorm.ui;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.io.IllustrationLibrary;
import com.timeron.brainstorm.io.ImageUtil;
import com.timeron.brainstorm.io.MapImports;
import com.timeron.brainstorm.io.MapStorage;
import com.timeron.brainstorm.model.Boundary;
import com.timeron.brainstorm.model.Illustration;
import com.timeron.brainstorm.model.MindMap;
import com.timeron.brainstorm.model.Relationship;
import com.timeron.brainstorm.model.Summary;
import com.timeron.brainstorm.model.Topic;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.image.WritableImage;
import javafx.scene.input.DragEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.input.ZoomEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.CubicCurve;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.QuadCurve;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The interactive mind-map surface: lays the map out (XMind-like balanced "mind map" structure),
 * draws topics, branches, boundaries, summaries and relationships, and handles all editing gestures.
 */
public class MapCanvas extends Pane {
    private static final double H_GAP_ROOT = 64, H_GAP = 34, V_GAP_MAIN = 22, V_GAP = 10;
    private static final double MIN_ZOOM = 0.2, MAX_ZOOM = 3.0;

    private final Canvas background = new Canvas();
    private final Starfield starfield = new Starfield(7L);
    private final Group world = new Group();
    private final Group content = new Group();
    private final Group boundaryLayer = new Group(), branchLayer = new Group(), summaryLayer = new Group();
    /** Label chips of each topic, drawn centred on the topic's bottom edge. */
    private final Map<String, Region> labelTags = new HashMap<>();
    /** Open notes windows by topic id. */
    private final Map<String, NotesWindow> notesWindows = new HashMap<>();
    private final Group topicLayer = new Group(), relationshipLayer = new Group(), overlayLayer = new Group();
    private final Translate pan = new Translate();
    private final Scale scale = new Scale(1, 1, 0, 0);
    private final DoubleProperty zoom = new SimpleDoubleProperty(1);

    private final IllustrationLibrary library;
    private final History history = new History();
    private MindMap map;
    private MapTheme theme = MapTheme.SPACE;
    private boolean dirty;
    private boolean centeredOnce;
    private boolean refreshPending;

    // layout results (world coordinates)
    private final Map<String, TopicView> views = new LinkedHashMap<>();
    private final Map<String, double[]> sizes = new HashMap<>();
    private final Map<String, Bounds> rects = new HashMap<>();
    private final Map<String, Bounds> subtrees = new HashMap<>();
    private final Map<String, Integer> sides = new HashMap<>();
    private final Map<String, Color> colors = new HashMap<>();
    private final Map<String, Double> subHeights = new HashMap<>();
    private final Map<String, Double> marginTop = new HashMap<>(), marginBottom = new HashMap<>(); // room for boundaries
    private final Map<String, double[]> braces = new HashMap<>();       // summary id -> x, y1, y2, dir, width
    private final Map<String, Bounds> boundaryRects = new HashMap<>();
    private final Map<String, Point2D> relationshipMids = new HashMap<>();
    private Map<String, List<Summary>> summariesByParent = new HashMap<>();
    private Map<String, Topic> index = new HashMap<>();

    // selection
    private final LinkedHashSet<String> selection = new LinkedHashSet<>();
    private String selectedObject; // relationship, boundary or summary id

    // gesture state
    private double pressX, pressY, panStartX, panStartY;
    private boolean panning, dragging;
    private String dragId;
    private TopicView dropTarget;
    private Relationship handleDrag;
    private int handleIndex;
    private String handleSnapshot;
    private String relationSourceId;
    private Line rubberBand;
    private TextField editor;
    private ContextMenu menu;

    // callbacks
    private Runnable selectionListener = () -> { };
    private Runnable changeListener = () -> { };
    private Consumer<String> statusSink = s -> { };
    private Consumer<String> panelRequest = s -> { };
    private Consumer<String> urlOpener = s -> { };

    public MapCanvas(IllustrationLibrary library) {
        this.library = library;
        getStyleClass().add("map-canvas");
        setFocusTraversable(true);
        setMinSize(0, 0);

        content.getChildren().addAll(boundaryLayer, branchLayer, summaryLayer, topicLayer, relationshipLayer, overlayLayer);
        topicLayer.setAutoSizeChildren(false);
        world.getChildren().add(content);
        world.getTransforms().addAll(pan, scale);
        world.setManaged(false);
        background.setManaged(false);
        background.widthProperty().bind(widthProperty());
        background.heightProperty().bind(heightProperty());
        getChildren().addAll(background, world);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

        widthProperty().addListener((o, a, b) -> onResize());
        heightProperty().addListener((o, a, b) -> onResize());
        pan.xProperty().addListener((o, a, b) -> drawBackground());
        pan.yProperty().addListener((o, a, b) -> drawBackground());

        addEventHandler(MouseEvent.MOUSE_PRESSED, this::onPressed);
        addEventHandler(MouseEvent.MOUSE_DRAGGED, this::onDragged);
        addEventHandler(MouseEvent.MOUSE_RELEASED, this::onReleased);
        addEventHandler(MouseEvent.MOUSE_CLICKED, this::onClicked);
        addEventHandler(MouseEvent.MOUSE_MOVED, this::onMoved);
        addEventHandler(ScrollEvent.SCROLL, this::onScroll);
        addEventHandler(ZoomEvent.ZOOM, e -> zoomAt(e.getZoomFactor(), e.getX(), e.getY()));
        addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
        addEventFilter(KeyEvent.KEY_TYPED, this::onKeyTyped);
        addEventHandler(DragEvent.DRAG_OVER, e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        addEventHandler(DragEvent.DRAG_DROPPED, this::onFilesDropped);
    }

    // =====================================================================================  public API

    public void setOnSelectionChanged(Runnable r) { selectionListener = r; }
    public void setOnModelChanged(Runnable r) { changeListener = r; }
    public void setStatusSink(Consumer<String> s) { statusSink = s; }
    /** Called with "notes", "label" or "link" when the user asks to edit that property. */
    public void setPanelRequest(Consumer<String> c) { panelRequest = c; }
    public void setUrlOpener(Consumer<String> c) { urlOpener = c; }
    public ReadOnlyDoubleProperty zoomProperty() { return zoom; }
    public MindMap getMap() { return map; }
    public boolean isDirty() { return dirty; }
    public void markSaved() { dirty = false; changeListener.run(); }
    public boolean canUndo() { return history.canUndo(); }
    public boolean canRedo() { return history.canRedo(); }

    public MapTheme getTheme() {
        return theme;
    }

    /** Switches the map's colour theme (undoable, saved with the map). */
    public void setTheme(MapTheme t) {
        if (map == null || t.id.equals(map.theme)) return;
        checkpoint();
        map.theme = t.id;
        changed();
        status(trf("Theme: %s", t.toString()));
    }

    // ------------------------------------------------------------------ sticker style

    public static final String STICKERS_COLOR = "color", STICKERS_SKETCH = "sketch";

    /** The map's sticker style: null = as the theme says, {@link #STICKERS_COLOR} or {@link #STICKERS_SKETCH}. */
    public String getStickerStyle() {
        return map == null ? null : map.stickerStyle;
    }

    /** Sets how stickers are drawn (undoable, saved with the map). */
    public void setStickerStyle(String style) {
        if (map == null || java.util.Objects.equals(style, map.stickerStyle)) return;
        checkpoint();
        map.stickerStyle = style;
        changed();
        status(style == null ? tr("Stickers: as the theme says") : STICKERS_SKETCH.equals(style) ? tr("Stickers: sketch") : tr("Stickers: colour"));
    }

    /** Pencil colour of the stickers, or null when they are drawn in colour. */
    public Color stickerInk() {
        String s = getStickerStyle();
        boolean sketch = s == null ? theme.sketchesStickers() : STICKERS_SKETCH.equals(s);
        return sketch ? theme.sketchInk() : null;
    }

    /** The sticker as it is drawn on this map (in colour or sketched). */
    public Image stickerImage(String id) {
        return Stickers.image(id, stickerInk());
    }

    /** Pencil colour of sketched stickers in the side panel (readable on the panel), or null for colour. */
    public Color stickerPanelInk() {
        if (stickerInk() == null) return null;
        return SpaceTheme.isLight() ? Color.web("#2e2e2e") : Color.web("#e9e4d8");
    }

    /** The sticker for the side panel: sketched ones in a pencil colour that stays visible on the panel. */
    public Image stickerPanelImage(String id) {
        return Stickers.image(id, stickerPanelInk());
    }

    public void setMap(MindMap newMap) {
        cancelEditor(false);
        map = newMap;
        map.repair();
        history.clear();
        selection.clear();
        selectedObject = null;
        selection.add(map.root.id);
        dirty = false;
        refresh();
        centerOnRoot();
        changeListener.run();
    }

    public Topic getPrimaryTopic() {
        if (map == null || selection.isEmpty()) return null;
        String last = null;
        for (String id : selection) last = id;
        return map.find(last);
    }

    public List<Topic> getSelectedTopics() {
        List<Topic> out = new ArrayList<>();
        if (map == null) return out;
        Map<String, Topic> idx = map.index();
        for (String id : selection) {
            Topic t = idx.get(id);
            if (t != null) out.add(t);
        }
        return out;
    }

    public List<Topic> allTopicsInOrder() {
        List<Topic> out = new ArrayList<>();
        map.root.forEach(out::add);
        for (Topic f : map.floating) f.forEach(out::add);
        for (Summary s : map.summaries) out.add(s.topic);
        return out;
    }

    public void undo() {
        cancelEditor(true);
        String prev = history.undo(history.snapshot(map));
        if (prev != null) restore(prev, tr("Undo"));
    }

    public void redo() {
        cancelEditor(true);
        String next = history.redo(history.snapshot(map));
        if (next != null) restore(next, tr("Redo"));
    }

    /** Applies a change to one topic (by id) as a single undoable step. */
    public void modifyTopic(String id, Consumer<Topic> change) {
        Topic t = map.find(id);
        if (t == null) return;
        if (isLocked(t)) {
            lockedMessage();
            return;
        }
        checkpoint();
        change.accept(t);
        changed();
    }

    /** Applies a change to every selected topic as a single undoable step. */
    public void modifySelected(Consumer<Topic> change) {
        List<Topic> topics = getSelectedTopics();
        if (topics.isEmpty()) {
            status(tr("Select a topic first."));
            return;
        }
        if (topics.removeIf(this::isLocked) && topics.isEmpty()) {
            lockedMessage();
            return;
        }
        checkpoint();
        topics.forEach(change);
        changed();
    }

    /** The relationship currently selected on the map, or null. */
    public Relationship getSelectedRelationship() {
        if (map == null || selectedObject == null) return null;
        for (Relationship r : map.relationships) if (r.id.equals(selectedObject)) return r;
        return null;
    }

    /**
     * Changes the look of the selected relationship. {@code newStep} starts a new undo step; a slider that is
     * being dragged passes false after its first change so the whole drag is undone at once.
     */
    public void modifyRelationship(Consumer<Relationship> change, boolean newStep) {
        if (getSelectedRelationship() != null && MapImports.isImported(getSelectedRelationship().id)) {
            lockedMessage();
            return;
        }
        Relationship r = getSelectedRelationship();
        if (r == null) return;
        if (newStep) checkpoint();
        change.accept(r);
        changed();
    }

    /** Sets the look of a relationship from its context menu (one undo step). */
    private void styleRelationship(String id, Consumer<Relationship> change) {
        findRelationship(id).ifPresent(r -> {
            checkpoint();
            change.accept(r);
            changed();
        });
    }

    /** Swatches offered for relationships: name and colour. */
    public static final List<String[]> RELATIONSHIP_COLORS = List.of(
            new String[]{"Cyan", "#5ee7ff"}, new String[]{"Blue", "#4d8dff"}, new String[]{"Violet", "#9b7bff"},
            new String[]{"Pink", "#ff5fa8"}, new String[]{"Red", "#ff5a5a"}, new String[]{"Orange", "#ff9a3c"},
            new String[]{"Yellow", "#ffd84d"}, new String[]{"Green", "#5be37d"}, new String[]{"White", "#f2f5ff"},
            new String[]{"Grey", "#8a94b8"});

    /** The boundary currently selected on the map, or null. */
    public Boundary getSelectedBoundary() {
        if (map == null || selectedObject == null) return null;
        for (Boundary b : map.boundaries) if (b.id.equals(selectedObject)) return b;
        return null;
    }

    /** Applies a change to the selected boundary as a single undoable step. */
    public void modifyBoundary(Consumer<Boundary> change) {
        if (getSelectedBoundary() != null && MapImports.isImported(getSelectedBoundary().id)) {
            lockedMessage();
            return;
        }
        Boundary b = getSelectedBoundary();
        if (b == null) return;
        checkpoint();
        change.accept(b);
        changed();
    }

    public void toggleMarker(String markerId) {
        Boundary sb = getSelectedBoundary();
        if (sb != null) {
            boolean had = sb.markers.contains(markerId);
            String cat = Markers.categoryOf(markerId);
            modifyBoundary(b -> {
                b.markers.removeIf(m -> Markers.categoryOf(m).equals(cat));
                if (!had) b.markers.add(markerId);
                b.markers.sort(Comparator.comparingInt(Markers::order));
            });
            return;
        }
        Topic primary = getPrimaryTopic();
        if (primary == null) {
            status(tr("Select a topic to add a marker."));
            return;
        }
        boolean remove = primary.markers.contains(markerId);
        String cat = Markers.categoryOf(markerId);
        modifySelected(t -> {
            t.markers.removeIf(m -> Markers.categoryOf(m).equals(cat));
            if (!remove) t.markers.add(markerId);
            t.markers.sort(Comparator.comparingInt(Markers::order));
        });
    }

    /** Puts one of the user's own stickers (from the sticker library) on the selection, embedding its picture. */
    public void applyCustomSticker(IllustrationLibrary.Entry entry) {
        if (entry == null || stickerLibrary == null) return;
        if (getSelectedBoundary() == null && getSelectedTopics().isEmpty()) {
            status(tr("Select a topic first."));
            return;
        }
        String png;
        try {
            png = Base64.getEncoder().encodeToString(stickerLibrary.bytes(entry));
        } catch (IOException ex) {
            status(trf("Cannot read illustration: %s", ex.getMessage()));
            return;
        }
        String id = Stickers.customId(entry.id);
        Stickers.register(id, entry.name, entry.image());
        pendingSticker = new String[]{id, entry.name, png};
        applySticker(id);
        pendingSticker = null;
    }

    private String[] pendingSticker;
    private IllustrationLibrary stickerLibrary;

    public void setStickerLibrary(IllustrationLibrary stickers) {
        this.stickerLibrary = stickers;
    }

    /** Makes the user stickers embedded in the map drawable; called before drawing. */
    private void registerMapStickers() {
        if (map == null || map.stickers == null) return;
        for (Map.Entry<String, Illustration> e : map.stickers.entrySet()) {
            if (Stickers.isRegistered(e.getKey()) || e.getValue() == null || e.getValue().png == null) continue;
            try {
                byte[] bytes = Base64.getDecoder().decode(e.getValue().png);
                Stickers.register(e.getKey(), e.getValue().name,
                        new javafx.scene.image.Image(new java.io.ByteArrayInputStream(bytes)));
            } catch (IllegalArgumentException ex) {
                System.err.println("Broken sticker " + e.getKey() + ": " + ex);
            }
        }
    }

    public void applySticker(String stickerId) {
        String[] embed = pendingSticker;
        if (embed != null) pendingSticker = null;
        java.util.function.Consumer<MindMap> store = m -> {
            if (embed != null) m.stickers.putIfAbsent(embed[0], new Illustration(embed[1], embed[2]));
        };
        if (getSelectedBoundary() != null) {
            modifyBoundary(b -> {
                store.accept(map);
                b.sticker = stickerId;
                b.illustration = null;
            });
            return;
        }
        modifySelected(t -> {
            store.accept(map);
            t.sticker = stickerId;
            t.illustration = null;
        });
    }

    public void applyIllustration(IllustrationLibrary.Entry entry) {
        if (entry == null) return;
        if (getSelectedBoundary() == null && getSelectedTopics().isEmpty()) {
            status(tr("Select a topic, then pick the illustration."));
            return;
        }
        String png;
        try {
            png = Base64.getEncoder().encodeToString(library.bytes(entry));
        } catch (IOException ex) {
            status(trf("Cannot read illustration: %s", ex.getMessage()));
            return;
        }
        if (getSelectedBoundary() != null) {
            modifyBoundary(b -> {
                map.illustrations.putIfAbsent(entry.id, new Illustration(entry.name, png));
                b.illustration = entry.id;
                b.sticker = null;
            });
            return;
        }
        modifySelected(t -> {
            map.illustrations.putIfAbsent(entry.id, new Illustration(entry.name, png));
            t.illustration = entry.id;
            t.sticker = null;
        });
    }

    public void clearMarkers() {
        if (getSelectedBoundary() != null) modifyBoundary(b -> b.markers.clear());
        else modifySelected(t -> t.markers.clear());
    }

    public void removeImage() {
        if (getSelectedBoundary() != null) {
            modifyBoundary(b -> {
                b.sticker = null;
                b.illustration = null;
            });
            return;
        }
        modifySelected(t -> {
            t.sticker = null;
            t.illustration = null;
        });
    }

    /**
     * Imports picture files into the library (scaled to max 50 px) and, when {@code apply} is set and a topic
     * is selected, attaches the last one to the selected topics. Returns error messages.
     */
    public List<String> importIllustrations(List<File> files, boolean apply) {
        List<String> errors = new ArrayList<>();
        IllustrationLibrary.Entry last = null;
        for (File f : files) {
            try {
                last = library.importFile(f);
            } catch (Exception ex) {
                errors.add(f.getName() + ": " + ex.getMessage());
            }
        }
        if (last != null) {
            int ok = files.size() - errors.size();
            if (apply && (getSelectedBoundary() != null || !getSelectedTopics().isEmpty())) applyIllustration(last);
            status(trf("%s imported (scaled to max %d px).",
                    com.timeron.brainstorm.I18n.plural(ok, "%d illustration", "%d illustrations"), IllustrationLibrary.MAX_SIZE));
        }
        return errors;
    }

    // ------------------------------------------------------------------ structure commands

    /** "Topic": adds a sibling after the selected topic (a main topic when the central topic is selected). */
    public void addTopic() {
        addTopic(false);
    }

    private void addTopic(boolean before) {
        Topic t = primaryOrRoot();
        if (t == null) return;
        if (t == map.root) {
            addSubTopic();
            return;
        }
        if (map.isSummaryTopic(t)) {
            status(tr("Summary topics cannot have siblings."));
            return;
        }
        if (MapImports.isImported(t.id)) {
            lockedMessage();
            return;
        }
        checkpoint();
        Topic n;
        if (t.parent == null) { // floating: create another floating topic just below
            Bounds b = rects.get(t.id);
            n = new Topic(t.isStandalone() ? tr("New Topic") : tr("Floating Topic"));
            n.standalone = t.standalone; // Enter on a standalone topic makes another one in the same style
            n.x = t.x;
            n.y = (t.y == null ? 0 : t.y) + (b == null ? 40 : b.getHeight()) + 30;
            map.floating.add(n);
        } else {
            n = new Topic(t.parent == map.root ? tr("Main Topic") : tr("Subtopic"));
            int i = t.parent.children.indexOf(t);
            t.parent.addChild(before ? i : i + 1, n);
        }
        selectOnly(n.id);
        changed();
        editTopic(n, null, true, false);
    }

    /** "Sub-Topic": adds a child of the selected topic. */
    public void addSubTopic() {
        Topic t = primaryOrRoot();
        if (t == null) return;
        if (map.isSummaryTopic(t)) {
            status(tr("Summary topics cannot have subtopics."));
            return;
        }
        if (isLocked(t)) {
            lockedMessage();
            return;
        }
        checkpoint();
        Topic n = t.addChild(new Topic(t == map.root ? tr("Main Topic") : tr("Subtopic")));
        selectOnly(n.id);
        changed();
        editTopic(n, null, true, false);
    }

    public void addFloatingTopic() {
        Point2D c = toWorld(getWidth() / 2, getHeight() / 2);
        addFloatingTopicAt(c.getX() + 40, c.getY() - 120);
    }

    /** "New topic here": a free-standing topic in the style of a main topic, the start of a new tree. */
    private void addStandaloneTopicAt(double x, double y) {
        checkpoint();
        Topic n = new Topic(tr("New Topic"));
        n.standalone = true;
        n.x = x;
        n.y = y;
        map.floating.add(n);
        selectOnly(n.id);
        changed();
        status(tr("New topic added. Press Tab to add subtopics to it."));
        editTopic(n, null, true, false);
    }

    private void addFloatingTopicAt(double x, double y) {
        checkpoint();
        Topic n = new Topic(tr("Floating Topic"));
        n.x = x;
        n.y = y;
        map.floating.add(n);
        selectOnly(n.id);
        changed();
        editTopic(n, null, true, false);
    }

    /** "Relationship": with two topics selected connects them, otherwise waits for a click on the target. */
    public void startRelationship() {
        List<Topic> sel = getSelectedTopics();
        if (sel.size() == 2) {
            createRelationship(sel.get(0).id, sel.get(1).id);
            return;
        }
        Boundary sb = getSelectedBoundary();
        Topic src = getPrimaryTopic();
        String srcId = sb != null ? sb.id : src != null ? src.id : null;
        Bounds b = srcId == null ? null : endBounds(srcId);
        if (b == null) {
            status(tr("Select the topic or boundary the relationship should start from."));
            return;
        }
        relationSourceId = srcId;
        setCursor(Cursor.CROSSHAIR);
        rubberBand = new Line(b.getCenterX(), b.getCenterY(), b.getCenterX(), b.getCenterY());
        rubberBand.setStroke(theme.relationship);
        rubberBand.getStrokeDashArray().addAll(7.0, 5.0);
        rubberBand.setStrokeWidth(1.8);
        rubberBand.setMouseTransparent(true);
        overlayLayer.getChildren().add(rubberBand);
        status(tr("Relationship: click the target topic or boundary (Esc to cancel)."));
    }

    /** Area a relationship end attaches to: a topic box or a boundary frame. */
    private Bounds endBounds(String id) {
        Bounds b = rects.get(id);
        return b != null ? b : boundaryRects.get(id);
    }

    private void createRelationship(String fromId, String toId) {
        if (fromId == null || toId == null || fromId.equals(toId)) return;
        checkpoint();
        Relationship r = new Relationship(fromId, toId);
        map.relationships.add(r);
        selectObject(r.id);
        changed();
        status(tr("Relationship created – type its description (Enter to confirm, Esc to skip). Select it and drag the two vector handles to shape the curve."));
        editObjectTitle(r.id);
    }

    private void cancelRelationshipMode() {
        relationSourceId = null;
        overlayLayer.getChildren().remove(rubberBand);
        rubberBand = null;
        setCursor(null);
    }

    /** "Boundary": frames the selected sibling topics. */
    public void addBoundary() {
        List<String> range = selectedRange(true);
        if (range == null) return;
        checkpoint();
        Boundary b = new Boundary(range);
        map.boundaries.add(b);
        selectObject(b.id);
        changed();
        editObjectTitle(b.id);
        status(tr("Boundary added – type its description (Enter to confirm). Markers, stickers and illustrations can be added from the side panel."));
    }

    /** "Summary": adds a brace and a summary topic for the selected sibling topics. */
    public void addSummary() {
        List<String> range = selectedRange(false);
        if (range == null) return;
        checkpoint();
        Summary s = new Summary(range);
        map.summaries.add(s);
        selectOnly(s.topic.id);
        changed();
        editTopic(s.topic, null, true, false);
    }

    private List<String> selectedRange(boolean allowFloating) {
        List<Topic> sel = getSelectedTopics();
        if (sel.stream().anyMatch(t -> MapImports.isImported(t.id))) {
            lockedMessage();
            return null;
        }
        sel.removeIf(t -> t == map.root || map.isSummaryTopic(t));
        if (sel.isEmpty()) {
            status(tr("Select one or more sibling topics (not the central topic) first."));
            return null;
        }
        Topic parent = sel.get(0).parent;
        for (Topic t : sel) {
            if (t.parent != parent) {
                status(tr("Selected topics must share the same parent (Ctrl+click to multi-select siblings)."));
                return null;
            }
        }
        if (parent == null && (!allowFloating || sel.size() > 1)) {
            status(allowFloating ? tr("A boundary can frame only one floating topic.") : tr("A summary needs topics that have a parent."));
            return null;
        }
        Set<String> summaryIds = new HashSet<>();
        for (Summary s : map.summaries) summaryIds.add(s.topic.id);
        List<String> ids = new ArrayList<>();
        for (Topic t : sel) ids.add(t.id);
        return map.normalizeRange(ids, map.index(), summaryIds, allowFloating);
    }

    public void deleteSelection() {
        if (selectedObject != null && MapImports.isImported(selectedObject)) {
            lockedMessage();
            return;
        }
        List<Topic> chosen = getSelectedTopics();
        if (selectedObject == null && !chosen.isEmpty() && chosen.stream().allMatch(t -> MapImports.isImported(t.id))) {
            lockedMessage();
            return;
        }
        if (selectedObject == null) selection.removeIf(MapImports::isImported); // an import is removed as a whole, by its top topic
        if (selectedObject != null) {
            String id = selectedObject;
            checkpoint();
            boolean removed = map.relationships.removeIf(r -> r.id.equals(id))
                    | map.boundaries.removeIf(b -> b.id.equals(id))
                    | map.summaries.removeIf(s -> s.id.equals(id));
            selectedObject = null;
            if (removed) changed();
            return;
        }
        List<Topic> sel = getSelectedTopics();
        sel.removeIf(t -> t == map.root);
        if (sel.isEmpty()) {
            if (getPrimaryTopic() == map.root) status(tr("The central topic cannot be deleted."));
            return;
        }
        checkpoint();
        Topic focus = sel.get(sel.size() - 1).parent;
        for (Topic t : sel) map.delete(t);
        selection.clear();
        if (focus != null && map.find(focus.id) != null) selection.add(focus.id);
        changed();
    }

    // =====================================================================================  imported maps

    private java.nio.file.Path mapFile;
    private Consumer<java.nio.file.Path> openWindowRequest = p -> { };

    /** The file of the open map (for imports: relative paths and "a map cannot import itself"). */
    public void setMapFile(java.nio.file.Path file) {
        this.mapFile = file;
    }

    /** How to open another map in a new window ("Open the imported map"). */
    public void setOpenWindowRequest(Consumer<java.nio.file.Path> request) {
        this.openWindowRequest = request == null ? p -> { } : request;
    }

    /** Part of an imported map (the import root included): its content comes from the file and cannot be changed here. */
    public boolean isLocked(Topic t) {
        return t != null && (MapImports.isImportRoot(t) || MapImports.isImported(t.id));
    }

    private String lockedText() {
        return tr("Imported topics are read-only – change them in their own map (right-click → Open the imported map).");
    }

    private void lockedMessage() {
        status(lockedText());
    }

    /** The import root an imported element (topic, relationship, boundary, summary) belongs to. */
    public Topic importRootOf(String id) {
        if (id == null) return null;
        if (!MapImports.isImported(id)) {
            Topic t = map.find(id);
            return MapImports.isImportRoot(t) ? t : null;
        }
        return map.find(id.substring(0, id.indexOf(MapImports.SEP)));
    }

    /** "Import map…": the chosen .bstorm file becomes a read-only subtopic of the selected topic. */
    public void importProject() {
        Topic target = primaryOrRoot();
        if (target == null) return;
        if (map.isSummaryTopic(target)) {
            status(tr("Summary topics cannot have subtopics."));
            return;
        }
        if (isLocked(target)) {
            lockedMessage();
            return;
        }
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle(trf("Import a map into “%s”", target.title.isBlank() ? tr("(untitled)") : target.title));
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter(trf("BrainStorm map (*.%s)", MapStorage.EXTENSION), "*." + MapStorage.EXTENSION));
        if (mapFile != null && mapFile.toAbsolutePath().getParent() != null) fc.setInitialDirectory(mapFile.toAbsolutePath().getParent().toFile());
        java.io.File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (f != null) importProjectFile(target, f.toPath());
    }

    /** Imports {@code file} as a new read-only subtopic of {@code target}. */
    public void importProjectFile(Topic target, java.nio.file.Path file) {
        String before = history.snapshot(map);
        Topic imp = new Topic();
        target.addChild(imp);
        try {
            MapImports.load(map, imp, file, mapFile);
        } catch (Exception ex) {
            map = history.restore(before); // nothing changed
            refresh();
            errorDialog(trf("Cannot import %s", file.getFileName()), ex.getMessage());
            return;
        }
        history.push(before);
        map.repair();
        selectOnly(imp.id);
        changed();
        applySelection();
        status(com.timeron.brainstorm.I18n.plural(MapImports.size(imp),
                "Imported “%2$s” with %1$d topic. It is read-only and is updated from the file whenever this map is opened.",
                "Imported “%2$s” with %1$d topics. It is read-only and is updated from the file whenever this map is opened.",
                MapImports.fileName(imp)));
    }

    /** Reads the imported file again now. */
    public void reloadImport(String rootId) {
        Topic root = map.find(rootId);
        if (root == null || !MapImports.isImportRoot(root)) return;
        java.nio.file.Path file = MapImports.locate(root, mapFile);
        if (file == null) {
            root.importMissing = true;
            refresh();
            askForMissingImports(List.of(root));
            return;
        }
        String before = history.snapshot(map);
        try {
            boolean changedNow = MapImports.load(map, root, file, mapFile);
            map.repair();
            if (changedNow) {
                history.push(before);
                changed();
            } else {
                refresh();
            }
            status(changedNow ? trf("“%s” updated from the file.", MapImports.fileName(root)) : trf("“%s” is up to date.", MapImports.fileName(root)));
        } catch (Exception ex) {
            errorDialog(trf("Cannot import %s", file.getFileName()), ex.getMessage());
        }
    }

    /** Lets the user pick the imported file on disk (when it was moved or renamed) and loads it. */
    public void locateImport(String rootId) {
        Topic root = map.find(rootId);
        if (root == null || !MapImports.isImportRoot(root)) return;
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle(trf("Where is “%s”?", MapImports.fileName(root)));
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter(trf("BrainStorm map (*.%s)", MapStorage.EXTENSION), "*." + MapStorage.EXTENSION));
        fc.setInitialFileName(MapImports.fileName(root));
        java.nio.file.Path old = root.importFile == null ? null : java.nio.file.Path.of(root.importFile).getParent();
        java.nio.file.Path dir = old;
        while (dir != null && !java.nio.file.Files.isDirectory(dir)) dir = dir.getParent(); // nearest folder that still exists
        if (dir == null && mapFile != null) dir = mapFile.toAbsolutePath().getParent();
        if (dir != null) fc.setInitialDirectory(dir.toFile());
        java.io.File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (f == null) return;
        String before = history.snapshot(map);
        try {
            MapImports.load(map, root, f.toPath(), mapFile);
        } catch (Exception ex) {
            map = history.restore(before);
            refresh();
            errorDialog(trf("Cannot import %s", f.getName()), ex.getMessage());
            return;
        }
        history.push(before);
        map.repair();
        changed();
        status(trf("The import now reads “%s”. Save the map to keep the new location.", f.getAbsolutePath()));
    }

    /** After opening: tells which imported maps were updated and asks for the ones that could not be found. */
    public void reportImports(MapImports.Result r) {
        if (r == null || r.isEmpty()) return;
        if (!r.updated().isEmpty()) {
            List<String> names = new ArrayList<>();
            for (Topic t : r.updated()) names.add(MapImports.fileName(t));
            status(trf("Updated from their files: %s", String.join(", ", names)));
        }
        if (!r.missing().isEmpty()) javafx.application.Platform.runLater(() -> askForMissingImports(r.missing()));
    }

    private void askForMissingImports(List<Topic> missing) {
        for (Topic root : missing) {
            if (map.find(root.id) == null) continue;
            javafx.scene.control.ButtonType find = new javafx.scene.control.ButtonType(tr("Find the file…"), javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
            javafx.scene.control.ButtonType keep = new javafx.scene.control.ButtonType(tr("Not now"), javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
            javafx.scene.control.Alert a = SpaceTheme.style(new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING,
                    trf("The topic “%s” imports the map from the file:\n\n%s\n\nin the folder:\n%s\n\nThe file was moved, renamed or deleted. The map shows the content last read from it. Choose the file on disk to connect the import again.",
                            root.title, MapImports.fileName(root), root.importFile == null ? "" : String.valueOf(java.nio.file.Path.of(root.importFile).getParent())),
                    find, keep));
            a.setTitle(tr("Imported map not found"));
            a.setHeaderText(trf("Cannot find “%s”", MapImports.fileName(root)));
            if (getScene() != null) a.initOwner(getScene().getWindow());
            if (a.showAndWait().orElse(keep) == find) locateImport(root.id);
        }
    }

    private void importMenu(Topic t, List<MenuItem> items) {
        boolean inner = MapImports.isImported(t.id);
        Topic ir = inner ? importRootOf(t.id) : t;
        if (ir == null) ir = t;
        final Topic root = ir;
        MenuItem info = new MenuItem(trf("Imported from %s – read-only", MapImports.fileName(root)));
        info.setDisable(true);
        items.add(info);
        if (root.importMissing) items.add(item(tr("Find the imported file…"), () -> locateImport(root.id)));
        items.add(openSourceItem(root));
        items.add(item(tr("Reload the imported map"), () -> reloadImport(root.id)));
        if (!inner) items.add(item(tr("Change the imported file…"), () -> locateImport(root.id)));
        items.add(new SeparatorMenuItem());
        boolean ownParent = !inner && t.parent != null && !isLocked(t.parent);
        if (ownParent) items.add(item(tr("Topic (sibling)"), this::addTopic));
        items.add(item(tr("Copy"), this::copySelection));
        if (!inner) items.add(item(tr("Cut"), this::cutSelection));
        items.add(item(tr("Notes…"), () -> openNotes(t.id)));
        items.add(item(tr("Relationship"), this::startRelationship));
        if (ownParent) {
            items.add(item(tr("Boundary"), this::addBoundary));
            items.add(item(tr("Summary"), this::addSummary));
        }
        if (!inner) {
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Remove the import"), this::deleteSelection));
        }
    }

    private MenuItem openSourceItem(Topic root) {
        MenuItem open = item(tr("Open the imported map"), () -> openWindowRequest.accept(java.nio.file.Path.of(root.importFile)));
        open.setDisable(!MapImports.exists(root));
        return open;
    }

    private void errorDialog(String header, String text) {
        javafx.scene.control.Alert a = SpaceTheme.style(new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR,
                text == null ? "" : text, javafx.scene.control.ButtonType.OK));
        a.setHeaderText(header);
        if (getScene() != null) a.initOwner(getScene().getWindow());
        a.showAndWait();
    }

    // =====================================================================================  clipboard

    /** Copies the selected topics with all their subtopics (and notes, pictures, relationships inside) to the clipboard. */
    public void copySelection() {
        List<Topic> sel = getSelectedTopics();
        if (sel.isEmpty()) {
            status(tr("Select a topic first."));
            return;
        }
        int n = TopicClipboard.copy(map, sel);
        status(com.timeron.brainstorm.I18n.plural(n, "Copied %d topic with its subtopics – paste it with Ctrl+V, also in another BrainStorm window.",
                "Copied %d topics with their subtopics – paste them with Ctrl+V, also in another BrainStorm window."));
    }

    /** Copies the selected topics (as {@link #copySelection()}) and removes them from the map. */
    public void cutSelection() {
        List<Topic> sel = getSelectedTopics();
        sel.removeIf(t -> t == map.root);
        if (!sel.isEmpty() && sel.stream().allMatch(t -> MapImports.isImported(t.id))) {
            lockedMessage();
            return;
        }
        sel.removeIf(t -> MapImports.isImported(t.id));
        if (sel.isEmpty()) {
            status(getPrimaryTopic() == map.root ? tr("The central topic cannot be cut – use Copy.") : tr("Select a topic first."));
            return;
        }
        selection.removeIf(MapImports::isImported);
        int n = TopicClipboard.copy(map, sel);
        selectedObject = null;
        deleteSelection();
        status(com.timeron.brainstorm.I18n.plural(n, "Cut %d topic – paste it with Ctrl+V.", "Cut %d topics – paste them with Ctrl+V."));
    }

    /** Pastes the clipboard as subtopics of the selected topic (the central topic when nothing is selected). */
    public void paste() {
        Topic target = primaryOrRoot();
        if (target == null) return;
        if (map.isSummaryTopic(target)) {
            status(tr("Summary topics cannot have subtopics."));
            return;
        }
        if (isLocked(target)) {
            lockedMessage();
            return;
        }
        pasteInto(target, null);
    }

    /** Pastes the clipboard as floating topics at a point of the map. */
    private void pasteAt(Point2D world) {
        pasteInto(null, world);
    }

    private void pasteInto(Topic target, Point2D world) {
        TopicClipboard.Clip clip = TopicClipboard.read();
        if (clip == null) {
            status(tr("The clipboard holds no topics or text."));
            return;
        }
        checkpoint();
        double y = world == null ? 0 : world.getY();
        for (Topic t : clip.topics()) {
            if (target != null) {
                t.x = null;
                t.y = null;
                target.addChild(t);
            } else {
                t.parent = null;
                t.x = world.getX();
                t.y = y;
                y += 70 + 34 * countTopics(t);
                map.floating.add(t);
            }
        }
        map.summaries.addAll(clip.summaries());
        map.boundaries.addAll(clip.boundaries());
        map.relationships.addAll(clip.relationships());
        clip.illustrations().forEach(map.illustrations::putIfAbsent);
        clip.stickers().forEach(map.stickers::putIfAbsent);
        map.repair();
        map.cleanup();
        selection.clear();
        for (Topic t : clip.topics()) selection.add(t.id);
        selectedObject = null;
        changed();
        applySelection();
        int all = 0;
        for (Topic t : clip.topics()) all += countTopics(t);
        status(com.timeron.brainstorm.I18n.plural(all, "Pasted %d topic.", "Pasted %d topics."));
    }

    private static int countTopics(Topic t) {
        int[] n = {0};
        t.forEach(x -> n[0]++);
        return n[0];
    }

    public void editSelected() {
        if (selectedObject != null) {
            editObjectTitle(selectedObject);
            return;
        }
        Topic t = getPrimaryTopic();
        if (t != null) editTopic(t, null, true, true);
    }

    public void requestPanel(String what) {
        boolean boundaryTab = getSelectedBoundary() != null
                && (what.equals("markers") || what.equals("stickers") || what.equals("illustrations"));
        if (getPrimaryTopic() == null && !boundaryTab) {
            selection.add(map.root.id);
            applySelection();
        }
        panelRequest.accept(what);
    }

    public void openLink(Topic t) {
        if (t == null || !t.hasLink()) return;
        String link = t.link.trim();
        if (link.startsWith("topic:")) {
            String id = link.substring("topic:".length());
            if (map.find(id) == null) {
                status(tr("The linked topic no longer exists."));
                return;
            }
            selectOnly(id);
            applySelection();
            centerOn(id);
            return;
        }
        if (!link.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")) link = "https://" + link;
        urlOpener.accept(link);
    }

    public void selectAndReveal(String id) {
        if (map.find(id) == null) return;
        selectOnly(id);
        applySelection();
        ensureVisible(id);
    }

    // ------------------------------------------------------------------ view commands

    public void zoomIn() { zoomAt(1.2, getWidth() / 2, getHeight() / 2); }
    public void zoomOut() { zoomAt(1 / 1.2, getWidth() / 2, getHeight() / 2); }
    public void zoomReset() { zoomAt(1 / scale.getX(), getWidth() / 2, getHeight() / 2); }

    public void centerOnRoot() {
        if (map != null) centerOn(map.root.id);
    }

    public void fitToView() {
        Bounds all = contentBounds();
        if (all == null || getWidth() <= 0) return;
        double z = Math.min((getWidth() - 80) / all.getWidth(), (getHeight() - 80) / all.getHeight());
        z = clamp(Math.min(z, 1.5));
        scale.setX(z);
        scale.setY(z);
        zoom.set(z);
        pan.setX(getWidth() / 2 - all.getCenterX() * z);
        pan.setY(getHeight() / 2 - all.getCenterY() * z);
    }

    /** Renders the whole map (with the space background) to a PNG file. */
    public void exportPng(File file) throws IOException {
        ImageIO.write(renderMap(7600), "png", file);
    }

    /** Renders the whole map with the space background; the longest side is at most {@code maxSide} pixels. */
    public java.awt.image.BufferedImage renderMap(double maxSide) {
        Set<String> keepSel = new LinkedHashSet<>(selection);
        String keepObj = selectedObject;
        selection.clear();
        selectedObject = null;
        applySelection();
        overlayLayer.setVisible(false);
        try {
            Bounds b = content.getBoundsInLocal();
            double s = 2;
            double longest = Math.max(b.getWidth(), b.getHeight()) + 80;
            if (longest * s > maxSide) s = maxSide / longest;
            SnapshotParameters p = new SnapshotParameters();
            p.setFill(Color.TRANSPARENT);
            p.setTransform(new Scale(s, s));
            WritableImage img = content.snapshot(p, null);
            double pad = 40 * s;
            Canvas c = new Canvas(img.getWidth() + 2 * pad, img.getHeight() + 2 * pad);
            GraphicsContext g = c.getGraphicsContext2D();
            paintBackground(g, c.getWidth(), c.getHeight(), 0, 0);
            g.drawImage(img, pad, pad);
            return ImageUtil.fromFx(c.snapshot(null, null));
        } finally {
            overlayLayer.setVisible(true);
            selection.addAll(keepSel);
            selectedObject = keepObj;
            applySelection();
        }
    }

    // =====================================================================================  model plumbing

    private void checkpoint() {
        history.push(history.snapshot(map));
    }

    private void changed() {
        dirty = true;
        refresh();
        changeListener.run();
    }

    private void restore(String json, String what) {
        map = history.restore(json);
        selectedObject = null;
        dirty = true;
        refresh();
        if (selection.isEmpty()) selection.add(map.root.id);
        applySelection();
        changeListener.run();
        status(what);
    }

    private void status(String s) {
        statusSink.accept(s);
    }

    private Topic primaryOrRoot() {
        if (map == null) return null;
        Topic t = getPrimaryTopic();
        if (t == null) {
            t = map.root;
            selectOnly(t.id);
        }
        return t;
    }

    // =====================================================================================  rendering

    /** Rebuilds every visual from the model. */
    public void refresh() {
        if (map == null) return;
        registerMapStickers();
        if (getScene() == null) { // measuring text needs CSS, which needs a scene
            if (!refreshPending) {
                refreshPending = true;
                sceneProperty().addListener(new javafx.beans.value.ChangeListener<>() {
                    @Override
                    public void changed(javafx.beans.value.ObservableValue<? extends javafx.scene.Scene> o,
                                        javafx.scene.Scene a, javafx.scene.Scene s) {
                        if (s == null) return;
                        sceneProperty().removeListener(this);
                        refreshPending = false;
                        refresh();
                    }
                });
            }
            return;
        }
        map.cleanup();
        MapTheme newTheme = MapTheme.byId(map.theme);
        String bgKey = newTheme.id + "|" + (map.background == null ? "" : BG_JSON.toJson(map.background));
        if (newTheme != theme || !bgKey.equals(backgroundKey)) { // theme, background, undo/redo or another map
            theme = newTheme;
            backgroundKey = bgKey;
            drawBackground();
        }
        branchLayer.setEffect(theme.glow ? new DropShadow(BlurType.GAUSSIAN, Color.rgb(140, 120, 255, 0.45), 6, 0.1, 0, 0) : null);
        index = map.index();
        views.clear();
        sizes.clear();
        rects.clear();
        subtrees.clear();
        sides.clear();
        colors.clear();
        subHeights.clear();
        marginTop.clear();
        marginBottom.clear();
        braces.clear();
        topicLayer.getChildren().clear();
        dropTarget = null;

        assignColors();
        buildView(map.root, TopicView.Kind.ROOT);
        for (Topic m : map.root.children) buildTree(m, TopicView.Kind.MAIN);
        for (Topic f : map.floating) buildTree(f, f.isStandalone() ? TopicView.Kind.MAIN : TopicView.Kind.FLOATING);
        for (Summary s : map.summaries) buildView(s.topic, TopicView.Kind.SUMMARY);
        topicLayer.getChildren().addAll(views.values());
        labelTags.clear();
        for (TopicView v : views.values()) {
            v.applyCss();
            double w = Math.ceil(v.prefWidth(-1));
            double h = Math.ceil(v.prefHeight(w));
            sizes.put(v.topic().id, new double[]{w, h});
            if (!v.topic().labels.isEmpty()) {
                Region tag = labelTag(v.topic(), colors.getOrDefault(v.topic().id, theme.rootLine));
                labelTags.put(v.topic().id, tag);
            }
        }
        topicLayer.getChildren().addAll(labelTags.values()); // above the topic boxes
        for (Region tag : labelTags.values()) {
            tag.applyCss();
            double tw = Math.ceil(tag.prefWidth(-1));
            tag.resize(tw, Math.ceil(tag.prefHeight(tw)));
        }

        layoutAll();
        for (TopicView v : views.values()) {
            Bounds b = rects.get(v.topic().id);
            if (b == null) {
                v.setVisible(false);
                continue;
            }
            v.resizeRelocate(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight());
            Region tag = labelTags.get(v.topic().id);
            if (tag != null) tag.relocate(b.getCenterX() - tag.getWidth() / 2, b.getMaxY() - tag.getHeight() / 2);
        }
        drawBranches();
        selection.removeIf(id -> !views.containsKey(id));
        if (selectedObject != null && !objectExists(selectedObject)) selectedObject = null;
        applySelection();
    }

    private boolean objectExists(String id) {
        return map.relationships.stream().anyMatch(r -> r.id.equals(id))
                || map.boundaries.stream().anyMatch(b -> b.id.equals(id))
                || map.summaries.stream().anyMatch(s -> s.id.equals(id));
    }

    private void buildTree(Topic t, TopicView.Kind kind) {
        buildView(t, kind);
        for (Topic c : t.children) buildTree(c, TopicView.Kind.SUB);
    }

    private void buildView(Topic t, TopicView.Kind kind) {
        Image ill = t.illustration == null ? null : Images.illustration(t.illustration, map.illustrations.get(t.illustration));
        views.put(t.id, new TopicView(t, kind, colors.getOrDefault(t.id, theme.rootLine), ill, theme, activeLevelColors() != null, stickerInk()));
    }

    /** Level colours in effect: the ones being edited (preview) or the map's; null = colours by branch. */
    private com.timeron.brainstorm.model.LevelColors activeLevelColors() {
        return previewingLevels ? previewLevels : map == null ? null : map.levelColors;
    }

    private com.timeron.brainstorm.model.LevelColors previewLevels;
    private boolean previewingLevels;

    private void assignLevelColors(Topic t, int level, int levelCount, com.timeron.brainstorm.model.LevelColors lc) {
        colors.put(t.id, BackgroundPainter.color(lc.colorOf(level, levelCount), theme.rootLine));
        for (Topic c : t.children) assignLevelColors(c, level + 1, levelCount, lc);
    }

    /** The map's level colours (a copy), or null when topics are coloured by branch. */
    public com.timeron.brainstorm.model.LevelColors getLevelColors() {
        return map == null || map.levelColors == null ? null : map.levelColors.copy();
    }

    /** Number of levels of the current map (central topic = 1). */
    public int levelCount() {
        return map == null ? 1 : map.levelCount();
    }

    /** Shows level colours on the map without changing the model (live preview). */
    public void previewLevelColors(com.timeron.brainstorm.model.LevelColors lc) {
        previewingLevels = true;
        previewLevels = lc == null ? null : lc.copy();
        refresh();
    }

    /** Ends the preview and stores the level colours (one undo step); null = colours by branch. */
    public void setLevelColors(com.timeron.brainstorm.model.LevelColors lc) {
        previewingLevels = false;
        previewLevels = null;
        if (map == null) return;
        String before = map.levelColors == null ? null : BG_JSON.toJson(map.levelColors);
        String after = lc == null ? null : BG_JSON.toJson(lc);
        if (java.util.Objects.equals(before, after)) {
            refresh();
            return;
        }
        checkpoint();
        map.levelColors = lc == null ? null : lc.copy();
        changed();
        status(lc == null ? tr("Topic colors: by branch.") : tr("Topic colors: by level."));
    }

    public void cancelLevelColorsPreview() {
        previewingLevels = false;
        previewLevels = null;
        refresh();
    }

    /** "Topic colors…": opens the level colours dialog. */
    public void editLevelColors() {
        cancelEditor(true);
        if (getScene() != null) LevelColorsDialog.show(this, getScene().getWindow());
    }

    /** Default colour of each level in the current theme (central topic, then the branch colours). */
    public List<String> themeLevelColors(int count) {
        List<String> out = new ArrayList<>();
        out.add(SpaceTheme.hex(theme.rootLine));
        for (int i = 1; i < count; i++) out.add(SpaceTheme.hex(theme.branches[(i - 1) % theme.branches.length]));
        return out;
    }

    private void assignColors() {
        com.timeron.brainstorm.model.LevelColors lc = activeLevelColors();
        if (lc != null) {
            int n = map.levelCount();
            assignLevelColors(map.root, 0, n, lc);
            for (Topic f : map.floating) assignLevelColors(f, f.isStandalone() ? 1 : 0, n, lc);
            for (Summary s : map.summaries) {
                Color c = s.topicIds.isEmpty() ? theme.rootLine : colors.getOrDefault(s.topicIds.get(0), theme.rootLine);
                colors.put(s.topic.id, c);
            }
            return;
        }
        colors.put(map.root.id, theme.rootLine);
        List<Topic> mains = map.root.children;
        for (int i = 0; i < mains.size(); i++) {
            Color c = theme.branches[i % theme.branches.length];
            mains.get(i).forEach(t -> colors.put(t.id, c));
        }
        int next = mains.size();
        for (Topic f : map.floating) {
            // a standalone topic gets the next branch colour, like one more main topic; other floating topics the theme's
            Color c = f.isStandalone() ? theme.branches[next++ % theme.branches.length] : theme.floating;
            f.forEach(t -> colors.put(t.id, c));
        }
        for (Summary s : map.summaries) {
            Color c = s.topicIds.isEmpty() ? theme.rootLine : colors.getOrDefault(s.topicIds.get(0), theme.rootLine);
            colors.put(s.topic.id, c);
        }
    }

    // ------------------------------------------------------------------ layout

    private void layoutAll() {
        summariesByParent = new HashMap<>();
        for (Summary s : map.summaries) {
            Topic first = index.get(s.topicIds.get(0));
            if (first != null && first.parent != null) summariesByParent.computeIfAbsent(first.parent.id, k -> new ArrayList<>()).add(s);
        }

        for (Boundary b : map.boundaries) {
            // frame padding above the topics + the half of the tag that sticks out above the frame line
            marginTop.merge(b.topicIds.get(0), b.hasTag() ? boundaryTopPad(boundaryTagHeight(b)) + boundaryTagHeight(b) / 2 + 2 : 12.0, Double::sum);
            marginBottom.merge(b.topicIds.get(b.topicIds.size() - 1), 12.0, Double::sum);
        }

        Topic root = map.root;
        double[] rs = sizes.get(root.id);
        setRect(root, -rs[0] / 2, -rs[1] / 2);
        sides.put(root.id, 0);
        List<Topic> mains = root.children;
        int rightCount = (mains.size() + 1) / 2;
        placeColumn(mains.subList(0, rightCount), rs[0] / 2 + H_GAP_ROOT, 1);
        List<Topic> left = new ArrayList<>(mains.subList(rightCount, mains.size()));
        Collections.reverse(left); // clockwise order, like XMind
        placeColumn(left, -rs[0] / 2 - H_GAP_ROOT, -1);

        for (Topic f : map.floating) {
            double[] s = sizes.get(f.id);
            double cx = f.x == null ? 0 : f.x, cy = f.y == null ? -200 : f.y;
            place(f, cx - s[0] / 2, cy, 1);
        }
        computeSubtree(root);
        for (Topic f : map.floating) computeSubtree(f);
    }

    private void placeColumn(List<Topic> topics, double edge, int dir) {
        if (topics.isEmpty()) return;
        double total = V_GAP_MAIN * (topics.size() - 1);
        for (Topic t : topics) total += slot(t);
        double cur = -total / 2;
        for (Topic t : topics) {
            place(t, edge, cur + marginTop.getOrDefault(t.id, 0.0) + subHeight(t) / 2, dir);
            cur += slot(t) + V_GAP_MAIN;
        }
    }

    private void place(Topic t, double edge, double cy, int dir) {
        double[] s = sizes.get(t.id);
        double x = dir > 0 ? edge : edge - s[0];
        setRect(t, x, cy - s[1] / 2);
        sides.put(t.id, dir);
        if (t.children.isEmpty()) return;
        double total = V_GAP * (t.children.size() - 1);
        for (Topic c : t.children) total += slot(c);
        double cur = cy - total / 2;
        double childEdge = dir > 0 ? x + s[0] + H_GAP : x - H_GAP;
        for (Topic c : t.children) {
            place(c, childEdge, cur + marginTop.getOrDefault(c.id, 0.0) + subHeight(c) / 2, dir);
            cur += slot(c) + V_GAP;
        }
    }

    private double subHeight(Topic t) {
        Double memo = subHeights.get(t.id);
        if (memo != null) return memo;
        double h = sizes.get(t.id)[1] + 2 * labelOverhang(t.id);
        if (!t.children.isEmpty()) {
            double sum = V_GAP * (t.children.size() - 1);
            for (Topic c : t.children) sum += slot(c);
            h = Math.max(h, sum);
        }
        subHeights.put(t.id, h);
        return h;
    }

    /** Vertical space a topic's subtree takes among its siblings, including room for boundaries. */
    private double slot(Topic t) {
        return subHeight(t) + marginTop.getOrDefault(t.id, 0.0) + marginBottom.getOrDefault(t.id, 0.0);
    }

    /** How far a topic's label tag sticks out below the topic box (0 without labels). */
    private double labelOverhang(String topicId) {
        Region tag = labelTags.get(topicId);
        return tag == null ? 0 : tag.getHeight() / 2 + 2;
    }

    /** Label chips of a topic in one pill row (wrapping after ~3 chips), styled with the branch colour. */
    private Region labelTag(Topic t, Color c) {
        javafx.scene.layout.FlowPane box = new javafx.scene.layout.FlowPane(4, 3);
        box.setAlignment(Pos.CENTER);
        box.setPrefWrapLength(260);
        for (String l : t.labels) {
            Label chip = new Label(l);
            chip.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 11px; -fx-font-weight: 600;"
                    + "-fx-text-fill: " + SpaceTheme.css(theme.textOn(c)) + ";"
                    + "-fx-background-color: " + SpaceTheme.css(c) + ";"
                    + "-fx-border-color: " + SpaceTheme.css(theme.background) + "; -fx-border-width: 1.5;"
                    + "-fx-background-radius: 9; -fx-border-radius: 9; -fx-padding: 0 8 1 8;");
            box.getChildren().add(chip);
        }
        box.setUserData(new Hit(Hit.Kind.LABELS, t.id));
        box.setCursor(Cursor.HAND);
        javafx.scene.control.Tooltip.install(box, new javafx.scene.control.Tooltip(tr("Labels – double-click to edit")));
        return box;
    }

    private Bounds computeSubtree(Topic t) {
        Bounds b = rects.get(t.id);
        Bounds rb = b;
        double over = labelOverhang(t.id);
        if (rb != null && over > 0) {
            Region tag = labelTags.get(t.id);
            b = union(b, new BoundingBox(rb.getCenterX() - tag.getWidth() / 2, rb.getMinY(), tag.getWidth(), rb.getHeight() + over));
        }
        for (Topic c : t.children) b = union(b, computeSubtree(c));
        for (Summary s : summariesByParent.getOrDefault(t.id, List.of())) b = union(b, placeSummary(s, t));
        subtrees.put(t.id, b);
        return b;
    }

    private Bounds placeSummary(Summary s, Topic parent) {
        Bounds range = null;
        Topic first = null;
        for (Topic c : parent.children) {
            if (s.topicIds.contains(c.id)) {
                range = union(range, subtrees.get(c.id));
                if (first == null) first = c;
            }
        }
        if (range == null) return null;
        int dir = sides.getOrDefault(first.id, 1) >= 0 ? 1 : -1;
        double w = 14;
        double braceX = dir > 0 ? range.getMaxX() + 10 : range.getMinX() - 10;
        double[] sz = sizes.get(s.topic.id);
        double x = dir > 0 ? braceX + w + 16 : braceX - w - 16 - sz[0];
        double cy = (range.getMinY() + range.getMaxY()) / 2;
        setRect(s.topic, x, cy - sz[1] / 2);
        sides.put(s.topic.id, dir);
        braces.put(s.id, new double[]{braceX, range.getMinY(), range.getMaxY(), dir, w});
        Bounds topicRect = rects.get(s.topic.id);
        return union(topicRect, new BoundingBox(Math.min(braceX, braceX + dir * w), range.getMinY(), w, range.getHeight()));
    }

    private void setRect(Topic t, double x, double y) {
        double[] s = sizes.get(t.id);
        rects.put(t.id, new BoundingBox(x, y, s[0], s[1]));
    }

    private static Bounds union(Bounds a, Bounds b) {
        if (a == null) return b;
        if (b == null) return a;
        double x1 = Math.min(a.getMinX(), b.getMinX()), y1 = Math.min(a.getMinY(), b.getMinY());
        double x2 = Math.max(a.getMaxX(), b.getMaxX()), y2 = Math.max(a.getMaxY(), b.getMaxY());
        return new BoundingBox(x1, y1, x2 - x1, y2 - y1);
    }

    private Bounds contentBounds() {
        Bounds all = null;
        for (Bounds b : rects.values()) all = union(all, b);
        for (Bounds b : boundaryRects.values()) all = union(all, b);
        return all;
    }

    // ------------------------------------------------------------------ drawing

    private void drawBranches() {
        branchLayer.getChildren().clear();
        drawBranchesOf(map.root, 0);
        for (Topic f : map.floating) drawBranchesOf(f, 1);
    }

    private void drawBranchesOf(Topic t, int depth) {
        Bounds p = rects.get(t.id);
        for (Topic c : t.children) {
            Bounds cb = rects.get(c.id);
            int dir = sides.getOrDefault(c.id, 1);
            boolean fromRoot = t == map.root;
            double sx = fromRoot ? p.getCenterX() + dir * p.getWidth() * 0.25 : (dir > 0 ? p.getMaxX() : p.getMinX());
            double sy = p.getCenterY();
            double ex = dir > 0 ? cb.getMinX() : cb.getMaxX();
            double ey = cb.getCenterY();
            if (theme.sketch) { // pencil: a hand-drawn curve, thinner for every level
                double mx = (sx + ex) / 2;
                branchLayer.getChildren().add(Sketch.curve(sx, sy, mx, sy, mx, ey, ex, ey, (t.id + c.id).hashCode(),
                        theme.line(colors.getOrDefault(c.id, theme.rootLine)), Sketch.width(depth + 1)));
                drawBranchesOf(c, depth + 1);
                continue;
            }
            javafx.scene.shape.Shape line;
            if (!fromRoot && theme.subConnector == MapTheme.Connector.ELBOW) {
                line = elbow(sx, sy, ex, ey, dir);
            } else {
                double mx = (sx + ex) / 2;
                CubicCurve curve = new CubicCurve(sx, sy, mx, sy, mx, ey, ex, ey);
                curve.setFill(null);
                line = curve;
            }
            line.setStroke(theme.line(colors.getOrDefault(c.id, theme.rootLine)));
            line.setStrokeWidth(depth == 0 ? 3.2 : depth == 1 ? 2.0 : 1.5);
            line.setStrokeLineCap(StrokeLineCap.ROUND);
            line.setOpacity(0.9);
            line.setMouseTransparent(true);
            branchLayer.getChildren().add(line);
            drawBranchesOf(c, depth + 1);
        }
    }

    /** Right-angle connector with a rounded corner: out from the parent, along a shared spine, into the child. */
    private static Path elbow(double sx, double sy, double ex, double ey, int dir) {
        double spine = sx + dir * Math.min(16, Math.abs(ex - sx) / 2);
        double dy = ey - sy;
        double r = Math.min(8, Math.min(Math.abs(dy), Math.abs(ex - spine)));
        Path path = new Path(new MoveTo(sx, sy));
        if (Math.abs(dy) < 0.5 || r < 0.5) {
            path.getElements().addAll(new javafx.scene.shape.LineTo(spine, sy), new javafx.scene.shape.LineTo(spine, ey),
                    new javafx.scene.shape.LineTo(ex, ey));
        } else {
            double sign = Math.signum(dy);
            path.getElements().addAll(
                    new javafx.scene.shape.LineTo(spine, sy),
                    new javafx.scene.shape.LineTo(spine, ey - sign * r),
                    new javafx.scene.shape.QuadCurveTo(spine, ey, spine + dir * r, ey),
                    new javafx.scene.shape.LineTo(ex, ey));
        }
        path.setFill(null);
        path.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        return path;
    }

    /** Redraws selection-dependent decorations: boundaries, summary braces and relationships. */
    private void applySelection() {
        for (TopicView v : views.values()) v.setSelected(selection.contains(v.topic().id));
        drawBoundaries();
        drawSummaries();
        drawRelationships();
        selectionListener.run();
    }

    private void drawBoundaries() {
        boundaryLayer.getChildren().clear();
        boundaryRects.clear();
        boundaryTags.clear();
        for (Boundary b : map.boundaries) {
            Bounds u = null;
            for (String id : b.topicIds) u = union(u, subtrees.get(id));
            if (u == null) continue;
            double pad = 10, padTop = b.hasTag() ? boundaryTopPad(boundaryTagHeight(b)) : pad;
            Rectangle r = new Rectangle(u.getMinX() - pad, u.getMinY() - padTop, u.getWidth() + 2 * pad, u.getHeight() + pad + padTop);
            boundaryRects.put(b.id, new BoundingBox(r.getX(), r.getY(), r.getWidth(), r.getHeight()));
            Color c = colors.getOrDefault(b.topicIds.get(0), theme.rootLine);
            boolean sel = b.id.equals(selectedObject);
            r.setArcWidth(24);
            r.setArcHeight(24);
            r.setFill(SpaceTheme.alpha(c, sel ? 0.13 : 0.08));
            r.setStroke(sel ? theme.selection : SpaceTheme.alpha(theme.line(c), 0.85));
            r.setStrokeWidth(sel ? 2.2 : 1.5);
            if (!sel) r.getStrokeDashArray().addAll(8.0, 6.0);
            r.setUserData(new Hit(Hit.Kind.BOUNDARY, b.id));
            boundaryLayer.getChildren().add(r);
            if (b.hasTag()) {
                // the tag sits in the top-left corner, its middle on the frame line (covers it halfway)
                Region tag = boundaryTag(b, sel ? theme.selection : c);
                boundaryLayer.getChildren().add(tag);
                tag.applyCss();
                double tw = tag.prefWidth(-1), th = tag.prefHeight(tw);
                tag.resize(tw, th);
                tag.relocate(r.getX() + 14, r.getY() - th / 2);
                boundaryTags.put(b.id, new BoundingBox(r.getX() + 14, r.getY() - th / 2, tw, th));
            }
        }
    }

    private final Map<String, Bounds> boundaryTags = new HashMap<>();

    /** Title pill of a boundary with its markers and sticker/illustration. */
    private Region boundaryTag(Boundary b, Color c) {
        HBox box = new HBox(5);
        box.setAlignment(Pos.CENTER_LEFT);
        boolean text = b.title != null && !b.title.isBlank();
        box.setStyle("-fx-background-color: " + SpaceTheme.css(c) + "; -fx-background-radius: 11;"
                + "-fx-padding: 2 " + (text ? 10 : 5) + " 2 " + (text && b.markers.isEmpty() && b.sticker == null && b.illustration == null ? 10 : 5) + ";"
                + "-fx-border-color: " + SpaceTheme.css(theme.background) + "; -fx-border-width: 1.5; -fx-border-radius: 11;");
        Image pic = boundaryImage(b);
        if (pic != null) {
            ImageView iv = new ImageView(pic);
            double k = Math.min(1, BOUNDARY_PIC / Math.max(pic.getWidth(), pic.getHeight()));
            iv.setFitWidth(pic.getWidth() * k);
            iv.setFitHeight(pic.getHeight() * k);
            iv.setSmooth(true);
            box.getChildren().add(iv);
        }
        for (String m : b.markers) {
            ImageView iv = new ImageView(Markers.image(m));
            iv.setFitWidth(16);
            iv.setFitHeight(16);
            iv.setSmooth(true);
            box.getChildren().add(iv);
        }
        if (text) {
            Label l = new Label(b.title);
            l.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 12px; -fx-text-fill: #0b1024; -fx-font-weight: 600;");
            l.setWrapText(true);
            l.setMaxWidth(240);
            box.getChildren().add(l);
        }
        box.setUserData(new Hit(Hit.Kind.BOUNDARY, b.id));
        box.setCursor(Cursor.HAND);
        return box;
    }

    private static final double BOUNDARY_PIC = 32;

    private Image boundaryImage(Boundary b) {
        if (b.sticker != null) return stickerImage(b.sticker);
        if (b.illustration != null) return Images.illustration(b.illustration, map.illustrations.get(b.illustration));
        return null;
    }

    /** Tag height (same metrics as {@link #boundaryTag}), used to keep room above the framed topics. */
    private double boundaryTagHeight(Boundary b) {
        double content = 0;
        if (b.title != null && !b.title.isBlank()) {
            javafx.scene.text.Text t = new javafx.scene.text.Text(b.title);
            t.setFont(javafx.scene.text.Font.font("Segoe UI", javafx.scene.text.FontWeight.SEMI_BOLD, 12));
            t.setWrappingWidth(240);
            content = Math.min(t.getLayoutBounds().getWidth(), 240) > 0 ? t.getLayoutBounds().getHeight() : 16;
        }
        if (!b.markers.isEmpty()) content = Math.max(content, 16);
        Image pic = boundaryImage(b);
        if (pic != null && pic.getWidth() > 0) {
            content = Math.max(content, pic.getHeight() * Math.min(1, BOUNDARY_PIC / Math.max(pic.getWidth(), pic.getHeight())));
        }
        return content + 4 + 3; // padding + border
    }

    /** Frame padding above the topics: the lower half of the tag must not cover them. */
    private static double boundaryTopPad(double tagHeight) {
        return Math.max(10, tagHeight / 2 + 6);
    }

    private void drawSummaries() {
        summaryLayer.getChildren().clear();
        for (Summary s : map.summaries) {
            double[] g = braces.get(s.id);
            Bounds sb = rects.get(s.topic.id);
            if (g == null || sb == null) continue;
            double x = g[0], y1 = g[1], y2 = g[2], w = g[4] * g[3], ym = (y1 + y2) / 2;
            boolean sel = s.id.equals(selectedObject);
            Color c = sel ? theme.selection : theme.line(colors.getOrDefault(s.topic.id, theme.rootLine));
            Path brace = new Path(new MoveTo(x, y1),
                    new CubicCurveTo(x + w * 0.9, y1, x + w * 0.1, ym, x + w, ym),
                    new CubicCurveTo(x + w * 0.1, ym, x + w * 0.9, y2, x, y2));
            brace.setStroke(c);
            brace.setStrokeWidth(sel ? 2.6 : 2);
            brace.setFill(null);
            brace.setStrokeLineCap(StrokeLineCap.ROUND);
            Path hit = new Path(brace.getElements());
            hit.setStroke(Color.TRANSPARENT);
            hit.setStrokeWidth(14);
            hit.setFill(null);
            hit.setUserData(new Hit(Hit.Kind.SUMMARY, s.id));
            hit.setCursor(Cursor.HAND);
            double ex = g[3] > 0 ? sb.getMinX() : sb.getMaxX();
            Line link = new Line(x + w, ym, ex, sb.getCenterY());
            link.setStroke(c);
            link.setStrokeWidth(1.6);
            link.setMouseTransparent(true);
            summaryLayer.getChildren().addAll(brace, link, hit);
        }
    }

    private void drawRelationships() {
        relationshipLayer.getChildren().clear();
        relationshipMids.clear();
        for (Relationship r : map.relationships) {
            Bounds a = endBounds(r.fromId), b = endBounds(r.toId);
            if (a == null || b == null) continue;
            Point2D ca = new Point2D(a.getCenterX(), a.getCenterY()), cb = new Point2D(b.getCenterX(), b.getCenterY());
            Point2D d = cb.subtract(ca);
            double len = d.magnitude();
            if (len < 1) continue;
            Point2D[] ctl = controls(r, ca, cb);
            Point2D c1 = ctl[0], c2 = ctl[1];
            // start/end on the topic borders, aimed at the control point (or past it when it lies inside the topic)
            Point2D s = outOfTag(r.fromId, clipToRect(a, a.contains(c1) ? (a.contains(c2) ? cb : c2) : c1), c1);
            Point2D e = outOfTag(r.toId, clipToRect(b, b.contains(c2) ? (b.contains(c1) ? ca : c1) : c2), c2);
            boolean sel = r.id.equals(selectedObject);
            Color c = relationshipColor(r);
            double w = r.widthOrDefault();
            Group look = new Group(); // the drawn relationship; its opacity is the relationship's opacity
            look.setOpacity(r.opacityOrDefault());
            look.setMouseTransparent(true);

            if (sel) { // selection halo under the line, so the line keeps its own colour
                CubicCurve halo = new CubicCurve(s.getX(), s.getY(), c1.getX(), c1.getY(), c2.getX(), c2.getY(), e.getX(), e.getY());
                halo.setFill(null);
                halo.setStroke(theme.selection.deriveColor(0, 1, 1, 0.45));
                halo.setStrokeWidth(w + 7);
                halo.setStrokeLineCap(StrokeLineCap.ROUND);
                halo.setMouseTransparent(true);
                relationshipLayer.getChildren().add(halo);
            }

            CubicCurve q = new CubicCurve(s.getX(), s.getY(), c1.getX(), c1.getY(), c2.getX(), c2.getY(), e.getX(), e.getY());
            q.setFill(null);
            q.setStroke(c);
            q.setStrokeWidth(w);
            applyPattern(q, r.patternOrDefault(), w);
            look.getChildren().add(q);

            CubicCurve hit = new CubicCurve(s.getX(), s.getY(), c1.getX(), c1.getY(), c2.getX(), c2.getY(), e.getX(), e.getY());
            hit.setFill(null);
            hit.setStroke(Color.TRANSPARENT);
            hit.setStrokeWidth(12);
            hit.setUserData(new Hit(Hit.Kind.RELATIONSHIP, r.id));
            hit.setCursor(Cursor.HAND);

            if (r.arrowAtEnd()) look.getChildren().add(arrowHead(e, c2, c1, s, c, w));
            if (r.arrowAtStart()) look.getChildren().add(arrowHead(s, c1, c2, e, c, w));
            relationshipLayer.getChildren().addAll(look, hit);

            Point2D mid = s.multiply(0.125).add(c1.multiply(0.375)).add(c2.multiply(0.375)).add(e.multiply(0.125));
            relationshipMids.put(r.id, mid);
            if (r.title != null && !r.title.isBlank()) {
                Label label = pill(r.title, c);
                label.setUserData(new Hit(Hit.Kind.RELATIONSHIP, r.id));
                label.setOpacity(Math.max(0.55, r.opacityOrDefault())); // the description stays readable
                if (sel) label.setEffect(new javafx.scene.effect.DropShadow(10, theme.selection));
                relationshipLayer.getChildren().add(label);
                label.applyCss();
                double lw = Math.min(label.prefWidth(-1), label.getMaxWidth()), lh = label.prefHeight(lw);
                label.resize(lw, lh);
                label.relocate(mid.getX() - lw / 2, mid.getY() - lh / 2);
            }
            if (sel) { // control vectors: a line from each end of the arrow to its draggable handle
                relationshipLayer.getChildren().addAll(
                        vectorLine(s, c1), vectorLine(e, c2),
                        vectorHandle(c1, r.id + "|1", tr("Start vector – drag to shape the curve")),
                        vectorHandle(c2, r.id + "|2", tr("End vector – drag to shape the curve")));
            }
        }
    }

    /** The relationship's line colour (its own, or the theme's). */
    private Color relationshipColor(Relationship r) {
        if (r.color != null) {
            try {
                return Color.web(r.color);
            } catch (IllegalArgumentException ignored) {
                // fall back to the theme
            }
        }
        return theme.relationship;
    }

    /** Dash pattern scaled with the stroke width. */
    private static void applyPattern(javafx.scene.shape.Shape q, String pattern, double w) {
        double k = Math.max(1, w / Relationship.DEFAULT_WIDTH);
        q.getStrokeDashArray().clear();
        q.setStrokeLineCap(StrokeLineCap.BUTT);
        switch (pattern) {
            case Relationship.SOLID -> q.setStrokeLineCap(StrokeLineCap.ROUND);
            case Relationship.DOTTED -> {
                q.setStrokeLineCap(StrokeLineCap.ROUND);
                q.getStrokeDashArray().addAll(0.1, 3.2 * k + w);
            }
            case Relationship.DASH_DOT -> {
                q.setStrokeLineCap(StrokeLineCap.ROUND);
                q.getStrokeDashArray().addAll(9.0 * k, 3.5 * k + w, 0.1, 3.5 * k + w);
            }
            default -> q.getStrokeDashArray().addAll(7.0 * k, 5.0 * k);
        }
    }

    /** Arrow head at {@code tip}, pointing away from the nearest usable curve point. */
    private static Polygon arrowHead(Point2D tip, Point2D near, Point2D far, Point2D other, Color c, double w) {
        Point2D dir = tip.subtract(near).normalize();
        if (Double.isNaN(dir.getX()) || tip.distance(near) < 1) dir = tip.subtract(far).normalize();
        if (Double.isNaN(dir.getX())) dir = tip.subtract(other).normalize();
        double len = 10 + 1.2 * w, half = 4.5 + 0.55 * w;
        Point2D perp = new Point2D(-dir.getY(), dir.getX());
        Point2D base = tip.subtract(dir.multiply(len));
        Polygon arrow = new Polygon(tip.getX(), tip.getY(),
                base.getX() + perp.getX() * half, base.getY() + perp.getY() * half,
                base.getX() - perp.getX() * half, base.getY() - perp.getY() * half);
        arrow.setFill(c);
        arrow.setMouseTransparent(true);
        return arrow;
    }

    /** Control points in world coordinates (explicit vectors, legacy bend, or the automatic curve). */
    private static Point2D[] controls(Relationship r, Point2D ca, Point2D cb) {
        if (r.hasControls()) {
            return new Point2D[]{ca.add(r.c1x, r.c1y), cb.add(r.c2x, r.c2y)};
        }
        Point2D d = cb.subtract(ca);
        double len = Math.max(1, d.magnitude());
        Point2D n = new Point2D(-d.getY() / len, d.getX() / len);
        double off = r.offset != null ? r.offset : -Math.min(140, len * 0.3);
        Point2D q = ca.midpoint(cb).add(n.multiply(off)); // quadratic control → equivalent cubic controls
        return new Point2D[]{ca.add(q.subtract(ca).multiply(2.0 / 3)), cb.add(q.subtract(cb).multiply(2.0 / 3))};
    }

    private Line vectorLine(Point2D from, Point2D to) {
        Line l = new Line(from.getX(), from.getY(), to.getX(), to.getY());
        l.setStroke(SpaceTheme.alpha(theme.selection, 0.8));
        l.setStrokeWidth(1.2);
        l.getStrokeDashArray().addAll(3.0, 3.0);
        l.setMouseTransparent(true);
        return l;
    }

    private Node vectorHandle(Point2D p, String id, String tip) {
        Circle handle = new Circle(p.getX(), p.getY(), 6, theme.background);
        handle.setStroke(theme.selection);
        handle.setStrokeWidth(2.4);
        handle.setCursor(Cursor.MOVE);
        handle.setUserData(new Hit(Hit.Kind.REL_HANDLE, id));
        javafx.scene.control.Tooltip.install(handle, new javafx.scene.control.Tooltip(tip));
        return handle;
    }

    /** A relationship end that lands on a boundary's title tag is moved to the tag's edge. */
    private Point2D outOfTag(String endId, Point2D p, Point2D toward) {
        Bounds tag = boundaryTags.get(endId);
        if (tag == null || !tag.contains(p)) return p;
        Point2D dir = toward.subtract(p);
        if (dir.magnitude() < 1e-6) return p;
        dir = dir.normalize();
        double t = 0; // walk from p toward the control point until we leave the tag (+3 px gap)
        while (t < 400 && tag.contains(p.add(dir.multiply(t)))) t += 1;
        return p.add(dir.multiply(t + 3));
    }

    private static Point2D clipToRect(Bounds r, Point2D toward) {
        Point2D c = new Point2D(r.getCenterX(), r.getCenterY());
        double dx = toward.getX() - c.getX(), dy = toward.getY() - c.getY();
        if (Math.abs(dx) < 1e-9 && Math.abs(dy) < 1e-9) return c;
        double hw = r.getWidth() / 2 + 3, hh = r.getHeight() / 2 + 3;
        double t = Math.min(Math.abs(dx) < 1e-9 ? Double.MAX_VALUE : hw / Math.abs(dx),
                Math.abs(dy) < 1e-9 ? Double.MAX_VALUE : hh / Math.abs(dy));
        if (t >= 1) return c;
        return new Point2D(c.getX() + dx * t, c.getY() + dy * t);
    }

    private static Label pill(String text, Color c) {
        Label l = new Label(text);
        String fg = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) > 0.55
                ? "#0b1024" : "#ffffff"; // readable text on light and dark relationship colours
        l.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 12px; -fx-text-fill: " + fg + "; -fx-font-weight: 600;"
                + "-fx-background-color: " + SpaceTheme.css(c) + "; -fx-background-radius: 10; -fx-padding: 1 9 2 9;");
        l.setWrapText(true);
        l.setMaxWidth(240);
        l.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        l.setCursor(Cursor.HAND);
        return l;
    }

    private void drawBackground() {
        paintBackground(background.getGraphicsContext2D(), getWidth(), getHeight(), pan.getX(), pan.getY());
    }

    private static final com.google.gson.Gson BG_JSON = new com.google.gson.Gson();
    private String backgroundKey;

    /** Background being edited (shown live, not yet in the model); null = none. */
    private com.timeron.brainstorm.model.MapBackground previewBackground;
    private boolean previewing;

    private void paintBackground(GraphicsContext g, double w, double h, double panX, double panY) {
        com.timeron.brainstorm.model.MapBackground b = previewing ? previewBackground : map == null ? null : map.background;
        if (b == null) theme.paintBackground(starfield, g, w, h, panX, panY);
        else BackgroundPainter.paint(b, starfield, g, w, h, panX, panY);
    }

    /** "Background…": opens the map background dialog. */
    public void editBackground() {
        cancelEditor(true);
        if (getScene() != null) BackgroundDialog.show(this, getScene().getWindow());
    }

    /** The map's custom background (a copy), or null when the theme's background is used. */
    public com.timeron.brainstorm.model.MapBackground getMapBackground() {
        return map == null || map.background == null ? null : map.background.copy();
    }

    /** Shows a background on the map without changing the model (live preview while editing). */
    public void previewMapBackground(com.timeron.brainstorm.model.MapBackground b) {
        previewing = true;
        previewBackground = b == null ? null : b.copy();
        drawBackground();
    }

    /** Ends the preview and stores the background in the map (one undo step); null = theme background. */
    public void setMapBackground(com.timeron.brainstorm.model.MapBackground b) {
        previewing = false;
        previewBackground = null;
        if (map == null) return;
        String before = map.background == null ? null : BG_JSON.toJson(map.background);
        String after = b == null ? null : BG_JSON.toJson(b);
        if (java.util.Objects.equals(before, after)) {
            drawBackground();
            return;
        }
        checkpoint();
        map.background = b == null ? null : b.copy();
        changed();
        drawBackground();
        status(b == null ? tr("Background: theme default.") : tr("Background changed."));
    }

    /** Ends a preview without changes. */
    public void cancelBackgroundPreview() {
        previewing = false;
        previewBackground = null;
        drawBackground();
    }

    private void onResize() {
        drawBackground();
        if (!centeredOnce && getWidth() > 0 && getHeight() > 0 && map != null) {
            centeredOnce = true;
            centerOnRoot();
        }
    }

    // =====================================================================================  selection

    private void selectOnly(String id) {
        selection.clear();
        selectedObject = null;
        if (id != null) selection.add(id);
    }

    private void selectObject(String id) {
        selection.clear();
        selectedObject = id;
    }

    private void clearSelection() {
        selection.clear();
        selectedObject = null;
        applySelection();
    }

    // =====================================================================================  coordinates

    private Point2D toWorld(double x, double y) {
        return new Point2D((x - pan.getX()) / scale.getX(), (y - pan.getY()) / scale.getY());
    }

    private void centerOn(String id) {
        Bounds b = rects.get(id);
        if (b == null || getWidth() <= 0) return;
        pan.setX(getWidth() / 2 - b.getCenterX() * scale.getX());
        pan.setY(getHeight() / 2 - b.getCenterY() * scale.getY());
    }

    private void ensureVisible(String id) {
        Bounds b = rects.get(id);
        if (b == null) return;
        double z = scale.getX(), m = 40;
        double x1 = pan.getX() + b.getMinX() * z, x2 = pan.getX() + b.getMaxX() * z;
        double y1 = pan.getY() + b.getMinY() * z, y2 = pan.getY() + b.getMaxY() * z;
        if (x1 < m) pan.setX(pan.getX() + (m - x1));
        else if (x2 > getWidth() - m) pan.setX(pan.getX() - (x2 - getWidth() + m));
        if (y1 < m) pan.setY(pan.getY() + (m - y1));
        else if (y2 > getHeight() - m) pan.setY(pan.getY() - (y2 - getHeight() + m));
    }

    private void zoomAt(double factor, double px, double py) {
        double old = scale.getX();
        double z = clamp(old * factor);
        double k = z / old;
        pan.setX(px - (px - pan.getX()) * k);
        pan.setY(py - (py - pan.getY()) * k);
        scale.setX(z);
        scale.setY(z);
        zoom.set(z);
    }

    private static double clamp(double z) {
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, z));
    }

    // =====================================================================================  mouse

    private static Hit findHit(PickResult pick) {
        Node n = pick == null ? null : pick.getIntersectedNode();
        while (n != null) {
            if (n.getUserData() instanceof Hit h) return h;
            n = n.getParent();
        }
        return null;
    }

    private void onPressed(MouseEvent e) {
        Hit h = findHit(e.getPickResult());
        if (h != null && h.kind() == Hit.Kind.EDITOR) return;
        if (menu != null) menu.hide();
        requestFocus(); // also commits a running inline edit
        pressX = e.getX();
        pressY = e.getY();
        dragging = false;
        dragId = null;
        panning = false;

        if (relationSourceId != null) {
            String dst = h == null ? null : isTopicHit(h) ? topicIdOf(h) : h.kind() == Hit.Kind.BOUNDARY ? h.id() : null;
            if (e.getButton() == MouseButton.PRIMARY && dst != null && endBounds(dst) != null) {
                String src = relationSourceId;
                cancelRelationshipMode();
                if (endBounds(src) != null && !src.equals(dst)) createRelationship(src, dst);
            } else {
                cancelRelationshipMode();
                status(tr("Relationship cancelled."));
            }
            e.consume();
            return;
        }

        if (e.getButton() == MouseButton.MIDDLE) {
            startPan();
            return;
        }
        if (e.getButton() == MouseButton.SECONDARY) {
            if (h != null && isTopicHit(h)) {
                String id = topicIdOf(h);
                if (!selection.contains(id)) selectOnly(id);
            } else if (h != null && h.kind() != Hit.Kind.REL_HANDLE) {
                selectObject(h.id());
            } else if (h == null) {
                selection.clear();
                selectedObject = null;
            }
            applySelection();
            showContextMenu(h, e.getScreenX(), e.getScreenY(), toWorld(e.getX(), e.getY()));
            return;
        }
        if (e.getButton() != MouseButton.PRIMARY) return;

        if (h == null) {
            if (!e.isShortcutDown() && !e.isShiftDown()) clearSelection();
            startPan();
            return;
        }
        switch (h.kind()) {
            case TOPIC, LINK, NOTES, MARKER, LABELS -> {
                String id = topicIdOf(h);
                if (e.isShortcutDown() || e.isShiftDown()) {
                    if (!selection.remove(id)) selection.add(id);
                    selectedObject = null;
                } else if (!selection.contains(id) || selectedObject != null) {
                    selectOnly(id);
                }
                applySelection();
                Topic t = index.get(id);
                if (t != null && t != map.root && !map.isSummaryTopic(t) && !MapImports.isImported(t.id)) dragId = id;
                if (h.kind() == Hit.Kind.MARKER) {
                    showMarkerMenu(h, e.getScreenX(), e.getScreenY());
                    dragId = null;
                }
            }
            case REL_HANDLE -> {
                int bar = h.id().lastIndexOf('|');
                String relId = h.id().substring(0, bar);
                handleIndex = Integer.parseInt(h.id().substring(bar + 1));
                handleSnapshot = history.snapshot(map);
                handleDrag = MapImports.isImported(relId) ? null : findRelationship(relId).orElse(null);
            }
            case RELATIONSHIP, SUMMARY, BOUNDARY -> {
                // double-click handled on press: the first click redraws (replaces) these shapes,
                // so JavaFX would not deliver a MOUSE_CLICKED with clickCount 2 for them
                if (e.getClickCount() == 2) {
                    selectObject(h.id());
                    applySelection();
                    editObjectTitle(h.id());
                    e.consume();
                    return;
                }
                if (!h.id().equals(selectedObject)) {
                    selectObject(h.id());
                    applySelection();
                }
                if (h.kind() == Hit.Kind.BOUNDARY) startPan();
            }
            default -> { }
        }
    }

    /** Turns the automatic curve into explicit vectors (on the first real drag of a handle). */
    private void freezeControls(Relationship rel) {
        if (rel.hasControls()) return;
        Bounds a = endBounds(rel.fromId), b = endBounds(rel.toId);
        if (a == null || b == null) return;
        Point2D ca = new Point2D(a.getCenterX(), a.getCenterY()), cb = new Point2D(b.getCenterX(), b.getCenterY());
        Point2D[] ctl = controls(rel, ca, cb);
        rel.c1x = ctl[0].getX() - ca.getX();
        rel.c1y = ctl[0].getY() - ca.getY();
        rel.c2x = ctl[1].getX() - cb.getX();
        rel.c2y = ctl[1].getY() - cb.getY();
        rel.offset = null;
    }

    private static boolean isTopicHit(Hit h) {
        return switch (h.kind()) {
            case TOPIC, LINK, NOTES, MARKER, LABELS -> true;
            default -> false;
        };
    }

    private static String topicIdOf(Hit h) {
        if (h.kind() == Hit.Kind.MARKER) return h.id().substring(0, h.id().indexOf('|'));
        return h.id();
    }

    private void startPan() {
        panning = true;
        panStartX = pan.getX();
        panStartY = pan.getY();
        setCursor(Cursor.CLOSED_HAND);
    }

    private void onDragged(MouseEvent e) {
        double dx = e.getX() - pressX, dy = e.getY() - pressY;
        if (panning) {
            pan.setX(panStartX + dx);
            pan.setY(panStartY + dy);
            return;
        }
        if (handleDrag != null) {
            Bounds a = endBounds(handleDrag.fromId), b = endBounds(handleDrag.toId);
            if (a == null || b == null) return;
            if (Math.hypot(dx, dy) < 2 && !handleDrag.hasControls()) return;
            freezeControls(handleDrag);
            Point2D w = toWorld(e.getX(), e.getY());
            if (handleIndex == 1) {
                handleDrag.c1x = w.getX() - a.getCenterX();
                handleDrag.c1y = w.getY() - a.getCenterY();
            } else {
                handleDrag.c2x = w.getX() - b.getCenterX();
                handleDrag.c2y = w.getY() - b.getCenterY();
            }
            drawRelationships();
            return;
        }
        if (dragId != null) {
            if (!dragging && Math.hypot(dx, dy) < 5) return;
            TopicView v = views.get(dragId);
            if (v == null) return;
            if (!dragging) {
                dragging = true;
                v.setOpacity(0.75);
                v.toFront();
            }
            v.setTranslateX(dx / scale.getX());
            Region dragTag = labelTags.get(dragId);
            if (dragTag != null) {
                dragTag.setTranslateX(dx / scale.getX());
                dragTag.setTranslateY(dy / scale.getY());
            }
            v.setTranslateY(dy / scale.getY());
            TopicView target = dropTargetAt(toWorld(e.getX(), e.getY()), dragId);
            if (target != dropTarget) {
                if (dropTarget != null) dropTarget.setDropTarget(false);
                dropTarget = target;
                if (dropTarget != null) dropTarget.setDropTarget(true);
            }
        }
    }

    private TopicView dropTargetAt(Point2D w, String draggedId) {
        Topic dragged = index.get(draggedId);
        for (TopicView v : views.values()) {
            Topic t = v.topic();
            if (t.id.equals(draggedId) || v.kind() == TopicView.Kind.SUMMARY) continue;
            if (dragged != null && dragged.isAncestorOf(t)) continue;
            Bounds b = rects.get(t.id);
            if (b != null && b.contains(w)) return v;
        }
        return null;
    }

    private void onReleased(MouseEvent e) {
        if (panning) {
            panning = false;
            setCursor(relationSourceId != null ? Cursor.CROSSHAIR : null);
        }
        if (handleDrag != null) {
            if (Math.hypot(e.getX() - pressX, e.getY() - pressY) > 1) {
                history.push(handleSnapshot);
                dirty = true;
                changeListener.run();
            }
            handleDrag = null;
            return;
        }
        if (dragging && dragId != null) {
            Topic t = map.find(dragId);
            Point2D w = toWorld(e.getX(), e.getY());
            TopicView target = dropTarget;
            dragging = false;
            dragId = null;
            if (t == null) {
                refresh();
                return;
            }
            if (target != null) {
                moveTopic(t, target.topic());
            } else if (t.parent == null) { // floating topic: just move it
                checkpoint();
                double dx = (e.getX() - pressX) / scale.getX(), dy = (e.getY() - pressY) / scale.getY();
                t.x = (t.x == null ? 0 : t.x) + dx;
                t.y = (t.y == null ? 0 : t.y) + dy;
                changed();
            } else if (Math.hypot(e.getX() - pressX, e.getY() - pressY) / scale.getX() < 60) {
                refresh(); // small accidental drag: snap back
            } else { // dropped far away on empty space: detach into a floating topic
                checkpoint();
                map.detach(t);
                t.x = w.getX();
                t.y = w.getY();
                map.floating.add(t);
                changed();
                status(tr("Topic detached as a floating topic. Drag it onto another topic to attach it again."));
            }
        }
        dragId = null;
    }

    private void moveTopic(Topic t, Topic newParent) {
        // dropped on its own parent: nothing changes (no undo step, the map stays unmodified)
        if (newParent == t || newParent == t.parent || t.isAncestorOf(newParent) || map.isSummaryTopic(newParent)) {
            refresh();
            return;
        }
        if (isLocked(newParent)) {
            refresh();
            lockedMessage();
            return;
        }
        checkpoint();
        map.detach(t);
        t.x = null;
        t.y = null;
        newParent.addChild(t);
        changed();
    }

    private void onClicked(MouseEvent e) {
        if (!e.isStillSincePress() || e.getButton() != MouseButton.PRIMARY) return;
        Hit h = findHit(e.getPickResult());
        if (h != null && h.kind() == Hit.Kind.EDITOR) return;
        if (e.getClickCount() == 1 && h != null) {
            if (h.kind() == Hit.Kind.LINK) openLink(map.find(h.id()));
            else if (h.kind() == Hit.Kind.NOTES) openNotes(h.id());
            return;
        }
        if (e.getClickCount() != 2) return;
        if (h == null) {
            Point2D w = toWorld(e.getX(), e.getY());
            addFloatingTopicAt(w.getX(), w.getY());
            return;
        }
        switch (h.kind()) {
            case TOPIC -> {
                Topic t = map.find(h.id());
                if (t != null) editTopic(t, null, true, true);
            }
            case LABELS -> editLabels(h.id());
            default -> { }
        }
    }

    private void onMoved(MouseEvent e) {
        if (rubberBand != null) {
            Point2D w = toWorld(e.getX(), e.getY());
            rubberBand.setEndX(w.getX());
            rubberBand.setEndY(w.getY());
        }
    }

    private void onScroll(ScrollEvent e) {
        if (e.isShortcutDown() || e.isControlDown()) {
            zoomAt(Math.pow(1.0018, e.getDeltaY()), e.getX(), e.getY());
        } else {
            pan.setX(pan.getX() + e.getDeltaX());
            pan.setY(pan.getY() + e.getDeltaY());
        }
        e.consume();
    }

    private void onFilesDropped(DragEvent e) {
        List<File> files = e.getDragboard().hasFiles() ? e.getDragboard().getFiles() : List.of();
        if (!files.isEmpty()) {
            Hit h = findHit(e.getPickResult());
            if (h != null && isTopicHit(h)) {
                selectOnly(topicIdOf(h));
                applySelection();
            }
            List<String> errors = importIllustrations(files, true);
            if (!errors.isEmpty()) status(trf("Not imported: %s", String.join("; ", errors)));
        }
        e.setDropCompleted(!files.isEmpty());
        e.consume();
    }

    // =====================================================================================  keyboard

    private void onKeyPressed(KeyEvent e) {
        if (editor != null || map == null) return;
        if (e.isShortcutDown() && !e.isAltDown() && !e.isShiftDown()) { // here, not as menu accelerators: text fields keep their own
            switch (e.getCode()) {
                case C, INSERT -> copySelection();
                case X -> cutSelection();
                case V -> paste();
                default -> {
                    return;
                }
            }
            e.consume();
            return;
        }
        if (e.isShiftDown() && !e.isShortcutDown() && e.getCode() == KeyCode.INSERT) { // Shift+Insert: paste
            paste();
            e.consume();
            return;
        }
        if (e.isShortcutDown() || e.isAltDown()) return; // leave to menu accelerators
        switch (e.getCode()) {
            case TAB, INSERT -> addSubTopic();
            case ENTER -> addTopic(e.isShiftDown());
            case DELETE, BACK_SPACE -> deleteSelection();
            case F2 -> editSelected();
            case ESCAPE -> {
                if (relationSourceId != null) {
                    cancelRelationshipMode();
                    status(tr("Relationship cancelled."));
                } else {
                    clearSelection();
                }
            }
            case UP, DOWN, LEFT, RIGHT -> navigate(e.getCode());
            default -> {
                return;
            }
        }
        e.consume();
    }

    /** Typing on a selected topic starts editing its title, like in XMind. */
    private void onKeyTyped(KeyEvent e) {
        if (editor != null || map == null || e.isShortcutDown() || e.isAltDown()) return;
        String ch = e.getCharacter();
        if (ch == null || ch.isEmpty() || Character.isISOControl(ch.charAt(0))) return;
        Topic t = getPrimaryTopic();
        if (t == null || selectedObject != null) return;
        editTopic(t, ch, false, true);
        e.consume();
    }

    private void navigate(KeyCode code) {
        Topic t = getPrimaryTopic();
        if (t == null) {
            selectOnly(map.root.id);
            applySelection();
            return;
        }
        Topic target = null;
        int side = sides.getOrDefault(t.id, 1);
        switch (code) {
            case UP, DOWN -> {
                List<Topic> siblings;
                if (t.parent == map.root) {
                    siblings = new ArrayList<>();
                    for (Topic m : map.root.children) if (sides.getOrDefault(m.id, 1) == side) siblings.add(m);
                    if (side < 0) Collections.reverse(siblings);
                } else if (t.parent != null) {
                    siblings = t.parent.children;
                } else if (map.floating.contains(t)) {
                    siblings = map.floating;
                } else {
                    siblings = List.of();
                }
                int i = siblings.indexOf(t);
                int j = i + (code == KeyCode.UP ? -1 : 1);
                if (i >= 0 && j >= 0 && j < siblings.size()) target = siblings.get(j);
            }
            case RIGHT, LEFT -> {
                int want = code == KeyCode.RIGHT ? 1 : -1;
                if (t == map.root) {
                    for (Topic m : map.root.children) {
                        if (sides.getOrDefault(m.id, 1) == want) {
                            target = m;
                            break;
                        }
                    }
                } else if (side == want) {
                    if (!t.children.isEmpty()) target = t.children.get((t.children.size() - 1) / 2);
                } else {
                    target = t.parent;
                }
            }
            default -> { }
        }
        if (target != null) {
            selectOnly(target.id);
            applySelection();
            ensureVisible(target.id);
        }
    }

    // =====================================================================================  inline editing

    private void editTopic(Topic t, String initial, boolean selectAll, boolean undoable) {
        if (isLocked(t)) {
            lockedMessage();
            return;
        }
        Bounds b = rects.get(t.id);
        TopicView v = views.get(t.id);
        if (b == null || v == null) return;
        ensureVisible(t.id);
        String id = t.id;
        startEditor(b.getMinX() - 4, b.getCenterY(), Math.max(b.getWidth() + 8, 170), initial != null ? initial : t.title,
                v.fontCss(), selectAll, value -> {
                    Topic tt = map.find(id);
                    if (tt == null || value.equals(tt.title)) return;
                    if (undoable) checkpoint();
                    tt.title = value;
                    changed();
                });
    }

    /** Edits a topic's labels in place (comma separated); always applies to that very topic. */
    public void editLabels(String topicId) {
        Topic t = map.find(topicId);
        Bounds b = rects.get(topicId);
        if (t == null || b == null) return;
        if (isLocked(t)) {
            lockedMessage();
            return;
        }
        ensureVisible(topicId);
        double w = Math.max(b.getWidth(), 220);
        String initial = t.labels.isEmpty() ? "" : String.join(", ", t.labels) + ", "; // caret ready for a new label
        startEditor(b.getCenterX() - w / 2, b.getMaxY() + 2, w, initial,
                "-fx-font-size: 12px;", false, value -> {
                    Topic tt = map.find(topicId);
                    if (tt == null) return;
                    List<String> labels = new ArrayList<>();
                    for (String s : value.split(",")) {
                        String v = s.strip();
                        if (!v.isEmpty() && !labels.contains(v)) labels.add(v);
                    }
                    if (labels.equals(tt.labels)) return;
                    checkpoint();
                    tt.labels = labels;
                    changed();
                });
        if (editor instanceof TextField tf) {
            tf.setPromptText(tr("labels, comma separated"));
            LabelSuggest.attach(tf, this::allLabels).showNow();
        }
        status(trf("Labels of “%s” – comma separated, Enter to confirm, Esc to cancel.", t.title.isBlank() ? tr("(untitled)") : t.title));
    }

    /** Labels used anywhere in the map, most used first (for suggestions while typing). */
    public List<String> allLabels() {
        Map<String, Integer> count = new java.util.LinkedHashMap<>();
        if (map != null) {
            for (Topic t : allTopicsInOrder()) for (String l : t.labels) count.merge(l, 1, Integer::sum);
        }
        List<String> out = new ArrayList<>(count.keySet());
        out.sort((a, b) -> {
            int c = Integer.compare(count.get(b), count.get(a));
            return c != 0 ? c : a.compareToIgnoreCase(b);
        });
        return out;
    }

    /** "Label" command: edits the labels of the selected topic. */
    public void editSelectedLabels() {
        Topic t = getPrimaryTopic();
        if (t == null) {
            status(tr("Select a topic to add labels."));
            return;
        }
        editLabels(t.id);
    }

    /** Opens the notes of a topic in their own window (text + pictures). */
    public void openNotes(String topicId) {
        Topic t = map.find(topicId);
        if (t == null || getScene() == null) return;
        NotesWindow open = notesWindows.get(topicId);
        if (open != null && open.isShowing()) {
            open.toFront();
            return;
        }
        NotesWindow w = new NotesWindow(getScene().getWindow(), t, id -> map.illustrations.get(id), r -> {
            Topic tt = map.find(topicId);
            if (tt == null) {
                status(tr("The topic of these notes no longer exists – notes not saved."));
                return;
            }
            checkpoint();
            map.illustrations.putAll(r.added());
            tt.notes = r.text();
            tt.noteImages = new ArrayList<>(r.imageIds());
            changed();
            status(tr("Notes saved."));
        });
        notesWindows.put(topicId, w);
        w.setOnHidden(() -> notesWindows.remove(topicId, w));
        if (isLocked(t)) w.setReadOnly(lockedText());
        w.show();
    }

    /** "Notes" command: opens the notes window of the selected topic. */
    public void openSelectedNotes() {
        Topic t = getPrimaryTopic();
        if (t == null) {
            status(tr("Select a topic to write notes."));
            return;
        }
        openNotes(t.id);
    }

    private void editObjectTitle(String objectId) {
        if (MapImports.isImported(objectId)) {
            lockedMessage();
            return;
        }
        for (Relationship r : map.relationships) {
            if (r.id.equals(objectId)) {
                Point2D m = relationshipMids.get(r.id);
                if (m == null) return;
                startEditor(m.getX() - 120, m.getY(), 240, r.title, "-fx-font-size: 12px;", true, value -> {
                    if (value.equals(r.title)) return;
                    checkpoint();
                    findRelationship(objectId).ifPresent(rr -> rr.title = value);
                    changed();
                });
                return;
            }
        }
        for (Boundary b : map.boundaries) {
            if (b.id.equals(objectId)) {
                Bounds r = boundaryRects.get(b.id);
                if (r == null) return;
                Bounds tag = boundaryTags.get(b.id);
                double ex = tag != null ? tag.getMinX() : r.getMinX() + 14;
                startEditor(ex, r.getMinY(), 220, b.title, "-fx-font-size: 12px;", true, value -> {
                    if (value.equals(b.title)) return;
                    checkpoint();
                    map.boundaries.stream().filter(x -> x.id.equals(objectId)).forEach(x -> x.title = value);
                    changed();
                });
                return;
            }
        }
        for (Summary s : map.summaries) {
            if (s.id.equals(objectId)) {
                selectOnly(s.topic.id);
                applySelection();
                editTopic(s.topic, null, true, true);
                return;
            }
        }
    }

    private List<MenuItem> relationshipStyleMenus(String id) {
        Relationship rel = findRelationship(id).orElse(null);
        if (rel == null) return List.of();
        javafx.scene.control.Menu color = new javafx.scene.control.Menu(tr("Color"));
        color.getItems().add(check(tr("Theme default"), rel.color == null, () -> styleRelationship(id, r -> r.color = null)));
        for (String[] c : RELATIONSHIP_COLORS) {
            MenuItem mi = check(tr(c[0]), c[1].equalsIgnoreCase(rel.color), () -> styleRelationship(id, r -> r.color = c[1]));
            Rectangle sw = new Rectangle(14, 10, Color.web(c[1]));
            sw.setArcWidth(4);
            sw.setArcHeight(4);
            mi.setGraphic(sw);
            color.getItems().add(mi);
        }
        color.getItems().addAll(new SeparatorMenuItem(), item(tr("Custom… (side panel)"), () -> panelRequest.accept("relationship")));

        javafx.scene.control.Menu opacity = new javafx.scene.control.Menu(tr("Opacity"));
        for (int pct : new int[]{100, 80, 60, 40, 20}) {
            opacity.getItems().add(check(pct + " %", Math.round(rel.opacityOrDefault() * 100) == pct,
                    () -> styleRelationship(id, r -> r.opacity = pct == 100 ? null : pct / 100.0)));
        }

        javafx.scene.control.Menu line = new javafx.scene.control.Menu(tr("Line style"));
        for (String p : Relationship.PATTERNS) {
            line.getItems().add(check(patternName(p), p.equals(rel.patternOrDefault()),
                    () -> styleRelationship(id, r -> r.pattern = Relationship.DASHED.equals(p) ? null : p)));
        }
        line.getItems().add(new SeparatorMenuItem());
        for (int i = 0; i < RELATIONSHIP_WIDTHS.length; i++) {
            double w = RELATIONSHIP_WIDTHS[i];
            line.getItems().add(check(tr(RELATIONSHIP_WIDTH_NAMES[i]), Math.abs(rel.widthOrDefault() - w) < 0.01,
                    () -> styleRelationship(id, r -> r.width = w == Relationship.DEFAULT_WIDTH ? null : w)));
        }

        javafx.scene.control.Menu arrows = new javafx.scene.control.Menu(tr("Arrows"));
        for (String a : Relationship.ARROWS) {
            arrows.getItems().add(check(arrowName(a), a.equals(rel.arrowsOrDefault()),
                    () -> styleRelationship(id, r -> r.arrows = Relationship.ARROW_END.equals(a) ? null : a)));
        }
        MenuItem reset = item(tr("Reset style"), () -> styleRelationship(id, MapCanvas::resetStyle));
        return List.of(color, opacity, line, arrows, reset);
    }

    public static final double[] RELATIONSHIP_WIDTHS = {1.2, 1.8, 2.8, 4.5};
    public static final String[] RELATIONSHIP_WIDTH_NAMES = {"Thin", "Normal", "Medium", "Thick"};

    public static void resetStyle(Relationship r) {
        r.color = null;
        r.opacity = null;
        r.pattern = null;
        r.width = null;
        r.arrows = null;
    }

    private MenuItem check(String text, boolean on, Runnable action) {
        javafx.scene.control.CheckMenuItem m = new javafx.scene.control.CheckMenuItem(text);
        m.setSelected(on);
        m.setOnAction(e -> action.run());
        return m;
    }

    public static String patternName(String p) {
        return switch (p) {
            case Relationship.SOLID -> tr("Solid");
            case Relationship.DOTTED -> tr("Dotted");
            case Relationship.DASH_DOT -> tr("Dash-dot");
            default -> tr("Dashed");
        };
    }

    public static String arrowName(String a) {
        return switch (a) {
            case Relationship.ARROW_START -> tr("← Start only");
            case Relationship.ARROW_BOTH -> tr("↔ Both ends");
            case Relationship.ARROW_NONE -> tr("— None");
            default -> tr("→ End only");
        };
    }

    private java.util.Optional<Relationship> findRelationship(String id) {
        return map.relationships.stream().filter(r -> r.id.equals(id)).findFirst();
    }

    private void startEditor(double x, double cy, double width, String text, String fontCss, boolean selectAll, Consumer<String> commit) {
        cancelEditor(true);
        TextField tf = new TextField(text == null ? "" : text);
        tf.setUserData(new Hit(Hit.Kind.EDITOR, null));
        tf.getStyleClass().add("map-editor");
        tf.setStyle(fontCss);
        tf.setAlignment(Pos.CENTER);
        tf.setPrefWidth(width);
        editor = tf;
        overlayLayer.getChildren().add(tf);
        tf.applyCss();
        double h = tf.prefHeight(-1);
        tf.resizeRelocate(x, cy - h / 2, width, h);
        tf.setOnKeyPressed(k -> {
            if (k.getCode() == KeyCode.ENTER || k.getCode() == KeyCode.TAB) {
                finishEditor(tf, commit, true);
                k.consume();
            } else if (k.getCode() == KeyCode.ESCAPE) {
                finishEditor(tf, commit, false);
                k.consume();
            }
        });
        tf.focusedProperty().addListener((o, was, now) -> {
            if (!now) finishEditor(tf, commit, true);
        });
        tf.requestFocus();
        if (selectAll) tf.selectAll();
        else tf.end();
        tf.setOnContextMenuRequested(javafx.event.Event::consume);
        editorCommit = commit;
    }

    private Consumer<String> editorCommit;

    private void finishEditor(TextField tf, Consumer<String> commit, boolean apply) {
        if (editor != tf) return;
        editor = null;
        editorCommit = null;
        overlayLayer.getChildren().remove(tf);
        if (apply) commit.accept(tf.getText().strip());
        requestFocus();
    }

    /** Ends a running inline edit (committing it when {@code apply}). */
    public void cancelEditor(boolean apply) {
        if (editor != null) finishEditor(editor, editorCommit, apply);
    }

    // =====================================================================================  context menus

    private void showContextMenu(Hit h, double sx, double sy, Point2D world) {
        menu = new ContextMenu();
        List<MenuItem> items = new ArrayList<>();
        if (h == null) {
            items.add(item(tr("New topic here"), () -> addStandaloneTopicAt(world.getX(), world.getY())));
            items.add(item(tr("New floating topic"), () -> addFloatingTopicAt(world.getX(), world.getY())));
            MenuItem pasteHere = item(tr("Paste here"), () -> pasteAt(world));
            pasteHere.setDisable(!TopicClipboard.hasContent());
            items.add(pasteHere);
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Fit map"), this::fitToView));
            items.add(item(tr("Center central topic"), this::centerOnRoot));
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Background…"), this::editBackground));
            items.add(item(tr("Topic colors…"), this::editLevelColors));
        } else if (isTopicHit(h) && map.find(topicIdOf(h)) != null
                && (MapImports.isImported(topicIdOf(h)) || MapImports.isImportRoot(map.find(topicIdOf(h))))) {
            importMenu(map.find(topicIdOf(h)), items);
        } else if (h.kind() != Hit.Kind.TOPIC && h.kind() != Hit.Kind.MARKER && MapImports.isImported(h.id())) {
            Topic ir = importRootOf(h.id());
            MenuItem info = new MenuItem(ir == null ? tr("Imported – read-only") : trf("Imported from %s – read-only", MapImports.fileName(ir)));
            info.setDisable(true);
            items.add(info);
            if (ir != null) items.add(openSourceItem(ir));
        } else if (isTopicHit(h)) {
            Topic t = map.find(topicIdOf(h));
            if (t == null) return;
            boolean root = t == map.root, summary = map.isSummaryTopic(t);
            if (!summary) {
                items.add(item(root ? tr("Add main topic") : tr("Topic (sibling)"), this::addTopic));
                items.add(item(tr("Sub-Topic"), this::addSubTopic));
                items.add(new SeparatorMenuItem());
            }
            items.add(item(tr("Copy"), this::copySelection));
            if (!root) items.add(item(tr("Cut"), this::cutSelection));
            if (!summary) {
                MenuItem pasteInto = item(tr("Paste as subtopic"), this::paste);
                pasteInto.setDisable(!TopicClipboard.hasContent());
                items.add(pasteInto);
            }
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Edit title"), this::editSelected));
            items.add(item(tr("Notes…"), () -> openNotes(t.id)));
            items.add(item(tr("Labels…"), () -> editLabels(t.id)));
            items.add(item(tr("Link…"), () -> panelRequest.accept("link")));
            if (t != null && t.hasLink()) items.add(item(tr("Open link"), () -> openLink(t)));
            items.add(item(tr("Markers…"), () -> panelRequest.accept("markers")));
            items.add(item(tr("Sticker…"), () -> panelRequest.accept("stickers")));
            items.add(item(tr("Illustration…"), () -> panelRequest.accept("illustrations")));
            if (t != null && (t.sticker != null || t.illustration != null)) items.add(item(tr("Remove image"), this::removeImage));
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Relationship"), this::startRelationship));
            if (!root && !summary) {
                items.add(item(tr("Boundary"), this::addBoundary));
                if (t.parent != null) items.add(item(tr("Summary"), this::addSummary));
            }
            if (!root) {
                items.add(new SeparatorMenuItem());
                items.add(item(tr("Delete"), this::deleteSelection));
            }
        } else if (h.kind() == Hit.Kind.RELATIONSHIP) {
            items.add(item(tr("Edit label"), () -> editObjectTitle(h.id())));
            items.add(item(tr("Reverse direction"), () -> findRelationship(h.id()).ifPresent(r -> {
                checkpoint();
                String a = r.fromId;
                r.fromId = r.toId;
                r.toId = a;
                if (r.offset != null) r.offset = -r.offset;
                if (r.hasControls()) {
                    Double x = r.c1x, y = r.c1y;
                    r.c1x = r.c2x;
                    r.c1y = r.c2y;
                    r.c2x = x;
                    r.c2y = y;
                }
                changed();
            })));
            items.add(item(tr("Reset curve"), () -> findRelationship(h.id()).ifPresent(r -> {
                checkpoint();
                r.clearControls();
                changed();
            })));
            items.add(new SeparatorMenuItem());
            items.addAll(relationshipStyleMenus(h.id()));
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Delete"), this::deleteSelection));
        } else if (h.kind() == Hit.Kind.BOUNDARY) {
            items.add(item(tr("Edit description"), () -> editObjectTitle(h.id())));
            items.add(item(tr("Relationship from here"), this::startRelationship));
            items.add(item(tr("Markers…"), () -> requestPanel("markers")));
            items.add(item(tr("Sticker…"), () -> requestPanel("stickers")));
            items.add(item(tr("Illustration…"), () -> requestPanel("illustrations")));
            Boundary cb = getSelectedBoundary();
            if (cb != null && !cb.markers.isEmpty()) items.add(item(tr("Clear markers"), this::clearMarkers));
            if (cb != null && (cb.sticker != null || cb.illustration != null)) items.add(item(tr("Remove image"), this::removeImage));
            items.add(new SeparatorMenuItem());
            items.add(item(tr("Delete boundary"), this::deleteSelection));
        } else if (h.kind() == Hit.Kind.SUMMARY) {
            items.add(item(tr("Edit summary"), () -> editObjectTitle(h.id())));
            items.add(item(tr("Delete summary"), this::deleteSelection));
        }
        if (items.isEmpty()) return;
        menu.getItems().addAll(items);
        menu.show(this, sx, sy);
    }

    private void showMarkerMenu(Hit h, double sx, double sy) {
        String topicId = topicIdOf(h);
        if (map.find(topicId) != null && isLocked(map.find(topicId))) {
            lockedMessage();
            return;
        }
        String marker = h.id().substring(h.id().indexOf('|') + 1);
        Markers.Category cat = Markers.category(Markers.categoryOf(marker));
        menu = new ContextMenu();
        if (cat != null) {
            for (String id : cat.ids()) {
                ImageView iv = new ImageView(Markers.image(id));
                iv.setFitWidth(18);
                iv.setFitHeight(18);
                MenuItem mi = item(Markers.nameOf(id) + (id.equals(marker) ? "  ✓" : ""), () -> modifyTopic(topicId, t -> {
                    int i = t.markers.indexOf(marker);
                    if (i >= 0) t.markers.set(i, id);
                }));
                mi.setGraphic(iv);
                menu.getItems().add(mi);
            }
            menu.getItems().add(new SeparatorMenuItem());
        }
        menu.getItems().add(item(tr("Remove marker"), () -> modifyTopic(topicId, t -> t.markers.remove(marker))));
        menu.show(this, sx, sy);
    }

    private static MenuItem item(String text, Runnable action) {
        MenuItem mi = new MenuItem(text);
        mi.setOnAction(e -> action.run());
        return mi;
    }
}
