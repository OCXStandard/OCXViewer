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
import org.ocx_schema.v3x.*;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HoleOutlineTest {

    private static final ObjectFactory FACTORY = new ObjectFactory();

    private static QuantityT mm(double value) {
        var quantity = FACTORY.createQuantityT();
        quantity.setNumericvalue(value);
        return quantity;
    }

    /** Closed, and reaching to the given half width and half height. */
    private static void assertExtent(ParametricHole2DT shape, double u, double v) {
        var points = HoleOutline.parametric(shape);
        assertFalse(points.isEmpty(), shape.getClass().getSimpleName());
        assertTrue(points.getFirst().epsilonEquals(points.getLast(), 1e-6));
        assertEquals(u, points.stream().mapToDouble(p -> p.x).max().orElseThrow(), 1e-6);
        assertEquals(-u, points.stream().mapToDouble(p -> p.x).min().orElseThrow(), 1e-6);
        assertEquals(v, points.stream().mapToDouble(p -> p.y).max().orElseThrow(), 1e-6);
        assertEquals(-v, points.stream().mapToDouble(p -> p.y).min().orElseThrow(), 1e-6);
    }

    private static boolean passes(List<Point2d> points, double u, double v) {
        return points.stream().anyMatch(p -> p.epsilonEquals(new Point2d(u, v), 1e-6));
    }

    @Test
    void circle() {
        var circle = new ParametricCircleT();
        circle.setDiameter(mm(100));
        assertExtent(circle, 50, 50);
    }

    @Test
    void symmetricalHole() {
        var standing = new SymmetricalHoleT();
        standing.setWidth(mm(100));
        standing.setHeight(mm(300));
        assertExtent(standing, 50, 150);
        assertTrue(passes(HoleOutline.parametric(standing), 50, 100));
        var lying = new SymmetricalHoleT();
        lying.setWidth(mm(300));
        lying.setHeight(mm(100));
        assertExtent(lying, 150, 50);
    }

    @Test
    void ellipseAndSuperEllipse() {
        var ellipse = new EllipseT();
        ellipse.setMajorDiameter(mm(200));
        ellipse.setMinorDiameter(mm(100));
        assertExtent(ellipse, 100, 50);
        var superElliptical = new SuperEllipticalT();
        superElliptical.setWidth(mm(200));
        superElliptical.setHeight(mm(100));
        superElliptical.setExponent(4.0);
        assertExtent(superElliptical, 100, 50);
    }

    @Test
    void rectangleWithAndWithoutFillet() {
        var rectangle = new RectangularHoleT();
        rectangle.setWidth(mm(200));
        rectangle.setHeight(mm(100));
        assertExtent(rectangle, 100, 50);
        assertTrue(passes(HoleOutline.parametric(rectangle), 100, 50));
        rectangle.setFilletRadius(mm(20));
        assertExtent(rectangle, 100, 50);
        assertFalse(passes(HoleOutline.parametric(rectangle), 100, 50));
    }

    @Test
    void mickeyMouseEars() {
        var ears = new RectangularMickeyMouseEarsT();
        ears.setWidth(mm(200));
        ears.setHeight(mm(100));
        ears.setRadius(mm(20));
        assertExtent(ears, 120, 70);
    }

    @Test
    void missingDimensionsGiveNothing() {
        assertTrue(HoleOutline.parametric(new ParametricCircleT()).isEmpty());
        assertTrue(HoleOutline.parametric(new RectangularHoleT()).isEmpty());
        assertTrue(HoleOutline.of(null, new Hole2DContourT()).isEmpty());
    }

    @Test
    void placesACatalogueHoleByItsTransformation() {
        var circle = new ParametricCircleT();
        circle.setDiameter(mm(100));
        var hole = new Hole2D();
        hole.setParametricHole2D(FACTORY.createParametricCircle(circle));
        var ref = new HoleRefT();
        ref.setLocalRef(hole);
        var origin = new Point3DT();
        origin.getCoordinates().addAll(List.of(1000d, 2000d, 3000d));
        var x = new Vector3DT();
        x.getDirections().addAll(List.of(0d, 1d, 0d));
        var y = new Vector3DT();
        y.getDirections().addAll(List.of(0d, 0d, 1d));
        var transformation = new TransformationT();
        transformation.setOrigin(origin);
        transformation.setPrimaryAxis(x);
        transformation.setSecondaryAxis(y);
        var reference = new Hole2DContourT();
        reference.setHoleRef(ref);
        reference.setTransformation(transformation);

        var loops = HoleOutline.of(null, reference);
        assertEquals(1, loops.size());
        assertTrue(loops.getFirst().closed());
        for (var point : loops.getFirst().points()) {
            assertEquals(1000, point.x, 1e-6);
            assertEquals(50, point.distance(new Point3d(1000, 2000, 3000)), 1e-6);
        }
    }

    @Test
    void takesTheContoursOfTheSampleCatalogue() throws Exception {
        var ocx = new de.cadoculus.ocxviewer.io.OCXParser(new java.io.File("data/OCXInteroperabilityForum/Testround1/"
                + "TR01 Model Uploads/AVEVA/Schema Version 300/AVEVA-E3D-Model06_OCXv300_161024.3docx")).parse().ocx();
        var vessel = (Vessel) ocx.getForm().getValue();
        var holes = vessel.getPanels().stream().filter(p -> p.getCutBy() != null)
                .flatMap(p -> p.getCutBy().getHole2DContoursAndInnerContours().stream()).toList();
        assertFalse(holes.isEmpty());
        for (var hole : holes) {
            var loops = HoleOutline.of(ocx, hole);
            assertFalse(loops.isEmpty());
            assertTrue(loops.stream().allMatch(ContourRings.Loop::closed));
        }
    }
}
