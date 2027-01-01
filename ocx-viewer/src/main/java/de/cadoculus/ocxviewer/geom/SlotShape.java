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

import javax.vecmath.Point2d;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * The slot of a penetration in the frame of {@link SectionOutline}: u across the web, positive towards the flange,
 * v upwards from the supporting plate, in mm. The foot point side of the web is the one towards negative u.
 *
 * @param contour    the edge of the slot, an open polyline which starts and ends on the supporting plate (v = 0),
 *                   empty if the slot cannot be drawn
 * @param dimensions the distances to dimension, none for values which are zero
 * @param warnings   values which do not fit together
 * @param problem    why the slot cannot be drawn, null if it is drawn
 * @author Carsten Zerbst
 */
public record SlotShape(List<Point2d> contour, List<Dimension> dimensions, List<String> warnings, String problem) {

    private static final int ARC_STEPS = 16;

    public enum Kind {HEIGHT, WIDTH, UPPER_RADIUS, LOWER_RADIUS, CONNECTION_LENGTH}

    /**
     * A distance of the slot. For a radius a is the centre and b the point on the arc, else the dimension lies between
     * a and b.
     */
    public record Dimension(Kind kind, Point2d a, Point2d b, double value) {
    }

    /**
     * The slot parameters of the file, lengths in mm, NaN if not given.
     *
     * @param type "Open", "Slit" or "Direct", null if not given
     */
    public record Parameters(String type, boolean asymmetric, double height, double width, double upperRadius,
                             double lowerRadius, double connectionLength) {
    }

    public double minU() {
        return contour.stream().mapToDouble(p -> p.x).min().orElse(0);
    }

    public double maxU() {
        return contour.stream().mapToDouble(p -> p.x).max().orElse(0);
    }

    public double height() {
        return contour.stream().mapToDouble(p -> p.y).max().orElse(0);
    }

    /**
     * @param p       the parameters
     * @param profile the cross-section passing through the slot, not empty
     * @return the slot
     */
    public static SlotShape of(Parameters p, SectionOutline profile) {
        var web = profile.span(profile.height() / 2);
        if (web == null) {
            return failed("the profile has no outline");
        }
        if (p.type() == null) {
            return failed("no slot type is given");
        }
        var type = p.type().trim().toLowerCase();
        if (!List.of("open", "slit", "direct").contains(type)) {
            return failed("the slot type '" + p.type() + "' is not supported");
        }
        var missing = new ArrayList<String>();
        if (!(p.height() > 0)) {
            missing.add("height");
        }
        if (!(p.width() > 0)) {
            missing.add("width");
        }
        if (!missing.isEmpty()) {
            return failed("no " + String.join(" and ", missing) + " is given");
        }
        var builder = new Builder(p, profile, web[0], web[1]);
        if (type.equals("slit")) {
            builder.slit();
        } else if (type.equals("direct") && p.connectionLength() > 0 || p.asymmetric()) {
            builder.openAsymmetric();
        } else {
            builder.openSymmetric();
        }
        return new SlotShape(List.copyOf(builder.points), List.copyOf(builder.dimensions),
                List.copyOf(builder.warnings), null);
    }

    private static SlotShape failed(String problem) {
        return new SlotShape(List.of(), List.of(), List.of(), problem);
    }

    private static String mm(double value) {
        return new DecimalFormat("0.##").format(value);
    }

    private static final class Builder {
        final List<Point2d> points = new ArrayList<>();
        final List<Dimension> dimensions = new ArrayList<>();
        final List<String> warnings = new ArrayList<>();
        private final SectionOutline profile;
        private final double face;
        private final double farFace;
        private final double height;
        private final double width;
        private double upper;
        private double lower;
        private double connection;
        private final boolean asymmetric;

        Builder(Parameters p, SectionOutline profile, double face, double farFace) {
            this.profile = profile;
            this.face = face;
            this.farFace = farFace;
            this.height = p.height();
            this.width = p.width();
            this.asymmetric = p.asymmetric();
            upper = positive(p.upperRadius());
            lower = positive(p.lowerRadius());
            connection = positive(p.connectionLength());
            var largest = Math.min(width, height) / 2;
            if (upper > largest) {
                warnings.add("The upper radius " + mm(upper) + " mm does not fit into width " + mm(width)
                        + " mm and height " + mm(height) + " mm, it is drawn smaller.");
                upper = largest;
            }
        }

        private static double positive(double value) {
            return value > 0 ? value : 0;
        }

        /** Keep the parts on the web within the height, taken by the given number of upper radii on top. */
        private void fitWeb(int radii) {
            var free = height - radii * upper;
            if (lower + connection > free + 1e-9) {
                warnings.add("Lower radius " + mm(lower) + " mm, connection length " + mm(connection)
                        + " mm and upper radius " + mm(upper) + " mm exceed the height " + mm(height)
                        + " mm, the connection length is shortened.");
                connection = Math.max(0, free - lower);
                lower = Math.min(lower, Math.max(0, free));
            }
        }

