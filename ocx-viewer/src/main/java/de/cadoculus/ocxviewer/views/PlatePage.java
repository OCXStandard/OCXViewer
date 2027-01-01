/*
Copyright 2025 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.views;

import atlantafx.base.controls.Message;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.event.ThemeEvent;
import de.cadoculus.ocxviewer.geom.ContourRings;
import de.cadoculus.ocxviewer.geom.PlaneGeometry;
import de.cadoculus.ocxviewer.geom.PlateHoles;
import de.cadoculus.ocxviewer.geom.PlateOutline;
import de.cadoculus.ocxviewer.geom.PlatePenetrations;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.CSSUtil;
import javafx.application.Platform;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.DropShadow;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.FillRule;
import javafx.scene.text.TextAlignment;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignV;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.ArrayList;
import java.util.List;

/**
 * A page displaying information about a Plate.
 * The PlatePage is not intended to be navigated directly, but rather as a logical child.
 *
 * @author Carsten Zerbst
 */
public class PlatePage extends AbstractDataViewSubPage<Plate> {
    public static final String NAME = "Plate";
    private static final Logger LOG = LogManager.getLogger(PlatePage.class);
    /** Width in pixels kept free on both sides of the sketch, on the right for the coordinate system. */
    private static final double COSYS_SPACE = 100;

    private final Canvas canvas = new Canvas();
    private Pane drawingArea;
    private PlateOutline outline;
    /** The chained contour, in the order of the polylines of the outline. */
    private List<ContourRings.Loop> loops;
    private final CheckBox drawHoles = new CheckBox("Draw Holes");
    private final CheckBox drawPenetrations = new CheckBox("Draw Penetrations");
    private final Label note = new Label();
    private final VBox messages = new VBox(5);
    private final VBox holeContent = new VBox(5);
    private final VBox penetrationContent = new VBox(5);
    /** The results of the searches, null until they have run. */
    private List<PlateHoles.Hole> holes;
    /** The plate with the holes cut out, null if there is nothing to cut. */
    private List<List<Point2d>> cutRings;
    private List<PlatePenetrations.Found> penetrations;
    private int running;
    final LazySearch<PlateHoles.Result> holeSearch = new LazySearch<>(this::searchHoles, this::busy,
            this::showHoles, e -> failed("holes", holeContent, e));
    final LazySearch<List<PlatePenetrations.Found>> penetrationSearch = new LazySearch<>(this::searchPenetrations,
            this::busy, this::showPenetrations, e -> failed("penetrations", penetrationContent, e));
    private Color fillColour = Color.GREEN;
    private Color borderColour = Color.BLACK;
    private Color shadowColour = Color.GRAY;
    private Color penetrationColour = Color.RED;
    private double borderWidth = 1;
    private Color cosysColour = Color.BLUE;
    private Color textColour = Color.BLACK;
    // the transformation of the last repaint: drawing mm to canvas pixels
    private double scale = 1;
    private double offsetX;
    private double offsetY;

    public PlatePage(Plate plate, Page parent) {
        super(plate, parent, "Plate «" + plate.getId() + "»");

        // now we can build the page
        final var bcs = getBreadcrumbs();

        createTitle(bcs, getName(), "Information about an OCX Plate");

        GridPane gridPane = createDefaultGrid();
        setCenter(gridPane);

        int row = 0;

        var titelLabel = new Label("Identification");
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(titelLabel, 0, row++, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));

