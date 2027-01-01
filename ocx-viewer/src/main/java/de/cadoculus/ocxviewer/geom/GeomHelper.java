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
package de.cadoculus.ocxviewer.geom;


import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.ControlPtList;
import org.ocx_schema.v3x.Inclination;
import org.ocx_schema.v3x.NURBSSurfaceT;
import org.ocx_schema.v3x.PillarT;
import org.ocx_schema.v3x.Point3DT;
import org.ocx_schema.v3x.Stiffener;
import org.ocx_schema.v3x.TraceLineT;
import org.ocx_schema.v3x.Vector3DT;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A helper class for geometric entities
 *
 * @author Carsten Zerbst
 */
public class GeomHelper {
    private static final Logger LOG = LogManager.getLogger(GeomHelper.class);

    /** How far a position may be away from the trace line, in mm. */
    private static final double MAX_TRACE_DISTANCE = 500;

    // Prevent class instantiation
    private GeomHelper() {
    }

    /**
     * The web direction of a stiffener at a position, interpolated between its inclinations.
     *
     * @param stiffener the stiffener
     * @param position a position on its trace line
     * @return the web direction, of length 1
     * @throws IllegalArgumentException see {@link #interpolate}
     */
    public static Vector3d getWebDirectionAt(Stiffener stiffener, Point3DT position) {
        return interpolate(stiffener.getTraceLine(), stiffener.getInclinations(), position).web();
    }

    /**
     * The flange direction of a stiffener at a position, interpolated between its inclinations.
     *
     * @param stiffener the stiffener
     * @param position a position on its trace line
     * @return the flange direction, of length 1
     * @throws IllegalArgumentException see {@link #interpolate}
     */
    public static Vector3d getFlangeDirectionAt(Stiffener stiffener, Point3DT position) {
        return interpolate(stiffener.getTraceLine(), stiffener.getInclinations(), position).flange();
    }

    /**
     * The web direction of a pillar at a position, interpolated between its inclinations.
     *
     * @param pillar the pillar
     * @param position a position on its trace line
     * @return the web direction, of length 1
     * @throws IllegalArgumentException see {@link #interpolate}
     */
    public static Vector3d getWebDirectionAt(PillarT pillar, Point3DT position) {
        return interpolate(pillar.getTraceLine(), pillar.getInclinations(), position).web();
    }

    /**
     * The flange direction of a pillar at a position, interpolated between its inclinations.
     *
     * @param pillar the pillar
     * @param position a position on its trace line
     * @return the flange direction, of length 1
     * @throws IllegalArgumentException see {@link #interpolate}
     */
    public static Vector3d getFlangeDirectionAt(PillarT pillar, Point3DT position) {
        return interpolate(pillar.getTraceLine(), pillar.getInclinations(), position).flange();
    }

    private record Orientation(Vector3d web, Vector3d flange) {
    }

    /** A position on a polyline: the distance from it and the length along the line up to there. */
    private record Station(double distance, double length) {
    }

    private record Sample(double length, Inclination inclination) {
    }