        void openAsymmetric() {
            fitWeb(2);
            var right = face + width - upper;
            add(face - lower, 0);
            arc(face, 0, lower, 180, 90);
            add(face, lower + connection);
            add(face, height - 2 * upper);
            arc(face, height - upper, upper, 270, 90);
            add(face + width - 2 * upper, height);
            arc(face + width - 2 * upper, height - upper, upper, 90, 0);
            add(right, 0);

            dimension(Kind.HEIGHT, new Point2d(face + width - 2 * upper, height), new Point2d(right, 0), height);
            dimension(Kind.WIDTH, new Point2d(face - upper, height - upper), new Point2d(right, height - upper), width);
            radius(Kind.UPPER_RADIUS, face + width - 2 * upper, height - upper, upper, 45);
            radius(Kind.LOWER_RADIUS, face, 0, lower, 135);
            connectionDimension(face);
        }

        void openSymmetric() {
            var centre = (profile.minU() + profile.maxU()) / 2;
            var left = centre - width / 2;
            var right = centre + width / 2;
            add(left, 0);
            add(left, height - upper);
            arc(left + upper, height - upper, upper, 180, 90);
            add(right - upper, height);
            arc(right - upper, height - upper, upper, 90, 0);
            add(right, 0);

            dimension(Kind.HEIGHT, new Point2d(right - upper, height), new Point2d(right, 0), height);
            dimension(Kind.WIDTH, new Point2d(left, height - upper), new Point2d(right, height - upper), width);
            radius(Kind.UPPER_RADIUS, right - upper, height - upper, upper, 45);
        }

        void slit() {
            fitWeb(2);
            // the opening around the flange starts where the welded web ends
            var bottom = lower + connection;
            double left;
            double right;
            if (asymmetric) {
                left = face - upper;
                right = face + width - upper;
            } else {
                var centre = (profile.minU() + profile.maxU()) / 2;
                left = centre - width / 2;
                right = centre + width / 2;
            }
            var near = Math.clamp(face - left, 0, upper);
            var far = Math.clamp(right - farFace, 0, upper);
            add(face - lower, 0);
            arc(face, 0, lower, 180, 90);
            add(face, bottom);
            arc(left + near, bottom + near, near, 270, 180);
            add(left, height - upper);
            arc(left + upper, height - upper, upper, 180, 90);
            add(right - upper, height);
            arc(right - upper, height - upper, upper, 90, 0);
            add(right, bottom + far);
            arc(right - far, bottom + far, far, 0, -90);
            add(farFace, bottom);
            add(farFace, lower);
            arc(farFace, 0, lower, 90, 0);

            checkFlange(left, right, bottom);

            dimension(Kind.HEIGHT, new Point2d(right - upper, height), new Point2d(farFace + lower, 0), height);
            dimension(Kind.WIDTH, new Point2d(left, height - upper), new Point2d(right, height - upper), width);
            radius(Kind.UPPER_RADIUS, right - upper, height - upper, upper, 45);
            radius(Kind.LOWER_RADIUS, face, 0, lower, 135);
            connectionDimension(farFace);
        }

        /** The flange has to stay within the width, above the welded part of the web and below the far edge. */
        private void checkFlange(double left, double right, double bottom) {
            var outside = profile.contours().stream().flatMap(List::stream)
                    .filter(point -> point.x < face - 1e-6 || point.x > farFace + 1e-6)
                    .anyMatch(point -> point.x < left - 1e-6 || point.x > right + 1e-6
                            || point.y < bottom - 1e-6 || point.y > height + 1e-6);
            if (outside) {
                warnings.add("The flange reaches outside the slot given by width " + mm(width) + " mm, height "
                        + mm(height) + " mm and upper radius " + mm(upper) + " mm.");
            }
        }

        private void connectionDimension(double u) {
            dimension(Kind.CONNECTION_LENGTH, new Point2d(u, lower), new Point2d(u, lower + connection),
                    connection);
        }

        private void radius(Kind kind, double u, double v, double radius, double degrees) {
            var angle = Math.toRadians(degrees);
            dimension(kind, new Point2d(u, v),
                    new Point2d(u + radius * Math.cos(angle), v + radius * Math.sin(angle)), radius);
        }

        private void dimension(Kind kind, Point2d a, Point2d b, double value) {
            if (value > 0) {
                dimensions.add(new Dimension(kind, a, b, value));
            }
        }

        private void add(double u, double v) {
            var last = points.isEmpty() ? null : points.getLast();
            if (last == null || Math.abs(last.x - u) > 1e-9 || Math.abs(last.y - v) > 1e-9) {
                points.add(new Point2d(u, v));
            }
        }

        private void arc(double u, double v, double radius, double from, double to) {
            for (int i = 0; i <= ARC_STEPS; i++) {
                var angle = Math.toRadians(from + (to - from) * i / ARC_STEPS);
                add(u + radius * Math.cos(angle), v + radius * Math.sin(angle));
            }
        }
    }
}
