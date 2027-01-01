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

import de.cadoculus.ocxviewer.geom.CurveGeometry;
import de.cadoculus.ocxviewer.geom.GeometryQuality;
import de.cadoculus.ocxviewer.geom.PenetrationView;
import de.cadoculus.ocxviewer.geom.SectionOutline;
import de.cadoculus.ocxviewer.geom.SlotShape;
import de.cadoculus.ocxviewer.geom.StiffenerEndCutGeometry;
import de.cadoculus.ocxviewer.models.SectionType;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.FillRule;
import javafx.scene.text.TextAlignment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * The drawing of a penetration seen along its stiffener or pillar: the profile, the supporting plate, the penetrated
 * plate with its slot and the collar plates.
 *
 * @author Carsten Zerbst
 */
class PenetrationSketch extends Pane {

    private static final Logger LOG = LogManager.getLogger(PenetrationSketch.class);
    /** The irregular outer edge of the penetrated plate, in fractions of its half width and height. */
    private static final double[][] PLATE_EDGE = {{1.00, 0.00}, {1.02, 0.34}, {0.97, 0.66}, {1.00, 0.97},
            {0.55, 1.02}, {0.10, 0.97}, {-0.42, 1.03}, {-1.00, 0.98}, {-0.97, 0.62}, {-1.03, 0.30}, {-1.00, 0.00}};
    /** Pixels kept free around the drawing for the dimensions. */
    private static final double MARGIN = 90;

    private final Canvas canvas = new Canvas();
    private final SectionOutline profile;
    private final SlotShape slot;
    private final PenetrationView view;
    private final double thickness;
    /** The contour of each collar plate, empty if it cannot be drawn; in the order of {@link #lugs}. */
    private final List<List<Point2d>> collars = new ArrayList<>();
    private final List<double[]> lugs = new ArrayList<>();
    private final List<String> notices = new ArrayList<>();
    private final boolean asymmetric;
    // a canvas cannot use the colours of the theme, CSS resolves them on these invisible nodes
    private final Region plateColor = probe("-color-success-2");
    private final Region supportColor = probe("-color-success-5");
    private final Region outlineColor = probe("-color-base-7");
    private final Region textColor = probe("-color-fg-default");

    /**
     * @param section     the bar section of the host, null if unresolved
     * @param traceLine   the trace line of the host, may be null
     * @param inclinations the inclinations of the host
     * @param penetration the penetration
     */
    PenetrationSketch(BarSection section, TraceLineT traceLine, List<Inclination> inclinations,
                      Penetration penetration) {
        canvas.setManaged(false);
        getChildren().addAll(plateColor, supportColor, outlineColor, textColor, canvas);
        setMinSize(400, 360);

        profile = section == null ? new SectionOutline(List.of()) : SectionOutline.of(section);
        thickness = section == null ? Double.NaN : thickness(section, profile);
        view = view(traceLine, inclinations, penetration);
        var parameters = penetration.getSlotParameters();
        asymmetric = parameters == null || parameters.isAsymmetric();

        if (profile.isEmpty()) {
            notices.add("The cross section is user defined or unresolved, profile and slot cannot be drawn.");
            slot = null;
            return;
        }
        slot = parameters == null
                ? new SlotShape(List.of(), List.of(), List.of(), "no slot parameters are given")
                : SlotShape.of(new SlotShape.Parameters(parameters.getSlotType(), asymmetric,
                length(parameters.getHeight()), length(parameters.getWidth()), length(parameters.getUpperRadius()),
                length(parameters.getLowerRadius()), length(parameters.getConnectionLength())), profile);
        if (!view.oriented()) {
            notices.add("Trace line or inclination is missing, the profile is drawn upright.");
        }
        if (slot.problem() != null) {
            notices.add("The slot cannot be drawn: " + slot.problem() + ".");
        }
        notices.addAll(slot.warnings());
        if (parameters != null) {
            for (var lug : parameters.getLugPlateReves()) {
                addCollar(lug);
            }
        }
    }

    /** @return what cannot be drawn as given */
    List<String> notices() {
        return notices;
    }

    private static double length(QuantityT quantity) {
        return StiffenerEndCutGeometry.length(quantity);
    }

    /** The height of the supporting plate: the flange thickness, else the web thickness. */
    private static double thickness(BarSection section, SectionOutline profile) {
        var flange = switch (SectionType.getType(section)) {
            case L_BAR -> length(section.getLBar().getFlangeThickness());
            case L_BAR_OF -> length(section.getLBarOF().getFlangeThickness());
            case L_BAR_OW -> length(section.getLBarOW().getFlangeThickness());
            case T_BAR -> length(section.getTBar().getFlangeThickness());
            case I_BAR -> length(section.getIBar().getFlangeThickness());
            case U_BAR -> length(section.getUBar().getFlangeThickness());
            case Z_BAR -> length(section.getZBar().getFlangeThickness());
            case BULB_FLAT -> length(section.getBulbFlat().getWebThickness());
            case TUBE -> length(section.getTube().getThickness());
            case RECTANGULAR_TUBE -> length(section.getRectangularTube().getThickness());
            default -> Double.NaN;
        };
        if (flange > 0) {
            return flange;
        }
        var web = profile.span(profile.height() / 2);
        return web == null ? Double.NaN : web[1] - web[0];
    }

