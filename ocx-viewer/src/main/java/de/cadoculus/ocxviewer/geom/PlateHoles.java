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

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Polygon;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The holes on a plate: all cut-outs of the plate itself, and those of its panel which lie on it.
 *
 * @author Carsten Zerbst
 */
public final class PlateHoles {

    /** Overlaps up to this area (mm²) are mere touching. */
    private static final double MIN_OVERLAP = 1;
    /** A contour farther than this (mm) from its fitted plane is not nearly planar. */
    private static final double MAX_DEVIATION = 100;

    private PlateHoles() {
    }

    /**
     * @param type     the kind of cut-out, the name of its element
     * @param atPlate  declared at the plate, else at the panel
     * @param shape    the shape in the hole catalogue, null if the hole does not refer to one
     * @param outline  the boundary, empty if it cannot be built
     * @param verified false for a panel hole which may or may not lie on the plate
     */
    public record Hole(String type, String id, String name, String guid, boolean atPlate,
                       List<ContourRings.Loop> outline, boolean verified, Hole2D shape) {
    }

    /**
     * @param holes       the holes, the plate's own first
     * @param approximate the assignment of panel holes is approximate, the plate is not nearly planar
     */
    public record Result(List<Hole> holes, boolean approximate) {
    }

    /** @return the chained curves of the outer contour of the plate, curves which fail are left out */
    public static List<ContourRings.Loop> contour(OcxXMLT ocx, Plate plate) {
        var curves = new ArrayList<List<Point3d>>();
        // OuterContour may occur several times since schema 3.2.0
        for (var contour : plate.getOuterContours()) {
            for (var curve : contour.getCurve3Ds()) {
                try {
                    curves.add(CurveGeometry.toPoints(ocx, curve.getValue(), GeometryQuality.FINE, false));
                } catch (Exception | LinkageError | StackOverflowError e) {
                    org.apache.logging.log4j.LogManager.getLogger(PlateHoles.class)
                            .warn("failed to render the outer contour of plate {}", plate.getId(), e);
                }
            }
        }
        return ContourRings.chain(curves);
    }

    /** @param panel the panel the plate belongs to, may be null */
    public static Result find(OcxXMLT ocx, Plate plate, Panel panel) {
        var holes = new ArrayList<Hole>();
        if (plate.getPlateCutBy() != null) {
            for (var element : plate.getPlateCutBy().getHole2DContoursAndOuterContoursAndInnerContours()) {
                holes.add(hole(ocx, element.getValue(), element.getName().getLocalPart(), true, true));
            }
        }
        var approximate = false;
        if (panel != null && panel.getCutBy() != null) {
            var single = panel.getComposedOf() == null || panel.getComposedOf().getPlates().size() < 2;
            var contour = single ? List.<ContourRings.Loop>of() : contour(ocx, plate);
            var plane = PlateOutline.of(contour.stream().map(ContourRings.Loop::points).toList()).orElse(null);
            approximate = !single && plane != null && contour.stream().flatMap(l -> l.points().stream())
                    .anyMatch(p -> plane.distance(p) > MAX_DEVIATION);
            for (var element : panel.getCutBy().getHole2DContoursAndInnerContours()) {
                var type = element instanceof Hole2DContourT ? "Hole2DContour" : "InnerContour";
                var hole = hole(ocx, element, type, false, true);
                if (!single) {
                    var overlaps = overlaps(plane, contour, hole.outline());
                    if (Boolean.FALSE.equals(overlaps)) {
                        continue;
                    }
                    hole = hole(ocx, element, type, false, overlaps != null);
                }
                holes.add(hole);
            }
        }
        return new Result(holes, approximate);
    }

    private static Hole hole(OcxXMLT ocx, Object element, String type, boolean atPlate, boolean verified) {
        var described = element instanceof Hole2DContourT contour ? contour : null;
        return new Hole(type, described == null ? "" : described.getId(), described == null ? "" : described.getName(),
                described == null ? "" : described.getGUIDRef(), atPlate, HoleOutline.of(ocx, element), verified, described == null ? null : shape(described));
    }

    private static Hole2D shape(Hole2DContourT contour) {
        var ref = contour.getHoleRef();
        if (ref == null) {
            return null;
        }
        var target = ref.getLocalRef() instanceof Hole2D local ? local : ref.getReferenced();
        return target instanceof Hole2D shape ? shape : null;
    }

    /**
     * Cut the holes out of the plate, in the plane of the plate.
     *
     * @return the boundaries of what is left, outer and inner rings, to be filled with the even-odd rule; empty if
     * the plate has no closed contour, so there is nothing to cut
     */
    public static Optional<List<List<Point2d>>> cutOut(PlateOutline plane, List<ContourRings.Loop> plate,
                                                       List<ContourRings.Loop> holes) {
        var material = plane == null ? null : area(plane, plate);
        if (material == null) {
            return Optional.empty();
        }
        var cut = area(plane, holes);
        if (cut != null) {
            material = material.difference(cut);
        }
        var rings = new ArrayList<List<Point2d>>();
        for (int i = 0; i < material.getNumGeometries(); i++) {
            if (material.getGeometryN(i) instanceof Polygon polygon && !polygon.isEmpty()) {
                rings.add(points(polygon.getExteriorRing()));
                for (int k = 0; k < polygon.getNumInteriorRing(); k++) {
                    rings.add(points(polygon.getInteriorRingN(k)));
                }
            }
        }
        return Optional.of(rings);
    }

    private static List<Point2d> points(LineString ring) {
        return Arrays.stream(ring.getCoordinates()).map(c -> new Point2d(c.x, c.y)).toList();
    }

    /**
     * Compare both boundaries in the plane of the plate.
     *
     * @return whether they share an area, one containing the other included; null if that cannot be determined
     */
    static Boolean overlaps(PlateOutline plane, List<ContourRings.Loop> plate, List<ContourRings.Loop> hole) {
        if (plane == null) {
            return null;
        }
        var a = area(plane, plate);
        var b = area(plane, hole);
        return a == null || b == null ? null : a.intersection(b).getArea() > MIN_OVERLAP;
    }

    /** The region enclosed by the closed rings, null if there is none. */
    private static Geometry area(PlateOutline plane, List<ContourRings.Loop> loops) {
        var factory = new GeometryFactory();
        Geometry area = null;
        for (var loop : loops) {
            if (!loop.closed() || loop.points().size() < 4) {
                continue;
            }
            var coordinates = new ArrayList<>(loop.points().stream().map(plane::project)
                    .map(p -> new Coordinate(p.x, p.y)).toList());
            coordinates.set(coordinates.size() - 1, new Coordinate(coordinates.getFirst()));
            // a buffer of zero repairs self intersections
            var polygon = factory.createPolygon(coordinates.toArray(Coordinate[]::new)).buffer(0);
            area = area == null ? polygon : area.union(polygon);
        }
        return area;
    }
}
