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

import org.junit.jupiter.api.Test;

import javax.vecmath.Point3d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContourRingsTest {

    private static final Point3d A = new Point3d(0, 0, 0);
    private static final Point3d B = new Point3d(100, 0, 0);
    private static final Point3d C = new Point3d(100, 100, 0);
    private static final Point3d D = new Point3d(0, 100, 0);

    private static void assertRing(List<List<Point3d>> curves) {
        var loops = ContourRings.chain(curves);
        assertEquals(1, loops.size());
        assertTrue(loops.getFirst().closed());
        assertEquals(5, loops.getFirst().points().size());
    }

    @Test
    void chainsOrderedUnorderedAndReversedCurves() {
        assertRing(List.of(List.of(A, B), List.of(B, C), List.of(C, D), List.of(D, A)));
        assertRing(List.of(List.of(C, D), List.of(A, B), List.of(D, A), List.of(B, C)));
        assertRing(List.of(List.of(A, B), List.of(C, B), List.of(A, D), List.of(D, C)));
        // end points within a millimetre count as the same
        assertRing(List.of(List.of(A, B), List.of(new Point3d(100.5, 0, 0), C, D, A)));
    }

    @Test
    void keepsOpenCurvesOpenAndRingsApart() {
        var open = ContourRings.chain(List.of(List.of(A, B), List.of(B, C)));
        assertEquals(1, open.size());
        assertFalse(open.getFirst().closed());

        var two = ContourRings.chain(List.of(List.of(A, B, C, A), List.of(), List.of(D, new Point3d(0, 200, 0))));
        assertEquals(List.of(true, false), two.stream().map(ContourRings.Loop::closed).toList());
    }
}
