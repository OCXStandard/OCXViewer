/*
 * Copyright 2026 Carsten Zerbst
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

import atlantafx.base.controls.Message;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.event.ThemeEvent;
import de.cadoculus.ocxviewer.geom.ContourRings;
import de.cadoculus.ocxviewer.geom.GeomHelper;
import de.cadoculus.ocxviewer.geom.PlateHoles;
import de.cadoculus.ocxviewer.geom.SectionOutline;
import de.cadoculus.ocxviewer.geom.SlotDimensions;
import de.cadoculus.ocxviewer.geom.SlotOutline;
import de.cadoculus.ocxviewer.geom.StiffenerEndCutGeometry;
import de.cadoculus.ocxviewer.models.SectionType;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.Paint;
import javafx.scene.text.TextAlignment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point2d;
import javax.vecmath.Vector2d;
import javax.vecmath.Vector3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * A penetration of a stiffener or pillar, reached from the page of its host.
 *
 * @author Carsten Zerbst
 */
public class PenetrationPage extends AbstractDataViewSubPage<Penetration> {

    private static final Logger LOG = LogManager.getLogger(PenetrationPage.class);

    private final Canvas canvas = new Canvas();

    /** Holds the canvas and gives it its size. */
    private final Pane drawingArea = new Pane() {
        @Override
        protected void layoutChildren() {
            resizeCanvas(getWidth(), getHeight());
        }
    };

    // invisible regions, styled with the colour variables of the theme so that these can be read back
    private final Region panelProbe = colorProbe("-color-success-2");
    private final Region outlineProbe = colorProbe("-color-base-7");
    private final Region dimensionProbe = colorProbe("-color-base-7");
    private final Region textProbe = colorProbe("-color-fg-default");
    private final Region cosysProbe = colorProbe("-color-accent-fg");
    private final Region collarProbe = colorProbe("-color-danger-emphasis");

    private Paint panelColor = Color.LIGHTGREEN;
    private Paint outlineColor = Color.DARKSLATEGRAY;
    private Paint dimensionLineColor = Color.GRAY;
    private Paint textColor = Color.BLACK;
    private Paint cosysColor = Color.STEELBLUE;
    private Paint collarColor = Color.RED;

    // the cross section is painted as on the BarSectionPage
    private ImagePattern barPattern = BarSectionColours.hatch();
    private Color barContourColor = BarSectionColours.contour();
    /** Green stripes running the other way, for the plate at the footpoint. */
    private final ImagePattern platePattern = ProfileHatch.create(Color.GREEN, Color.WHITE, Color.LIGHTGRAY, true);

    // what is to be drawn
    private final BarSection section;
    /** The outline of the section in mm, its footpoint at (0, 0); empty if unknown. */
    private final SectionOutline profile;
    private final Vector3d webDirection;
    private final Vector3d flangeDirection;
    /** The slot to cut into the penetrated plate, null if none can be drawn. */
    private final SlotOutline.Slot slot;
    /** Web and flange in the drawing, upright if the orientation is unknown. */
    private final SectionAxes axes;
    /** The collar plates in the drawing, in mm around the footpoint. */
    private final List<List<Point2d>> collars = new ArrayList<>();
    private SlotDimensions dimensions;
    /** The errors and warnings above the canvas. */
    private final VBox messages = new VBox(5);

