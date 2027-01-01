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

import org.ocx_schema.v3x.SlotParameters;

import javax.vecmath.Point2d;
import java.util.ArrayList;
import java.util.List;

/**
 * Where the dimensions of a slot and its collar plates attach, in the coordinates of the cross section (u, v in mm,
 * see {@link SlotOutline}). The labels show the values of the file, the places follow the drawn slot.
 *
 * @author Carsten Zerbst
 */
public record SlotDimensions(List<Linear> linear, List<Radius> radii) {

    /**
     * A distance between two points. The dimension line runs through baseFrom and baseTo, moved level steps in the
     * direction out.
     */
    public record Linear(Point2d from, Point2d baseFrom, Point2d to, Point2d baseTo, Point2d out, int level,
                         String label) {
    }

    /** A radius from its centre to a point on the arc. */
    public record Radius(Point2d centre, Point2d onArc, String label) {
    }

    /** The values of a lug plate reference in mm, NaN if not given. */
    public record Lug(double connection, double above) {
    }

    /**
     * @param slot       the drawn slot, null if there is none
     * @param parameters the values of the file, may be null
     * @param lugs       the lug plate references
     */
    public static SlotDimensions of(SlotOutline.Slot slot, SlotParameters parameters, SectionOutline profile,
                                    List<Lug> lugs) {
        var linear = new ArrayList<Linear>();
        var radii = new ArrayList<Radius>();
        var right = profile.maxU();

        if (slot != null && parameters != null) {
            var edge = SlotOutline.edge(slot, profile);
            var r = slot.upper();
            var top = slot.height();
            // the extremes of the upper part, the scallops at the foot do not belong to the width
            var upper = edge.stream().filter(p -> p.y >= top - r - 1e-6).toList();
            var left = upper.stream().mapToDouble(p -> p.x).min().orElse(0);
            right = upper.stream().mapToDouble(p -> p.x).max().orElse(0);
            var span = profile.span(profile.height() / 2);
            var face = span == null ? profile.minU() : span[0];

            var width = StiffenerEndCutGeometry.length(parameters.getWidth());
            if (width > 0) {
                linear.add(new Linear(new Point2d(left, top - r), new Point2d(left, top),
                        new Point2d(right, top - r), new Point2d(right, top), new Point2d(0, 1), 1, label("w", width)));
            }
            var height = StiffenerEndCutGeometry.length(parameters.getHeight());
            if (height > 0) {
                linear.add(new Linear(new Point2d(right, 0), new Point2d(right, 0),
                        new Point2d(right - r, top), new Point2d(right, top), new Point2d(1, 0), 1, label("h", height)));
            }
            var diagonal = Math.sqrt(0.5);
            var upperRadius = StiffenerEndCutGeometry.length(parameters.getUpperRadius());
            if (upperRadius > 0 && r > 0) {
                radii.add(new Radius(new Point2d(right - r, top - r),
                        new Point2d(right - r + r * diagonal, top - r + r * diagonal), label("R", upperRadius)));
            }
            if (slot.kind() != SlotOutline.SlotKind.OPEN_UNCONNECTED_SYMMETRIC) {
                var lower = slot.lower();
                var lowerRadius = StiffenerEndCutGeometry.length(parameters.getLowerRadius());
                if (lowerRadius > 0 && lower > 0) {
                    radii.add(new Radius(new Point2d(face, 0),
                            new Point2d(face - lower * diagonal, lower * diagonal), label("r", lowerRadius)));
                }
                var connection = StiffenerEndCutGeometry.length(parameters.getConnectionLength());
                if (connection > 0 && slot.connection() > 0) {
                    var out = Math.min(left, face - lower);
                    linear.add(new Linear(new Point2d(face, lower), new Point2d(out, lower),
                            new Point2d(face, lower + slot.connection()), new Point2d(out, lower + slot.connection()),
                            new Point2d(-1, 0), 2, label("c", connection)));
                }
            }
        }

        var level = 2;
        for (var lug : lugs) {
            var above = lug.above() > 0 ? lug.above() : 0;
            if (above > 0) {
                linear.add(vertical(right, 0, above, level++, label("above", above)));
            }
            if (lug.connection() > 0) {
                linear.add(vertical(right, above, above + lug.connection(), level++, label("lug c", lug.connection())));
            }
        }
        return new SlotDimensions(linear, radii);
    }

    private static Linear vertical(double u, double from, double to, int level, String label) {
        return new Linear(new Point2d(u, from), new Point2d(u, from), new Point2d(u, to), new Point2d(u, to),
                new Point2d(1, 0), level, label);
    }

    private static String label(String name, double value) {
        return "%s %.1f".formatted(name, value);
    }
}
