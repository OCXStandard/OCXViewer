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

import org.junit.jupiter.api.Test;

import javax.vecmath.Point3d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlateCutOutTest {

    private static final List<ContourRings.Loop> PLATE = square(0, 0, 100, true);
    private static final PlateOutline PLANE = PlateOutline.of(List.of(PLATE.getFirst().points())).orElseThrow();

    private static List<ContourRings.Loop> square(double x, double y, double size, boolean closed) {
        return List.of(new ContourRings.Loop(List.of(new Point3d(x, y, 0), new Point3d(x + size, y, 0),
                new Point3d(x + size, y + size, 0), new Point3d(x, y + size, 0), new Point3d(x, y, 0)), closed));
    }

    private static List<Integer> corners(List<ContourRings.Loop> holes) {
        return PlateHoles.cutOut(PLANE, PLATE, holes).orElseThrow().stream().map(ring -> ring.size() - 1).toList();
    }

    @Test
    void aHoleInsideAddsARing() {
        assertEquals(List.of(4, 4), corners(square(40, 40, 20, true)));
    }

    @Test
    void aHoleAcrossTheEdgeLeavesANotch() {
        assertEquals(List.of(8), corners(square(90, 40, 20, true)));
    }

    @Test
    void aHoleOutsideChangesNothing() {
        assertEquals(List.of(4), corners(square(200, 200, 20, true)));
    }

    @Test
    void aPlateWithoutClosedContourCannotBeCut() {
        assertTrue(PlateHoles.cutOut(PLANE, square(0, 0, 100, false), square(40, 40, 20, true)).isEmpty());
    }
}