    public PenetrationPage(Penetration penetration, Page parent) {
        super(penetration, parent, "Penetration «" + penetration.getId() + "»");

        createTitle(getBreadcrumbs(), getName(), "Information about an OCX Penetration");

        var host = parent instanceof AbstractDataViewSubPage<?> page ? page.getObject() : null;
        TraceLineT traceLine = null;
        List<Inclination> inclinations = List.of();
        Stiffener stiffener = host instanceof Stiffener ? (Stiffener) host : null;
        PillarT pillar = host instanceof PillarT ? (PillarT) host : null;
        SectionRef sectionRef = null;
        Vector3d web = null;
        Vector3d flange = null;

        if (stiffener != null) {
            sectionRef = stiffener.getSectionRef();
            traceLine = stiffener.getTraceLine();
            inclinations = stiffener.getInclinations();
            try {
                web = GeomHelper.getWebDirectionAt(stiffener, penetration.getPoint3D());
                flange = GeomHelper.getFlangeDirectionAt(stiffener, penetration.getPoint3D());
            } catch (IllegalArgumentException e) {
                addError("The web and flange direction are unknown: " + e.getMessage() + ".");
            }
        } else if (pillar != null) {
            sectionRef = pillar.getSectionRef();
            traceLine = pillar.getTraceLine();
            inclinations = pillar.getInclinations();
            //TODO: implement for pillar
            web = new Vector3d(1,0,0);
            flange = new Vector3d(0,1,0);
        }
        section = sectionRef != null && sectionRef.getReferenced() instanceof BarSection bar ? bar : null;
        webDirection = web;
        flangeDirection = flange;
        profile = section == null ? new SectionOutline(List.of()) : SectionOutline.of(section);
        if (profile.isEmpty()) {
            addError("The cross section cannot be drawn, it is user defined, unresolved or incomplete.");
        }
        var oriented = web == null || flange == null ? null : SectionAxes.of(web, flange);
        if (!profile.isEmpty() && oriented == null) {
            addWarning("The orientation of the profile is unknown, it is drawn upright.");
        }
        axes = oriented == null ? SectionAxes.UPRIGHT : oriented;
        slot = profile.isEmpty() ? null : SlotOutline.check(penetration.getSlotParameters(), this::addWarning, this::addError);

        // check the slot dimensions against the profile dimensions, if known
        if (section != null) {
            if (BarSectionPage.getWidth(section) > getSlotWidth(slot)) {
                addWarning("The profile width %.1f mm exceeds the slots width %.1f mm.".formatted(BarSectionPage.getWidth(section), getSlotWidth(slot)));
            }
            if (BarSectionPage.getHeight(section) > getSlotHeight(slot)) {
                addWarning("The profile height %.1f mm exceeds the slots height %.1f mm.".formatted(BarSectionPage.getHeight(section), getSlotHeight(slot)));
            }
        }

        addCollars(penetration);

        // unmanaged: the canvas follows the size of its area and must not determine it
        canvas.setManaged(false);
        drawingArea.getChildren().addAll(panelProbe, outlineProbe, dimensionProbe, textProbe, cosysProbe,
                collarProbe, canvas);
        drawingArea.setMinSize(400, 300);

        VBox.setVgrow(drawingArea, Priority.ALWAYS);
        var tabs = new TabPane(new Tab("Sketch", new VBox(5, messages, drawingArea)),
                new Tab("Dimension", new ScrollPane(createDimensionTab(section))));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        var content = new VBox(10, createIdentification(), tabs);
        content.setPadding(new Insets(0, 10, 10, 10));
        setCenter(content);

        // theme changes: the new stylesheet is applied after the event, so read the colours later
        DefaultEventBus.getInstance().subscribe(ThemeEvent.class, event -> Platform.runLater(this::updateColors));
        // colours can only be resolved in a scene, and the theme may have changed while not shown
        drawingArea.sceneProperty().addListener((observable, oldScene, newScene) -> Platform.runLater(this::updateColors));
    }

    private double getSlotWidth(SlotOutline.Slot slot) {
        return slot != null && slot.width() > 0 ? slot.width() : Double.NaN;
    }

    private double getSlotHeight(SlotOutline.Slot slot) {
        return slot != null && slot.height() > 0 ? slot.height() : Double.NaN;
    }

    /** Show a warning above the canvas. */
    private void addWarning(String text) {
        messages.getChildren().add(warning(text));
    }

