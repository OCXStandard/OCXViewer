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
package de.cadoculus.ocxviewer.views;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Tweaks;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.NavigationEvent;
import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.models.PageRecord;
import de.cadoculus.ocxviewer.utils.NodeUtils;
import de.cadoculus.ocxviewer.utils.SchemaVersionHelper;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.*;
import org.ocx_schema.v3x.ClassCatalogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A tree view for navigating between pages.
 *
 * @author Carsten Zerbst
 */
public final class PageTree extends TreeView<PageRecord> {
    private static final Logger LOG = LogManager.getLogger(PageTree.class);

    private final static String BASE_DATA_GROUP = "Base Data";


    /**
     * An entry which is only shown if the loaded schema version contains the given field.
     */
    private record VersionedItem(Item parent, Item item, Class<?> clazz, String fieldName) {
    }

    private final List<VersionedItem> versionedItems = new ArrayList<>();

    public PageTree() {
        super();
        setId("pageTree");

        createTreeItems();

        getSelectionModel().selectedItemProperty().addListener((obs, old, val) -> {

            LOG.debug("Selected item: {}", val);

            if (silent || val == null) {
                return;
            }
            if (val.getValue().pageClass() == ClaudeEntry.class) {
                // the entry is an action: the shown page stays and so does its entry
                // the selection cannot be changed while it is being reported
                Platform.runLater(() -> {
                    select(old);
                    onClaude.run();
                });
                return;
            }
            DefaultEventBus.getInstance().publish(new NavigationEvent(val.getValue().pageClass()));

        });

        getStyleClass().addAll(Tweaks.EDGE_TO_EDGE);

        setShowRoot(false);

        setCellFactory(p -> new NavTreeCell());
    }

    /** Set while the selection is changed without navigating. */
    private boolean silent;
    private Runnable onClaude = () -> {
    };

    /** @param action opens the Claude pane, called when its entry is selected */
    public void setOnClaude(Runnable action) {
        onClaude = action;
    }

    private void select(TreeItem<PageRecord> item) {
        silent = true;
        try {
            if (item == null) {
                getSelectionModel().clearSelection();
            } else {
                getSelectionModel().select(item);
            }
        } finally {
            silent = false;
        }
    }

    /**
     * Select the entry of a page which is already shown, without navigating.
     *
     * @param pageClass the class of the tree page
     */
    public void showSelection(Class<? extends Page> pageClass) {
        findItem(getRoot(), pageClass).ifPresent(item -> {
            expandParents(item);
            select(item);
            scrollTo(Math.max(0, getRow(item) - 3));
        });
    }

    /**
     * @param title the title of an entry, case-insensitive
     * @return the page of the entry
     * @throws IllegalArgumentException if no page has this title
     */
    public Class<? extends Page> pageClassOf(String title) {
        var pages = new ArrayList<PageRecord>();
        collectPages(getRoot(), pages);
        return pages.stream().filter(page -> page.title().equalsIgnoreCase(title)).findFirst()
                .<Class<? extends Page>>map(PageRecord::pageClass)
                .orElseThrow(() -> new IllegalArgumentException("There is no page '" + title + "', known are "
                        + String.join(", ", pages.stream().map(PageRecord::title).toList())));
    }

    private void collectPages(TreeItem<PageRecord> node, List<PageRecord> pages) {
        var page = node.getValue();
        if (page != null && !page.isGroup() && page.pageClass() != null && page.pageClass() != ClaudeEntry.class) {
            pages.add(page);
        }
        node.getChildren().forEach(child -> collectPages(child, pages));
    }

