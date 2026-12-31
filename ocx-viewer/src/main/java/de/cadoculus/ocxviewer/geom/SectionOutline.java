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
package de.cadoculus.ocxviewer.geom;

import de.cadoculus.ocxviewer.models.SectionType;
import org.ocx_schema.v3x.BarSection;
import org.ocx_schema.v3x.Stiffener;

import javax.vecmath.Point2d;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static de.cadoculus.ocxviewer.geom.StiffenerEndCutGeometry.length;

/**
 * The contours of a parametric bar section in mm. u runs across the web, positive towards the flange,
 * v upwards from the trace line. Inner contours are holes (even-odd rule).
 *
 * @param contours closed polygons, empty if the section is user defined or a dimension is missing
 * @author Carsten Zerbst
 */
public record SectionOutline(List<List<Point2d>> contours) {

    private static final SectionOutline NONE = new SectionOutline(List.of());
    private static final int ARC_STEPS = 48;

    public boolean isEmpty() {
        return contours.isEmpty();
    }

    public double minU() {
        return contours.stream().flatMap(List::stream).mapToDouble(p -> p.x).min().orElse(0);
    }

    public double maxU() {
        return contours.stream().flatMap(List::stream).mapToDouble(p -> p.x).max().orElse(0);
    }

    public double height() {
        return contours.stream().flatMap(List::stream).mapToDouble(p -> p.y).max().orElse(0);
    }

    /** @return the smallest and largest u of the material at height v, null if there is none */
    public double[] span(double v) {
        var min = Double.POSITIVE_INFINITY;
        var max = Double.NEGATIVE_INFINITY;
        for (var contour : contours) {
            for (int i = 0; i < contour.size(); i++) {
                var a = contour.get(i);
                var b = contour.get((i + 1) % contour.size());
                if ((a.y <= v) != (b.y <= v)) {
                    var u = a.x + (v - a.y) / (b.y - a.y) * (b.x - a.x);
                    min = Math.min(min, u);
                    max = Math.max(max, u);
                }
            }
        }
        return min <= max ? new double[]{min, max} : null;
    }

    public static SectionOutline of(Stiffener stiffener) {
        return stiffener.getSectionRef() != null
                && stiffener.getSectionRef().getReferenced() instanceof BarSection section ? of(section) : NONE;
    }

