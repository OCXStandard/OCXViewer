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
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/**
 * Draws the dimensions of all sketches, using the current stroke, fill, line width and font. All positions are canvas
 * coordinates, the placement follows {@link DimensionLayout}.
 *
 * @author Carsten Zerbst
 */
final class DimensionPainter {

    /** How far the extension lines pass the dimension line. */
    private static final double OVERSHOOT = 5;

    private DimensionPainter() {
    }

    /**
     * A linear dimension with its extension lines.
     *
     * @param measuredA the first measured point
     * @param lineA     the end of the dimension line belonging to it
     * @param measuredB the second measured point
     * @param lineB     the end of the dimension line belonging to it
     */
    static void linear(GraphicsContext gc, Point2D measuredA, Point2D lineA, Point2D measuredB, Point2D lineB,
                       String label) {
        extensionLine(gc, measuredA, lineA);
        extensionLine(gc, measuredB, lineB);
        if (lineA.distance(lineB) < 1e-6) {
            return;
        }
        var text = textSize(gc, label);
        paint(gc, DimensionLayout.linear(lineA, lineB, text.getX(), text.getY(), arrowLength(gc), area(gc)), label);
    }

    /** A dimension of the horizontal distance of two points, with the dimension line at the given height. */
    static void horizontal(GraphicsContext gc, double x1, double y1, double x2, double y2, double lineY, String label) {
        linear(gc, new Point2D(x1, y1), new Point2D(x1, lineY), new Point2D(x2, y2), new Point2D(x2, lineY), label);
    }

    /** A dimension of the vertical distance of two points, with the dimension line at the given X. */
    static void vertical(GraphicsContext gc, double x1, double y1, double x2, double y2, double lineX, String label) {
        linear(gc, new Point2D(x1, y1), new Point2D(lineX, y1), new Point2D(x2, y2), new Point2D(lineX, y2), label);
    }

    /** A radius dimension from the centre to a point on the arc. */
    static void radius(GraphicsContext gc, Point2D center, Point2D onArc, String label) {
        if (center.distance(onArc) < 1e-6) {
            return;
        }
        var text = textSize(gc, label);
        paint(gc, DimensionLayout.radius(center, onArc, text.getX(), text.getY(), arrowLength(gc), area(gc)), label);
    }

    /**
     * An angle dimension. Angles are given as on paper: in degrees, counterclockwise from the direction of the X axis.
     *
     * @param extent the angle from start to end, negative for clockwise
     */
    static void angle(GraphicsContext gc, double x, double y, double radius, double start, double extent,
                      String label) {
        gc.strokeArc(x - radius, y - radius, 2 * radius, 2 * radius, start, extent, ArcType.OPEN);
        var text = textSize(gc, label);
        paint(gc, DimensionLayout.angle(new Point2D(x, y), radius, start, extent, text.getX(), text.getY(),
                arrowLength(gc), area(gc)), label);
    }

    /**
     * How far a linear dimension over the given length reaches beyond its end, so that a neighbouring dimension can
     * keep clear: 0 if the text fits, else the arrow tail with the text.
     */
    static double reach(GraphicsContext gc, double length, String label) {
        var width = textSize(gc, label).getX();
        return width <= length ? 0 : arrowLength(gc) + DimensionLayout.GAP + width;
    }

    private static void extensionLine(GraphicsContext gc, Point2D from, Point2D to) {
        var distance = from.distance(to);
        if (distance < 1e-6) {
            return;
        }
        var end = to.add(to.subtract(from).multiply(OVERSHOOT / distance));
        gc.strokeLine(from.getX(), from.getY(), end.getX(), end.getY());
    }

    private static void paint(GraphicsContext gc, DimensionLayout layout, String label) {
        layout.lines().forEach(l -> gc.strokeLine(l.from().getX(), l.from().getY(), l.to().getX(), l.to().getY()));
        layout.arrows().forEach(a -> arrowHead(gc, a.tip(), a.body()));

        var text = layout.text();
        gc.save();
        gc.translate(text.anchor().getX(), text.anchor().getY());
        gc.rotate(text.angle());
        gc.setTextAlign(text.align() < 0 ? TextAlignment.RIGHT
                : text.align() > 0 ? TextAlignment.LEFT : TextAlignment.CENTER);
        gc.fillText(label, 0, 0);
        gc.restore();
    }

    private static double lineWidth(GraphicsContext gc) {
        return Math.min(Math.max(gc.getLineWidth(), 1), 5);
    }

    private static double arrowLength(GraphicsContext gc) {
        return 10 * lineWidth(gc);
    }

    /** A filled arrow head with the current fill. */
    private static void arrowHead(GraphicsContext gc, Point2D tip, Point2D body) {
        var width = lineWidth(gc);
        var base = tip.add(body.multiply(arrowLength(gc)));
        var side = new Point2D(-body.getY(), body.getX()).multiply(3 * width);
        gc.beginPath();
        gc.moveTo(tip.getX(), tip.getY());
        gc.lineTo(base.getX() + side.getX(), base.getY() + side.getY());
        gc.lineTo(base.getX() - side.getX(), base.getY() - side.getY());
        gc.closePath();
        gc.fill();
    }

    /** Width and height of the text in the current font. */
    private static Point2D textSize(GraphicsContext gc, String label) {
        var text = new Text(label);
        text.setFont(gc.getFont());
        var bounds = text.getLayoutBounds();
        return new Point2D(bounds.getWidth(), bounds.getHeight());
    }

    private static DimensionLayout.Area area(GraphicsContext gc) {
        return new DimensionLayout.Area(gc.getCanvas().getWidth(), gc.getCanvas().getHeight());
    }
}