    private static Vector3d vector(Vector3DT vector) {
        if (vector == null || vector.getDirections() == null || vector.getDirections().size() != 3) {
            return null;
        }
        var d = vector.getDirections();
        return new Vector3d(d.get(0), d.get(1), d.get(2));
    }

    private static PenetrationView view(TraceLineT traceLine, List<Inclination> inclinations, Penetration penetration) {
        List<Point3d> line = List.of();
        Point3d position = null;
        try {
            if (penetration.getPoint3D() != null) {
                position = UnitHelper.toDefaultUnit(penetration.getPoint3D());
            }
            if (traceLine != null && traceLine.getCompositeCurve3D() != null) {
                line = CurveGeometry.toPoints(WorkingContext.getInstance().getOcx(), traceLine.getCompositeCurve3D(),
                        GeometryQuality.MEDIUM, false);
            }
        } catch (RuntimeException e) {
            LOG.warn("failed to evaluate the trace line at penetration {}", penetration.getId(), e);
        }
        // the inclination closest to the penetration
        Inclination closest = null;
        var distance = Double.POSITIVE_INFINITY;
        for (var inclination : inclinations) {
            var at = inclination.getPosition();
            var candidate = position == null || at == null ? Double.MAX_VALUE
                    : UnitHelper.toDefaultUnit(at).distance(position);
            if (candidate < distance) {
                distance = candidate;
                closest = inclination;
            }
        }
        return PenetrationView.of(line, position, closest == null ? null : vector(closest.getWebDirection()),
                closest == null ? null : vector(closest.getFlangeDirection()));
    }

