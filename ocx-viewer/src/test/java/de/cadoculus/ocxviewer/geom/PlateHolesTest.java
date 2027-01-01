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

class PlateHolesTest {

    /** A rectangle in the plane x = 0. */
    private static List<ContourRings.Loop> rectangle(double y, double z, double width, double height) {
        return ContourRings.chain(List.of(List.of(new Point3d(0, y, z), new Point3d(0, y + width, z),
                new Point3d(0, y + width, z + height), new Point3d(0, y, z + height), new Point3d(0, y, z))));
    }

    private static final List<ContourRings.Loop> PLATE = rectangle(0, 0, 1000, 500);

    private static Boolean overlaps(List<ContourRings.Loop> hole) {
        var plane = PlateOutline.of(PLATE.stream().map(ContourRings.Loop::points).toList()).orElseThrow();
        return PlateHoles.overlaps(plane, PLATE, hole);
    }

    @Test
    void insideAcrossEnclosingTouchingAndOutside() {
        assertEquals(true, overlaps(rectangle(100, 100, 100, 100)));
        // across the seam: both plates get it
        assertEquals(true, overlaps(rectangle(950, 100, 100, 100)));
        assertEquals(true, overlaps(rectangle(-100, -100, 1200, 700)));
        assertEquals(false, overlaps(rectangle(1000, 100, 100, 100)));
        assertEquals(false, overlaps(rectangle(2000, 100, 100, 100)));
    }

    @Test
    void cannotTellWithoutRings() {
        assertNull(overlaps(List.of()));
        assertNull(overlaps(ContourRings.chain(List.of(List.of(new Point3d(0, 10, 10), new Point3d(0, 20, 20))))));
        assertNull(PlateHoles.overlaps(null, PLATE, PLATE));
    }
}