    public static SectionOutline of(BarSection section) {
        return switch (SectionType.getType(section)) {
            case FLAT_BAR -> {
                var bar = section.getFlatBar();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth());
                yield valid(h, w) ? new SectionOutline(List.of(rectangle(-w / 2, 0, w / 2, h))) : NONE;
            }
            case SQUARE_BAR -> {
                var h = length(section.getSquareBar().getHeight());
                yield valid(h) ? new SectionOutline(List.of(rectangle(-h / 2, 0, h / 2, h))) : NONE;
            }
            case BULB_FLAT -> {
                var bar = section.getBulbFlat();
                var t = length(bar.getWebThickness());
                // from 3.3.0 on Width replaces the deprecated FlangeWidth
                var width = length(bar.getWidth());
                if (!(width > 0)) {
                    width = length(bar.getFlangeWidth());
                }
                var radius = length(bar.getBulbOuterRadius());
                yield bulbFlat(length(bar.getHeight()), t, width > 0 ? width : 3 * t, radius > 0 ? radius : t);
            }
            case L_BAR -> {
                var bar = section.getLBar();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth());
                var tw = length(bar.getWebThickness());
                var tf = length(bar.getFlangeThickness());
                yield valid(h, w, tw, tf) ? polygon(0, 0, tw, 0, tw, h - tf, w, h - tf, w, h, 0, h) : NONE;
            }
            case L_BAR_OF -> {
                // the flange lies on top of the web and overshoots its back
                var bar = section.getLBarOF();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth());
                var tw = length(bar.getWebThickness());
                var tf = length(bar.getFlangeThickness());
                var over = length(bar.getOvershoot());
                yield valid(h, w, tw, tf) && over >= 0
                        ? polygon(0, 0, tw, 0, tw, h, w - over, h, w - over, h + tf, -over, h + tf, -over, h, 0, h)
                        : NONE;
            }
            case L_BAR_OW -> {
                // the flange is welded to the side of the web, the web overshoots it
                var bar = section.getLBarOW();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth());
                var tw = length(bar.getWebThickness());
                var tf = length(bar.getFlangeThickness());
                var over = length(bar.getOvershoot());
                var top = h - over;
                yield valid(h, w, tw, tf) && over >= 0
                        ? polygon(0, 0, tw, 0, tw, top - tf, tw + w, top - tf, tw + w, top, tw, top, tw, h, 0, h)
                        : NONE;
            }
            case T_BAR -> {
                var bar = section.getTBar();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth()) / 2;
                var tw = length(bar.getWebThickness()) / 2;
                var tf = length(bar.getFlangeThickness());
                yield valid(h, w, tw, tf)
                        ? polygon(-tw, 0, tw, 0, tw, h - tf, w, h - tf, w, h, -w, h, -w, h - tf, -tw, h - tf)
                        : NONE;
            }
            case I_BAR -> {
                var bar = section.getIBar();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth()) / 2;
                var tw = length(bar.getWebThickness()) / 2;
                var tf = length(bar.getFlangeThickness());
                yield valid(h, w, tw, tf)
                        ? polygon(-w, 0, w, 0, w, tf, tw, tf, tw, h - tf, w, h - tf, w, h,
                        -w, h, -w, h - tf, -tw, h - tf, -tw, tf, -w, tf)
                        : NONE;
            }
            case U_BAR -> {
                var bar = section.getUBar();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth());
                var tw = length(bar.getWebThickness());
                var tf = length(bar.getFlangeThickness());
                yield valid(h, w, tw, tf)
                        ? polygon(0, 0, w, 0, w, tf, tw, tf, tw, h - tf, w, h - tf, w, h, 0, h)
                        : NONE;
            }
            case Z_BAR -> {
                // the top flange points towards the flange direction, the bottom one away from it
                var bar = section.getZBar();
                var h = length(bar.getHeight());
                var w = length(bar.getWidth());
                var tw = length(bar.getWebThickness());
                var tf = length(bar.getFlangeThickness());
                yield valid(h, w, tw, tf)
                        ? polygon(tw - w, 0, tw, 0, tw, h - tf, w, h - tf, w, h, 0, h, 0, tf, tw - w, tf)
                        : NONE;
            }
            case ROUND_BAR -> {
                var d = length(section.getRoundBar().getHeight());
                if (Double.isNaN(d)) {
                    d = length(section.getRoundBar().getDiameter());
                }
                yield valid(d) ? new SectionOutline(List.of(circle(d / 2, d / 2))) : NONE;
            }
            case TUBE -> {
                var d = length(section.getTube().getDiameter());
                var t = length(section.getTube().getThickness());
                yield valid(d, t) && 2 * t < d
                        ? new SectionOutline(List.of(circle(d / 2, d / 2), hole(circle(d / 2 - t, d / 2)))) : NONE;
            }
            case HALF_ROUND_BAR -> {
                var r = length(section.getHalfRoundBar().getHeight());
                if (Double.isNaN(r)) {
                    r = length(section.getHalfRoundBar().getDiameter()) / 2;
                }
                yield valid(r) ? new SectionOutline(List.of(arc(0, 0, r, 0, 180, ARC_STEPS / 2))) : NONE;
            }
            // the height is the distance of two opposite sides
            case HEXAGON_BAR -> regular(6, length(section.getHexagonBar().getHeight()), 0);
            case OCTAGON_BAR -> regular(8, length(section.getOctagonBar().getHeight()), 22.5);
            case RECTANGULAR_TUBE -> {
                var tube = section.getRectangularTube();
                var h = length(tube.getHeight());
                var w = length(tube.getWidth()) / 2;
                var t = length(tube.getThickness());
                yield valid(h, w, t) && t < w && 2 * t < h
                        ? new SectionOutline(List.of(rectangle(-w, 0, w, h), hole(rectangle(t - w, t, w - t, h - t))))
                        : NONE;
            }
            case USER_DEFINED_BAR_SECTION, UNKNOWN -> NONE;
        };
    }

    /** The web with a bulb of one outer radius, a 30 degree flank and a fillet of the same radius. */
    private static SectionOutline bulbFlat(double h, double t, double width, double radius) {
        if (!valid(h, t, width, radius) || width <= t) {
            return NONE;
        }
        var cos30 = Math.cos(Math.toRadians(30));
        var tan30 = Math.tan(Math.toRadians(30));
        // a too large radius would make the flank run backwards or the head higher than the profile
        var r = Math.min(Math.min(radius, width - t), h / 4);
        var flank = width - t - r;
        var fillet = h - r * (1 + 2 * cos30) - flank * tan30;
        var points = new ArrayList<Point2d>();
        points.add(new Point2d(0, 0));
        points.add(new Point2d(t, 0));
        points.addAll(arc(t + r, Math.max(fillet, 0), r, 180, 120, ARC_STEPS / 8));
        points.addAll(arc(width - r, h - r, r, -60, 90, ARC_STEPS / 3));
        points.add(new Point2d(0, h));
        return new SectionOutline(List.of(points));
    }

    // holes run against the outer contour, the clipping of a canvas does not keep to the even-odd rule
    private static List<Point2d> hole(List<Point2d> contour) {
        return contour.reversed();
    }

    private static boolean valid(double... values) {
        return Arrays.stream(values).allMatch(value -> value > 0);
    }

    private static SectionOutline polygon(double... uv) {
        var points = new ArrayList<Point2d>();
        for (int i = 0; i < uv.length; i += 2) {
            points.add(new Point2d(uv[i], uv[i + 1]));
        }
        return new SectionOutline(List.of(points));
    }

    private static List<Point2d> rectangle(double u1, double v1, double u2, double v2) {
        return List.of(new Point2d(u1, v1), new Point2d(u2, v1), new Point2d(u2, v2), new Point2d(u1, v2));
    }

    private static List<Point2d> arc(double u, double v, double r, double from, double to, int steps) {
        var points = new ArrayList<Point2d>();
        for (int i = 0; i <= steps; i++) {
            var angle = Math.toRadians(from + (to - from) * i / steps);
            points.add(new Point2d(u + r * Math.cos(angle), v + r * Math.sin(angle)));
        }
        return points;
    }

    private static List<Point2d> circle(double r, double v) {
        return arc(0, v, r, 0, 360, ARC_STEPS);
    }

    private static SectionOutline regular(int corners, double height, double start) {
        if (!valid(height)) {
            return NONE;
        }
        var radius = height / 2 / Math.cos(Math.PI / corners);
        return new SectionOutline(List.of(arc(0, height / 2, radius, start, start + 360, corners)));
    }
}