    private void addCollar(LugPlateRef lug) {
        var distance = length(lug.getDistanceAbove());
        var connection = length(lug.getConnectionLength());
        lugs.add(new double[]{distance > 0 ? distance : 0, connection > 0 ? connection : 0});

        var name = lug.getLocalRef() instanceof IdBaseT plate ? plate
                : lug.getReferenced() instanceof IdBaseT plate ? plate : null;
        if (!(name instanceof Plate plate)) {
            notices.add("A collar plate reference is unresolved.");
            collars.add(List.of());
            return;
        }
        var points = new ArrayList<Point2d>();
        try {
            for (var contour : plate.getOuterContours()) {
                for (var curve : contour.getCurve3Ds()) {
                    CurveGeometry.toPoints(WorkingContext.getInstance().getOcx(), curve.getValue(),
                            GeometryQuality.MEDIUM, false).forEach(p -> points.add(view.model(p)));
                }
            }
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            LOG.warn("failed to render the contour of collar plate {}", plate.getId(), e);
            points.clear();
        }
        // without a position the contour cannot be placed
        if (points.size() < 3 || view.name().isEmpty()) {
            notices.add("The contour of collar plate " + plate.getId() + " cannot be drawn.");
            collars.add(List.of());
        } else {
            collars.add(points);
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        draw();
    }

    private static Region probe(String color) {
        var probe = new Region();
        probe.setStyle("-fx-background-color: " + color + ";");
        probe.setVisible(false);
        probe.setManaged(false);
        return probe;
    }

    private static Color color(Region probe, Color fallback) {
        probe.applyCss();
        var background = probe.getBackground();
        return background != null && !background.getFills().isEmpty()
                && background.getFills().getFirst().getFill() instanceof Color color ? color : fallback;
    }

    /** Maps the drawing in mm, y upwards, to the canvas. */
    private record Transform(double scale, double x, double y) {
        Point2D apply(Point2d p) {
            return new Point2D(x + p.x * scale, y - p.y * scale);
        }
    }

    void draw() {
        var width = getWidth();
        var height = getHeight();
        canvas.setWidth(width);
        canvas.setHeight(height);
        var gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, width, height);
        var text = color(textColor, Color.BLACK);
        // the dimensions of the collar plates stand left of the drawing
        var marginX = MARGIN + 50 * lugs.size();
        if (width <= 2 * marginX || height <= 2 * MARGIN || profile.isEmpty()) {
            return;
        }

        var drawn = slot.problem() == null;
        var profileWidth = profile.maxU() - profile.minU();
        var slotWidth = drawn ? slot.maxU() - slot.minU() : profileWidth * 1.5;
        var slotHeight = drawn ? slot.height() : profile.height() * 1.2;
        var centre = drawn ? (slot.minU() + slot.maxU()) / 2 : (profile.minU() + profile.maxU()) / 2;
        var support = thickness > 0 ? thickness : slotHeight / 20;
        var halfSupport = 1.25 * slotWidth;
        var halfPlate = 1.125 * slotWidth;
        var plateHeight = 1.5 * slotHeight;

        var supportPoints = List.of(view.section(centre - halfSupport, -support),
                view.section(centre + halfSupport, -support), view.section(centre + halfSupport, 0),
                view.section(centre - halfSupport, 0));
        var platePoints = new ArrayList<Point2d>();
        if (drawn) {
            platePoints.add(view.section(centre - halfPlate, 0));
            slot.contour().forEach(p -> platePoints.add(view.section(p.x, p.y)));
            for (var edge : PLATE_EDGE) {
                platePoints.add(view.section(centre + edge[0] * halfPlate, edge[1] * plateHeight));
            }
        }

        var all = new ArrayList<Point2d>(supportPoints);
        all.addAll(platePoints);
        profile.contours().forEach(c -> c.forEach(p -> all.add(view.section(p.x, p.y))));
        collars.forEach(all::addAll);
        var minX = all.stream().mapToDouble(p -> p.x).min().orElse(0);
        var maxX = all.stream().mapToDouble(p -> p.x).max().orElse(1);
        var minY = all.stream().mapToDouble(p -> p.y).min().orElse(0);
        var maxY = all.stream().mapToDouble(p -> p.y).max().orElse(1);
        var scale = Math.min((width - 2 * marginX) / (maxX - minX), (height - 2 * MARGIN) / (maxY - minY));
        var transform = new Transform(scale, width / 2 - (minX + maxX) / 2 * scale,
                height / 2 + (minY + maxY) / 2 * scale);

        var outline = color(outlineColor, Color.DARKGRAY);
        var plate = color(plateColor, Color.LIGHTGREEN);
        gc.setLineWidth(1.5);
        gc.setStroke(outline);

        gc.setFill(ProfileHatch.create(color(supportColor, Color.SEAGREEN), Color.WHITE, Color.LIGHTGRAY, true));
        polygon(gc, transform, supportPoints);
        gc.setFill(plate);
        if (!platePoints.isEmpty()) {
            gc.beginPath();
            path(gc, transform, platePoints);
            gc.fill();
            plateEdges(gc, transform, platePoints);
        }
        var web = profile.span(profile.height() / 2);
        gc.setFill(plate.deriveColor(0, 1, 1, 0.5));
        gc.setStroke(Color.RED);
        for (int i = 0; i < lugs.size(); i++) {
            var collar = collars.get(i);
            if (collar.isEmpty() && drawn && lugs.get(i)[1] > 0) {
                collar = schematicCollar(web, i);
            }
            polygon(gc, transform, collar);
        }
        gc.setStroke(outline);

        Paint hatch = ProfileHatch.create(Color.RED, Color.WHITE, Color.LIGHTGRAY, false);
        gc.setFill(hatch);
        gc.setFillRule(FillRule.EVEN_ODD);
        gc.beginPath();
        for (var contour : profile.contours()) {
            path(gc, transform, contour.stream().map(p -> view.section(p.x, p.y)).toList());
        }
        gc.fill();
        gc.stroke();
        gc.setFillRule(FillRule.NON_ZERO);

        gc.setStroke(text);
        gc.setFill(text);
        gc.setLineWidth(1);
        if (drawn) {
            dimensions(gc, transform, web, centre, halfPlate);
        }
        gc.setTextAlign(TextAlignment.LEFT);
        if (!view.name().isEmpty()) {
            gc.fillText("View " + view.name(), 10, 20);
        }
    }

    /** The first collar plate closes the slot on the side away from the foot point, a second one the other side. */
    private static int lugSide(int index) {
        return index % 2 == 0 ? 1 : -1;
    }

    private static double lugFace(double[] web, int index) {
        return web[lugSide(index) > 0 ? 1 : 0];
    }

    /** The edge of the slot a collar plate covers. */
    private double lugEdge(int index) {
        return lugSide(index) > 0 ? slot.maxU() : slot.minU();
    }

    /** From the web to beyond the slot, as long as it is connected. */
    private List<Point2d> schematicCollar(double[] web, int index) {
        var lug = lugs.get(index);
        var from = lugFace(web, index);
        var to = lugEdge(index) + lugSide(index) * 0.4 * (slot.maxU() - slot.minU());
        return List.of(view.section(from, lug[0]), view.section(to, lug[0]), view.section(to, lug[0] + lug[1]),
                view.section(from, lug[0] + lug[1]));
    }