    private void createTreeItems() {
        var root = Item.root();

        // ClassificationData, BuilderInformation, TonnageData , StatutoryData    ShipDesignation
        var fileGroup = Item.group(PageTree.BASE_DATA_GROUP, new FontIcon(MaterialDesignF.FERRY));
        root.getChildren().add(fileGroup);
        fileGroup.setExpanded(true);

        var headerItem = Item.page("Header", new FontIcon(MaterialDesignI.INFORMATION_OUTLINE), HeaderPage.class);
        fileGroup.getChildren().add(headerItem);
        fileGroup.getChildren().add(Item.page(ClassificationSocietyPage.NAME, new FontIcon(MaterialDesignA.ANCHOR), ClassificationSocietyPage.class));
        fileGroup.getChildren().add(Item.page(PrincipalParticularsPage.NAME, new FontIcon(MaterialDesignA.ARROW_LEFT_RIGHT), PrincipalParticularsPage.class));
        fileGroup.getChildren().add(Item.page(BuilderInformationPage.NAME, new FontIcon(MaterialDesignG.GANTRY_CRANE), BuilderInformationPage.class));
        fileGroup.getChildren().add(Item.page(VesselDataPage.NAME, new FontIcon(MaterialDesignS.SCRIPT_TEXT_OUTLINE), VesselDataPage.class));

        // Reference Surfaces and Grid
        var geomGroup = Item.group("Geometry", new FontIcon(MaterialDesignS.SHIP_WHEEL));
        root.getChildren().add(geomGroup);
        geomGroup.setExpanded(false);
        geomGroup.getChildren().add(Item.page("Tolerances", new FontIcon(MaterialDesignT.TILDE), TolerancesPage.class));
        geomGroup.getChildren().add(Item.page("Coordinate Systems", new FontIcon(MaterialDesignA.AXIS_ARROW), CoordinateSystemsPage.class));
        geomGroup.getChildren().add(Item.page("Reference Surfaces", new FontIcon(MaterialDesignL.LAYERS_TRIPLE_OUTLINE), ReferenceSurfacesPage.class));


        // DesignView
        root.getChildren().add(Item.page(DesignViewsPage.NAME, new FontIcon(MaterialDesignC.CAMERA_OUTLINE), DesignViewsPage.class));

        // Arrangements
        var arrangementsGroup = Item.group("Arrangements", new FontIcon(MaterialDesignF.FILE_TREE));
        root.getChildren().add(arrangementsGroup);
        arrangementsGroup.setExpanded(false);
        arrangementsGroup.getChildren().add(Item.page(ArrangementPage.NAME, new FontIcon(MaterialDesignC.CUBE_OUTLINE), ArrangementPage.class));

        // Equipments, a sibling of the Vessel in every supported schema version
        root.getChildren().add(Item.page(EquipmentsPage.NAME, new FontIcon(MaterialDesignS.SWITCH), EquipmentsPage.class));

        // Hull
        var hullGroup = Item.group("Hull Structure", new FontIcon(MaterialDesignG.GRID_LARGE));
        root.getChildren().add(hullGroup);
        hullGroup.setExpanded(true);
        hullGroup.getChildren().add(Item.page(PanelsPage.NAME, new FontIcon(MaterialDesignA.ALPHA_P), PanelsPage.class));
        hullGroup.getChildren().add(Item.page(PlatesPage.NAME, new FontIcon(MaterialDesignA.ALPHA_L), PlatesPage.class));
        hullGroup.getChildren().add(Item.page(StiffenersPage.NAME, new FontIcon(MaterialDesignA.ALPHA_S), StiffenersPage.class));
        hullGroup.getChildren().add(Item.page(EdgeReinforcementsPage.NAME, new FontIcon(MaterialDesignA.ALPHA_E), EdgeReinforcementsPage.class));
        hullGroup.getChildren().add(Item.page(BracketsPage.NAME, new FontIcon(MaterialDesignA.ALPHA_B), BracketsPage.class));
        hullGroup.getChildren().add(Item.page(PillarsPage.NAME, new FontIcon(MaterialDesignA.ALPHA_I), PillarsPage.class));

        //hullGroup.getChildren().add( Item.group("Members",new FontIcon(MaterialDesignB.BORDER_LEFT_VARIANT)));

        var catalogueGroup = Item.group("Catalogue", new FontIcon(MaterialDesignP.PACKAGE_VARIANT));
        root.getChildren().add(catalogueGroup);
        catalogueGroup.setExpanded(false);
        catalogueGroup.getChildren().add(Item.page("Materials", new FontIcon(MaterialDesignB.BLUR), MaterialCataloguePage.class));
        catalogueGroup.getChildren().add(Item.page("Holes", new FontIcon(MaterialDesignS.STRETCH_TO_PAGE_OUTLINE), HoleShapePage.class));
        catalogueGroup.getChildren().add(Item.page("Bar Sections", new FontIcon(MaterialDesignS.SHAPE_PLUS), BarSectionsPage.class));
        addVersioned(catalogueGroup, Item.page(BracketCataloguePage.NAME, new FontIcon(MaterialDesignV.VECTOR_TRIANGLE), BracketCataloguePage.class),
                ClassCatalogue.class, "bracketCatalogue");

        var unitsGroup = Item.group("Units", new FontIcon(MaterialDesignW.WEIGHT_KILOGRAM));
        root.getChildren().add(unitsGroup);
        unitsGroup.setExpanded(false);
        unitsGroup.getChildren().add(Item.page("Units", new FontIcon(MaterialDesignW.WEIGHT_KILOGRAM), UnitsPage.class));
        unitsGroup.getChildren().add(Item.page("Dimensions", new FontIcon(MaterialDesignW.WEIGHT_KILOGRAM), UnitDimensionsPage.class));

        var internalGroup = Item.group("Internal", new FontIcon(MaterialDesignE.EYE_OUTLINE));
        internalGroup.getChildren().add(Item.page(LogPage.NAME, new FontIcon(MaterialDesignC.COMMENT_TEXT_OUTLINE), LogPage.class));
        internalGroup.getChildren().add(Item.page(ClaudePane.NAME, new FontIcon(MaterialDesignR.ROBOT_OUTLINE), ClaudeEntry.class));
        root.getChildren().add(internalGroup);
        internalGroup.setExpanded(true);


        rootProperty().setValue(root);
    }

    private void addVersioned(Item parent, Item item, Class<?> clazz, String fieldName) {
        parent.getChildren().add(item);
        versionedItems.add(new VersionedItem(parent, item, clazz, fieldName));
    }

