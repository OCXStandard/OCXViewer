/*
 * Copyright 2027 Carsten Zerbst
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
package de.cadoculus.ocxviewer.geom;

import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import java.util.ArrayList;
import java.util.List;

/**
 * The boundary of a cut-out in model coordinates.
 *
 * @author Carsten Zerbst
 */
public final class HoleOutline {

    private static final Logger LOG = LogManager.getLogger(HoleOutline.class);
    /** Steps of a full circle. */
    private static final int STEPS = 72;

    private HoleOutline() {
    }

    /**
     * @param ocx  the containing file
     * @param hole an entry of a CutBy or PlateCutBy: a contour, or a Hole2DContour referencing a catalogue hole
     * @return the boundary, empty if it cannot be built
     */
    public static List<ContourRings.Loop> of(OcxXMLT ocx, Object hole) {
        try {
            if (hole instanceof Contour3DT contour) {
                return ContourRings.chain(curves(ocx, contour));
            }
            if (hole instanceof Hole2DContourT reference) {
                return ofCatalogueHole(ocx, reference);
            }
        } catch (Exception | LinkageError | StackOverflowError e) {
            LOG.warn("failed to build the outline of a hole", e);
        }
        return List.of();
    }

    private static List<ContourRings.Loop> ofCatalogueHole(OcxXMLT ocx, Hole2DContourT reference) {
        var target = target(reference.getHoleRef());
        if (!(target instanceof Hole2DT hole) || reference.getTransformation() == null) {
            return List.of();
        }
        List<ContourRings.Loop> local = List.of();
        if (hole.getContour() != null) {
            local = ContourRings.chain(curves(ocx, hole.getContour()));
        }
        if (local.isEmpty() && hole.getParametricHole2D() != null) {
            var points = parametric(hole.getParametricHole2D().getValue()).stream()
                    .map(p -> new Point3d(p.x, p.y, 0)).toList();
            local = points.isEmpty() ? List.of() : List.of(new ContourRings.Loop(points, true));
        }
        var matrix = BracketGeometry.toMatrix(reference.getTransformation());
        return local.stream().map(loop -> new ContourRings.Loop(loop.points().stream().map(point -> {
            var placed = new Point3d(point);
            matrix.transform(placed);
            return placed;
        }).toList(), loop.closed())).toList();
    }

    private static Object target(ReferenceBaseTImpl ref) {
        if (ref == null) {
            return null;
        }
        return ref.getLocalRef() instanceof IdBaseT local ? local : ref.getReferenced();
    }

    private static List<List<Point3d>> curves(OcxXMLT ocx, Contour3DT contour) {
        return contour.getCurve3Ds().stream()
                .map(curve -> CurveGeometry.toPoints(ocx, curve.getValue(), GeometryQuality.FINE, false))
                .toList();
    }

    /**
     * A parametric hole shape around its centre, as drawn on the hole shapes page.
     *
     * @return the closed outline in the coordinates of the hole (mm), empty if a dimension is missing
     */
    static List<Point2d> parametric(ParametricHole2DT shape) {
        var points = new ArrayList<Point2d>();
        switch (shape) {
            case ParametricCircleT circle -> {
                var radius = length(circle.getDiameter()) / 2;
                arc(points, 0, 0, radius, 0, 360);
            }
            case SymmetricalHoleT symmetrical -> {
                var a = length(symmetrical.getWidth()) / 2;
                var b = length(symmetrical.getHeight()) / 2;
                var radius = Math.min(a, b);
                if (b > a) {
                    arc(points, 0, b - radius, radius, 0, 180);
                    arc(points, 0, radius - b, radius, 180, 360);
                } else {
                    arc(points, radius - a, 0, radius, 90, 270);
                    arc(points, a - radius, 0, radius, 270, 450);
                }
            }
            case EllipseT ellipse -> superEllipse(points,
                    first(ellipse.getWidth(), ellipse.getMajorDiameter()),
                    first(ellipse.getHeight(), ellipse.getMinorDiameter()), 2);
            case SuperEllipticalT superElliptical -> superEllipse(points,
                    first(superElliptical.getMajorDiameter(), superElliptical.getWidth()),
                    first(superElliptical.getMinorDiameter(), superElliptical.getHeight()),
                    superElliptical.getExponent() == 0 ? 2 : superElliptical.getExponent());
            case RectangularHoleT rectangle -> {
                var a = length(rectangle.getWidth()) / 2;
                var b = length(rectangle.getHeight()) / 2;
                var radius = length(rectangle.getFilletRadius());
                radius = radius > 0 ? Math.min(radius, Math.min(a, b)) : 0;
                arc(points, a - radius, b - radius, radius, 0, 90);
                arc(points, radius - a, b - radius, radius, 90, 180);
                arc(points, radius - a, radius - b, radius, 180, 270);
                arc(points, a - radius, radius - b, radius, 270, 360);
            }
            case RectangularMickeyMouseEarsT ears -> {
                var a = length(ears.getWidth()) / 2;
                var b = length(ears.getHeight()) / 2;
                var radius = length(ears.getRadius());
                // three quarters of a circle around each corner
                arc(points, -a, b, radius, 0, 270);
                arc(points, -a, -b, radius, 90, 360);
                arc(points, a, -b, radius, 180, 450);
                arc(points, a, b, radius, -90, 180);
            }
            case null, default -> {
            }
        }
        if (points.stream().anyMatch(p -> Double.isNaN(p.x) || Double.isNaN(p.y)) || points.size() < 3) {
            return List.of();
        }
        points.add(new Point2d(points.getFirst()));
        return points;
    }

    private static void superEllipse(List<Point2d> points, double width, double height, double exponent) {
        for (int i = 0; i < STEPS; i++) {
            var angle = 2 * Math.PI * i / STEPS;
            var cos = Math.cos(angle);
            var sin = Math.sin(angle);
            points.add(new Point2d(Math.signum(cos) * Math.pow(Math.abs(cos), 2 / exponent) * width / 2,
                    Math.signum(sin) * Math.pow(Math.abs(sin), 2 / exponent) * height / 2));
        }
    }

    /** An arc around (u, v), angles in degrees counterclockwise from the u axis. */
    private static void arc(List<Point2d> points, double u, double v, double radius, double from, double to) {
        var steps = (int) Math.ceil(STEPS * Math.abs(to - from) / 360);
        for (int i = 0; i <= steps; i++) {
            var angle = Math.toRadians(from + (to - from) * i / steps);
            points.add(new Point2d(u + radius * Math.cos(angle), v + radius * Math.sin(angle)));
        }
    }

    private static double first(QuantityT preferred, QuantityT other) {
        var value = length(preferred);
        return Double.isNaN(value) ? length(other) : value;
    }

    private static double length(QuantityT quantity) {
        return quantity == null ? Double.NaN : UnitHelper.toDefaultUnit(quantity);
    }
}
