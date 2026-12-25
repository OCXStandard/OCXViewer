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

import javafx.geometry.BoundingBox;
import javafx.geometry.Point2D;

import javax.vecmath.Point3d;
import java.util.ArrayList;
import java.util.List;

/**
 * The 2D view of the shape of a user defined bar section. The schema does not say which 3D axes are the
 * section's U and V, so the shape is projected along the axis in which it extends least.
 *
 * @param outer          the points of the outer contour
 * @param inner          the points of the inner contour, empty if there is none
 * @param horizontalAxis the 3D axis running to the right: X or Y
 * @param verticalAxis   the 3D axis running upwards: Y or Z
 * @author Carsten Zerbst
 */
public record SectionShape(List<Point2D> outer, List<Point2D> inner, String horizontalAxis, String verticalAxis) {

    private static final String[] AXES = {"X", "Y", "Z"};

    /**
     * Project the contours of a section.
     *
     * @param outer the polylines of the curves of the outer contour
     * @param inner the polylines of the curves of the inner contour, may be empty
     * @return the projected shape
     * @throws IllegalArgumentException if the outer contour has no extent in two directions
     */
    public static SectionShape project(List<List<Point3d>> outer, List<List<Point3d>> inner) {
        var outerPoints = join(outer);
        var innerPoints = join(inner);
        var all = new ArrayList<>(outerPoints);
        all.addAll(innerPoints);

        var extent = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            final int a = axis;
            var statistics = all.stream().mapToDouble(p -> coordinate(p, a)).summaryStatistics();
            extent[axis] = all.isEmpty() ? 0 : statistics.getMax() - statistics.getMin();
        }
        int normal = 0;
        for (int axis = 1; axis < 3; axis++) {
            if (extent[axis] < extent[normal]) {
                normal = axis;
            }
        }
        int horizontal = normal == 0 ? 1 : 0;
        int vertical = normal == 2 ? 1 : 2;
        if (!(extent[horizontal] > 0 && extent[vertical] > 0)) {
            throw new IllegalArgumentException("the shape has no area");
        }
        return new SectionShape(flatten(outerPoints, horizontal, vertical), flatten(innerPoints, horizontal, vertical),
                AXES[horizontal], AXES[vertical]);
    }

    /** The bounding box of both contours. */
    public BoundingBox bounds() {
        var all = new ArrayList<>(outer);
        all.addAll(inner);
        var x = all.stream().mapToDouble(Point2D::getX).summaryStatistics();
        var y = all.stream().mapToDouble(Point2D::getY).summaryStatistics();
        return new BoundingBox(x.getMin(), y.getMin(), x.getMax() - x.getMin(), y.getMax() - y.getMin());
    }

    /**
     * Join the polylines of the curves of one contour to one polygon. A curve given in the opposite direction is
     * reversed, so that it continues where the previous one ended.
     */
    private static List<Point3d> join(List<List<Point3d>> curves) {
        var result = new ArrayList<Point3d>();
        for (var curve : curves) {
            var points = new ArrayList<>(curve);
            if (!result.isEmpty() && !points.isEmpty()) {
                var end = result.getLast();
                if (end.distance(points.getLast()) < end.distance(points.getFirst())) {
                    java.util.Collections.reverse(points);
                }
            }
            result.addAll(points);
        }
        return result;
    }

    private static List<Point2D> flatten(List<Point3d> points, int horizontal, int vertical) {
        return points.stream().map(p -> new Point2D(coordinate(p, horizontal), coordinate(p, vertical))).toList();
    }

    private static double coordinate(Point3d point, int axis) {
        return axis == 0 ? point.x : axis == 1 ? point.y : point.z;
    }
}
