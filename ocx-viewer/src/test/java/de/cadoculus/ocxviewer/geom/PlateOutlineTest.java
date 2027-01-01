package de.cadoculus.ocxviewer.geom;

import org.junit.jupiter.api.Test;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlateOutlineTest {

    private static List<Point3d> polyline(double... xyz) {
        var points = new java.util.ArrayList<Point3d>();
        for (int i = 0; i < xyz.length; i += 3) {
            points.add(new Point3d(xyz[i], xyz[i + 1], xyz[i + 2]));
        }
        return points;
    }

    private static void assertDirection(Vector3d expected, Vector3d actual) {
        expected.normalize();
        assertTrue(expected.epsilonEquals(actual, 1e-9), () -> expected + " expected, got " + actual);
    }

    @Test
    void transversePlateIsSeenFromFore() {
        var outline = PlateOutline.of(List.of(polyline(
                10, 0, 0, 10, 400, 0, 10, 400, 200, 10, 0, 200, 10, 0, 0))).orElseThrow();
        assertDirection(new Vector3d(1, 0, 0), outline.normal());
        assertDirection(new Vector3d(0, 1, 0), outline.right());
        assertDirection(new Vector3d(0, 0, 1), outline.up());
        assertEquals(new Point2d(-200, -100), outline.polylines().getFirst().getFirst());
    }

    @Test
    void deckPlateIsSeenFromTopAndShellFromStarboard() {
        var deck = PlateOutline.of(List.of(polyline(0, 0, 5, 300, 0, 5, 300, 100, 5, 0, 100, 5, 0, 0, 5))).orElseThrow();
        assertDirection(new Vector3d(0, 0, 1), deck.normal());
        assertDirection(new Vector3d(1, 0, 0), deck.right());
        var shell = PlateOutline.of(List.of(polyline(0, 5, 0, 300, 5, 0, 300, 5, 100, 0, 5, 100, 0, 5, 0))).orElseThrow();
        assertDirection(new Vector3d(0, -1, 0), shell.normal());
        assertDirection(new Vector3d(1, 0, 0), shell.right());
        assertDirection(new Vector3d(0, 0, 1), shell.up());
    }

    @Test
    void inclinedPlaneIsFittedWhateverTheSampling() {
        // z = 0.5 * y, the lower edge given by many points
        var lower = new java.util.ArrayList<Point3d>();
        for (int i = 0; i <= 100; i++) {
            lower.add(new Point3d(3 * i, 0, 0));
        }
        var rest = polyline(300, 0, 0, 300, 200, 100, 0, 200, 100, 0, 0, 0);
        var outline = PlateOutline.of(List.of(lower, rest)).orElseThrow();
        assertDirection(new Vector3d(0, -0.5, 1), outline.normal());
        assertEquals(150, outline.origin().x, 1e-6);
        assertEquals(100, outline.origin().y, 1e-6);
    }

    @Test
    void noPlaneForAStraightLine() {
        assertTrue(PlateOutline.of(List.of()).isEmpty());
        assertTrue(PlateOutline.of(List.of(polyline(0, 0, 0, 10, 10, 10, 20, 20, 20))).isEmpty());
    }
}