    /**
     * Show only the entries which are part of the schema version of the loaded file,
     * e.g. the bracket catalogue exists from 3.3.0 on. Call this whenever a file was loaded.
     *
     * @param version the schema version of the loaded file
     */
    public void updateForSchemaVersion(OCXSchemaVersion version) {
        for (var versioned : versionedItems) {
            var children = versioned.parent().getChildren();
            boolean show = SchemaVersionHelper.isInSchema(version, versioned.clazz(), versioned.fieldName());
            if (!show) {
                children.remove(versioned.item());
            } else if (!children.contains(versioned.item())) {
                // versioned entries are appended to their group, so the order of creation is kept
                children.add(versioned.item());
            }
        }
    }

    /**
     * Finds the tree item whose page class matches {@code pageClass}, selects it
     * in the tree and scrolls it into view.
     *
     * @param pageClass the page class to look for (e.g. {@code HeaderPage.class})
     * @return {@code true} if a matching item was found and selected
     */
    public boolean selectPage(Class<? extends Page> pageClass) {
        if (pageClass == null || getRoot() == null) {
            return false;
        }
        Optional<TreeItem<PageRecord>> found = findItem(getRoot(), pageClass);
        found.ifPresent(item -> {
            // Make sure parent groups are expanded so the item is reachable
            expandParents(item);
            int row = getRow(item);
            getSelectionModel().select(item);
            scrollTo(Math.max(0, row - 3));
        });
        return found.isPresent();
    }

    /** Recursively searches the subtree rooted at {@code node} for an item with the given page class. */
    private Optional<TreeItem<PageRecord>> findItem(TreeItem<PageRecord> node,
                                                     Class<? extends Page> pageClass) {
        if (node == null) {
            return Optional.empty();
        }
        PageRecord rec = node.getValue();
        if (rec != null && pageClass.equals(rec.pageClass())) {
            return Optional.of(node);
        }
        for (TreeItem<PageRecord> child : node.getChildren()) {
            Optional<TreeItem<PageRecord>> result = findItem(child, pageClass);
            if (result.isPresent()) {
                return result;
            }
        }
        return Optional.empty();
    }

    /** Expands all ancestor items of the given item so it becomes visible in the tree. */
    private void expandParents(TreeItem<PageRecord> item) {
        TreeItem<PageRecord> parent = item.getParent();
        while (parent != null && parent != getRoot()) {
            parent.setExpanded(true);
            parent = parent.getParent();
        }
    }

    /// ////////////////////////////////////////////////////////////////////////

    public static final class NavTreeCell extends TreeCell<PageRecord> {

        private static final PseudoClass GROUP = PseudoClass.getPseudoClass("group");

        private final HBox root;
        private final Label titleLabel;
        private final Node arrowIcon;
        //private final Label tagLabel;

        public NavTreeCell() {
            super();

            titleLabel = new Label();
            titleLabel.setGraphicTextGap(10);
            titleLabel.getStyleClass().add("title");

            arrowIcon = new FontIcon();
            arrowIcon.getStyleClass().add("arrow");

            root = new HBox();
            root.setAlignment(Pos.CENTER_LEFT);
            root.getChildren().setAll(titleLabel, new Spacer(), arrowIcon //, tagLabel
            );
            root.setCursor(Cursor.HAND);
            root.getStyleClass().add("container");
            root.setMaxWidth(450);

            root.setOnMouseClicked(e -> {
                if (!(getTreeItem() instanceof Item item)) {
                    return;
                }

                if (item.isGroup() && e.getButton() == MouseButton.PRIMARY) {
                    item.setExpanded(!item.isExpanded());
                    // scroll slightly above the target
                    getTreeView().scrollTo(getTreeView().getRow(item) - 10);
                }
            });

            getStyleClass().add("nav-tree-cell");
        }

        @Override
        protected void updateItem(PageRecord nav, boolean empty) {
            super.updateItem(nav, empty);

            if (nav == null || empty) {
                setGraphic(null);
                titleLabel.setText(null);
                titleLabel.setGraphic(null);
            } else {
                setGraphic(root);

                titleLabel.setText(nav.title());
                titleLabel.setGraphic(nav.graphic());

                pseudoClassStateChanged(GROUP, nav.isGroup());
                NodeUtils.toggleVisibility(arrowIcon, nav.isGroup());
            }
        }
    }

    public static final class Item extends TreeItem<PageRecord> {

        private final PageRecord record;

        private Item(PageRecord nav) {
            this.record = Objects.requireNonNull(nav, "nav");
            setValue(nav);
        }

        public boolean isGroup() {
            return record.isGroup();
        }

        public static Item root() {
            return new Item(PageRecord.ROOT);
        }

        public static Item group(String title, Node graphic) {
            return new Item(new PageRecord(title, graphic, null));
        }

        public static Item page(String title,
                                Node graphic,
                                Class<? extends Page> pageClass) {
            Objects.requireNonNull(pageClass, "pageClass");
            return new Item(new PageRecord(title, graphic, pageClass));
        }


    }
}
