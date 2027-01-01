package com.timeron.brainstorm;

import static com.timeron.brainstorm.I18n.tr;
import static com.timeron.brainstorm.I18n.trf;

import com.timeron.brainstorm.io.IllustrationLibrary;
import com.timeron.brainstorm.io.MapImports;
import com.timeron.brainstorm.io.MapStorage;
import com.timeron.brainstorm.io.XMindFormat;
import com.timeron.brainstorm.model.Illustration;
import com.timeron.brainstorm.model.MindMap;
import com.timeron.brainstorm.ui.DemoMap;
import com.timeron.brainstorm.ui.MapCanvas;
import com.timeron.brainstorm.ui.MapTheme;
import com.timeron.brainstorm.ui.SidePanel;
import com.timeron.brainstorm.ui.SpaceTheme;
import com.timeron.brainstorm.ui.Stickers;
import com.timeron.brainstorm.ui.WindowChrome;
import javafx.stage.StageStyle;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;

public class BrainStormApp extends Application {
    private static String help() {
        return tr("Tab: sub-topic · Enter: topic · F2 / type: edit · Del: delete · Ctrl+click: multi-select · drag topic: move · drag background: pan · Ctrl+wheel: zoom · double-click background: floating topic");
    }

    private Stage stage;
    private WindowChrome chrome;
    private MapCanvas canvas;
    private SidePanel side;
    private IllustrationLibrary library;
    private IllustrationLibrary stickerLibrary;
    private Path currentFile;
    private final Label status = new Label(help());
    private final Label zoomLabel = new Label("100%");
    private final javafx.scene.control.ChoiceBox<MapTheme> themeChoice = new javafx.scene.control.ChoiceBox<>();
    private final javafx.scene.control.ToggleGroup themeGroup = new javafx.scene.control.ToggleGroup();
    private MapTheme appliedTheme;
    private boolean syncingTheme;
    private static final String LIGHT_KEY = "ui.light", ASK_LIGHT_KEY = "ui.askLight";
    private javafx.scene.control.CheckMenuItem lightItem;
    private boolean toolbarWired;
    private BorderPane root;
    /** Toolbar buttons that have a text label (shown only when {@link #toolLabels} is on). */
    private final java.util.List<Button> labeledTools = new java.util.ArrayList<>();
    private final Label themeLabel = new Label(tr("Theme"));
    private final javafx.scene.control.ToggleButton labelsToggle = new javafx.scene.control.ToggleButton();
    private static final String TOOL_LABELS_KEY = "toolbar.labels";

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        library = new IllustrationLibrary(IllustrationLibrary.defaultDir());
        library.load();
        stickerLibrary = new IllustrationLibrary(IllustrationLibrary.stickersDir(), IllustrationLibrary.STICKER_SIZE);
        stickerLibrary.load();

        canvas = new MapCanvas(library);
        canvas.setStickerLibrary(stickerLibrary);
        side = new SidePanel(canvas, library, stickerLibrary);

        SpaceTheme.setLight(AppSettings.getBoolean(LIGHT_KEY, false));
        stage.initStyle(StageStyle.UNDECORATED);
        chrome = new WindowChrome(stage, buildMenu(), this::requestExit);
        root = new BorderPane();
        root.getStyleClass().add("window-frame");
        root.setTop(new VBox(chrome.bar(), buildToolbar()));
        root.setCenter(canvas);
        root.setRight(side);
        root.setBottom(buildStatusBar());

        Rectangle2D vb = javafx.stage.Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(root, Math.min(1440, vb.getWidth() * 0.9), Math.min(880, vb.getHeight() * 0.9), SpaceTheme.BG);
        scene.getStylesheets().setAll(SpaceTheme.stylesheets());
        stage.setScene(scene);
        chrome.installResize(scene);
        stage.setMinWidth(Math.min(900, vb.getWidth()));
        stage.setMinHeight(Math.min(560, vb.getHeight()));
        placeWindow(vb);
        stage.getIcons().add(AppInfo.icon() != null ? AppInfo.icon() : Stickers.image("rocket"));

        wireSidePanel();
        canvas.setOnModelChanged(() -> {
            updateTitle();
            syncTheme();
            if (side != null) side.syncStickerStyle();
        });
        canvas.setStatusSink(this::showStatus);
        canvas.setUrlOpener(url -> getHostServices().showDocument(url));
        canvas.zoomProperty().addListener((o, a, z) -> zoomLabel.setText(Math.round(z.doubleValue() * 100) + "%"));
        canvas.setMap(MindMap.createDefault());

