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
import java.util.function.Consumer;

/**
 * The edge of the slot of a penetration, in the coordinates of the cross section passing through it (u across the
 * web towards the flange, v along the web from the footpoint, mm). Shared by the penetration page and the plate
 * sketch.
 *
 * @author Carsten Zerbst
 */
public final class SlotOutline {

    private SlotOutline() {
    }

    /**
     * Find the kind of the slot and check its values, adding a message for each problem.
     *
     * @return the slot to draw, null if it cannot be drawn
     */
    public static Slot check(SlotParameters parameters, Consumer<String> addWarning,
                             Consumer<String> addError) {
        if (parameters == null) {
            addWarning.accept("No slot parameters are given.");
            return null;
        }
        var width = StiffenerEndCutGeometry.length(parameters.getWidth());
        var height = StiffenerEndCutGeometry.length(parameters.getHeight());
        if (!(width > 0 && height > 0)) {
            addError.accept("The slot cannot be drawn, its width or height is missing.");
            return null;
        }
        var upper = Math.max(0, orZero(StiffenerEndCutGeometry.length(parameters.getUpperRadius())));
        var lower = Math.max(0, orZero(StiffenerEndCutGeometry.length(parameters.getLowerRadius())));
        var connection = Math.max(0, orZero(StiffenerEndCutGeometry.length(parameters.getConnectionLength())));

        var open = "Open".equalsIgnoreCase(parameters.getSlotType());
        SlotKind kind = null;
        if (open && !parameters.isAsymmetric() && connection == 0) {
            kind = SlotKind.OPEN_UNCONNECTED_SYMMETRIC;
        } else if (open && parameters.isAsymmetric() && connection > 0) {
            kind = SlotKind.OPEN_CONNECTED_ASYMMETRIC;
        } else if ("Slit".equalsIgnoreCase(parameters.getSlotType())) {
            kind = parameters.isAsymmetric() ? SlotKind.SLIT_ASYMMETRIC : SlotKind.SLIT_SYMMETRIC;
        }
        if (kind == null) {
            addWarning.accept("There is no drawing yet for a slot of type %s, %s, %s.".formatted(
                    parameters.getSlotType() == null ? "not given" : parameters.getSlotType(),
                    parameters.isAsymmetric() ? "asymmetric" : "symmetric",
                    connection > 0 ? "connected" : "unconnected"));
            return null;
        }

        var largest = Math.min(width, height) / 2;
        if (upper > largest) {
            addWarning.accept("The upper radius %.1f mm does not fit into width and height, it is drawn smaller.".formatted(upper));
            upper = largest;
        }
        var free = height - 2 * upper;
        if (kind != SlotKind.OPEN_UNCONNECTED_SYMMETRIC && lower + connection > free) {
            addWarning.accept("Lower radius, connection length and upper radius exceed the height, "
                    + "the connection length is drawn shorter.");
            lower = Math.min(lower, free);
            connection = free - lower;
        }
        return new Slot(kind, width, height, upper, lower, connection);
    }

    private static double orZero(double value) {
        return Double.isNaN(value) ? 0 : value;
    }

    /** @return the edge of the slot in section coordinates, from one end on the plate band to the other */
    public static List<Point2d> edge(Slot slot, SectionOutline profile) {
        // the sides of the web
        var span = profile.span(profile.height() / 2);
        var face = span == null ? profile.minU() : span[0];
        var farFace = span == null ? profile.maxU() : span[1];
        return switch (slot.kind()) {
            case OPEN_UNCONNECTED_SYMMETRIC -> paintOpenUnconnectedSymmetric(slot, (profile.minU() + profile.maxU()) / 2);
            case OPEN_CONNECTED_ASYMMETRIC -> paintOpenConnectedAsymmetric(slot, face);
            case SLIT_SYMMETRIC -> paintSlitSymmetric(slot, face, farFace);
            case SLIT_ASYMMETRIC -> paintSlitAsymmetric(slot, face, farFace);
        };
    }

