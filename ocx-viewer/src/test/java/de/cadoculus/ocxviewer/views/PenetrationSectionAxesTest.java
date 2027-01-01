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
package de.cadoculus.ocxviewer.views;

import org.junit.jupiter.api.Test;

import javax.vecmath.Point2d;
import javax.vecmath.Vector3d;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PenetrationSectionAxesTest {

    private static void assertPlace(double x, double y, Vector3d web, Vector3d flange, double u, double v) {
        var place = PenetrationPage.SectionAxes.of(web, flange).toView(new Point2d(u, v));
        assertTrue(place.epsilonEquals(new Point2d(x, y), 1e-9), place::toString);
    }

    @Test
    void seesALongitudinalFromFore() {
        // web upwards, flange to port: port is on the right when seen from fore
        assertPlace(10, 100, new Vector3d(0, 0, 1), new Vector3d(0, 1, 0), 10, 100);
        assertPlace(-10, 100, new Vector3d(0, 0, 1), new Vector3d(0, -1, 0), 10, 100);
        // web to port, flange downwards
        assertPlace(100, -10, new Vector3d(0, 1, 0), new Vector3d(0, 0, -1), 10, 100);
    }

    @Test
    void seesATransverseFromStarboard() {
        // flange to fore, which is on the right
        assertPlace(10, 100, new Vector3d(0, 0, 1), new Vector3d(1, 0, 0), 10, 100);
        assertPlace(-10, 100, new Vector3d(0, 0, 1), new Vector3d(-1, 0, 0), 10, 100);
    }

    @Test
    void seesAVerticalFromTop() {
        // web to fore (right), flange to port (up)
        assertPlace(100, 10, new Vector3d(1, 0, 0), new Vector3d(0, 1, 0), 10, 100);
        assertPlace(100, -10, new Vector3d(1, 0, 0), new Vector3d(0, -1, 0), 10, 100);
    }

    private static void assertBand(Point2d web, double... xy) {
        var corners = PenetrationPage.plateBand(web, 100, 50, 10);
        for (int i = 0; i < 4; i++) {
            var expected = new Point2d(xy[2 * i], xy[2 * i + 1]);
            assertTrue(corners.get(i).epsilonEquals(expected, 1e-9), corners::toString);
        }
    }

    @Test
    void putsThePlateAgainstTheWeb() {
        // standing profile: the plate is below the footpoint, over the whole width
        assertBand(new Point2d(0, 1), -100, 0, 100, 0, 100, -10, -100, -10);
        // hanging profile: above
        assertBand(new Point2d(0, -1), 100, 0, -100, 0, -100, 10, 100, 10);
        // web to the right: an upright band on the left
        assertBand(new Point2d(1, 0), 0, 50, 0, -50, -10, -50, -10, 50);
    }

    @Test
    void runsThePenetratedPlateFromTheBandAlongTheWeb() {
        var corners = PenetrationPage.penetratedPlate(new Point2d(0, -1), 100, 50, 30, 4, new java.util.Random(1));
        // the baseline is the edge of the band
        assertTrue(corners.get(0).epsilonEquals(new Point2d(100, 0), 1e-9), corners::toString);
        assertTrue(corners.get(1).epsilonEquals(new Point2d(-100, 0), 1e-9), corners::toString);
        // the rest hangs with the web, wiggling within half the given amount
        assertTrue(corners.stream().skip(2).allMatch(p -> p.y < 0 && p.y >= -32 && Math.abs(p.x) <= 102),
                corners::toString);
    }

    @Test
    void needsTwoDifferentDirections() {
        assertNull(PenetrationPage.SectionAxes.of(new Vector3d(0, 0, 1), new Vector3d(0, 0, 1)));
    }
}
