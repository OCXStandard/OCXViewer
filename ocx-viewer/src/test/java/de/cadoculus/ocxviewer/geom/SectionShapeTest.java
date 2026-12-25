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

import javafx.geometry.Point2D;
import org.junit.jupiter.api.Test;

import javax.vecmath.Point3d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SectionShapeTest {

    /** A 2 x 3 triangle in the plane spanned by the two given axes. */
    private static List<List<Point3d>> triangle(int first, int second) {
        double[][] uv = {{0, 0}, {2, 0}, {0, 3}};
        var points = java.util.Arrays.stream(uv).map(p -> {
            var c = new double[3];
            c[first] = p[0];
            c[second] = p[1];
            return new Point3d(c);
        }).toList();
        return List.of(points);
    }

    private static void check(int first, int second, String horizontal, String vertical) {
        var shape = SectionShape.project(triangle(first, second), List.of());
        assertEquals(horizontal, shape.horizontalAxis());
        assertEquals(vertical, shape.verticalAxis());
        assertEquals(List.of(new Point2D(0, 0), new Point2D(2, 0), new Point2D(0, 3)), shape.outer());
        assertEquals(2, shape.bounds().getWidth());
        assertEquals(3, shape.bounds().getHeight());
    }

    @Test
    void shapesInEachCoordinatePlane() {
        check(0, 1, "X", "Y");
        check(0, 2, "X", "Z");
        check(1, 2, "Y", "Z");
    }

    @Test
    void curvesGivenBackwardsAreReversed() {
        var first = List.of(new Point3d(0, 0, 0), new Point3d(0, 1, 0));
        var backwards = List.of(new Point3d(0, 1, 1), new Point3d(0, 1, 0));
        var shape = SectionShape.project(List.of(first, backwards), List.of());
        assertEquals(List.of(new Point2D(0, 0), new Point2D(1, 0), new Point2D(1, 0), new Point2D(1, 1)),
                shape.outer());
    }

    @Test
    void aLineHasNoShape() {
        var line = List.of(List.of(new Point3d(0, 0, 0), new Point3d(1, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> SectionShape.project(line, List.of()));
    }
}
