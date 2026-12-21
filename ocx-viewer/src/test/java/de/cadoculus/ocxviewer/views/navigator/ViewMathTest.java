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
package de.cadoculus.ocxviewer.views.navigator;

import javafx.geometry.Point3D;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewMathTest {

    private static final double EPS = 1e-9;
    private static final Point3D PIVOT = new Point3D(10, 5, 2);

    /** a starboard view at distance 50 */
    private static CameraPose start() {
        return CameraPose.looking(PIVOT, new Point3D(0, 1, 0), new Point3D(0, 0, 1), 50);
    }

    private static void assertVector(Point3D expected, Point3D actual) {
        assertEquals(expected.getX(), actual.getX(), 1e-9, () -> expected + " != " + actual);
        assertEquals(expected.getY(), actual.getY(), 1e-9, () -> expected + " != " + actual);
        assertEquals(expected.getZ(), actual.getZ(), 1e-9, () -> expected + " != " + actual);
    }

    private static void assertPose(CameraPose expected, CameraPose actual) {
        assertVector(expected.eye(), actual.eye());
        assertVector(expected.right(), actual.right());
        assertVector(expected.down(), actual.down());
        assertVector(expected.forward(), actual.forward());
        assertVector(expected.pivot(), actual.pivot());
    }

    private static void assertOrthonormal(CameraPose p) {
        assertEquals(1, p.right().magnitude(), EPS);
        assertEquals(1, p.down().magnitude(), EPS);
        assertEquals(1, p.forward().magnitude(), EPS);
        assertEquals(0, p.right().dotProduct(p.down()), EPS);
        assertEquals(0, p.right().dotProduct(p.forward()), EPS);
        // right-handed like the JavaFX camera: right x down = forward
        assertVector(p.forward(), p.right().crossProduct(p.down()));
    }

    @Test
    void bottomFaceLooksUp() {
        var pose = ViewMath.lookFrom(start(), new Point3D(0, 0, -1));
        assertVector(new Point3D(0, 0, 1), pose.forward());
        assertOrthonormal(pose);
    }

    @Test
    void topFaceLooksDownWithForeToTheRight() {
        var pose = ViewMath.lookFrom(start(), new Point3D(0, 0, 1));
        assertVector(new Point3D(0, 0, -1), pose.forward());
        assertVector(new Point3D(1, 0, 0), pose.right());
        assertOrthonormal(pose);
    }

    @Test
    void topAftChamfer() {
        var pose = ViewMath.lookFrom(start(), new Point3D(-1, 0, 1));
        assertVector(new Point3D(1, 0, -1).normalize(), pose.forward());
    }

    @Test
    void topAftPsCornerWithZUp() {
        var pose = ViewMath.lookFrom(start(), new Point3D(-1, 1, 1));
        assertVector(new Point3D(1, -1, -1).normalize(), pose.forward());
        // +Z points up on screen: its screen-y component is positive and it has no screen-x component
        assertEquals(0, pose.right().dotProduct(new Point3D(0, 0, 1)), EPS);
        assertTrue(pose.up().dotProduct(new Point3D(0, 0, 1)) > 0);
        assertOrthonormal(pose);
    }

    @Test
    void everyOperationKeepsTheDistance() {
        var s = start();
        var poses = new ArrayList<CameraPose>();
        for (var r : ViewMath.Rotation.values()) {
            poses.add(ViewMath.rotate(s, r, 45));
        }
        poses.add(ViewMath.flip(s));
        poses.add(ViewMath.lookFrom(s, new Point3D(1, 1, 1)));
        for (var p : poses) {
            assertEquals(50, p.distance(), 1e-9);
            assertVector(PIVOT, p.pivot());
            assertOrthonormal(p);
            // the pivot stays in the middle of the view
            assertVector(p.forward(), p.pivot().subtract(p.eye()).normalize());
        }
    }

    @Test
    void fourRightStepsAndEightRollsReturn() {
        var p = start();
        for (int i = 0; i < 8; i++) {
            p = ViewMath.rotate(p, ViewMath.Rotation.RIGHT, 45);
        }
        assertPose(start(), p);

        p = start();
        for (int i = 0; i < 8; i++) {
            p = ViewMath.rotate(p, ViewMath.Rotation.ROLL_CW, 45);
        }
        assertPose(start(), p);
    }

    @Test
    void rightTurnsTheModelRightOnScreen() {
        // a point in front of the pivot (towards the viewer) must move to the right on screen
        var s = start();
        var front = PIVOT.subtract(s.forward().multiply(10));
        var p = ViewMath.rotate(s, ViewMath.Rotation.RIGHT, 45);
        assertTrue(front.subtract(p.eye()).dotProduct(p.right()) > 0);
    }

    @Test
    void upMovesTheCameraUpOverTheModel() {
        // the far side of the model moves up on screen, the side facing the viewer moves down
        var s = start();
        var front = PIVOT.subtract(s.forward().multiply(10));
        var back = PIVOT.add(s.forward().multiply(10));
        var p = ViewMath.rotate(s, ViewMath.Rotation.UP, 45);
        assertTrue(back.subtract(p.eye()).dotProduct(p.up()) > 0, "far side up");
        assertTrue(front.subtract(p.eye()).dotProduct(p.down()) > 0, "near side down");
        assertTrue(p.eye().subtract(PIVOT).dotProduct(s.up()) > 0, "the camera moved up");
    }

    @Test
    void downIsTheOppositeOfUp() {
        var s = start();
        assertPose(s, ViewMath.rotate(ViewMath.rotate(s, ViewMath.Rotation.UP, 45), ViewMath.Rotation.DOWN, 45));
        var p = ViewMath.rotate(s, ViewMath.Rotation.DOWN, 45);
        assertTrue(p.eye().subtract(PIVOT).dotProduct(s.down()) > 0, "the camera moved down");
    }

    @Test
    void rollClockwiseTurnsTheModelClockwise() {
        // a point to the right of the pivot moves downwards on screen for a clockwise turn
        var s = start();
        var rightPoint = PIVOT.add(s.right().multiply(10));
        var p = ViewMath.rotate(s, ViewMath.Rotation.ROLL_CW, 45);
        assertTrue(rightPoint.subtract(p.eye()).dotProduct(p.down()) > 0);
        assertVector(s.forward(), p.forward());
    }

    @Test
    void flipTwiceReturns() {
        var flipped = ViewMath.flip(start());
        assertVector(new Point3D(0, -1, 0), flipped.forward());
        assertVector(start().up(), flipped.up());
        assertOrthonormal(flipped);
        assertPose(start(), ViewMath.flip(flipped));
    }

    @Test
    void homeLooksForwardDownToPort() {
        var home = ViewMath.home(PIVOT, 30);
        assertVector(new Point3D(1, 1, -1).normalize(), home.forward());
        assertEquals(30, home.distance(), EPS);
        assertTrue(home.up().getZ() > 0);
        assertOrthonormal(home);
    }

    @Test
    void interpolationEnds() {
        var a = start();
        var b = ViewMath.lookFrom(a, new Point3D(-1, 1, 1));
        assertPose(a, ViewMath.interpolate(a, b, 0));
        assertPose(b, ViewMath.interpolate(a, b, 1));
        var mid = ViewMath.interpolate(a, b, 0.5);
        assertOrthonormal(mid);
        assertEquals(50, mid.distance(), 1e-9);
    }

    @Test
    void interpolationMovesThePivotAndDistance() {
        var a = start();
        var b = CameraPose.looking(new Point3D(0, 0, 0), new Point3D(1, 0, 0), new Point3D(0, 0, 1), 10);
        var mid = ViewMath.interpolate(a, b, 0.5);
        assertVector(new Point3D(5, 2.5, 1), mid.pivot());
        assertEquals(30, mid.distance(), 1e-9);
    }

    @Test
    void fitDistancePutsAllCornersIntoTheView() {
        double half = 5; // a 10 m cube
        var centre = new Point3D(100, 0, 0);
        var corners = new ArrayList<Point3D>();
        for (int x = -1; x <= 1; x += 2)
            for (int y = -1; y <= 1; y += 2)
                for (int z = -1; z <= 1; z += 2)
                    corners.add(centre.add(x * half, y * half, z * half));

        var forward = new Point3D(1, 1, -1).normalize();
        var up = ViewMath.screenUpFor(forward);
        double tanV = Math.tan(Math.toRadians(15));
        double aspect = 1.5;
        double usable = 0.9;
        double d = ViewMath.fitDistance(corners, centre, forward, up, tanV, aspect, usable);

        var pose = CameraPose.looking(centre, forward, up, d);
        double maxRatio = 0;
        for (var c : corners) {
            var rel = c.subtract(pose.eye());
            double depth = rel.dotProduct(pose.forward());
            assertTrue(depth > 0);
            double sx = Math.abs(rel.dotProduct(pose.right())) / depth / (tanV * aspect * usable);
            double sy = Math.abs(rel.dotProduct(pose.up())) / depth / (tanV * usable);
            assertTrue(sx <= 1 + 1e-9 && sy <= 1 + 1e-9, "corner outside the view");
            maxRatio = Math.max(maxRatio, Math.max(sx, sy));
        }
        assertEquals(1.0, maxRatio, 1e-9, "one corner must touch the edge of the usable view");
    }

    @Test
    void screenUpForSideViewsIsZ() {
        assertVector(new Point3D(0, 0, 1), ViewMath.screenUpFor(new Point3D(0, 1, 0)));
        assertVector(new Point3D(0, 0, 1), ViewMath.screenUpFor(new Point3D(-1, 0, 0)));
    }

    @Test
    void affineRoundTrip() {
        var p = ViewMath.lookFrom(start(), new Point3D(-1, 1, 1));
        var back = CameraPose.fromAffine(p.toAffine(), p.pivot());
        assertPose(p, back);
    }
}
