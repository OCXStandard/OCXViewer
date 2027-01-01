/*
 * Copyright 2025 Carsten Zerbst
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cadoculus.ocxviewer;

import de.cadoculus.ocxviewer.views.BarSectionColours;
import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.Tweaks;
import de.cadoculus.ocxviewer.mcp.ModelGraph;
import de.cadoculus.ocxviewer.mcp.ModelGraphBuilder;
import de.cadoculus.ocxviewer.ui.ExitDialog;
import de.cadoculus.ocxviewer.ui.FxPageNavigator;
import de.cadoculus.ocxviewer.ui.McpController;
import de.cadoculus.ocxviewer.ui.McpMenu;
import de.cadoculus.ocxviewer.actions.*;
import de.cadoculus.ocxviewer.event.*;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.ui.PreferencesDialog;
import de.cadoculus.ocxviewer.views.*;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Orientation;
import javafx.fxml.FXML;
import javafx.scene.CacheHint;
import javafx.scene.Node;
import javafx.collections.ListChangeListener;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Constructor;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Deque;
import java.util.HashMap;
import java.util.Stack;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

public class MainController {

    private static final Logger LOG = LogManager.getLogger(MainController.class);
    /**
     * This map contains a lookup from the primary data views to an instance
     */
    private final HashMap<Class<? extends Page>, Page> pageClass2page = new HashMap<>();
    private final Stack<BreadcrumbRecord> pageStack = new Stack<>();
    /**
     * The maximum number of pages remembered for navigating forward again.
     */
    private static final int MAX_FORWARD_HISTORY = 10;
    /**
     * The pages left by navigating back, most recent first. Navigating forward returns to them,
     * any other navigation starts a new path and clears them.
     */
    private final Deque<BreadcrumbRecord> forwardHistory = new ArrayDeque<>();
    /**
     * The logo page shown at startup
     */
    @FXML
    public LogoPage logoPage;
    /* The main border is the central layout element in the UI.
     * In the beginning it contains only the logo page, later the navigation tree on the left and
     * the stack pane containing the data views on the right.
     */
    @FXML
    private BorderPane mainBorderPane;
    /**
     * The "Recently loaded ..." submenu of the file menu
     */
    @FXML
    private Menu recentFilesMenu;
    /**
     * The menu controlling the MCP server
     */
    @FXML
    private Menu mcpMenu;
    private McpController mcpController;
    /** Set while the application is being left, further requests are ignored. */
    private boolean exiting;
    /**
     * The stack pane containing the data views on the right side
     */
    private StackPane stackPane;
    /** Holds the stack pane and keeps pages from painting over the Claude pane below. */
    private StackPane dataPane;
    /** The pane running Claude and the split pane holding it, null while Claude is closed. */
    private ClaudePane claudePane;
    /** The graph for clicked references while the MCP server, which has its own, does not run. */
    private volatile ModelGraph linkGraph;
    private SplitPane claudeSplit;
    /** The position of the divider, kept while Claude is closed. */
    private double claudeDivider = 0.55;
    private static final double MIN_PART_HEIGHT = 160;
    private static final int PAGE_ANIMATION_MILLIS = 450;
    private boolean viewInitialized = false;
    private PageTree navigationTree;
    private Node savedLeft;
    private Node savedCenter;
    private boolean fullWindowPaneActive = false;
    /**
     * The page switch animation currently running, if any, and the cleanup completing it.
     */
    private Timeline runningTransition;
    private Runnable finishTransition;

    public MainController() {
        super();
    }

    @FXML
    public void initialize() {

        WorkingContext.getInstance().setMainController(this);

        mcpController = new McpController();
        mcpController.setNavigator(new FxPageNavigator(this::openPage));
        new McpMenu(mcpMenu, mcpController);

        // store last window size

        // register for navigation
        DefaultEventBus.getInstance().subscribe(OpenEvent.class, event -> initializeViews());

        DefaultEventBus.getInstance().subscribe(HotkeyEvent.class, this::handleHotkeyEvent);

        // keep the recently loaded files submenu in sync with the list
        var recentFiles = WorkingContext.getInstance().getRecentFiles().getFiles();
        recentFiles.addListener((ListChangeListener<File>) change -> updateRecentFilesMenu());
        updateRecentFilesMenu();

        // This is initialized here to start collecting log events when the user opens a file
        final LogPage logPage = new LogPage();
        pageClass2page.put(LogPage.class, logPage);

    }

    /**
     * Exit the application on the user's request. While Claude or the MCP server are running the user is asked
     * first, unless they chose not to be asked again. Claude is closed before the application ends.
     */
    public void requestExit() {
        if (exiting) {
            return;
        }
        exiting = true;
        var claude = claudePane;
        boolean claudeRunning = claude != null && claude.isClaudeRunning();
        boolean serverRunning = isServerRunning();

        var preferences = WorkingContext.getInstance().getPreferences();
        if ((claudeRunning || serverRunning) && preferences.getBoolean(WorkingContext.PREF_CONFIRM_EXIT, true)) {
            var answer = ExitDialog.ask(claudeRunning, serverRunning);
            if (!answer.exit()) {
                exiting = false;
                return;
            }
            if (answer.neverAsk()) {
                preferences.putBoolean(WorkingContext.PREF_CONFIRM_EXIT, false);
                try {
                    preferences.flush();
                } catch (BackingStoreException e) {
                    LOG.warn("failed to flush preferences", e);
                }
            }
        }

        if (claudeRunning) {
            ExitDialog.showClosingClaude();
            claude.quitClaude().whenComplete((done, error) -> Platform.runLater(this::exitNow));
        } else {
            exitNow();
        }
    }

    private void exitNow() {
        storeSize();
        shutdown();
        Platform.exit();
        System.exit(0);
    }

    /**
     * Release the resources which have to be closed when the application exits.
     */
    public void shutdown() {
        if (claudePane != null) {
            claudePane.shutdown();
        }
        mcpController.shutdown();
    }

    private boolean isServerRunning() {
        var phase = mcpController.statusProperty().get().phase();
        return phase == McpController.Phase.RUNNING || phase == McpController.Phase.STARTING;
    }

    /** Show the Claude pane below the data pages, or give it the focus if it is shown. */
    public void openClaude() {
        if (claudePane == null) {
            claudePane = new ClaudePane(mcpController, this::hideClaude, this::currentGraph, this::openElement);
            // the space around the pane, like the one the stack pane leaves around a data page
            var claudeArea = new StackPane(claudePane);
            claudeArea.setId("claudeArea");
            claudeArea.setMinHeight(MIN_PART_HEIGHT);
            setDataCenter(null);
            var split = new SplitPane(dataPane, claudeArea);
            split.setId("claudeSplit");
            split.setOrientation(Orientation.VERTICAL);
            split.setDividerPositions(claudeDivider);
            claudeSplit = split;
            setDataCenter(split);
        }
        claudePane.focus();
    }

    /** Claude was stopped or has ended: show the data pages alone again. */
    private void hideClaude() {
        // while the application is exiting the layout stays as it is
        if (claudePane == null || exiting) {
            return;
        }
        claudeDivider = claudeSplit.getDividerPositions()[0];
        claudePane.shutdown();
        setDataCenter(null);
        claudeSplit.getItems().clear();
        claudeSplit = null;
        claudePane = null;
        setDataCenter(dataPane);
    }

    /** @return the graph of the open model, if one was built, else null. Called on any thread. */
    private ModelGraph currentGraph() {
        var ocx = WorkingContext.getInstance().getOcx();
        var served = mcpController.graph();
        if (served != null && served.model() == ocx) {
            return served;
        }
        var own = linkGraph;
        return own != null && own.model() == ocx ? own : null;
    }

    /** Show the page of a node, as clicked in the terminal of the Claude pane. */
    private void openElement(String nodeId) {
        var graph = currentGraph();
        if (graph == null) {
            var context = WorkingContext.getInstance();
            if (context.getOcx() == null) {
                throw new IllegalStateException("No file is open.");
            }
            graph = ModelGraphBuilder.build(context.getOcx(), context.getOCXFile().getName(),
                    context.getSchemaVersion());
            linkGraph = graph;
        }
        if (graph.node(nodeId) == null) {
            throw new IllegalArgumentException("There is no such element in the open model.");
        }
        openPage(graph, nodeId, null);
    }

    /** Set what is right of the navigation tree, also while a full window pane hides it. */
    private void setDataCenter(Node node) {
        if (fullWindowPaneActive) {
            savedCenter = node;
        } else {
            mainBorderPane.setCenter(node);
        }
    }

    /**
     * Open a page on behalf of an MCP client, on the JavaFX thread.
     *
     * @param model  the graph the client knows
     * @param nodeId the node to show, or null
     * @param page   the title of a tree entry, if no node is given
     * @return the title of the opened page
     */
    private String openPage(ModelGraph model, String nodeId, String page) {
        if (!viewInitialized || model.model() != WorkingContext.getInstance().getOcx()) {
            throw new IllegalStateException("The model handle is outdated, call list_models.");
        }
        List<BreadcrumbRecord> path;
        if (nodeId != null) {
            path = PagePaths.forNode(model, nodeId);
        } else {
            var pageClass = navigationTree.pageClassOf(page);
            path = List.of(new BreadcrumbRecord(page, pageClass, null, null));
        }
        restoreMainView();
        boolean terminalFocused = claudePane != null && claudePane.hasTerminalFocus();

        var previousStack = new ArrayList<>(pageStack);
        var previousForward = new ArrayList<>(forwardHistory);
        boolean opened;
        try {
            opened = selectObjects(new SelectionEvent(path));
        } catch (RuntimeException e) {
            LOG.warn("failed to open {}", path, e);
            opened = false;
        }
        if (!opened) {
            // back to what was shown before
            pageStack.clear();
            previousStack.forEach(pageStack::push);
            forwardHistory.clear();
            previousForward.forEach(forwardHistory::addLast);
            switchToPage((BorderPane) pageStack.peek().page());
        }
        navigationTree.showSelection(pageStack.getFirst().page().getClass());
        if (terminalFocused) {
            // some pages ask for the focus when they appear
            var refocus = claudePane;
            var delay = new PauseTransition(Duration.millis(PAGE_ANIMATION_MILLIS + 100));
            delay.setOnFinished(event -> refocus.focusTerminal());
            delay.play();
        }
        if (!opened) {
            throw new IllegalStateException("The page could not be opened, see the log of the viewer.");
        }
        // the name of an element page contains the ID of the element
        return pageStack.peek().page().getName();
    }

    /** @return the controller of the application's MCP server */
    public McpController getMcpController() {
        return mcpController;
    }

    /**
     * Rebuild the "Recently loaded ..." submenu: the file name as text, the complete path as tooltip.
     */
    private void updateRecentFilesMenu() {
        var recentFiles = WorkingContext.getInstance().getRecentFiles().getFiles();
        recentFilesMenu.getItems().clear();
        for (File file : recentFiles) {
            // a plain MenuItem has no tooltip, so a label carries the name and the tooltip
            var label = new Label(file.getName());
            label.setTooltip(new Tooltip(file.getAbsolutePath()));
            label.setMaxWidth(Double.MAX_VALUE);
            var item = new CustomMenuItem(label);
            item.setOnAction(event -> new OpenAction().openRecent(file));
            recentFilesMenu.getItems().add(item);
        }
        recentFilesMenu.setDisable(recentFiles.isEmpty());
    }

    private void storeSize()  {
        Preferences preferences = WorkingContext.getInstance().getPreferences();

       var  width = (int) mainBorderPane.getWidth();
       var height = (int)mainBorderPane.getHeight();

        preferences.putInt(WorkingContext.PREF_WINDOW_WIDTH, width);
        preferences.putInt(WorkingContext.PREF_WINDOW_HEIGHT, height);

        try {
            preferences.flush();
        } catch (BackingStoreException e) {
            LOG.warn("failed to flush preferences", e);
        }
    }

    /**
     * Generic handler for hotkey events
     * @param event the event to handle
     */
    private void handleHotkeyEvent(HotkeyEvent event) {
        LOG.debug("Hotkey event: {}", event);

        if (NavigateBackAction.KEYS.equals(event.getKeys())) {
            navigateBack();
        } else if (NavigateForwardAction.KEYS.equals(event.getKeys())) {
            navigateForward();
        }
    }

    /**
     * Go back to the previous page of the current path and remember the page left for navigating forward.
     */
    private void navigateBack() {
        LOG.debug("current page stack {}", pageStack);
        if (pageStack.size() <= 1) {
            LOG.debug("no page to navigate back to");
            return;
        }
        final BreadcrumbRecord popped = pageStack.pop();
        popped.page().beforeHide();
        LOG.debug("popped page {}", popped.page());
        popped.page().afterHide();

        forwardHistory.push(popped);
        while (forwardHistory.size() > MAX_FORWARD_HISTORY) {
            forwardHistory.removeLast();
        }

        pageStack.peek().page().beforeShow();
        switchToPage((BorderPane) pageStack.peek().page());
        pageStack.peek().page().afterShow();
    }

    /**
     * Return to the page most recently left by navigating back, i.e. follow the previously used path again.
     */
    private void navigateForward() {
        if (forwardHistory.isEmpty() || pageStack.isEmpty()) {
            LOG.debug("no page to navigate forward to");
            return;
        }
        final BreadcrumbRecord next = forwardHistory.pop();
        LOG.debug("navigate forward to {}", next);

        final Page current = pageStack.peek().page();
        current.beforeHide();
        current.afterHide();

        pageStack.push(next);
        next.page().beforeShow();
        switchToPage((BorderPane) next.page());
        next.page().afterShow();
    }

    /**
     * This method is called when the data view should be initialized.
     */
    private void initializeViews() {

        if (!viewInitialized) {
            // run this only once
            // The tree on the left side of the application
            ScrollPane navigationTreeScrollPane = new ScrollPane();
            navigationTreeScrollPane.setId("navigationTreeScrollPane");

            navigationTreeScrollPane.setFitToWidth(true);
            navigationTreeScrollPane.setFitToHeight(true);
            navigationTreeScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            navigationTreeScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

            mainBorderPane.setLeft(navigationTreeScrollPane);

            navigationTree = new PageTree();
            navigationTreeScrollPane.setContent(navigationTree);

            stackPane = new StackPane();
            stackPane.setId("mainStackPane");
            stackPane.setMinHeight(0);
            dataPane = new StackPane(stackPane);
            dataPane.setMinHeight(MIN_PART_HEIGHT);
            var clip = new Rectangle();
            clip.widthProperty().bind(dataPane.widthProperty());
            clip.heightProperty().bind(dataPane.heightProperty());
            dataPane.setClip(clip);
            mainBorderPane.setCenter(dataPane);
            navigationTree.setOnClaude(this::openClaude);

            // a full window pane (schema / schematron check) shown before the first file was opened
            // is replaced by the views set above, so there is nothing left to restore
            savedLeft = null;
            savedCenter = null;
            fullWindowPaneActive = false;

            var logPage = (BorderPane) pageClass2page.get(LogPage.class);
            logPage.setMinHeight(0);
            stackPane.getChildren().add(logPage);

            DefaultEventBus.getInstance().subscribe(NavigationEvent.class, this::switchPages);
            DefaultEventBus.getInstance().subscribe(SelectionEvent.class, this::selectObjects);

            go(WorkingContext.getInstance().darkModeProperty().get());
            viewInitialized = true;
        }
        // this is called on every file open
        navigationTree.updateForSchemaVersion(WorkingContext.getInstance().getSchemaVersion());
        initializeDataViews();
    }

    /**
     * This method is called when a selection event is received.
     * This opens the path associated with the event, keeping existing pages if possible.
     *
     * @param event the selection event
     */
    private boolean selectObjects(SelectionEvent event) {
        LOG.debug("Navigation event: {}", event);

        if ( event.getBreadcrumbs().isEmpty()) {
            LOG.warn("No breadcrumbs in selection event");
            return false;
        }
        // a new path was chosen, the pages left by navigating back are no longer on it
        forwardHistory.clear();

        // TODO: check existing path, e.g. panels/panel/stiffener pages and clean up if needed
        LOG.debug("compare existing {} with target path {}", pageStack, event.getBreadcrumbs());

        Page lastPage = null;
        int lastMatchingIndex = -1;
        boolean complete = true;
        for (int i = 0; i < event.getBreadcrumbs().size(); i++) {
            var trgtBC = event.getBreadcrumbs().get(i);

            if (i < pageStack.size()) {
                var existBC = pageStack.get(i);
                LOG.debug("#{}: compare stack {}/{} vs. target {}/{}", i,
                        existBC.name(), existBC.object(), trgtBC.name(), trgtBC.object());
                var found = false;

                if (trgtBC.page() != null && trgtBC.page().equals(existBC.page())) {
                    // path already exists and page matches
                    if (trgtBC.object() == null) {
                        // no object expected and page matches
                        found = true;
                    } else if (AbstractDataViewSubPage.class.isAssignableFrom(existBC.pageClazz()) &&
                            trgtBC.object().equals(((AbstractDataViewSubPage) existBC.page()).getObject())) {
                        // ok, object expected
                        found = true;
                    }
                } else if (trgtBC.pageClazz() == existBC.pageClazz()) {
                    // same page class, check object, but not instantiated yet
                    break;
                }

                if (found) {
                    lastMatchingIndex = i;
                    lastPage = existBC.page();
                } else {
                    LOG.warn("#{}: failed to compare stack {} vs. target {}", i, existBC, trgtBC);
                    break;
                }
            } else {
                break;
            }
        }

        LOG.debug("found common path up to index {}", lastMatchingIndex);
        while (pageStack.size() > lastMatchingIndex + 1) {
            final BreadcrumbRecord popped = pageStack.pop();
            LOG.debug("pop existing breadcrumb {}", popped);
        }
        LOG.debug("remaining page stack {}", pageStack);


        // now create new pages if needed
        for (int i = lastMatchingIndex + 1; i < event.getBreadcrumbs().size(); i++) {
            var parentPage = pageStack.isEmpty() ? null : pageStack.peek().page();
            var trgtBC = event.getBreadcrumbs().get(i);
            LOG.debug("#{}: target breadcrumb {}", i, trgtBC);
            LOG.debug("    stack {}", pageStack);

            Page newPage = null;

            // Should not happen, but check anyway
            if (trgtBC.page() != null) {
                LOG.warn("got a target path at #{} with prefilled page {}", i, trgtBC);
                lastPage = trgtBC.page();
                continue;
            }

            if (AbstractDataViewSubPage.class.isAssignableFrom(trgtBC.pageClazz())) {
                // need to create a new page for the object
                Class<? extends Page> pageClass = trgtBC.pageClazz();

                Constructor constructor = null;
                for (Constructor<?> cstr : pageClass.getConstructors()) {
                    LOG.debug("found constructor {} with params {}", cstr, cstr.getParameterTypes());
                    constructor = cstr;
                }
                // now instantiate the sub page
                try {
                    newPage = (Page) constructor.newInstance(trgtBC.object(), parentPage);
                    LOG.debug("created a new sub page {} for {}", newPage, trgtBC.object());
                } catch (Exception exp) {
                    LOG.error("Error creating sub page for trgtBC {}", trgtBC, exp);

                    complete = false;
                    break;
                }
            } else if (AbstractDataViewPage.class.isAssignableFrom(trgtBC.pageClazz())) {
                // reuse existing page or create a new one
                // switchPages starts a new path: it resets the page stack and pushes the page's breadcrumb itself
                var event2 = new NavigationEvent(trgtBC.pageClazz());
                this.switchPages(event2);
                newPage = pageClass2page.get(trgtBC.pageClazz());
                if (newPage == null) {
                    // the log page is shown instead
                    return false;
                }
                LOG.debug("switched to a new page {} of type {}", newPage, trgtBC.pageClazz());
                lastPage = newPage;
                continue;
            } else {
                LOG.error("expect a page class extending AbstractDataViewSubPage for target Breadcrump {}, got {}", trgtBC, trgtBC.pageClazz());
                complete = false;
                break;
            }
            // now update the bookkeeping
            var resBC = new BreadcrumbRecord(newPage.getName(), newPage.getClass(), newPage, trgtBC.object());
            pageStack.push(resBC);
            lastPage = newPage;
        }

        LOG.debug("finished updateing page stack {}", pageStack);
        if (lastPage != null) {
            switchToPage((BorderPane) lastPage);
        } else {
            LOG.error("no last page created for target breadcrumbs {}", event.getBreadcrumbs());
            complete = false;
        }
        return complete;
    }

    /**
     * This method is called when a navigation event is received.
     * This opens the main page associated with the event.
     * The current page(path) is discarded and replaced with the new page/path.
     *
     * @param event the navigation event
     * @deprecated replace by selection event handling
     */
    //TODO: replace by selection event handling
    @Deprecated
    private void switchPages(NavigationEvent event) {

        LOG.debug("Navigation event: {}", event);
        if (event.getPage() == null) {
            // this is a selection event on a group node
            return;
        }
        // a new path is started, the pages left by navigating back are no longer on it
        forwardHistory.clear();

        AbstractDataViewPage existing = (AbstractDataViewPage) pageClass2page.get(event.getPage());
        AbstractDataViewPage newPage = null;
        if (existing == null) {
            // Lazy loading of pages
            LOG.debug("Creating page {}", event.getPage());

            try {
                newPage = (AbstractDataViewPage) event.getPage().getConstructor().newInstance();
                pageClass2page.put((Class<? extends Page>) newPage.getClass(), (Page) newPage);
            } catch (Exception exp) {
                LOG.error("Error creating page", exp);
                LOG.warn("no page registered for {}", event.getPage());
                LOG.warn("    pages {}", pageClass2page.keySet());

                switchPages(new NavigationEvent(LogPage.class));
                return;

            }
        } else {
            LOG.debug("use existing page {}", existing);
            newPage = existing;
        }

        BorderPane paneToAdd = existing != null ? existing : newPage;

        // clean up a path off sub-pages
        while (!pageStack.isEmpty()) {
            final BreadcrumbRecord popped = pageStack.pop();
            LOG.debug("pop existing trgtBC {}", popped);
        }
        pageStack.push(newPage.getBreadcrumbs().getFirst());

        switchToPage((BorderPane) paneToAdd);
    }


    /**
     * Shows the given pane in the full main window, hiding the navigation tree
     * and the current data view until {@link #restoreMainView()} is called.
     *
     * @param pane the pane to show
     * @return true if the pane was shown
     */
    public boolean showFullWindowPane(Node pane) {
        if (!fullWindowPaneActive) {
            savedLeft = mainBorderPane.getLeft();
            savedCenter = mainBorderPane.getCenter();
            fullWindowPaneActive = true;
        }
        mainBorderPane.setLeft(null);
        mainBorderPane.setCenter(pane);
        return true;
    }

    /**
     * Restores the navigation tree and data view hidden by {@link #showFullWindowPane(Node)}.
     */
    public void restoreMainView() {
        if (!fullWindowPaneActive) {
            return;
        }
        mainBorderPane.setLeft(savedLeft);
        mainBorderPane.setCenter(savedCenter);
        savedLeft = null;
        savedCenter = null;
        fullWindowPaneActive = false;
    }

    /**
     * This method switches the visible page in the stack pane with an animation.
     * A page flies in from the left over the current one. When going back to a parent page, the current page
     * instead flies out to the left and uncovers the parent page lying behind it.
     * It does not handle the path in the page stack.
     *
     * @param paneToAdd the page to add
     */
    private void switchToPage(BorderPane paneToAdd) {

        // a page switch still animating (e.g. fast back/forward) is completed first,
        // otherwise its outgoing page would still be a child of the stack pane
        if (runningTransition != null) {
            runningTransition.stop();
            finishTransition.run();
        }

        ((Page) paneToAdd).beforeShow();
        // with Claude open a page gets only part of the height, its content has to shrink instead of being cut off
        paneToAdd.setMinHeight(0);
        // a form cannot shrink, it would be painted over the title of the page, so it scrolls instead
        if (paneToAdd.getCenter() instanceof GridPane form) {
            var scroll = new ScrollPane(form);
            scroll.setFitToWidth(true);
            scroll.setFitToHeight(true);
            scroll.getStyleClass().add(Tweaks.EDGE_TO_EDGE);
            paneToAdd.setCenter(scroll);
        }

        var paneToRemove = stackPane.getChildren().isEmpty() ? null : stackPane.getChildren().get(0);
        LOG.debug("pane to add {}, remove {}", paneToAdd, paneToRemove);

        if (paneToRemove != null && paneToRemove.equals(paneToAdd)) {
            LOG.debug("same page, no switch needed");
            return;
        }

        Rectangle clipRect = null;
        if (paneToRemove != null) {

            ((Page) paneToRemove).beforeHide();

            var bounds = paneToRemove.getBoundsInParent();
            //LOG.error("bounds {}", bounds);
            clipRect = new Rectangle();
            clipRect.setX(bounds.getMinX());
            clipRect.setY(bounds.getMinY());
            clipRect.setWidth(bounds.getWidth());
            clipRect.setHeight(bounds.getHeight());

            //LOG.info("clip rect {}", clipRect);

            stackPane.setClip(clipRect);
        }

        // the parent page is already there in the background, only the page on top of it moves
        final boolean backToParent = paneToRemove != null && isParentPage((Page) paneToAdd, (Page) paneToRemove);
        final Node movingPane = backToParent ? paneToRemove : paneToAdd;
        final double outside = -stackPane.getWidth();

        movingPane.setTranslateX(backToParent ? 0 : outside);
        // the page is moved as a bitmap, so its controls are not redrawn in every frame
        final boolean cached = movingPane.isCache();
        final CacheHint cacheHint = movingPane.getCacheHint();
        movingPane.setCache(true);
        movingPane.setCacheHint(CacheHint.SPEED);
        if (backToParent) {
            stackPane.getChildren().addFirst(paneToAdd);
        } else {
            stackPane.getChildren().add(paneToAdd);
        }


        var movePane = new KeyValue(movingPane.translateXProperty(), backToParent ? outside : 0, Interpolator.EASE_BOTH);
        //var moveClip = new KeyValue(clipRect.translateXProperty(), 0, Interpolator.EASE_IN);
        //var reduceClip = new KeyValue(clipRect.widthProperty(), 0, Interpolator.EASE_IN);
        var keyFrame = new KeyFrame(Duration.millis(PAGE_ANIMATION_MILLIS), movePane);
        var timeline = new Timeline(keyFrame);
        finishTransition = () -> {
            runningTransition = null;
            finishTransition = null;
            if (paneToRemove != null) {
                stackPane.getChildren().remove(paneToRemove);
                ((Page) paneToRemove).afterHide();
                ((Page) paneToAdd).afterShow();
            }
            stackPane.setClip(null);
            // pages are reused, so the moved one has to be reset
            movingPane.setCache(cached);
            movingPane.setCacheHint(cacheHint);
            movingPane.setTranslateX(0);
        };
        timeline.setOnFinished(evt -> {
            if (runningTransition == timeline) {
                finishTransition.run();
            }
        });

        runningTransition = timeline;
        timeline.play();


    }

    /**
     * Check whether a page is one of the parents of another page, i.e. is found further up in its breadcrumbs.
     *
     * @param candidate the possible parent page
     * @param page      the page whose path is checked
     * @return true if candidate is a parent of page
     */
    private static boolean isParentPage(Page candidate, Page page) {
        // compare by identity, the equals method of sub pages compares the shown objects
        return candidate != page && page.getBreadcrumbs().stream().anyMatch(crumb -> crumb.page() == candidate);
    }

    private void initializeDataViews() {

        // get rid of all pages with binding to previous loaded models

        // raise the log page
        switchPages(new NavigationEvent(LogPage.class));

        // the log does not depend on the loaded model
        var pagesToRemove = pageClass2page.keySet().stream()
                .filter(clazz -> LogPage.class != clazz).collect(Collectors.toSet());
        pagesToRemove.forEach(c -> {
            if (c != LogPage.class) {
                final Page page = pageClass2page.get(c);
                page.beforeHide();
                page.beforeClose();
                pageClass2page.remove(c);
            }
        });

        // Now the pages on the right
        navigationTree.selectPage(HeaderPage.class);
//        final HeaderPage headerPage = new HeaderPage();
//        pageClass2page.put(HeaderPage.class, headerPage);
//        this.switchPages(new NavigationEvent(HeaderPage.class));


    }

    //
    // This should become more elegant, e.g. by using a central action dispatcher and static Action.Keys instead of hardcoded action handlers in the controller.
    //

    // The actions from the menu bar, all directed to the event bus
    public void help(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(HelpAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void about(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(AboutAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void exit(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(ExitAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void open(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(OpenAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void navigateBack(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(NavigateBackAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void navigateForward(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(NavigateForwardAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }


    public void schemaCheck(ActionEvent actionEvent) {

        var hke = new HotkeyEvent(SchemaCheckAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void schematronCheck(ActionEvent actionEvent) {
        var hke = new HotkeyEvent(SchematronAction.KEYS);
        DefaultEventBus.getInstance().publish(hke);
    }

    public void preferences(ActionEvent actionEvent) {
        var context = WorkingContext.getInstance();
        var owner = context.getMainScene() != null ? context.getMainScene().getWindow() : null;
        new PreferencesDialog(owner, context.getNavigatorPreferences(), context.getClaudePreferences(),
                context.getDrawingPreferences())
                .showAndWait();
    }

    public void switchUIMode(ActionEvent actionEvent) {
        boolean dark = !WorkingContext.getInstance().darkModeProperty().get();
        go(dark);
    }

    private void go(boolean dark) {

        String css = "";
        if (dark) {
            Application.setUserAgentStylesheet(new CupertinoDark().getUserAgentStylesheet());
            css = this.getClass().getResource("dark.css").toExternalForm();
        } else {
            Application.setUserAgentStylesheet(new CupertinoLight().getUserAgentStylesheet());
            css = this.getClass().getResource("light.css").toExternalForm();
        }

        WorkingContext.getInstance().getMainScene().getStylesheets().clear();
        WorkingContext.getInstance().getMainScene().getStylesheets().add(css);
        WorkingContext.getInstance().darkModeProperty().set(dark);

        // before the event, the pages repaint with the new colours
        BarSectionColours.reload();
        var event = new ThemeEvent(ThemeEvent.EventType.THEME_CHANGE);
        DefaultEventBus.getInstance().publish(event);
    }



}