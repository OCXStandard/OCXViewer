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

import de.cadoculus.ocxviewer.utils.UnitHelper;
import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Bracket;
import org.ocx_schema.v3x.BracketParameters;
import org.ocx_schema.v3x.Contour3DT;
import org.ocx_schema.v3x.Curve3DT;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Free edge, noses and view direction of parametric brackets. */
class BracketShapeTest {

    private static BracketGeometry bracket(Vector3d u, Vector3d v, double armU, double armV,
                                           double uNose, double vNose, double radius) {
        return bracket(u, v, armU, armV, uNose, vNose, radius, null);
    }

    private static BracketGeometry bracket(Vector3d u, Vector3d v, double armU, double armV,
                                           double uNose, double vNose, double radius, Contour3DT contour) {
        var mm = UnitHelper.getMilliMeterUnit();
        var parameters = new BracketParameters();
        parameters.setOrigin(UnitHelper.toPoint(new Point3d(1000, 2000, 3000), mm));
        parameters.setUDirection(UnitHelper.toVector(u));
        parameters.setVDirection(UnitHelper.toVector(v));
        parameters.setArmLengthU(UnitHelper.toQuantity(armU, mm));
        parameters.setArmLengthV(UnitHelper.toQuantity(armV, mm));
        parameters.setUnose(UnitHelper.toQuantity(uNose, mm));
        parameters.setVnose(UnitHelper.toQuantity(vNose, mm));
        parameters.setFreeEdgeRadius(UnitHelper.toQuantity(radius, mm));
        var bracket = new Bracket();
        bracket.setBracketParameters(parameters);
        bracket.setOuterContour(contour);
        return new BracketGeometry(bracket);
    }

    private static Vector3d direction(double degrees) {
        return new Vector3d(Math.cos(Math.toRadians(degrees)), Math.sin(Math.toRadians(degrees)), 0);
    }

    @Test
    void failingOuterContourKeepsParametricSketch() {
        var parametric = bracket(new Vector3d(1, 0, 0), new Vector3d(0, 1, 0), 200, 200, 0, 0, 0);
        var broken = new Contour3DT() {
            @Override
            public List<JAXBElement<? extends Curve3DT>> getCurve3Ds() {
                throw new NoClassDefFoundError("simulated");
            }
        };
        for (var contour : List.of(new Contour3DT(), broken)) {
            var withContour = bracket(new Vector3d(1, 0, 0), new Vector3d(0, 1, 0), 200, 200, 0, 0, 0, contour);
            assertEquals(parametric.getBracketGeometry2D().p1(), withContour.getBracketGeometry2D().p1());
            assertEquals(parametric.getBracketGeometry2D().p2(), withContour.getBracketGeometry2D().p2());
            assertTrue(withContour.getBracketContour().isEmpty());
        }
    }

    @Test
    void freeEdgeRadiusRange() {
        var x = new Vector3d(1, 0, 0);
        var y = new Vector3d(0, 1, 0);
        for (double radius : new double[]{5, 20000}) {
            var geometry = bracket(x, y, 200, 200, 0, 0, radius);
            assertNull(geometry.getBracketGeometry().p5(), "radius " + radius);
            assertTrue(geometry.getIssues().isEmpty(), geometry.getIssues().toString());
        }
        // the limits are part of the range: 10 mm fits ends 10 mm apart, 10000 mm any
        assertNotNull(bracket(x, y, 10, 10, 0, 0, 10).getBracketGeometry().p5());
        assertNotNull(bracket(x, y, 200, 200, 0, 0, 10000).getBracketGeometry().p5());

        var tooSmall = bracket(x, y, 200, 200, 0, 0, 100);
        assertNull(tooSmall.getBracketGeometry().p5());
        assertTrue(tooSmall.getIssues().iterator().next().startsWith("freeEdgeRadius"));
    }

    @Test
    void nosesAndArcBulgeInwards() {
        for (double angle : new double[]{60, 90, 135}) {
            var u = direction(0);
            var v = direction(angle);
            var g = bracket(u, v, 300, 300, 40, 50, 800).getBracketGeometry();

            var vNose = new Vector3d();
            vNose.sub(g.p3(), g.p1());
            assertEquals(0, vNose.dot(u), 1e-6, "perpendicular to U");
            assertTrue(vNose.dot(v) > 0, "towards V at " + angle);
            var uNose = new Vector3d();
            uNose.sub(g.p4(), g.p2());
            assertEquals(0, uNose.dot(v), 1e-6, "perpendicular to V");
            assertTrue(uNose.dot(u) > 0, "towards U at " + angle);

            // the centre is beyond the chord as seen from the origin, so the arc bulges towards the origin
            var middle = new Point3d();
            middle.interpolate(g.p3(), g.p4(), 0.5);
            assertNotNull(g.p5(), "angle " + angle);
            assertTrue(g.p5().distance(g.origin()) > middle.distance(g.origin()), "angle " + angle);
        }
    }

    @Test
    void viewDirections() {
        var x = new Vector3d(1, 0, 0);
        var y = new Vector3d(0, 1, 0);
        var z = new Vector3d(0, 0, 1);
        // the two arms, then the global directions pointing right and up in the drawing
        Vector3d[][] views = {
                {y, z, y, z},
                {x, z, x, z},
                {x, y, x, y},
        };
        for (var view : views) {
            for (int signA : new int[]{1, -1}) {
                for (int signB : new int[]{1, -1}) {
                    var u = new Vector3d(view[0]);
                    u.scale(signA);
                    var v = new Vector3d(view[1]);
                    v.scale(signB);
                    assertAxes(bracket(u, v, 300, 200, 0, 0, 0), view[2], view[3]);
                    assertAxes(bracket(v, u, 200, 300, 0, 0, 0), view[2], view[3]);
                }
            }
        }
    }

    @Test
    void swappedArmsGiveTheSameDrawing() {
        var u = new Vector3d(0.2, 1, 0.1);
        u.normalize();
        var v = new Vector3d(0, 0, 1);
        var first = bracket(u, v, 300, 200, 20, 30, 0).getBracketGeometry2D();
        var second = bracket(v, u, 200, 300, 30, 20, 0).getBracketGeometry2D();
        assertTrue(first.p1().epsilonEquals(second.p2(), 1e-6));
        assertTrue(first.p3().epsilonEquals(second.p4(), 1e-6));
        assertTrue(first.origin().epsilonEquals(second.origin(), 1e-6));
    }

    @Test
    void aNormalAtFortyFiveDegrees() {
        var u = new Vector3d(1, -1, 0);
        u.normalize();
        assertNotNull(bracket(u, new Vector3d(0, 0, 1), 300, 200, 0, 0, 0).getBracketGeometry2D());
    }

    private static void assertAxes(BracketGeometry geometry, Vector3d right, Vector3d up) {
        var transform = geometry.getBracketGeometry2D().global2localT();
        var drawnRight = new Vector3d(right);
        transform.transform(drawnRight);
        assertTrue(drawnRight.epsilonEquals(new Vector3d(1, 0, 0), 1e-6), right + " is drawn " + drawnRight);
        var drawnUp = new Vector3d(up);
        transform.transform(drawnUp);
        // the Y axis of the canvas points downwards
        assertTrue(drawnUp.epsilonEquals(new Vector3d(0, -1, 0), 1e-6), up + " is drawn " + drawnUp);
    }
}