    /**
     * Interpolate linearly in angle over the length of the trace line. Before the first and behind the last
     * inclination their directions are kept; a single inclination holds for the whole line.
     *
     * @throws IllegalArgumentException if the position is more than 500 mm away from the trace line, if the trace line,
     *                                  the position or an inclination with both directions is missing, or if two
     *                                  neighbouring directions are opposite
     */
    private static Orientation interpolate(TraceLineT traceLine, List<Inclination> inclinations, Point3DT position) {
        if (position == null) {
            throw new IllegalArgumentException("no position is given");
        }
        if (traceLine == null || traceLine.getCompositeCurve3D() == null) {
            throw new IllegalArgumentException("there is no trace line with a composite curve");
        }
        var line = CurveGeometry.toPoints(WorkingContext.getInstance().getOcx(), traceLine.getCompositeCurve3D(),
                GeometryQuality.FINEST, false);
        var at = station(line, UnitHelper.toDefaultUnit(position));
        if (!(at.distance() <= MAX_TRACE_DISTANCE)) {

            LOG.error("failed to interpolate, the position is {} mm away from the trace line, at most {} mm are allowed",
                    at.distance(), MAX_TRACE_DISTANCE);
            LOG.error("position: {}, {}", position,  UnitHelper.toDefaultUnit(position));
            LOG.error("trace curve: {}",line);

            throw new IllegalArgumentException("the position is %.1f mm away from the trace line, at most %.0f mm are allowed"
                    .formatted(at.distance(), MAX_TRACE_DISTANCE));
        }

        var samples = new ArrayList<Sample>();
        for (var inclination : inclinations) {
            if (inclination.getWebDirection() == null || inclination.getFlangeDirection() == null) {
                continue;
            }
            if (inclination.getPosition() != null) {
                var length = station(line, UnitHelper.toDefaultUnit(inclination.getPosition())).length();
                samples.add(new Sample(length, inclination));
            } else if (inclinations.size() == 1) {
                samples.add(new Sample(0, inclination));
            }
        }
        if (samples.isEmpty()) {
            throw new IllegalArgumentException("there is no inclination with position, web and flange direction");
        }
        samples.sort(Comparator.comparingDouble(Sample::length));

        var next = 0;
        while (next < samples.size() && samples.get(next).length() < at.length()) {
            next++;
        }
        var from = samples.get(Math.max(0, next - 1));
        var to = samples.get(Math.min(next, samples.size() - 1));
        var span = to.length() - from.length();
        var t = span > 1e-9 ? (at.length() - from.length()) / span : 0;

        return new Orientation(
                between(from.inclination().getWebDirection(), to.inclination().getWebDirection(), t),
                between(from.inclination().getFlangeDirection(), to.inclination().getFlangeDirection(), t));
    }

    /** @return the point of the polyline closest to the given one */
    private static Station station(List<Point3d> line, Point3d point) {
        var best = new Station(Double.POSITIVE_INFINITY, 0);
        var length = 0.0;
        for (int i = 1; i < line.size(); i++) {
            var a = line.get(i - 1);
            var segment = new Vector3d(line.get(i));
            segment.sub(a);
            if (segment.length() < 1e-9) {
                continue;
            }
            var offset = new Vector3d(point);
            offset.sub(a);
            var t = Math.clamp(offset.dot(segment) / segment.lengthSquared(), 0, 1);
            var foot = new Point3d();
            foot.scaleAdd(t, segment, a);
            if (foot.distance(point) < best.distance()) {
                best = new Station(foot.distance(point), length + t * segment.length());
            }
            length += segment.length();
        }
        return best;
    }

    /** The direction turned from one towards the other by the fraction t of the angle between them. */
    private static Vector3d between(Vector3DT from, Vector3DT to, double t) {
        var a = convert(from);
        var b = convert(to);
        if (a.length() < 1e-9 || b.length() < 1e-9) {
            throw new IllegalArgumentException("an inclination has a direction of length 0");
        }
        a.normalize();
        b.normalize();
        var angle = a.angle(b);
        if (angle < 1e-6) {
            return a;
        }
        if (Math.PI - angle < 1e-6) {
            throw new IllegalArgumentException("neighbouring inclinations have opposite directions");
        }
        a.scale(Math.sin((1 - t) * angle) / Math.sin(angle));
        b.scale(Math.sin(t * angle) / Math.sin(angle));
        a.add(b);
        a.normalize();
        return a;
    }


    /**
     * Get the geometry type as a string.
     * This works from DescriptionBaseT and its subclasses, as there is no common interface for all geometry types.
     * It returns 'Unknown Geometry Type' if the type is not recognized.
     *
     * @param geometry the geometry
     * @return the geometry type as string
     */
    public static String getGeometryType(org.ocx_schema.v3x.DescriptionBaseT geometry) {
        return switch (geometry) {
            case org.ocx_schema.v3x.Line3DT line3DT -> "Line";
            case org.ocx_schema.v3x.CircumArc3DT circumArc3DT -> "Arc";
            case org.ocx_schema.v3x.CircumCircle3DT circumCircle3DT -> "CircumCircle";
            case org.ocx_schema.v3x.PolyLine3DT polyLine3DT -> "PolyLine";
            case org.ocx_schema.v3x.NURBS3DT nurbs3DT -> "NURBS";
            case org.ocx_schema.v3x.CompositeCurve3DT compositeCurve3DT -> "Composite Curve";
            case org.ocx_schema.v3x.SurfaceCollection surfaceCollection -> "Surface Collection";
            case org.ocx_schema.v3x.Cylinder3DT cylinder3DT -> "Cylinder3D";
            case org.ocx_schema.v3x.Cone3DT cone3DT -> "Cone";
            case org.ocx_schema.v3x.Plane3DT plane3DT -> "Plane";
            case org.ocx_schema.v3x.Sphere3DT sphere3DT -> "Sphere";
            case org.ocx_schema.v3x.ExtrudedSurfaceT extrudedSurfaceT -> "ExtrudedSurface";
            case NURBSSurfaceT nurbsSurfaceT -> "NURBS Surface";
            case null, default -> "Unknown Geometry Type";
        };
    }