        // ocx:Name
        var label = new Label("Id");
        label.setTooltip(new Tooltip("The plate's Id"));
        gridPane.add(label, 0, row);
        var textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row);
        bindToBean(textField.textProperty(), plate, "id", String.class);

        label = new Label("Name");
        label.setTooltip(new Tooltip("The plate's name"));
        gridPane.add(label, 2, row);

        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 3, row++);
        bindToBean(textField.textProperty(), plate, "name", String.class);

        // ocx:Guid
        label = new Label("GUID");
        label.setTooltip(new Tooltip("The plate's GUID"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row);
        addCustomProperties(gridPane, row, 2);
        row++;
        bindToBean(textField.textProperty(), plate, "GUIDRef", String.class);
        row = addGuidCheck(gridPane, row, textField, plate.getGUIDRef());

        // the identification stays above the tabs, everything else moves into the tab Dimension
        var identification = gridPane;
        var identificationRows = row;
        gridPane = createDefaultGrid();
        row = 0;

        //
        // physical properties until 3.1.0, mass properties from 3.2.0
        //
        row = addMassProperties(gridPane, row, plate, "plate");


        //
        // Raw Material
        //
        titelLabel = new Label("Raw Material");
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(titelLabel, 0, row++, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));


        // a local dummy object prevents null pointer exceptions, the loaded model stays unchanged
        final org.ocx_schema.v3x.PlateMaterial plateMaterial = plate.getPlateMaterial() != null
                ? plate.getPlateMaterial() : new org.ocx_schema.v3x.PlateMaterial();
        if (plate.getPlateMaterial() == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No PlateMaterial found in Panel/PlateMaterial !",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);

            var warningIcon = new FontIcon(MaterialDesignA.ALERT);
            warningIcon.getStyleClass().add(Styles.WARNING);

            gridPane.add(warning, 0, row++, 4, 1);

        }

        label = new Label("Thickness");
        label.setTooltip(new Tooltip("The plate's thickness"));
        gridPane.add(label, 0, row);
        var group1 = createAndBind(plateMaterial.getThickness(), true);
        gridPane.add(group1, 1, row);


        label = new Label("Offset");
        label.setTooltip(new Tooltip("The plate's offset"));
        gridPane.add(label, 2, row);
        group1 = createAndBind(plate.getOffset(), true);
        gridPane.add(group1, 3, row++);

        // renewal thickness and voluntary thickness addition were added with 3.2.0
        if (isInSchema(PlateMaterialRefT.class, "renewalThickness")) {
            label = new Label("Renewal Thickness");
            label.setTooltip(new Tooltip("The thickness at which the plate must be renewed"));
            gridPane.add(label, 0, row);
            gridPane.add(createAndBind(plateMaterial.getRenewalThickness(), false), 1, row);

            label = new Label("Voluntary Thickness Addition");
            label.setTooltip(new Tooltip("Thickness voluntarily added by the owner or builder as extra margin against corrosion wastage, beyond what is required by the applicable rules"));
            gridPane.add(label, 2, row);
            gridPane.add(createAndBind(plateMaterial.getVoluntaryThicknessAddition(), false), 3, row++);
        }

        // the point on surface was added with 3.2.0
        if (isInSchema(Plate.class, "pointOnSurface")) {
            label = new Label("Point on Surface");
            label.setTooltip(new Tooltip("A point on the plate's surface, used to identify the plate's side of a trimmed surface"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, plate.getPointOnSurface(), false), 1, row++, 3, 1);
        }


        label = new Label("Material Quality");
        label.setTooltip(new Tooltip("The plate's material"));
        gridPane.add(label, 0, row);

        if (plateMaterial.getReferenced() != null) {
            var link = new Hyperlink("Material  «" + materialName(plateMaterial.getReferenced()) + "»");
            link.setTooltip(new Tooltip("Goto Material"));
            gridPane.add(link, 1, row++);
            link.setOnAction(e -> {
                var robert = new ArrayList<BreadcrumbRecord>(getBreadcrumbs());
                robert.add(new BreadcrumbRecord(plateMaterial.getReferenced().getId(), MaterialPage.class, null, plateMaterial.getReferenced()));

                var event = new SelectionEvent(robert);
                DefaultEventBus.getInstance().publish(event);
            });
        } else if (plateMaterial.getLocalRef() instanceof String) {
            var naLabel = new Label("failed to resolve local ref " + plateMaterial.getLocalRef() + " to Material.");
            naLabel.getStyleClass().add(Styles.WARNING);
            gridPane.add(naLabel, 1, row++);
        } else if (StringUtils.isNoneEmpty(plateMaterial.getGUIDRef())) {
            var naLabel = new Label("failed to resolve GUIDRef " + plateMaterial.getGUIDRef() + " to Material.");
            naLabel.getStyleClass().add(Styles.WARNING);
            gridPane.add(naLabel, 1, row++);
        } else {
            var naLabel = new Label("failed to resolve MaterialRef, not localRef or GUIDRef found");
            naLabel.getStyleClass().add(Styles.WARNING);
            gridPane.add(naLabel, 1, row++);
        }

        var dimensions = new ScrollPane(gridPane);
        dimensions.setFitToWidth(true);
        var sketch = createSketch();
        var tabs = new TabPane(new Tab("Sketch", sketch), new Tab("Dimension", dimensions),
                createSearchTab("CutBy", holeContent, holeSearch),
                createSearchTab("Penetration", penetrationContent, penetrationSearch));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        identification.add(tabs, 0, identificationRows, 4, 1);

        // the tabs get all the space left below the identification
        for (int r = 0; r < identificationRows; r++) {
            identification.getRowConstraints().add(new RowConstraints());
        }
        var tabRow = new RowConstraints();
        tabRow.setVgrow(Priority.ALWAYS);
        tabRow.setMinHeight(200);
        identification.getRowConstraints().add(tabRow);

        DefaultEventBus.getInstance().subscribe(ThemeEvent.class, event -> Platform.runLater(this::updateColors));
        updateColors();
    }

    private Node createSketch() {
        loadOutline();

        drawingArea = new Pane() {
            @Override
            protected void layoutChildren() {
                super.layoutChildren();
                resizeCanvas();
            }
        };
        // unmanaged: the canvas follows the size of its area and must not determine it
        canvas.setManaged(false);
        drawingArea.getChildren().add(canvas);
        drawingArea.setMinSize(200, 150);
        // colours can only be resolved in a scene, and the theme may have changed while not shown
        drawingArea.sceneProperty().addListener((observable, oldScene, newScene) -> Platform.runLater(this::updateColors));

        var position = new Label();
        position.setGraphic(new FontIcon(MaterialDesignV.VIDEO_3D));
        canvas.setCursor(Cursor.CROSSHAIR);
        canvas.setOnMouseMoved(event -> position.setText(positionAt(event.getX(), event.getY())));
        canvas.setOnMouseExited(event -> position.setText(""));

        drawHoles.selectedProperty().addListener((observable, oldValue, selected) -> {
            if (selected) {
                holeSearch.request();
            }
            repaint();
        });
        drawPenetrations.selectedProperty().addListener((observable, oldValue, selected) -> {
            if (selected) {
                penetrationSearch.request();
            }
            updateNote();
            repaint();
        });
        var options = new HBox(20, drawHoles, drawPenetrations, position, note);

        VBox.setVgrow(drawingArea, Priority.ALWAYS);
        return new VBox(5, messages, drawingArea, options);
    }

    /** The chained outer contour and its projection into the fitted plane. */
    private void loadOutline() {
        loops = PlateHoles.contour(WorkingContext.getInstance().getOcx(), getObject());
        outline = PlateOutline.of(loops.stream().map(ContourRings.Loop::points).toList()).orElse(null);
    }

    private Tab createSearchTab(String title, VBox content, LazySearch<?> search) {
        content.setPadding(new Insets(10));
        var scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        var tab = new Tab(title, scroll);
        tab.selectedProperty().addListener((observable, oldValue, selected) -> {
            if (selected) {
                search.request();
            }
        });
        return tab;
    }

    /** The wait cursor as long as any search runs. */
    private void busy(boolean started) {
        running += started ? 1 : -1;
        setCursor(running > 0 ? Cursor.WAIT : null);
        // the canvas has a cursor of its own
        canvas.setCursor(running > 0 ? Cursor.WAIT : Cursor.CROSSHAIR);
    }

    private void failed(String what, VBox content, Throwable failure) {
        LOG.error("failed to search the {} of plate {}", what, getObject().getId(), failure);
        var text = "The search for " + what + " failed: " + failure.getMessage();
        for (var box : List.of(content, messages)) {
            var message = new Message("Error", text, new FontIcon(MaterialDesignA.ALERT_CIRCLE));
            message.getStyleClass().add(Styles.DANGER);
            box.getChildren().add(message);
        }
    }

    private Panel panel() {
        var vessel = WorkingContext.getInstance().getVessel();
        return vessel == null ? null : vessel.getPanels().stream()
                .filter(panel -> panel.getComposedOf() != null
                        && panel.getComposedOf().getPlates().stream().anyMatch(plate -> plate == getObject()))
                .findFirst().orElse(null);
    }

    private PlateHoles.Result searchHoles() {
        return PlateHoles.find(WorkingContext.getInstance().getOcx(), getObject(), panel());
    }

    private List<PlatePenetrations.Found> searchPenetrations() {
        var vessel = WorkingContext.getInstance().getVessel();
        return vessel == null ? List.of() : PlatePenetrations.find(vessel, getObject());
    }

    private void showHoles(PlateHoles.Result result) {
        holes = result.holes();
        cutRings = holes.isEmpty() ? null : PlateHoles.cutOut(outline, loops,
                holes.stream().flatMap(hole -> hole.outline().stream()).toList()).orElse(null);
        if (result.approximate()) {
            var warning = new Message("Warning", "The plate is not nearly planar, the assignment of the panel's holes "
                    + "is approximate.", new FontIcon(MaterialDesignA.ALERT));
            warning.getStyleClass().add(Styles.WARNING);
            holeContent.getChildren().add(warning);
        }
        if (holes.isEmpty()) {
            holeContent.getChildren().add(new Label("No holes lie on this plate."));
        } else {
            holeContent.getChildren().add(PenetrationTable.searchable(holes, "search Hole by name",
                    (hole, wanted) -> PenetrationTable.contains(hole.name(), wanted)
                            || PenetrationTable.contains(hole.id(), wanted),
                    List.of(
                            PenetrationTable.column("Type", PlateHoles.Hole::type),
                            PenetrationTable.nodeColumn("ID", PlatePage::holeId,
                                    hole -> PenetrationTable.withText(hole.shape() == null ? new Label(holeId(hole))
                                            : createReferenceNode(hole.shape()), holeId(hole))),
                            PenetrationTable.column("Name", PlateHoles.Hole::name),
                            PenetrationTable.column("GUID", PlateHoles.Hole::guid),
                            PenetrationTable.column("Declared at", hole -> hole.atPlate() ? "Plate" : "Panel"),
                            PenetrationTable.column("Check", hole -> hole.verified() ? "" : "not checked")),
                    new int[]{110, 70, 90, 150, 80, 90}));
        }
        repaint();
    }

    /** The ID of the hole, that of its shape if the hole has none. */
    private static String holeId(PlateHoles.Hole hole) {
        return StringUtils.isEmpty(hole.id()) && hole.shape() != null ? hole.shape().getId() : hole.id();
    }

    /** A link to the page of the hole shape. */
    private Node createReferenceNode(Hole2D shape) {
        var link = new Hyperlink();
        link.setTooltip(new Tooltip("Goto Hole"));
        link.setOnAction(e -> DefaultEventBus.getInstance()
                .publish(new SelectionEvent(createBreadcrumbs(getBreadcrumbs(), shape))));
        return link;
    }

    private void showPenetrations(List<PlatePenetrations.Found> result) {
        penetrations = result;
        if (penetrations.isEmpty()) {
            penetrationContent.getChildren().add(new Label("No penetration references this plate."));
        } else {
            penetrationContent.getChildren().add(PenetrationTable.searchable(penetrations,
                    "search Penetration by name",
                    (found, wanted) -> PenetrationTable.contains(found.penetration().getName(), wanted)
                            || PenetrationTable.contains(found.penetration().getId(), wanted)
                            || PenetrationTable.contains(hostId(found), wanted),
                    List.of(
                            PenetrationTable.nodeColumn("Object", PlatePage::hostId,
                                    found -> link(hostId(found), found, false)),
                            PenetrationTable.nodeColumn("Penetration", found -> found.penetration().getId(),
                                    found -> link(found.penetration().getId(), found, true)),
                            PenetrationTable.column("Position",
                                    found -> ConnectionConfigurationTable.position(found.penetration().getPoint3D())),
                            PenetrationTable.column("Tightness", found -> found.penetration().getTightness()),
                            PenetrationTable.column("Slot", found -> slot(found) == null ? null
                                    : slot(found).getSlotType()),
                            PenetrationTable.column("Asym.", found -> slot(found) == null ? null
                                    : slot(found).isAsymmetric() ? "yes" : "no"),
                            PenetrationTable.quantityColumn("H [mm]", found -> slot(found) == null ? null
                                    : slot(found).getHeight()),
                            PenetrationTable.quantityColumn("W [mm]", found -> slot(found) == null ? null
                                    : slot(found).getWidth())),
                    new int[]{80, 90, 144, 80, 56, 54, 62, 68}));
        }
        updateNote();
        repaint();
    }

    private static SlotParameters slot(PlatePenetrations.Found found) {
        return found.penetration().getSlotParameters();
    }

    private static String hostId(PlatePenetrations.Found found) {
        return ((IdBaseT) found.host()).getId();
    }

    /** A link to the penetrating object, or to the page of the penetration below it. */
    private Node link(String text, PlatePenetrations.Found found, boolean toPenetration) {
        var link = new Hyperlink(text);
        link.setOnAction(e -> {
            var crumbs = new ArrayList<>(getBreadcrumbs());
            var host = found.host();
            crumbs.add(new BreadcrumbRecord(hostId(found),
                    host instanceof Stiffener ? StiffenerPage.class : PillarPage.class, null, (IdBaseT) host));
            if (toPenetration) {
                crumbs.add(new BreadcrumbRecord(found.penetration().getId(), PenetrationPage.class, null,
                        found.penetration()));
            }
            DefaultEventBus.getInstance().publish(new SelectionEvent(crumbs));
        });
        return link;
    }

    private void updateNote() {
        var missing = drawPenetrations.isSelected() && penetrations != null
                ? penetrations.stream().filter(found -> found.outline().isEmpty()).count() : 0;
        note.setText(missing == 0 ? "" : missing == 1 ? "1 penetration is not drawn."
                : missing + " penetrations are not drawn.");
    }

    private void resizeCanvas() {
        if (canvas.getWidth() != drawingArea.getWidth() || canvas.getHeight() != drawingArea.getHeight()) {
            canvas.setWidth(drawingArea.getWidth());
            canvas.setHeight(drawingArea.getHeight());
            repaint();
        }
    }

    private void updateColors() {
        if (WorkingContext.getInstance().getMainScene() != null) {
            var brackets = CSSUtil.lookup("brackets");
            fillColour = brackets.fill() != null ? brackets.fill() : fillColour;
            borderColour = brackets.colour1() != null ? brackets.colour1() : borderColour;
            shadowColour = brackets.colour2() != null ? brackets.colour2() : shadowColour;
            penetrationColour = brackets.colour3() != null ? brackets.colour3() : penetrationColour;
            cosysColour = brackets.colour4() != null ? brackets.colour4() : cosysColour;
            textColour = brackets.colour5() != null ? brackets.colour5() : textColour;
            borderWidth = Double.isNaN(brackets.width1()) ? borderWidth : brackets.width1();
        }
        repaint();
    }

    private void repaint() {
        var gc = canvas.getGraphicsContext2D();
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        gc.clearRect(0, 0, width, height);

        if (outline == null) {
            gc.setFill(textColour);
            gc.fillText("No 2D Geometry available for this Plate", 10, 20);
            return;
        }

        double minU = Double.MAX_VALUE, minV = Double.MAX_VALUE, maxU = -Double.MAX_VALUE, maxV = -Double.MAX_VALUE;
        for (var polyline : outline.polylines()) {
            for (var point : polyline) {
                minU = Math.min(minU, point.x);
                maxU = Math.max(maxU, point.x);
                minV = Math.min(minV, point.y);
                maxV = Math.max(maxV, point.y);
            }
        }
        // the margin at the right keeps the coordinate system free
        scale = Math.max(Math.min((width - 2 * COSYS_SPACE) / (maxU - minU), (height - 40) / (maxV - minV)), 1e-6);
        offsetX = width / 2 - scale * (minU + maxU) / 2;
        offsetY = height / 2 + scale * (minV + maxV) / 2;

        drawPlate(gc, Math.min(width, height) / 33);

        // closed holes are cut out of the plate, what cannot be cut is drawn as a line
        if (drawHoles.isSelected() && holes != null) {
            for (var hole : holes) {
                for (var loop : hole.outline()) {
                    if (cutRings == null || !loop.closed()) {
                        strokeModel(gc, loop.points(), cosysColour);
                    }
                }
            }
        }
        if (drawPenetrations.isSelected() && penetrations != null) {
            for (var found : penetrations) {
                strokeModel(gc, found.outline(), penetrationColour);
            }
        }

        drawCoordinateSystem(gc);
    }

    /** Filled with a shadow as the brackets, curves which do not close to a ring as lines only. */
    private void drawPlate(GraphicsContext gc, double shadow) {
        var dropShadow = new DropShadow();
        dropShadow.setOffsetX(shadow);
        dropShadow.setOffsetY(shadow);
        dropShadow.setColor(shadowColour);
        var cut = drawHoles.isSelected() && cutRings != null;
        if (cut) {
            // one path for all rings, so that fill, outline and shadow follow the holes
            gc.save();
            gc.setFillRule(FillRule.EVEN_ODD);
            gc.beginPath();
            for (var ring : cutRings) {
                trace(gc, ring);
                gc.closePath();
            }
            gc.setFill(fillColour);
            gc.setEffect(dropShadow);
            gc.fill();
            gc.setEffect(null);
            gc.setStroke(borderColour);
            gc.setLineWidth(borderWidth);
            gc.stroke();
            gc.restore();
        }
        for (int i = 0; i < loops.size(); i++) {
            if (cut && loops.get(i).closed()) {
                continue;
            }
            var polyline = outline.polylines().get(i);
            path(gc, polyline);
            if (loops.get(i).closed()) {
                gc.closePath();
                gc.setFill(fillColour);
                gc.setEffect(dropShadow);
                gc.fill();
                gc.setEffect(null);
                gc.setStroke(borderColour);
                gc.setLineWidth(borderWidth);
            } else {
                // the border colour is black, which would vanish on a dark background
                gc.setStroke(fillColour);
                gc.setLineWidth(2);
            }
            gc.stroke();
        }
    }

    private void strokeModel(GraphicsContext gc, List<Point3d> points, Color colour) {
        if (points.isEmpty()) {
            return;
        }
        path(gc, points.stream().map(outline::project).toList());
        gc.setStroke(colour);
        gc.setLineWidth(2);
        gc.stroke();
    }

    private void path(GraphicsContext gc, List<Point2d> polyline) {
        gc.beginPath();
        trace(gc, polyline);
    }

    /** Add the polyline to the current path. */
    private void trace(GraphicsContext gc, List<Point2d> polyline) {
        for (int i = 0; i < polyline.size(); i++) {
            double x = offsetX + scale * polyline.get(i).x;
            double y = offsetY - scale * polyline.get(i).y;
            if (i == 0) {
                gc.moveTo(x, y);
            } else {
                gc.lineTo(x, y);
            }
        }
    }

    /**
     * The two ship axes of the view in the lower right corner. The third one, closest to the plane normal, points
     * towards or away from the observer and is left out, on an inclined plate it would hide one of the others.
     */
    private void drawCoordinateSystem(GraphicsContext gc) {
        var start = new Point3d(canvas.getWidth() - COSYS_SPACE * 0.7, canvas.getHeight() - COSYS_SPACE / 2, 0);
        Vector3d[] axes = {PlaneGeometry.NORMAL_X, PlaneGeometry.NORMAL_Y, PlaneGeometry.NORMAL_Z};
        String[] names = {"X", "Y", "Z"};
        int towardsViewer = 0;
        for (int i = 1; i < axes.length; i++) {
            if (Math.abs(axes[i].dot(outline.normal())) > Math.abs(axes[towardsViewer].dot(outline.normal())) + 1e-9) {
                towardsViewer = i;
            }
        }
        gc.save();
        gc.setStroke(cosysColour);
        gc.setFill(cosysColour);
        gc.setLineWidth(3);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        for (int i = 0; i < axes.length; i++) {
            if (i == towardsViewer) {
                continue;
            }
            var direction = new Vector3d(axes[i].dot(outline.right()), -axes[i].dot(outline.up()), 0);
            direction.normalize();
            var tip = new Point3d();
            tip.scaleAdd(40, direction, start);
            gc.strokeLine(start.x, start.y, tip.x, tip.y);
            // the arrow head points along (x, -y) of the direction
            drawLineArrowHead(gc, tip, new Vector3d(direction.x, -direction.y, 0), 10, cosysColour, 3);
            gc.fillText(names[i], tip.x + 10 * direction.x, tip.y + 10 * direction.y);
        }
        gc.restore();
    }

    /** The model position of the point of the fitted plane under the mouse. */
    private String positionAt(double x, double y) {
        if (outline == null) {
            return "";
        }
        var position = new Point3d(outline.origin());
        position.scaleAdd((x - offsetX) / scale, outline.right(), position);
        position.scaleAdd((offsetY - y) / scale, outline.up(), position);
        return "( %.0f, %.0f, %.0f)".formatted(position.x, position.y, position.z);
    }

}