    /** The outline of the penetrated plate; where a collar plate covers a side of the slot, that side is dashed. */
    private void plateEdges(GraphicsContext gc, Transform t, List<Point2d> points) {
        var hidden = new ArrayList<Point2d[]>();
        for (int i = 0; i < lugs.size(); i++) {
            var u = lugEdge(i);
            hidden.add(new Point2d[]{view.section(u, 0), view.section(u, 1)});
        }
        for (int i = 0; i < points.size(); i++) {
            var a = points.get(i);
            var b = points.get((i + 1) % points.size());
            if (hidden.stream().anyMatch(line -> onLine(line, a) && onLine(line, b))) {
                gc.setLineDashes(12, 8);
            }
            var from = t.apply(a);
            var to = t.apply(b);
            gc.strokeLine(from.getX(), from.getY(), to.getX(), to.getY());
            gc.setLineDashes();
        }
    }

    private static boolean onLine(Point2d[] line, Point2d p) {
        var dx = line[1].x - line[0].x;
        var dy = line[1].y - line[0].y;
        return Math.abs(dx * (p.y - line[0].y) - dy * (p.x - line[0].x)) < 1e-6 * Math.max(1, Math.hypot(dx, dy));
    }

    private void dimensions(GraphicsContext gc, Transform t, double[] web, double centre, double halfPlate) {
        var mm = 1 / t.scale();
        var right = centre + halfPlate;
        var left = centre - halfPlate;
        // the distances of the collar plates stand right of the drawing
        var heightLine = lugs.isEmpty() ? right + 35 * mm : left - 35 * mm;
        for (var d : slot.dimensions()) {
            var value = new DecimalFormat("0.##").format(d.value());
            var a = t.apply(view.section(d.a().x, d.a().y));
            var b = t.apply(view.section(d.b().x, d.b().y));
            switch (d.kind()) {
                case HEIGHT -> linear(gc, t, d.a(), d.b(), heightLine, Double.NaN, "h=" + value);
                case WIDTH -> linear(gc, t, d.a(), d.b(), Double.NaN, slot.height() + 25 * mm, "w=" + value);
                // beside the welded side of the web, inside the slot
                case CONNECTION_LENGTH -> linear(gc, t, d.a(), d.b(),
                        d.a().x + (d.a().x > web[0] + 1e-6 ? 16 : -16) * mm, Double.NaN, "c=" + value);
                case UPPER_RADIUS -> DimensionPainter.radius(gc, a, b, "R=" + value);
                // from outside, the scallop is too small for a text
                case LOWER_RADIUS -> DimensionPainter.radius(gc, b.subtract(b.subtract(a).normalize()), b,
                        "r=" + value);
            }
        }
        for (int i = 0; i < lugs.size(); i++) {
            var lug = lugs.get(i);
            var face = lugFace(web, i);
            if (lug[1] > 0) {
                linear(gc, t, new Point2d(face, lug[0]), new Point2d(face, lug[0] + lug[1]),
                        // inside the collar plate, clear of the connection length of the slot
                        face + 0.6 * (lugEdge(i) + lugSide(i) * 0.4 * (slot.maxU() - slot.minU()) - face),
                        Double.NaN, "lug c=" + new DecimalFormat("0.##").format(lug[1]));
            }
            if (lug[0] > 0) {
                var line = lugSide(i) > 0 ? right + 35 * mm : left - 70 * mm;
                linear(gc, t, new Point2d(lugEdge(i), 0), new Point2d(lugEdge(i), lug[0]), line, Double.NaN,
                        "a=" + new DecimalFormat("0.##").format(lug[0]));
            }
        }
    }

    /**
     * A linear dimension in the frame of the cross-section, with the dimension line at a given u (vertical distance) or
     * v (horizontal distance).
     */
    private void linear(GraphicsContext gc, Transform t, Point2d a, Point2d b, double u, double v, String label) {
        var vertical = !Double.isNaN(u);
        var lineA = vertical ? view.section(u, a.y) : view.section(a.x, v);
        var lineB = vertical ? view.section(u, b.y) : view.section(b.x, v);
        DimensionPainter.linear(gc, t.apply(view.section(a.x, a.y)), t.apply(lineA),
                t.apply(view.section(b.x, b.y)), t.apply(lineB), label);
    }

    private static void polygon(GraphicsContext gc, Transform t, List<Point2d> points) {
        if (points.isEmpty()) {
            return;
        }
        gc.beginPath();
        path(gc, t, points);
        gc.fill();
        gc.stroke();
    }

    private static void path(GraphicsContext gc, Transform t, List<Point2d> points) {
        for (int i = 0; i < points.size(); i++) {
            var p = t.apply(points.get(i));
            if (i == 0) {
                gc.moveTo(p.getX(), p.getY());
            } else {
                gc.lineTo(p.getX(), p.getY());
            }
        }
        gc.closePath();
    }
}