    /**
     * CHecks the NURBS conditions are met.
     * Performed checks:
     * <ul>
     *     <li>U and V Nurbs Properties exist</li>
     * </ul>
     *
     * @param nurbsSurface the surface to check
     */
    public static void checkNURBS(NURBSSurfaceT nurbsSurface) throws IllegalArgumentException {

        if (nurbsSurface.getUNURBSproperties() == null) {
            throw new IllegalArgumentException("Missing U NurbsProperties");
        }
        if (nurbsSurface.getVNURBSproperties() == null) {
            throw new IllegalArgumentException("Missing V NurbsProperties");
        }
        if (nurbsSurface.getUNURBSproperties().getDegree() < 1 || nurbsSurface.getUNURBSproperties().getDegree() > 5) {
            throw new IllegalArgumentException(String.format("The U Degree %d is not in the expected range 1⸺5", nurbsSurface.getUNURBSproperties().getDegree()));
        }
        if (nurbsSurface.getVNURBSproperties().getDegree() < 1 || nurbsSurface.getVNURBSproperties().getDegree() > 5) {
            throw new IllegalArgumentException(String.format("The V Degree %d is not in the expected range 1⸺5", nurbsSurface.getVNURBSproperties().getDegree()));
        }

        // In NURBS, the size of the knot vector is strictly dictated by the formula \(m = n + p + 1\)
        // where \(m\) is the total number of knots, \(n\) is the number of control points, and \(p\) is the degree of the NURBS curve.
        // This relationship ensures that the NURBS curve is properly defined and can be evaluated correctly.
        var pU = nurbsSurface.getUNURBSproperties().getDegree();
        var mU = nurbsSurface.getUNURBSproperties().getNumKnots();
        var nU = nurbsSurface.getUNURBSproperties().getNumCtrlPts();

        if (mU != (nU + pU + 1)) {
            throw new IllegalArgumentException(String.format("Found wrong number of knots in U, expect r=n+p+1=%d+%d+1=%d, but found %d",
                    nU, pU, (nU + pU + 1), mU));
        }

        // for V
        var pV = nurbsSurface.getVNURBSproperties().getDegree();
        var mV = nurbsSurface.getVNURBSproperties().getNumKnots();
        var nV = nurbsSurface.getVNURBSproperties().getNumCtrlPts();

        if (mV != (nV + pV + 1)) {
            throw new IllegalArgumentException(String.format("Found wrong number of knots in V, expect r=n+p+1=%d+%d+1=%d, but found %d",
                    nV, pV, (nV + pV + 1), mV));
        }

        // total
        if (nurbsSurface.getControlPtLists() == null || nurbsSurface.getControlPtLists().isEmpty()) {
            throw new IllegalArgumentException("Missing control points list");
        } else if (nurbsSurface.getControlPtLists().size() == 1) {

            final ControlPtList ptList = nurbsSurface.getControlPtLists().getFirst();

            if (nurbsSurface.getUNURBSproperties().getNumCtrlPts() * nurbsSurface.getVNURBSproperties().getNumCtrlPts() != ptList.getControlPoints().size()) {
                throw new IllegalArgumentException(String.format("Found wrong number of control points, expect n = n_u*n_v=%d*%d=%d, found %d",
                        nurbsSurface.getUNURBSproperties().getNumCtrlPts(), nurbsSurface.getVNURBSproperties().getNumCtrlPts(),
                        nurbsSurface.getUNURBSproperties().getNumCtrlPts() * nurbsSurface.getVNURBSproperties().getNumCtrlPts(),
                        ptList.getControlPoints().size()));
            }
        } else {
            LOG.warn("found #{} controlpoint lists in {} ({}), is this intended?", nurbsSurface.getControlPtLists().size(),
                    nurbsSurface.getId(), nurbsSurface.getGUIDRef());

            if (nurbsSurface.getControlPtLists().size() != nurbsSurface.getUNURBSproperties().getNumCtrlPts()) {
                throw new IllegalArgumentException(String.format("Found #%d control points, expect to match U numCtrlPts=%d",
                        nurbsSurface.getControlPtLists().size(), nurbsSurface.getUNURBSproperties().getNumCtrlPts()));
            }
            // now look at the individual list
            for (int i = 0; i < nurbsSurface.getControlPtLists().size(); i++) {
                final ControlPtList ptList = nurbsSurface.getControlPtLists().get(i);
                if (ptList.getControlPoints().size() != nurbsSurface.getVNURBSproperties().getNumCtrlPts()) {
                    throw new IllegalArgumentException(String.format("Found wrong number of control points in sublist #%d, expect size to match V numCtrlPts=%d , found %d",
                            i, nurbsSurface.getVNURBSproperties().getNumCtrlPts(), ptList.getControlPoints().size()));
                }
            }
        }

        // knot vectors given and matching numKnots
        if (nurbsSurface.getUknotVector() == null || nurbsSurface.getUknotVector().getValues().size() != mU) {
            throw new IllegalArgumentException(String.format("Found wrong U knot vector, expect %d values, found %s", mU,
                    nurbsSurface.getUknotVector() == null ? "none" : nurbsSurface.getUknotVector().getValues().size()));
        }
        if (nurbsSurface.getVknotVector() == null || nurbsSurface.getVknotVector().getValues().size() != mV) {
            throw new IllegalArgumentException(String.format("Found wrong V knot vector, expect %d values, found %s", mV,
                    nurbsSurface.getVknotVector() == null ? "none" : nurbsSurface.getVknotVector().getValues().size()));
        }

        // increasing knots
        var ks = nurbsSurface.getUknotVector().getValues();
        var last = ks.getFirst();
        for (int i = 1; i < ks.size(); i++) {
            var mult = ks.get(i);
            if (mult - last < 0) {
                throw new IllegalArgumentException(String.format("Found decreasing values in U knot vector at #%d=%f and #%d=%f",
                        i - 1, last, i, mult));

            }
            last = mult;
        }
        ks = nurbsSurface.getVknotVector().getValues();
        last = ks.getFirst();
        for (int i = 1; i < ks.size(); i++) {
            var mult = ks.get(i);
            if (mult - last < 0) {
                throw new IllegalArgumentException(String.format("Found decreasing values in V knot vector at #%d=%f and #%d=%f",
                        i - 1, last, i, mult));
            }
            last = mult;
        }


    }