    /**
     * An open slot around the whole profile: two straight sides and rounded upper corners.
     *
     * @param centre the u in the middle of the slot
     */
    static List<Point2d> paintOpenUnconnectedSymmetric(Slot slot, double centre) {
        var left = centre - slot.width() / 2;
        var right = centre + slot.width() / 2;
        var r = slot.upper();
        var path = new SlotPath();
        path.lineTo(left, 0);
        path.arc(left + r, slot.height() - r, r, 180, 90);
        path.arc(right - r, slot.height() - r, r, 90, 0);
        path.lineTo(right, 0);
        return path.points;
    }

    /**
     * An open slot welded to the web: a scallop of the lower radius at the foot, the connection along the web, above
     * it a half circle of the upper radius towards the back of the web, and a straight side at the flange.
     *
     * @param face the u of the web side which is welded
     */
    static List<Point2d> paintOpenConnectedAsymmetric(Slot slot, double face) {
        var r = slot.upper();
        var right = face - r + slot.width();
        var path = new SlotPath();
        path.lineTo(face - slot.lower(), 0);
        path.arc(face, 0, slot.lower(), 180, 90);
        path.lineTo(face, slot.lower() + slot.connection());
        path.lineTo(face, slot.height() - 2 * r);
        path.arc(face, slot.height() - r, r, 270, 90);
        path.arc(right - r, slot.height() - r, r, 90, 0);
        path.lineTo(right, 0);
        return path.points;
    }

    /**
     * A slit with the opening around the flange shared evenly to both sides of the web.
     *
     * @param face    the u of the web side where the slit starts
     * @param farFace the u of the other web side
     */
    static List<Point2d> paintSlitSymmetric(Slot slot, double face, double farFace) {
        var middle = (face + farFace) / 2;
        return paintSlit(slot, face, farFace, middle - slot.width() / 2, middle + slot.width() / 2);
    }

    /**
     * A slit whose opening starts with the left upper radius directly at the web.
     *
     * @param face    the u of the web side where the slit starts
     * @param farFace the u of the other web side
     */
    static List<Point2d> paintSlitAsymmetric(Slot slot, double face, double farFace) {
        var left = face - slot.upper();
        return paintSlit(slot, face, farFace, left, left + slot.width());
    }

    /**
     * Up one side of the web, starting with a quarter circle, around the opening for the flange and down the other
     * side, ending with a quarter circle. The ends of the opening are half circles if its height is twice the upper
     * radius, else quarter circles with a straight line between them.
     */
    private static List<Point2d> paintSlit(Slot slot, double face, double farFace, double left, double right) {
        var r = slot.upper();
        var bottom = slot.lower() + slot.connection();
        // the lower corners cannot be larger than the room beside the web
        var near = Math.clamp(face - left, 0, r);
        var far = Math.clamp(right - farFace, 0, r);
        var path = new SlotPath();
        path.lineTo(face - slot.lower(), 0);
        path.arc(face, 0, slot.lower(), 180, 90);
        path.lineTo(face, bottom);
        path.arc(left + near, bottom + near, near, 270, 180);
        path.arc(left + r, slot.height() - r, r, 180, 90);
        path.arc(right - r, slot.height() - r, r, 90, 0);
        path.arc(right - far, bottom + far, far, 0, -90);
        path.lineTo(farFace, bottom);
        path.arc(farFace, 0, slot.lower(), 90, 0);
        return path.points;
    }

    /** The slot kinds which can be drawn. */
    public enum SlotKind {OPEN_UNCONNECTED_SYMMETRIC, OPEN_CONNECTED_ASYMMETRIC, SLIT_SYMMETRIC, SLIT_ASYMMETRIC}

    /** The slot to draw, lengths in mm. */
    public record Slot(SlotKind kind, double width, double height, double upper, double lower, double connection) {
    }

    /** Collects the edge of a slot in section coordinates (u, v). */
    private static final class SlotPath {
        private static final int ARC_STEPS = 16;
        final List<Point2d> points = new ArrayList<>();

        void lineTo(double u, double v) {
            points.add(new Point2d(u, v));
        }

        /** An arc around (u, v), angles in degrees counterclockwise from the u axis. */
        void arc(double u, double v, double radius, double from, double to) {
            for (int i = 0; i <= ARC_STEPS; i++) {
                var angle = Math.toRadians(from + (to - from) * i / ARC_STEPS);
                lineTo(u + radius * Math.cos(angle), v + radius * Math.sin(angle));
            }
        }
    }
}
