package de.cadoculus.ocxviewer.views;

import javafx.geometry.Point2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DimensionLayoutTest {

    private static final DimensionLayout.Area AREA = new DimensionLayout.Area(1000, 800);

    private static Point2D p(double x, double y) {
        return new Point2D(x, y);
    }

    private static DimensionLayout linear(Point2D a, Point2D b, double width) {
        return DimensionLayout.linear(a, b, width, 12, 10, AREA);
    }

    private static void assertPoint(double x, double y, Point2D actual) {
        assertEquals(x, actual.getX(), 1e-6);
        assertEquals(y, actual.getY(), 1e-6);
    }

    @Test
    void horizontalFittingInBothOrders() {
        for (var layout : new DimensionLayout[]{linear(p(100, 200), p(300, 200), 80), linear(p(300, 200), p(100, 200), 80)}) {
            assertTrue(layout.inside());
            assertEquals(0, layout.text().angle(), 1e-6);
            assertPoint(200, 196, layout.text().anchor());
            // the arrow heads lie between the extension lines
            assertPoint(1, 0, layout.arrows().get(0).body());
            assertPoint(-1, 0, layout.arrows().get(1).body());
        }
    }

    @Test
    void verticalReadsFromBottomToTop() {
        for (var layout : new DimensionLayout[]{linear(p(100, 100), p(100, 300), 80), linear(p(100, 300), p(100, 100), 80)}) {
            assertEquals(-90, layout.text().angle(), 1e-6);
            // above in reading direction is left of the line
            assertPoint(96, 200, layout.text().anchor());
        }
    }

    @Test
    void slantedIsNeverUpsideDown() {
        // from the lower right to the upper left
        var layout = linear(p(300, 300), p(100, 100), 80);
        assertEquals(45, layout.text().angle(), 1e-6);
        assertEquals(-45, linear(p(100, 300), p(300, 100), 80).text().angle(), 1e-6);
        assertTrue(layout.text().anchor().getY() < 200);
    }

    @Test
    void horizontalNotFitting() {
        for (var layout : new DimensionLayout[]{linear(p(100, 200), p(120, 200), 80), linear(p(120, 200), p(100, 200), 80)}) {
            assertFalse(layout.inside());
            // both arrows point inwards from outside, the text is right of the dimension
            assertPoint(-1, 0, layout.arrows().get(0).body());
            assertPoint(1, 0, layout.arrows().get(1).body());
            assertTrue(layout.text().anchor().getX() - 40 > 120);
        }
    }

    @Test
    void verticalNotFittingIsAboveTheUpperEnd() {
        var layout = linear(p(100, 300), p(100, 310), 80);
        assertFalse(layout.inside());
        assertEquals(-90, layout.text().angle(), 1e-6);
        assertTrue(layout.text().anchor().getY() + 40 < 300);
    }

    @Test
    void radiusFitting() {
        var layout = DimensionLayout.radius(p(100, 100), p(300, 100), 80, 12, 10, AREA);
        assertTrue(layout.inside());
        assertPoint(200, 96, layout.text().anchor());
        assertPoint(-1, 0, layout.arrows().getFirst().body());
    }

    @Test
    void radiusNotFittingLeftAndRight() {
        var right = DimensionLayout.radius(p(100, 100), p(120, 100), 80, 12, 10, AREA);
        assertFalse(right.inside());
        assertEquals(1, right.text().align());
        assertPoint(1, 0, right.arrows().getFirst().body());
        assertTrue(right.text().anchor().getX() > 134);

        var left = DimensionLayout.radius(p(400, 100), p(380, 100), 80, 12, 10, AREA);
        assertEquals(-1, left.text().align());
        assertTrue(left.text().anchor().getX() < 366);
    }

    @Test
    void radiusWithCentreOutsideCountsTheVisiblePart() {
        var layout = DimensionLayout.radius(p(-1000, 100), p(50, 100), 80, 12, 10, AREA);
        assertFalse(layout.inside());
        assertPoint(0, 100, layout.lines().getFirst().from());
    }

    @Test
    void angleFittingAndNot() {
        var wide = DimensionLayout.angle(p(500, 400), 100, 0, 90, 40, 12, 10, AREA);
        assertTrue(wide.inside());
        assertTrue(wide.lines().isEmpty());

        var narrow = DimensionLayout.angle(p(500, 400), 100, 0, 5, 40, 12, 10, AREA);
        assertFalse(narrow.inside());
        assertEquals(2, narrow.lines().size());
        // beside the end of the arc, which is above the vertex line
        assertTrue(narrow.text().anchor().getY() < 400 - 100 * Math.sin(Math.toRadians(5)));
        // the arrows point at the ends from outside
        assertTrue(narrow.arrows().get(0).body().getY() > 0);
        assertTrue(narrow.arrows().get(1).body().getY() < 0);
    }

    @Test
    void textStaysInsideAtTheEdges() {
        var right = linear(p(970, 200), p(990, 200), 80);
        assertTrue(right.text().anchor().getX() + 40 <= 1000 + 1e-6);
        var top = linear(p(100, 5), p(100, 20), 80);
        assertTrue(top.text().anchor().getY() - 40 >= -1e-6);
        var radius = DimensionLayout.radius(p(30, 100), p(10, 100), 80, 12, 10, AREA);
        assertTrue(radius.text().anchor().getX() - 80 >= -1e-6);
    }
}