        stage.setOnCloseRequest(e -> {
            if (!confirmDiscard()) e.consume();
        });
        stage.show();
        canvas.requestFocus();
        updateTitle();
        for (String a : getParameters() == null ? java.util.List.<String>of() : getParameters().getRaw()) { // a map given on the command line (e.g. "Open the imported map")
            if (!a.startsWith("--") && a.toLowerCase(java.util.Locale.ROOT).endsWith("." + MapStorage.EXTENSION)) {
                Path p = Path.of(a);
                Platform.runLater(() -> openFile(p));
                break;
            }
        }
    }

    /** View → Language: English / Polski (the names are shown in their own language). */
    private Menu languageMenu() {
        Menu m = new Menu(tr("Language"));
        javafx.scene.control.ToggleGroup g = new javafx.scene.control.ToggleGroup();
        for (String[] l : new String[][]{{I18n.EN, "English"}, {I18n.PL, "Polski"}}) {
            javafx.scene.control.RadioMenuItem item = new javafx.scene.control.RadioMenuItem(l[1]);
            item.setToggleGroup(g);
            item.setSelected(l[0].equals(I18n.language()));
            item.setOnAction(e -> Platform.runLater(() -> changeLanguage(l[0]))); // after the menu has closed
            m.getItems().add(item);
        }
        return m;
    }

    private void wireSidePanel() {
        canvas.setOnSelectionChanged(side::update);
        canvas.setPanelRequest(side::focus);
        canvas.setOpenWindowRequest(this::openNewWindow);
    }

    /** Switches the language of the user interface at once: menus, toolbar, side panel and the map's texts. */
    private void changeLanguage(String language) {
        if (language.equals(I18n.language())) return;
        canvas.cancelEditor(true);
        side.commitPending();
        I18n.setLanguage(language);
        labeledTools.clear();
        themeGroup.getToggles().clear();
        chrome.setMenu(buildMenu());
        side = new SidePanel(canvas, library, stickerLibrary);
        wireSidePanel();
        root.setTop(new VBox(chrome.bar(), buildToolbar()));
        root.setRight(side);
        status.setText(help());
        canvas.refresh(); // tooltips and labels drawn on the map
        side.update();
        syncTheme();
        updateTitle();
        canvas.requestFocus();
    }

    /**
     * Puts the window where it was at the last exit if that still fits on a screen, otherwise centres it on
     * the primary screen; the size never exceeds the usable screen area (the title bar always stays visible).
     */
    private void placeWindow(Rectangle2D primary) {
        double x = AppSettings.getDouble("window.x", Double.NaN), y = AppSettings.getDouble("window.y", Double.NaN);
        double w = AppSettings.getDouble("window.width", Double.NaN), h = AppSettings.getDouble("window.height", Double.NaN);
        Rectangle2D saved = Double.isNaN(x + y + w + h) ? null : new Rectangle2D(x, y, w, h);
        javafx.stage.Screen screen = null;
        if (saved != null) {
            for (javafx.stage.Screen s : javafx.stage.Screen.getScreens()) {
                Rectangle2D v = s.getVisualBounds();
                if (v.contains(x + 40, y + 10)) screen = s; // title bar reachable on this screen
            }
        }
        Rectangle2D vb = screen == null ? primary : screen.getVisualBounds();
        double ww = Math.min(saved != null && screen != null ? w : stage.getScene().getWidth(), vb.getWidth());
        double hh = Math.min(saved != null && screen != null ? h : stage.getScene().getHeight(), vb.getHeight());
        double xx = saved != null && screen != null ? Math.min(Math.max(x, vb.getMinX()), vb.getMaxX() - ww) : vb.getMinX() + (vb.getWidth() - ww) / 2;
        double yy = saved != null && screen != null ? Math.min(Math.max(y, vb.getMinY()), vb.getMaxY() - hh) : vb.getMinY() + (vb.getHeight() - hh) / 2;
        stage.setWidth(ww);
        stage.setHeight(hh);
        double shift = getParameters() != null && getParameters().getRaw().contains(NEW_WINDOW_ARG) ? 40 : 0; // do not cover the first window
        stage.setX(Math.min(xx + shift, vb.getMaxX() - ww));
        stage.setY(Math.min(yy + shift, vb.getMaxY() - hh));
        if (AppSettings.getBoolean("window.maximized", false)) {
            stage.setOnShown(e -> chrome.maximize(new Rectangle2D(xx, yy, ww, hh)));
        }
    }

    private static final String NEW_WINDOW_ARG = "--new-window";

    /**
     * Starts another BrainStorm window (a second instance of the program) – e.g. to copy topics between two maps
     * with Ctrl+C / Ctrl+V.
     */
    private void setCurrentFile(Path file) {
        currentFile = file;
        canvas.setMapFile(file);
    }

    private void openNewWindow() {
        openNewWindow(null);
    }

    /** Starts another BrainStorm window, optionally opening {@code file} in it. */
    private void openNewWindow(Path file) {
        try {
            String cmd = ProcessHandle.current().info().command().orElseThrow(() -> new java.io.IOException("unknown program path"));
            java.util.List<String> args = new java.util.ArrayList<>();
            args.add(cmd);
            String exe = java.nio.file.Path.of(cmd).getFileName().toString().toLowerCase(java.util.Locale.ROOT);
            if (exe.startsWith("java")) { // started from the development environment
                String modulePath = System.getProperty("jdk.module.path");
                if (modulePath != null && !modulePath.isBlank()) {
                    args.addAll(java.util.List.of("--module-path", modulePath, "-m", "com.timeron.brainstorm/" + BrainStormApp.class.getName()));
                } else {
                    args.addAll(java.util.List.of("-cp", System.getProperty("java.class.path"), BrainStormApp.class.getName()));
                }
            }
            args.add(NEW_WINDOW_ARG);
            if (file != null) args.add(file.toAbsolutePath().toString());
            new ProcessBuilder(args).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            showStatus(tr("Opening a new window…"));
        } catch (Exception ex) {
            error(tr("Cannot open a new window"), ex.getMessage());
        }
    }

    @Override
    public void stop() {
        if (stage == null || chrome == null) return;
        Rectangle2D b = chrome.normalBounds();
        java.util.Map<String, Object> v = new java.util.LinkedHashMap<>();
        v.put("window.x", Math.round(b.getMinX()));
        v.put("window.y", Math.round(b.getMinY()));
        v.put("window.width", Math.round(b.getWidth()));
        v.put("window.height", Math.round(b.getHeight()));
        v.put("window.maximized", chrome.isMaximized());
        AppSettings.putAll(v);
    }

    // =====================================================================================  UI

    private MenuBar buildMenu() {
        Menu file = new Menu(tr("File"));
        file.getItems().addAll(
                mi(tr("New"), "Shortcut+N", this::newMap),
                mi(tr("New window"), "Shortcut+Shift+W", this::openNewWindow),
                mi(tr("Open…"), "Shortcut+O", this::openMap),
                new SeparatorMenuItem(),
                mi(tr("Save"), "Shortcut+S", this::save),
                mi(tr("Save As…"), "Shortcut+Shift+S", this::saveAs),
                mi(tr("Export as PNG…"), "Shortcut+E", this::exportPng),
                new SeparatorMenuItem(),
                mi(tr("Import from XMind…"), "Shortcut+Shift+O", this::importXMind),
                mi(tr("Export to XMind…"), "Shortcut+Shift+E", this::exportXMind),
                new SeparatorMenuItem(),
                mi(tr("Exit"), "Alt+F4", this::requestExit));

        Menu edit = new Menu(tr("Edit"));
        edit.getItems().addAll(
                mi(tr("Undo"), "Shortcut+Z", canvas::undo),
                mi(tr("Redo"), "Shortcut+Y", canvas::redo),
                new SeparatorMenuItem(),
                mi(tr("Copy\tCtrl+C"), null, canvas::copySelection),
                mi(tr("Cut\tCtrl+X"), null, canvas::cutSelection),
                mi(tr("Paste\tCtrl+V"), null, canvas::paste),
                new SeparatorMenuItem(),
                mi(tr("Edit title\tF2"), null, canvas::editSelected),
                mi(tr("Delete\tDel"), null, canvas::deleteSelection));

        Menu insert = new Menu(tr("Insert"));
        insert.getItems().addAll(
                mi(tr("Topic\tEnter"), null, canvas::addTopic),
                mi(tr("Sub-Topic\tTab"), null, canvas::addSubTopic),
                mi(tr("Floating Topic"), null, canvas::addFloatingTopic),
                new SeparatorMenuItem(),
                mi(tr("Relationship"), "Shortcut+Shift+R", canvas::startRelationship),
                mi(tr("Summary"), "Shortcut+]", canvas::addSummary),
                mi(tr("Boundary"), "Shortcut+B", canvas::addBoundary),
                new SeparatorMenuItem(),
                mi(tr("Notes…"), "Shortcut+Shift+N", canvas::openSelectedNotes),
                mi(tr("Labels…"), "Shortcut+L", canvas::editSelectedLabels),
                mi(tr("Link"), "Shortcut+K", () -> canvas.requestPanel("link")),
                mi(tr("Markers"), "Shortcut+Shift+M", () -> canvas.requestPanel("markers")),
                mi(tr("Sticker"), "Shortcut+Shift+T", () -> canvas.requestPanel("stickers")),
                mi(tr("Illustration…"), "Shortcut+Shift+I", side::importIllustrations),
                new SeparatorMenuItem(),
                mi(tr("Import map…"), "Shortcut+Shift+P", canvas::importProject));

        Menu theme = new Menu(tr("Theme"));
        for (MapTheme t : MapTheme.ALL) {
            javafx.scene.control.RadioMenuItem item = new javafx.scene.control.RadioMenuItem(t.toString());
            item.setUserData(t);
            item.setToggleGroup(themeGroup);
            item.setOnAction(e -> {
                if (!syncingTheme) chooseTheme(t);
            });
            theme.getItems().add(item);
        }
        Menu view = new Menu(tr("View"));
        lightItem = new javafx.scene.control.CheckMenuItem(tr("Light interface"));
        lightItem.setSelected(SpaceTheme.isLight());
        lightItem.setOnAction(e -> setLightInterface(lightItem.isSelected()));
        view.getItems().addAll(theme, lightItem, new SeparatorMenuItem(), mi(tr("Background…"), "Shortcut+Shift+B", canvas::editBackground),
                mi(tr("Topic colors…"), "Shortcut+Shift+C", canvas::editLevelColors), new SeparatorMenuItem(),
                mi(tr("Zoom in"), "Shortcut+EQUALS", canvas::zoomIn),
                mi(tr("Zoom out"), "Shortcut+MINUS", canvas::zoomOut),
                mi(tr("Actual size"), "Shortcut+DIGIT0", canvas::zoomReset),
                mi(tr("Fit map"), "Shortcut+DIGIT9", canvas::fitToView),
                mi(tr("Center central topic"), "Shortcut+H", canvas::centerOnRoot),
                new SeparatorMenuItem(), languageMenu());

        Menu help = new Menu(tr("Help"));
        help.getItems().addAll(
                mi(tr("Open demo map"), null, () -> {
                    if (!confirmDiscard()) return;
                    setCurrentFile(null);
                    canvas.setMap(DemoMap.create());
                    canvas.fitToView();
                }),
                mi(tr("Keyboard shortcuts"), null, this::showShortcuts),
                new SeparatorMenuItem(),
                mi(trf("About %s", AppInfo.NAME), null, this::showAbout));

        return new MenuBar(file, edit, insert, view, help);
    }

    private ToolBar buildToolbar() {
        return new ToolBar(
                tool(tr("Topic"), "M2 5.5h12v6H2z", tr("Topic – add a sibling (Enter)"), canvas::addTopic),
                tool(tr("Sub-Topic"), "M1 2.5h7v4H1z M8 4.5h2v8h1.5 M11.5 10.5h3.5v4h-3.5z", tr("Sub-Topic – add a child (Tab)"), canvas::addSubTopic),
                tool(tr("Floating"), "M3 4.5h10v7H3z M5 2.5h1 M8 2.5h1 M11 2.5h1", tr("Floating Topic (or double-click the background)"), canvas::addFloatingTopic),
                sep(),
                tool(tr("Relationship"), "M2 13 C2 4 13 3 14 10 M11.5 8l2.5 2.3 1.5-3", tr("Relationship – connect two topics"), canvas::startRelationship),
                tool(tr("Summary"), "M3 2 Q7 2 7 5.5 Q7 8 10 8 Q7 8 7 10.5 Q7 14 3 14 M11.5 8h3.5", tr("Summary – brace over selected siblings"), canvas::addSummary),
                tool(tr("Boundary"), "M2 3h12v10H2z", tr("Boundary – frame selected siblings"), canvas::addBoundary),
                sep(),
                tool(tr("Notes"), "M4 1.5h6l3 3v10H4z M10 1.5v3h3 M6 7.5h5 M6 10h5 M6 12.5h3", tr("Notes – open the notes window (text and pictures)"), canvas::openSelectedNotes),
                tool(tr("Label"), "M1.5 3h7.5l5 5-5 5H1.5z M5 8h0.01", tr("Label – edit the labels shown under the selected topic"), canvas::editSelectedLabels),
                tool(tr("Link"), "M6.5 9.5l3-3 M8 4.5l1.5-1.5a2.5 2.5 0 0 1 3.5 3.5L11.5 8 M8 11.5L6.5 13a2.5 2.5 0 0 1-3.5-3.5L4.5 8", tr("Link"), () -> canvas.requestPanel("link")),
                tool(tr("Markers"), "M3.5 14.5V1.5 M3.5 2h9l-2.2 3.2 2.2 3.3h-9", tr("Markers"), () -> canvas.requestPanel("markers")),
                tool(tr("Stickers"), "M8 1.5l2 4.2 4.5.6-3.3 3.1.8 4.5L8 11.7 4 13.9l.8-4.5L1.5 6.3l4.5-.6z", tr("Stickers"), () -> canvas.requestPanel("stickers")),
                tool(tr("Illustration"), "M1.5 3h13v10h-13z M1.5 11l4-4 3 3 2-2 4 4 M11 6h0.01", tr("Illustration – import a picture (scaled to 50 px)"), side::importIllustrations),
                sep(),
                tool(null, "M5.5 3.5 2.5 6.5l3 3 M2.5 6.5h7a4 4 0 0 1 0 8h-2", tr("Undo (Ctrl+Z)"), canvas::undo),
                tool(null, "M10.5 3.5l3 3-3 3 M13.5 6.5h-7a4 4 0 0 0 0 8h2", tr("Redo (Ctrl+Y)"), canvas::redo),
                sep(),
                tool(null, "M7 2.5a4.5 4.5 0 1 0 0 9a4.5 4.5 0 1 0 0-9 M10.3 10.3L14 14 M5 7h4", tr("Zoom out"), canvas::zoomOut),
                tool(null, "M7 2.5a4.5 4.5 0 1 0 0 9a4.5 4.5 0 1 0 0-9 M10.3 10.3L14 14 M5 7h4 M7 5v4", tr("Zoom in"), canvas::zoomIn),
                tool(null, "M2 5.5V2h3.5 M10.5 2H14v3.5 M14 10.5V14h-3.5 M5.5 14H2v-3.5", tr("Fit map"), canvas::fitToView),
                sep(),
                themeSelector(),
                toolbarSpacer(),
                labelsToggle());
    }

    private static Node toolbarSpacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        r.setMinWidth(8);
        return r;
    }

    /** Right-most toolbar button: shows or hides the button descriptions (remembered between runs). */
    private Node labelsToggle() {
        SVGPath icon = icon("M2 4h2 M6 4h8 M2 8h2 M6 8h6 M2 12h2 M6 12h7");
        labelsToggle.setGraphic(icon);
        labelsToggle.getStyleClass().add("labels-toggle");
        labelsToggle.setFocusTraversable(false);
        if (!toolbarWired) {
            labelsToggle.selectedProperty().addListener((o, a, on) -> {
                applyToolLabels(on);
                AppSettings.setBoolean(TOOL_LABELS_KEY, on);
                canvas.requestFocus();
            });
            labelsToggle.setSelected(AppSettings.getBoolean(TOOL_LABELS_KEY, false));
        }
        applyToolLabels(labelsToggle.isSelected());
        return labelsToggle;
    }

    private void applyToolLabels(boolean on) {
        javafx.scene.control.ContentDisplay d = on ? javafx.scene.control.ContentDisplay.LEFT
                : javafx.scene.control.ContentDisplay.GRAPHIC_ONLY;
        for (Button b : labeledTools) b.setContentDisplay(d);
        themeLabel.setVisible(on);
        themeLabel.setManaged(on);
        labelsToggle.setTooltip(new Tooltip(on ? tr("Hide button descriptions") : tr("Show button descriptions")));
    }

    private Node themeSelector() {
        themeChoice.getItems().setAll(MapTheme.ALL);
        themeChoice.setTooltip(new Tooltip(tr("Map theme")));
        themeChoice.setFocusTraversable(false);
        if (!toolbarWired) {
            themeChoice.valueProperty().addListener((o, a, t) -> {
                if (t != null && !syncingTheme) {
                    chooseTheme(t);
                    canvas.requestFocus();
                }
            });
        }
        toolbarWired = true;
        themeLabel.setText(tr("Theme"));
        themeLabel.getStyleClass().setAll("label", "theme-label");
        HBox box = new HBox(6, themeLabel, themeChoice);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    /** The user picked a theme: apply it and offer light / dark application colours to match it. */
    private void chooseTheme(MapTheme t) {
        MapTheme before = canvas.getTheme();
        canvas.setTheme(t);
        if (canvas.getTheme() != before) Platform.runLater(() -> offerInterfaceFor(t));
    }

    /** Asks whether to switch the application to light colours (Pencil) or back to dark ones (other themes). */
    private void offerInterfaceFor(MapTheme t) {
        boolean light = t.prefersLightInterface();
        if (light == SpaceTheme.isLight() || !AppSettings.getBoolean(ASK_LIGHT_KEY, true)) return;
        javafx.scene.control.ButtonType yes = new javafx.scene.control.ButtonType(
                light ? tr("Switch to light") : tr("Switch to dark"), javafx.scene.control.ButtonBar.ButtonData.YES);
        javafx.scene.control.ButtonType no = new javafx.scene.control.ButtonType(
                light ? tr("Keep dark") : tr("Keep light"), javafx.scene.control.ButtonBar.ButtonData.NO);
        javafx.scene.control.Alert a = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION, "", yes, no);
        a.initOwner(stage);
        a.setTitle(tr("Application colours"));
        a.setHeaderText(light ? tr("Switch the application to light colours?") : tr("Switch the application back to dark colours?"));
        javafx.scene.control.Label text = new javafx.scene.control.Label(light
                ? trf("The %s theme is drawn on light paper and looks best with a light application. You can change it any time in View → Light interface.", t.toString())
                : trf("The %s theme is dark and looks best with a dark application. You can change it any time in View → Light interface.", t.toString()));
        text.setWrapText(true);
        text.setMaxWidth(380);
        javafx.scene.control.CheckBox dontAsk = new javafx.scene.control.CheckBox(tr("Don't ask again"));
        VBox content = new VBox(12, text, dontAsk);
        a.getDialogPane().setContent(content);
        SpaceTheme.style(a);
        var answer = a.showAndWait();
        if (dontAsk.isSelected()) AppSettings.setBoolean(ASK_LIGHT_KEY, false);
        if (answer.isPresent() && answer.get() == yes) setLightInterface(light);
    }

    /** View → Light interface: light or dark application colours (remembered for the next start). */
    private void setLightInterface(boolean on) {
        SpaceTheme.setLight(on);
        AppSettings.setBoolean(LIGHT_KEY, on);
        if (lightItem != null) lightItem.setSelected(on);
        if (stage.getScene() != null) stage.getScene().getStylesheets().setAll(SpaceTheme.stylesheets());
        SpaceTheme.restyleOpenWindows();
        if (side != null) side.syncStickerStyle(); // sketched stickers in the panel change pencil colour
        showStatus(on ? tr("Light interface") : tr("Dark interface"));
    }

    /** Reflects the map's theme in the selectors and the window chrome (stylesheets). */
    private void syncTheme() {
        MapTheme t = canvas.getTheme();
        syncingTheme = true;
        try {
            themeChoice.setValue(t);
            for (javafx.scene.control.Toggle tg : themeGroup.getToggles()) tg.setSelected(tg.getUserData() == t);
        } finally {
            syncingTheme = false;
        }
        if (t == appliedTheme) return;
        appliedTheme = t;
        SpaceTheme.setExtraStylesheet(t.stylesheet());
        if (stage.getScene() != null) {
            stage.getScene().getStylesheets().setAll(SpaceTheme.stylesheets());
            stage.getScene().setFill(t.background());
        }
    }

    private HBox buildStatusBar() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        status.setMinWidth(0);
        HBox bar = new HBox(12, status, spacer, zoomLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private static MenuItem mi(String text, String accel, Runnable action) {
        MenuItem m = new MenuItem(text);
        if (accel != null) m.setAccelerator(KeyCombination.keyCombination(accel));
        m.setOnAction(e -> action.run());
        return m;
    }

    private static SVGPath icon(String svg) {
        SVGPath icon = new SVGPath();
        icon.setContent(svg);
        icon.setFill(null);
        icon.setStroke(Color.web("#cbd6ff"));
        icon.getStyleClass().add("tool-icon"); // light.css recolours it
        icon.setStrokeWidth(1.4);
        icon.setStrokeLineCap(StrokeLineCap.ROUND);
        icon.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return icon;
    }

    private Button tool(String text, String svg, String tip, Runnable action) {
        Button b = new Button(text, icon(svg));
        if (text != null) {
            labeledTools.add(b);
            b.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
        }
        b.setTooltip(new Tooltip(text == null || tip.startsWith(text) ? tip : text + " – " + tip));
        b.setFocusTraversable(false);
        b.setOnAction(e -> {
            action.run();
            Node focus = b.getScene() == null ? null : b.getScene().getFocusOwner();
            if (!(focus instanceof javafx.scene.control.TextInputControl)) canvas.requestFocus();
        });
        return b;
    }

    private static Node sep() {
        Region r = new Region();
        r.getStyleClass().add("tool-separator");
        return r;
    }

    private void requestExit() {
        if (confirmDiscard()) Platform.exit();
    }

    private void showStatus(String text) {
        status.setText(text);
    }

    private void updateTitle() {
        String name = currentFile == null ? tr("Untitled") : currentFile.getFileName().toString();
        stage.setTitle((canvas.isDirty() ? "• " : "") + name + " — " + AppInfo.NAME + " " + AppInfo.VERSION);
    }

    // =====================================================================================  files

    private void newMap() {
        if (!confirmDiscard()) return;
        setCurrentFile(null);
        canvas.setMap(MindMap.createDefault());
        showStatus(help());
    }

    private void openMap() {
        if (!confirmDiscard()) return;
        FileChooser fc = chooser(tr("Open map"));
        File f = fc.showOpenDialog(stage);
        if (f == null) return;
        openFile(f.toPath());
    }

    /** Opens a map file; imported maps in it are read again from their files. */
    private void openFile(Path file) {
        try {
            MindMap m = MapStorage.load(file);
            registerIllustrations(m);
            MapImports.Result imports = MapImports.refreshAll(m, file);
            setCurrentFile(file);
            canvas.setMap(m);
            showStatus(trf("Opened %s", file.getFileName()));
            canvas.reportImports(imports);
        } catch (IOException ex) {
            error(trf("Cannot open %s", file.getFileName()), ex.getMessage());
        }
    }

    /** Makes the pictures embedded in a map available in the illustration list. */
    private void registerIllustrations(MindMap m) {
        for (Map.Entry<String, Illustration> e : m.stickers.entrySet()) { // the user's own stickers, too
            if (e.getValue() == null || e.getValue().png == null) continue;
            try {
                stickerLibrary.add(Base64.getDecoder().decode(e.getValue().png), e.getValue().name);
            } catch (IllegalArgumentException | IOException ignored) {
                // skip a broken picture
            }
        }
        for (Map.Entry<String, Illustration> e : m.illustrations.entrySet()) {
            if (e.getValue().png == null) continue;
            try {
                library.add(Base64.getDecoder().decode(e.getValue().png), e.getValue().name);
            } catch (IllegalArgumentException | IOException ignored) {
                // a broken embedded picture should not block opening the map
            }
        }
    }

    private void importXMind() {
        if (!confirmDiscard()) return;
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Import from XMind"));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tr("XMind file (*.xmind)"), "*.xmind"));
        File f = fc.showOpenDialog(stage);
        if (f == null) return;
        try {
            MindMap m = XMindFormat.importFile(f.toPath(), IllustrationLibrary.MAX_SIZE, Stickers.ALL.keySet());
            registerIllustrations(m);
            setCurrentFile(null);
            canvas.setMap(m);
            canvas.fitToView();
            updateTitle();
            showStatus(trf("Imported %s from XMind. Use Save to keep it as a BrainStorm map.", f.getName()));
        } catch (IOException | RuntimeException ex) {
            error(trf("Cannot import %s", f.getName()), ex.getMessage());
        }
    }

    private void exportXMind() {
        canvas.cancelEditor(true);
        side.commitPending();
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Export to XMind"));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tr("XMind file (*.xmind)"), "*.xmind"));
        String base = currentFile == null ? "map" : currentFile.getFileName().toString().replaceFirst("\\.[^.]+$", "");
        fc.setInitialFileName(base + "." + XMindFormat.EXTENSION);
        File f = fc.showSaveDialog(stage);
        if (f == null) return;
        Path p = f.toPath();
        if (!p.getFileName().toString().toLowerCase().endsWith("." + XMindFormat.EXTENSION)) {
            p = p.resolveSibling(p.getFileName() + "." + XMindFormat.EXTENSION);
        }
        try {
            XMindFormat.export(canvas.getMap(), p, Stickers::png, canvas.renderMap(600));
            showStatus(trf("Exported %s (XMind 2020 or newer).", p.getFileName()));
        } catch (IOException | RuntimeException ex) {
            error(tr("Cannot export to XMind"), ex.getMessage());
        }
    }

    private boolean save() {
        if (currentFile == null) return saveAs();
        return writeTo(currentFile);
    }

    private boolean saveAs() {
        FileChooser fc = chooser(tr("Save map"));
        fc.setInitialFileName(currentFile == null ? "map." + MapStorage.EXTENSION : currentFile.getFileName().toString());
        File f = fc.showSaveDialog(stage);
        if (f == null) return false;
        Path p = f.toPath();
        if (!p.getFileName().toString().toLowerCase().endsWith("." + MapStorage.EXTENSION)) {
            p = p.resolveSibling(p.getFileName() + "." + MapStorage.EXTENSION);
        }
        return writeTo(p);
    }

    private boolean writeTo(Path p) {
        canvas.cancelEditor(true);
        side.commitPending();
        try {
            MapImports.updateRelativePaths(canvas.getMap(), p);
            MapStorage.save(canvas.getMap(), p);
            setCurrentFile(p);
            canvas.markSaved();
            showStatus(trf("Saved %s", p.getFileName()));
            return true;
        } catch (IOException ex) {
            error(tr("Cannot save"), ex.getMessage());
            return false;
        }
    }

    private void exportPng() {
        FileChooser fc = new FileChooser();
        fc.setTitle(tr("Export as PNG"));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tr("PNG image"), "*.png"));
        String base = currentFile == null ? "map" : currentFile.getFileName().toString().replaceFirst("\\.[^.]+$", "");
        fc.setInitialFileName(base + ".png");
        File f = fc.showSaveDialog(stage);
        if (f == null) return;
        try {
            canvas.exportPng(f);
            showStatus(trf("Exported %s", f.getName()));
        } catch (IOException | RuntimeException ex) {
            error(tr("Cannot export"), ex.getMessage());
        }
    }

    private FileChooser chooser(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(trf("BrainStorm map (*.%s)", MapStorage.EXTENSION),
                "*." + MapStorage.EXTENSION));
        if (currentFile != null && currentFile.getParent() != null) fc.setInitialDirectory(currentFile.getParent().toFile());
        return fc;
    }

    private boolean confirmDiscard() {
        canvas.cancelEditor(true);
        side.commitPending();
        if (!canvas.isDirty()) return true;
        ButtonType saveBtn = new ButtonType(tr("Save"));
        ButtonType discard = new ButtonType(tr("Don't save"));
        Alert a = SpaceTheme.style(new Alert(Alert.AlertType.CONFIRMATION, tr("Save changes to the current map?"),
                saveBtn, discard, ButtonType.CANCEL));
        a.setTitle(tr("Unsaved changes"));
        a.setHeaderText(null);
        a.initOwner(stage);
        ButtonType r = a.showAndWait().orElse(ButtonType.CANCEL);
        if (r == saveBtn) return save();
        return r == discard;
    }

    private void error(String header, String text) {
        Alert a = SpaceTheme.style(new Alert(Alert.AlertType.ERROR, text, ButtonType.OK));
        a.setHeaderText(header);
        a.initOwner(stage);
        a.showAndWait();
    }

    private void showAbout() {
        Alert a = SpaceTheme.style(new Alert(Alert.AlertType.INFORMATION,
                tr("Mind-mapping tool with a space theme.\nImport / export: .bstorm, XMind, PNG."), ButtonType.OK));
        a.setTitle(tr("About"));
        a.setHeaderText(AppInfo.NAME + "  " + AppInfo.VERSION);
        if (AppInfo.icon() != null) {
            javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(AppInfo.icon());
            iv.setFitWidth(64);
            iv.setFitHeight(64);
            a.setGraphic(iv);
        }
        a.initOwner(stage);
        a.showAndWait();
    }

    private void showShortcuts() {
        Alert a = SpaceTheme.style(new Alert(Alert.AlertType.INFORMATION, String.join("\n",
                tr("Enter – Topic (sibling)          Shift+Enter – sibling before"),
                tr("Tab / Insert – Sub-Topic"),
                tr("F2 or just start typing – edit title"),
                tr("Delete – delete topic / relationship / boundary / summary"),
                tr("Arrows – move selection"),
                tr("Ctrl+click – multi-select (siblings for Summary / Boundary)"),
                tr("Ctrl+Shift+R – Relationship (select 2 topics, or click target)"),
                tr("Ctrl+] – Summary        Ctrl+B – Boundary"),
                tr("Ctrl+Shift+N – Notes window (text + pictures)    Ctrl+L – Labels    Ctrl+K – Link"),
                tr("Click the notes icon – open the notes   Double-click labels – edit them"),
                tr("Ctrl+Shift+M – Markers  Ctrl+Shift+T – Sticker  Ctrl+Shift+I – Illustration"),
                tr("Ctrl+C / Ctrl+X / Ctrl+V – copy / cut / paste a topic with its subtopics (also between windows)"),
                tr("Ctrl+Shift+P – import another map into the selected topic (read-only, updated on opening)"),
                tr("Ctrl+Z / Ctrl+Y – Undo / Redo"),
                tr("Ctrl+wheel – zoom, wheel / drag background – pan"),
                tr("Drag a topic onto another – move it; far onto empty space – make it floating"),
                tr("Drop image files onto a topic – import as illustration")), ButtonType.OK));
        a.setHeaderText(tr("Keyboard & mouse"));
        a.initOwner(stage);
        a.showAndWait();
    }
}
