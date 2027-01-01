/*
Copyright 2026 Carsten Zerbst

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

import javafx.geometry.Point2D;

import java.util.List;

/**
 * Where the parts of a dimension go, computed from canvas coordinates and the size of the text, without a canvas.
 * See the {@code dimension-drawing} specification: a text which fits sits above its line with the arrows inside,
 * otherwise the arrows point from outside and the text moves beside the dimension. Texts are never upside down and
 * stay within the drawing.
 *
 * @param lines  the lines to draw, the dimension line including its extensions
 * @param arrows the arrow heads
 * @param text   the text position
 * @param inside true if the text fits
 *
 * @author Carsten Zerbst
 */
record DimensionLayout(List<Segment> lines, List<Arrow> arrows, TextPosition text, boolean inside) {

    /** Distance between a line and its text. */
    static final double GAP = 4;

    record Segment(Point2D from, Point2D to) {
    }

    /** An arrow head: its tip and the unit direction from the tip into the head. */
    record Arrow(Point2D tip, Point2D body) {
    }

    /**
     * A text rotated by angle (degrees, clockwise as on a canvas) around the anchor on its baseline; align is -1 for a
     * text ending at the anchor, 0 for a centred one and 1 for one starting there.
     */
    record TextPosition(Point2D anchor, double angle, int align) {
    }

    /** The size of the drawing. */
    record Area(double width, double height) {
    }

    /**
     * A linear dimension between the two ends of its dimension line.
     *
     * @param a          one end of the dimension line, on the extension line
     * @param b          the other end
     * @param textWidth  the width of the text
     * @param textHeight the height of the text
     * @param arrow      the length of an arrow head
     */
    static DimensionLayout linear(Point2D a, Point2D b, double textWidth, double textHeight, double arrow, Area area) {
        var angle = readingAngle(b.subtract(a));
        var reading = direction(angle);
        var above = new Point2D(reading.getY(), -reading.getX());
        // order the ends in reading direction
        var from = a.dotProduct(reading) <= b.dotProduct(reading) ? a : b;
        var to = from == a ? b : a;
        var length = from.distance(to);

        if (textWidth <= length) {
            var anchor = from.midpoint(to).add(above.multiply(GAP));
            return new DimensionLayout(List.of(new Segment(from, to)),
                    List.of(new Arrow(from, reading), new Arrow(to, reading.multiply(-1))),
                    keepVisible(new TextPosition(anchor, angle, 0), textWidth, textHeight, area), true);
        }
        var tail = arrow + GAP;
        var textStart = to.add(reading.multiply(tail));
        var anchor = textStart.add(reading.multiply(textWidth / 2)).add(above.multiply(GAP));
        var position = keepVisible(new TextPosition(anchor, angle, 0), textWidth, textHeight, area);
        return new DimensionLayout(
                List.of(new Segment(from.subtract(reading.multiply(tail)), textStart.add(reading.multiply(textWidth)))),
                List.of(new Arrow(from, reading.multiply(-1)), new Arrow(to, reading)),
                position, false);
    }

    /**
     * A radius dimension from the centre to a point on the arc. Of a centre outside of the drawing only the visible
     * part of the line counts.
     */
    static DimensionLayout radius(Point2D center, Point2D onArc, double textWidth, double textHeight, double arrow,
                                  Area area) {
        var outward = onArc.subtract(center).normalize();
        var start = clip(center, onArc, area);
        var length = start.distance(onArc);

        if (textWidth <= length) {
            var angle = readingAngle(outward);
            var reading = direction(angle);
            var above = new Point2D(reading.getY(), -reading.getX());
            var anchor = start.midpoint(onArc).add(above.multiply(GAP));
            return new DimensionLayout(List.of(new Segment(start, onArc)),
                    List.of(new Arrow(onArc, outward.multiply(-1))),
                    keepVisible(new TextPosition(anchor, angle, 0), textWidth, textHeight, area), true);
        }
        var end = onArc.add(outward.multiply(arrow + GAP));
        var align = outward.getX() < 0 ? -1 : 1;
        var anchor = end.add(align * GAP, textHeight / 3);
        return new DimensionLayout(List.of(new Segment(start, end)),
                List.of(new Arrow(onArc, outward)),
                keepVisible(new TextPosition(anchor, 0, align), textWidth, textHeight, area), false);
    }