    /**
     * Add a point to the set, projected to the main plane. Add only if not already present using the given tolerance.
     *
     * @param point3d the point to add
     * @param mainPlane the main plane to project to
     * @param tolerance the tolerance to check for existing points
     * @param pointSet the set to add the point to
     */
    public static Point2d addPoint(Point3d point3d, MainPlane mainPlane, double tolerance, java.util.Set<Point2d> pointSet) {
        // projected point to main plane

        Point2d projected = null;
        switch (mainPlane) {
            case XPLANE -> projected = new Point2d(point3d.y, point3d.z);
            case YPLANE -> projected = new Point2d(point3d.x, point3d.z);
            case ZPLANE -> projected = new Point2d(point3d.x, point3d.y);
            case UNDEFINED ->  throw new IllegalArgumentException("got undefined main plane");
        }

        // check if already present
        Point2d found = null;
        for (var pt : pointSet) {
            if (pt.distance(projected) <= tolerance) {
                found = pt;
                break;
            }
        }
        if (found == null) {
            pointSet.add(projected);
            found=projected;
        }
        return found;
    }

    public static Vector3d convert(Vector3DT vDirection) {
        return new Vector3d(vDirection.getDirections().get(0),
                vDirection.getDirections().get(1),
        vDirection.getDirections().get(2));
    }



    public static MainPlane getMainPlane(Vector3d vector) {
        if ( Math.abs(vector.x) > Math.abs(vector.y) && Math.abs(vector.x) > Math.abs(vector.z) ) {
            return MainPlane.XPLANE;
        } else if ( Math.abs(vector.y) > Math.abs(vector.x) && Math.abs(vector.y) > Math.abs(vector.z) ) {
            return MainPlane.YPLANE;
        } else if ( Math.abs(vector.z) > Math.abs(vector.x) && Math.abs(vector.z) > Math.abs(vector.y) ) {
            return MainPlane.ZPLANE;
        } else {
            return MainPlane.UNDEFINED;
        }
    }
}