    /** Show an error above the canvas. */
    private void addError(String text) {
        var message = new Message("Error", text, new FontIcon(MaterialDesignA.ALERT_CIRCLE));
        message.getStyleClass().add(Styles.DANGER);
        messages.getChildren().add(message);
    }

    /** The collar plates of the lug plate references, and where all dimensions attach. */
    private void addCollars(Penetration penetration) {
        var parameters = penetration.getSlotParameters();
        var lugs = new ArrayList<SlotDimensions.Lug>();
        if (parameters != null && !profile.isEmpty()) {
            for (var reference : parameters.getLugPlateReves()) {
                var lug = new SlotDimensions.Lug(StiffenerEndCutGeometry.length(reference.getConnectionLength()),
                        StiffenerEndCutGeometry.length(reference.getDistanceAbove()));
                lugs.add(lug);
                var target = reference.getLocalRef() instanceof Plate local ? local : reference.getReferenced();
                var contour = target instanceof Plate plate ? projectContour(plate, penetration.getPoint3D())
                        : List.<Point2d>of();
                if (contour.isEmpty()) {
                    var name = target instanceof Plate plate ? "«" + plate.getId() + "»" : "which is unresolved";
                    contour = collarRectangle(lug);
                    addWarning("The collar plate %s has no usable contour%s.".formatted(name,
                            contour.isEmpty() ? " and no connection length, it is not drawn"
                                    : ", a rectangle is drawn"));
                }
                if (!contour.isEmpty()) {
                    collars.add(contour);
                }
            }
        }
        dimensions = profile.isEmpty() ? null : SlotDimensions.of(slot, parameters, profile, lugs);
    }

    /** @return the outer contour of the plate seen from the footpoint, empty if it cannot be placed */
    private List<Point2d> projectContour(Plate plate, Point3DT footpoint) {
        if (axes.right() == null || footpoint == null) {
            return List.of();
        }
        try {
            var origin = UnitHelper.toDefaultUnit(footpoint);
            return PlateHoles.contour(WorkingContext.getInstance().getOcx(), plate).stream()
                    .filter(ContourRings.Loop::closed)
                    .max(Comparator.comparingInt(loop -> loop.points().size()))
                    .map(loop -> loop.points().stream().map(point -> {
                        var offset = new Vector3d();
                        offset.sub(point, origin);
                        return new Point2d(offset.dot(axes.right()), offset.dot(axes.up()));
                    }).toList())
                    .orElse(List.of());
        } catch (RuntimeException e) {
            LOG.warn("cannot draw the contour of collar plate {}", plate.getId(), e);
            return List.of();
        }
    }

    /** @return a rectangle from the web to beyond the slot, empty without a connection length */
    private List<Point2d> collarRectangle(SlotDimensions.Lug lug) {
        if (!(lug.connection() > 0)) {
            return List.of();
        }
        var span = profile.span(profile.height() / 2);
        var face = span == null ? profile.maxU() : span[1];
        var right = slot == null ? profile.maxU() + 30
                : SlotOutline.edge(slot, profile).stream().mapToDouble(p -> p.x).max().orElse(face) + 0.2 * slot.width();
        var bottom = lug.above() > 0 ? lug.above() : 0;
        var top = bottom + lug.connection();
        return Stream.of(new Point2d(face, bottom), new Point2d(right, bottom), new Point2d(right, top),
                new Point2d(face, top)).map(axes::toView).toList();
    }

    /** Size change, called by the layout: adjust the canvas and repaint. The colours stay as they are. */
    private void resizeCanvas(double width, double height) {
        if (width == canvas.getWidth() && height == canvas.getHeight()) {
            return;
        }
        canvas.setWidth(width);
        canvas.setHeight(height);
        repaint();
    }