    /**
     * An angle dimension. Angles are given as on paper: in degrees, counterclockwise from the direction of the X axis.
     * The arc itself is drawn by the caller, the lines are the tails of arrows pointing from outside.
     */
    static DimensionLayout angle(Point2D vertex, double radius, double start, double extent, double textWidth,
                                 double textHeight, double arrow, Area area) {
        var sign = Math.signum(extent);
        var end = start + extent;
        var startPoint = onCircle(vertex, radius, start);
        var endPoint = onCircle(vertex, radius, end);
        // the tangents in the direction from start to end
        var startTangent = tangent(start).multiply(sign);
        var endTangent = tangent(end).multiply(sign);

        if (textWidth <= radius * Math.toRadians(Math.abs(extent))) {
            var middle = start + extent / 2;
            var anchor = onCircle(vertex, radius + 2 * GAP, middle);
            return new DimensionLayout(List.of(),
                    List.of(new Arrow(startPoint, startTangent), new Arrow(endPoint, endTangent.multiply(-1))),
                    keepVisible(new TextPosition(anchor, 0, side(middle)), textWidth, textHeight, area), true);
        }
        var tail = arrow + GAP;
        var beyond = end + sign * Math.toDegrees((tail + GAP) / radius);
        var anchor = onCircle(vertex, radius, beyond);
        return new DimensionLayout(
                List.of(new Segment(startPoint, startPoint.subtract(startTangent.multiply(tail))),
                        new Segment(endPoint, endPoint.add(endTangent.multiply(tail)))),
                List.of(new Arrow(startPoint, startTangent.multiply(-1)), new Arrow(endPoint, endTangent)),
                keepVisible(new TextPosition(anchor, 0, side(beyond)), textWidth, textHeight, area), false);
    }

    /** The angle of a text along a line: upright or read from the right, i.e. in [-90, 90). */
    static double readingAngle(Point2D line) {
        var angle = Math.toDegrees(Math.atan2(line.getY(), line.getX()));
        if (angle >= 90 - 1e-6) {
            angle -= 180;
        } else if (angle < -90 - 1e-6) {
            angle += 180;
        }
        return angle;
    }

    private static Point2D direction(double angle) {
        var radians = Math.toRadians(angle);
        return new Point2D(Math.cos(radians), Math.sin(radians));
    }

    private static Point2D onCircle(Point2D center, double radius, double angle) {
        var radians = Math.toRadians(angle);
        return new Point2D(center.getX() + radius * Math.cos(radians), center.getY() - radius * Math.sin(radians));
    }

    private static Point2D tangent(double angle) {
        var radians = Math.toRadians(angle);
        return new Point2D(-Math.sin(radians), -Math.cos(radians));
    }

    private static int side(double angle) {
        return Math.cos(Math.toRadians(angle)) < 0 ? -1 : 1;
    }

    /** Move the text by as little as needed to lie within the area. */
    private static TextPosition keepVisible(TextPosition text, double width, double height, Area area) {
        var reading = direction(text.angle());
        var above = new Point2D(reading.getY(), -reading.getX());
        var minX = Double.MAX_VALUE;
        var minY = Double.MAX_VALUE;
        var maxX = -Double.MAX_VALUE;
        var maxY = -Double.MAX_VALUE;
        var left = width * (text.align() - 1) / 2.0;
        for (var along : new double[]{left, left + width}) {
            for (var up : new double[]{-height / 4, 3 * height / 4}) {
                var corner = text.anchor().add(reading.multiply(along)).add(above.multiply(up));
                minX = Math.min(minX, corner.getX());
                maxX = Math.max(maxX, corner.getX());
                minY = Math.min(minY, corner.getY());
                maxY = Math.max(maxY, corner.getY());
            }
        }
        var dx = minX < 0 ? -minX : maxX > area.width() ? area.width() - maxX : 0;
        var dy = minY < 0 ? -minY : maxY > area.height() ? area.height() - maxY : 0;
        return new TextPosition(text.anchor().add(dx, dy), text.angle(), text.align());
    }

    /** The point where the segment from a point outside to a point enters the area, the start if it is inside. */
    private static Point2D clip(Point2D from, Point2D to, Area area) {
        var d = to.subtract(from);
        var t = 0.0;
        if (from.getX() < 0 && d.getX() > 0) {
            t = Math.max(t, -from.getX() / d.getX());
        } else if (from.getX() > area.width() && d.getX() < 0) {
            t = Math.max(t, (area.width() - from.getX()) / d.getX());
        }
        if (from.getY() < 0 && d.getY() > 0) {
            t = Math.max(t, -from.getY() / d.getY());
        } else if (from.getY() > area.height() && d.getY() < 0) {
            t = Math.max(t, (area.height() - from.getY()) / d.getY());
        }
        return from.add(d.multiply(Math.min(t, 1)));
    }
}