    /** Theme change: read the colours of the current theme and repaint. The size stays as it is. */
    private void updateColors() {
        panelColor = paint(panelProbe, panelColor);
        outlineColor = paint(outlineProbe, outlineColor);
        dimensionLineColor = paint(dimensionProbe, dimensionLineColor);
        textColor = paint(textProbe, textColor);
        cosysColor = paint(cosysProbe, cosysColor);
        collarColor = paint(collarProbe, collarColor);
        barContourColor = BarSectionColours.contour();
        barPattern = BarSectionColours.hatch();
        repaint();
    }

    private void repaint() {
        var width = canvas.getWidth();
        var height = canvas.getHeight();
        var gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, width, height);
        if (width <= 100 || height <= 100) {
            return;
        }

        drawProfile(gc, width, height);
        gc.setStroke(cosysColor);
        gc.strokeLine(width / 2, height / 2, width / 2 + 50, height / 2);
        gc.strokeLine(width / 2, height / 2, width / 2, height / 2 - 50);
    }

    /** Paint the cross-section, turned into web and flange direction, its footpoint in the centre of the canvas. */
    private void drawProfile(GraphicsContext gc, double width, double height) {
        if (profile.isEmpty()) {
            return;
        }
        var edge = slot == null ? List.<Point2d>of() : SlotOutline.edge(slot, profile).stream().map(axes::toView).toList();
        // the edge has to run along the baseline of the penetrated plate, mirrored sections turn it around
        if (!edge.isEmpty() && (edge.getLast().x - edge.getFirst().x) * axes.web().y
                - (edge.getLast().y - edge.getFirst().y) * axes.web().x < 0) {
            edge = edge.reversed();
        }
        var contours = profile.contours().stream()
                .map(contour -> contour.stream().map(axes::toView).toList())
                .toList();

        // the footpoint stays in the centre, so the farthest point of profile and slot decides about the scale
        var all = Stream.of(contours, collars, List.of(edge))
                .flatMap(List::stream).flatMap(List::stream).toList();
        var reachX = all.stream().mapToDouble(p -> Math.abs(p.x)).max().orElse(0);
        var reachY = all.stream().mapToDouble(p -> Math.abs(p.y)).max().orElse(0);
        // room for the dimensions, two steps more for each collar plate
        var margin = Math.min(100 + 56.0 * collars.size(), Math.min(width, height) / 4);
        var scale = Math.min((width / 2 - margin) / reachX, (height / 2 - margin) / reachY);

        // the penetrated plate, drawn first as it lies behind everything else
        var parameters = object.getSlotParameters();
        var covered = List.<List<Point2D>>of();
        var slotHeight = parameters == null ? Double.NaN : StiffenerEndCutGeometry.length(parameters.getHeight());
        if (slotHeight > 0) {
            var plateHeight = 1.5 * slotHeight;
            // it has to fit as well
            var square = new Point2d(axes.web().y, -axes.web().x);
            scale = Math.min(scale, reach(square, width / 2 - 50, height / 2 - 50) / plateHeight);
            covered = drawPenetratedPlate(gc, width, height, axes.web(), plateHeight * scale, edge, scale);
        }
        drawPlate(gc, width, height, axes.web(), 2 * flangeThickness(section) * scale);

        gc.save();
        gc.setFill(barPattern);
        gc.setStroke(barContourColor);
        gc.setLineWidth(2);
        gc.beginPath();
        for (var contour : contours) {
            for (int i = 0; i < contour.size(); i++) {
                var x = width / 2 + contour.get(i).x * scale;
                var y = height / 2 - contour.get(i).y * scale;
                if (i == 0) {
                    gc.moveTo(x, y);
                } else {
                    gc.lineTo(x, y);
                }
            }
            gc.closePath();
        }
        gc.fill();
        gc.stroke();
        gc.restore();

        drawCollars(gc, width, height, scale, covered);
        drawDimensions(gc, width, height, scale);
        if (axes.view() != null) {
            gc.setFill(textColor);
            gc.setTextAlign(TextAlignment.LEFT);
            gc.fillText(axes.view(), 10, 20);
        }
    }

    /** The collar plates, and on top of them the covered sides of the slot, dashed. */
    private void drawCollars(GraphicsContext gc, double width, double height, double scale,
                             List<List<Point2D>> covered) {
        gc.save();
        var area = panelColor instanceof Color color ? color.deriveColor(0, 1, 0.8, 0.5) : Color.rgb(128, 128, 128, 0.5);
        for (var collar : collars) {
            var x = collar.stream().mapToDouble(p -> width / 2 + p.x * scale).toArray();
            var y = collar.stream().mapToDouble(p -> height / 2 - p.y * scale).toArray();
            gc.setFill(area);
            gc.fillPolygon(x, y, x.length);
            gc.setStroke(collarColor);
            gc.setLineWidth(1.5);
            gc.strokePolygon(x, y, x.length);
        }
        gc.setStroke(outlineColor);
        gc.setLineWidth(1);
        gc.setLineDashes(6, 4);
        for (var line : covered) {
            gc.strokePolyline(line.stream().mapToDouble(Point2D::getX).toArray(),
                    line.stream().mapToDouble(Point2D::getY).toArray(), line.size());
        }
        gc.restore();
    }

    private void drawDimensions(GraphicsContext gc, double width, double height, double scale) {
        if (dimensions == null) {
            return;
        }
        Function<Point2d, Point2D> place = point -> {
            var view = axes.toView(point);
            return new Point2D(width / 2 + view.x * scale, height / 2 - view.y * scale);
        };
        gc.save();
        gc.setStroke(dimensionLineColor);
        gc.setFill(dimensionLineColor);
        gc.setLineWidth(1);
        for (var dimension : dimensions.linear()) {
            var out = axes.toView(dimension.out());
            var offset = new Point2D(out.x, -out.y).normalize().multiply(28.0 * dimension.level());
            DimensionPainter.linear(gc, place.apply(dimension.from()), place.apply(dimension.baseFrom()).add(offset),
                    place.apply(dimension.to()), place.apply(dimension.baseTo()).add(offset), dimension.label());
        }
        for (var radius : dimensions.radii()) {
            DimensionPainter.radius(gc, place.apply(radius.centre()), place.apply(radius.onArc()), radius.label());
        }
        gc.restore();
    }

    /** Paint the plate the profile passes through, see {@link #penetratedPlate}. */
    private List<List<Point2D>> drawPenetratedPlate(GraphicsContext gc, double width, double height, Point2d web, double plateHeight,
                                     List<Point2d> slotEdge, double scale) {
        // the same seed every time, so the outline does not change while resizing
        var corners = penetratedPlate(web, width / 2 - 50, height / 2 - 50, plateHeight,
                Math.min(width, height) / 50, new Random(1));
        // the slot is part of the baseline, between its two ends
        var edge = slotEdge.stream().map(p -> new Point2d(p.x * scale, p.y * scale)).toList();
        corners.addAll(1, edge);
        var x = corners.stream().mapToDouble(p -> width / 2 + p.x).toArray();
        var y = corners.stream().mapToDouble(p -> height / 2 - p.y).toArray();
        gc.save();
        gc.setFill(panelColor);
        gc.fillPolygon(x, y, x.length);
        gc.setStroke(outlineColor);
        gc.setLineWidth(1);
        // sides of the slot behind a collar plate are left out here and drawn dashed later
        var covered = new ArrayList<List<Point2D>>();
        List<Point2D> dashed = null;
        for (int i = 0; i < x.length; i++) {
            var next = (i + 1) % x.length;
            var middle = new Point2d((x[i] + x[next] - width) / 2 / scale, (height - y[i] - y[next]) / 2 / scale);
            if (i >= 1 && i < edge.size() && collars.stream().anyMatch(collar -> inside(collar, middle))) {
                if (dashed == null) {
                    dashed = new ArrayList<>(List.of(new Point2D(x[i], y[i])));
                    covered.add(dashed);
                }
                dashed.add(new Point2D(x[next], y[next]));
            } else {
                dashed = null;
                gc.strokeLine(x[i], y[i], x[next], y[next]);
            }
        }
        gc.restore();
        return covered;
    }

    /** @return whether the point lies inside the polygon, even-odd rule */
    private static boolean inside(List<Point2d> polygon, Point2d point) {
        var inside = false;
        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            var a = polygon.get(i);
            var b = polygon.get(j);
            if ((a.y > point.y) != (b.y > point.y) && point.x < a.x + (point.y - a.y) / (b.y - a.y) * (b.x - a.x)) {
                inside = !inside;
            }
        }
        return inside;
    }

    /**
     * The penetrated plate: its straight baseline runs through the footpoint as long as the plate band, the sides
     * follow the web direction and, like the far side, are wiggly as on the {@link HoleShapePage}.
     *
     * @param web         the web direction in the drawing, y upwards
     * @param halfWidth   the room to the left and right of the footpoint
     * @param halfHeight  the room above and below the footpoint
     * @param plateHeight the extent from the baseline in web direction
     * @param wiggle      the largest deviation from the straight line
     * @return the corners relative to the footpoint, y upwards, the two of the baseline first
     */
    static List<Point2d> penetratedPlate(Point2d web, double halfWidth, double halfHeight, double plateHeight,
                                         double wiggle, Random random) {
        var up = new Vector2d(web);
        up.normalize();
        var along = new Vector2d(up.y, -up.x);
        var reach = reach(web, halfWidth, halfHeight);
        // in (along, up), as fractions of reach and plate height
        double[][] outline = {{-1, 0}, {1, 0},
                {1, 0.33}, {1, 0.66}, {1, 1}, {0.66, 1}, {0.33, 1}, {0, 1},
                {-0.33, 1}, {-0.66, 1}, {-1, 1}, {-1, 0.66}, {-1, 0.33}};
        var corners = new ArrayList<Point2d>();
        for (var point : outline) {
            var a = point[0] * reach;
            var h = point[1] * plateHeight;
            if (point[1] > 0) {
                a += (random.nextDouble() - 0.5) * wiggle;
                h += (random.nextDouble() - 0.5) * wiggle;
            }
            corners.add(new Point2d(a * along.x + h * up.x, a * along.y + h * up.y));
        }
        return corners;
    }

    /** @return half the length of a line square to the web through the footpoint, as long as the room allows */
    private static double reach(Point2d web, double halfWidth, double halfHeight) {
        var length = Math.hypot(web.x, web.y);
        return Math.min(halfWidth / Math.abs(web.y / length), halfHeight / Math.abs(web.x / length));
    }

    /** Paint the plate the profile stands on, see {@link #plateBand}. */
    private void drawPlate(GraphicsContext gc, double width, double height, Point2d web, double thickness) {
        var corners = plateBand(web, width / 2 - 50, height / 2 - 50, thickness);
        var x = corners.stream().mapToDouble(p -> width / 2 + p.x).toArray();
        var y = corners.stream().mapToDouble(p -> height / 2 - p.y).toArray();
        gc.save();
        gc.setFill(platePattern);
        gc.fillPolygon(x, y, x.length);
        gc.setStroke(outlineColor);
        gc.setLineWidth(2);
        gc.strokePolygon(x, y, x.length);
        gc.restore();
    }

    /**
     * The band of the plate: one edge runs through the footpoint square to the web, the height of the band goes
     * against the web direction. So it never meets the profile, which lies to the web side of the footpoint.
     *
     * @param web        the web direction in the drawing, y upwards
     * @param halfWidth  the room to the left and right of the footpoint
     * @param halfHeight the room above and below the footpoint
     * @param thickness  the height of the band
     * @return the corners relative to the footpoint, y upwards
     */
    static List<Point2d> plateBand(Point2d web, double halfWidth, double halfHeight, double thickness) {
        var up = new Vector2d(web);
        up.normalize();
        var along = new Vector2d(up.y, -up.x);
        var reach = reach(web, halfWidth, halfHeight);
        var corners = new ArrayList<Point2d>();
        for (var corner : new double[][]{{-reach, 0}, {reach, 0}, {reach, -thickness}, {-reach, -thickness}}) {
            corners.add(new Point2d(corner[0] * along.x + corner[1] * up.x, corner[0] * along.y + corner[1] * up.y));
        }
        return corners;
    }

    /**
     * @return the flange thickness of the section in mm. Sections without a flange give their web or wall thickness,
     * solid ones without any of these 10 mm.
     */
    private static double flangeThickness(BarSection section) {
        var thickness = StiffenerEndCutGeometry.length(switch (SectionType.getType(section)) {
            case L_BAR -> section.getLBar().getFlangeThickness();
            case L_BAR_OF -> section.getLBarOF().getFlangeThickness();
            case L_BAR_OW -> section.getLBarOW().getFlangeThickness();
            case T_BAR -> section.getTBar().getFlangeThickness();
            case I_BAR -> section.getIBar().getFlangeThickness();
            case U_BAR -> section.getUBar().getFlangeThickness();
            case Z_BAR -> section.getZBar().getFlangeThickness();
            case BULB_FLAT -> section.getBulbFlat().getWebThickness();
            case FLAT_BAR -> section.getFlatBar().getWidth();
            case TUBE -> section.getTube().getThickness();
            case RECTANGULAR_TUBE -> section.getRectangularTube().getThickness();
            default -> null;
        });
        return thickness > 0 ? thickness : 10;
    }

    /**
     * The axes of the section in the drawing, x to the right and y upwards. The host is seen in the standard view
     * closest to its run:
     * <ul>
     * <li>along X from fore: port to the right, Z upwards</li>
     * <li>along Y from starboard: fore to the right, Z upwards</li>
     * <li>along Z from top: fore to the right, port upwards</li>
     * </ul>
     *
     * @param flange the direction of the section u axis
     * @param web    the direction of the section v axis
     */
    record SectionAxes(Point2d flange, Point2d web, Vector3d right, Vector3d up, String view) {

        /** Flange to the right and web upwards, for an unknown orientation. */
        static final SectionAxes UPRIGHT = new SectionAxes(new Point2d(1, 0), new Point2d(0, 1), null, null, null);

        /** @return the axes, null if web and flange direction are parallel */
        static SectionAxes of(Vector3d web, Vector3d flange) {
            var view = new Vector3d();
            view.cross(web, flange);
            if (view.length() < 1e-6) {
                return null;
            }
            view.normalize();
            var x = Math.abs(view.x);
            var y = Math.abs(view.y);
            var z = Math.abs(view.z);
            var alongX = x >= y && x >= z;
            var alongY = !alongX && y >= z;
            // view points from the eye into the drawing: aft from fore, to port from starboard, downwards from top
            if (alongX ? view.x > 0 : alongY ? view.y < 0 : view.z > 0) {
                view.negate();
            }
            var up = alongX || alongY ? new Vector3d(0, 0, 1) : new Vector3d(0, 1, 0);
            var along = new Vector3d(view);
            along.scale(up.dot(view));
            up.sub(along);
            up.normalize();
            var right = new Vector3d();
            right.cross(view, up);
            return new SectionAxes(new Point2d(flange.dot(right), flange.dot(up)),
                    new Point2d(web.dot(right), web.dot(up)), right, up,
                    alongX ? "from fore" : alongY ? "from starboard" : "from top");
        }

        /** @return the place of a point (u, v) of the section */
        Point2d toView(Point2d point) {
            return new Point2d(point.x * flange.x + point.y * web.x, point.x * flange.y + point.y * web.y);
        }
    }

    private static Region colorProbe(String color) {
        var probe = new Region();
        probe.setStyle("-fx-background-color: " + color + ";");
        probe.setVisible(false);
        probe.setManaged(false);
        return probe;
    }

    private static Paint paint(Region probe, Paint fallback) {
        probe.applyCss();
        var background = probe.getBackground();
        return background == null || background.getFills().isEmpty() ? fallback : background.getFills().getFirst().getFill();
    }

    private static Node warning(String text) {
        var message = new Message("Warning", text, new FontIcon(MaterialDesignA.ALERT));
        message.getStyleClass().add(Styles.WARNING);
        return message;
    }

    private GridPane createIdentification() {
        var grid = createDefaultGrid();
        int row = 0;
        row = add(grid, row, "Id", readOnlyText(object.getId()), "Name", readOnlyText(object.getName()));
        grid.add(new Label("Description"), 0, row);
        grid.add(readOnlyText(object.getDescription() != null ? object.getDescription() : "not given"), 1, row++, 3, 1);
        var slot = object.getSlotParameters();
        row = add(grid, row,
                "Slot Type", readOnlyText(slot != null && slot.getSlotType() != null ? slot.getSlotType() : "not given"),
                "Asymmetric", readOnlyText(slot == null ? "not given" : slot.isAsymmetric() ? "yes" : "no"));
        row = add(grid, row, "Position", readOnlyText(ConnectionConfigurationTable.position(object.getPoint3D())),
                "Tightness", readOnlyText(object.getTightness()));
        row = add(grid, row, "Host", hostLink(), "Plate", createReferenceNode(object.getPlateRef(), "Plate"));

        // bracket, web stiffener and further referenced objects
        var connection = ConnectionConfigurationTable.row(object);
        var others = connection.connected().stream().filter(r -> r.ref() != object.getPlateRef()).toList();
        if (!connection.type().isEmpty() || !others.isEmpty()) {
            var references = new VBox(2);
            for (var list : List.of(connection.brackets(), connection.webStiffeners(), others)) {
                list.forEach(r -> references.getChildren().add(createReferenceNode(r.ref(), r.type())));
            }
            row = add(grid, row, "Connection", readOnlyText(connection.type().isEmpty() ? "not given" : connection.type()),
                    "Connected", references);
        }
        addCustomProperties(grid, row, 0);
        return grid;
    }

    private static int add(GridPane grid, int row, String name, Node value, String secondName, Node secondValue) {
        grid.add(new Label(name), 0, row);
        grid.add(value, 1, row);
        grid.add(new Label(secondName), 2, row);
        grid.add(secondValue, 3, row);
        return row + 1;
    }

    private Node hostLink() {
        var breadcrumbs = getParentPage().getBreadcrumbs();
        var link = new Hyperlink(getParentPage().getName());
        link.setOnAction(e -> DefaultEventBus.getInstance()
                .publish(new SelectionEvent(new ArrayList<>(breadcrumbs))));
        return link;
    }

    private Node createDimensionTab(BarSection section) {
        var column = new VBox(10);
        column.setPadding(new Insets(10));
        var slot = object.getSlotParameters();
        if (slot == null) {
            column.getChildren().add(warning("No slot parameters are given."));
            return column;
        }
        var grid = createDefaultGrid();
        column.getChildren().add(grid);
        int row = 0;
        row = add(grid, row, "Height", createAndBind(slot.getHeight(), false),
                "Width", createAndBind(slot.getWidth(), false));
        row = add(grid, row, "Upper Radius", createAndBind(slot.getUpperRadius(), false),
                "Lower Radius", createAndBind(slot.getLowerRadius(), false));
        grid.add(new Label("Connection Length"), 0, row);
        grid.add(createAndBind(slot.getConnectionLength(), false), 1, row);

        if (!slot.getLugPlateReves().isEmpty()) {
            var title = new Label("Lug Plates");
            title.getStyleClass().add(Styles.TITLE_4);
            var table = LugPlateTable.create(slot.getLugPlateReves(), this::createReferenceNode);
            column.getChildren().addAll(title, table);
        }
        return column;
    }
}
