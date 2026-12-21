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

import org.junit.jupiter.api.Test;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignH;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewActionRingTest {

    private static final double CUBE = 60;
    private static final double INNER = ViewActionRing.RING_INNER_DIAMETER_FACTOR * CUBE / 2;
    private static final double OUTER = INNER + ViewActionRing.RING_WIDTH;
    private static final double MID = (INNER + OUTER) / 2;

    /** a point at the given angle (counter-clockwise from screen-right) and radius, in screen coordinates */
    private static double[] at(double degrees, double radius) {
        double rad = Math.toRadians(degrees);
        return new double[]{radius * Math.cos(rad), -radius * Math.sin(rad)};
    }

    @Test
    void segmentsClockwiseFromTheTop() {
        assertEquals(List.of(RingAction.UP, RingAction.ROLL_CW, RingAction.RIGHT, RingAction.HOME,
                        RingAction.DOWN, RingAction.FLIP, RingAction.LEFT, RingAction.ROLL_CCW),
                List.of(RingAction.values()));
        for (int i = 0; i < RingAction.values().length; i++) {
            // each next segment is 45° further clockwise
            double expected = ((90 - 45 * i) % 360 + 360) % 360;
            assertEquals(expected, RingAction.values()[i].angle(), 1e-9);
        }
    }

    @Test
    void iconsAsSpecified() {
        assertEquals(Map.of(
                        RingAction.UP, MaterialDesignA.ARROW_UP,
                        RingAction.DOWN, MaterialDesignA.ARROW_DOWN,
                        RingAction.LEFT, MaterialDesignA.ARROW_LEFT,
                        RingAction.RIGHT, MaterialDesignA.ARROW_RIGHT,
                        RingAction.ROLL_CCW, MaterialDesignA.ARROW_U_LEFT_TOP,
                        RingAction.ROLL_CW, MaterialDesignA.ARROW_U_LEFT_BOTTOM,
                        RingAction.HOME, MaterialDesignH.HOME_OUTLINE,
                        RingAction.FLIP, MaterialDesignC.CAMERA_FLIP_OUTLINE),
                Map.of(RingAction.UP, RingAction.UP.icon(), RingAction.DOWN, RingAction.DOWN.icon(),
                        RingAction.LEFT, RingAction.LEFT.icon(), RingAction.RIGHT, RingAction.RIGHT.icon(),
                        RingAction.ROLL_CCW, RingAction.ROLL_CCW.icon(), RingAction.ROLL_CW, RingAction.ROLL_CW.icon(),
                        RingAction.HOME, RingAction.HOME.icon(), RingAction.FLIP, RingAction.FLIP.icon()));
    }

    @Test
    void eachSegmentOwnsItsSectorOnly() {
        for (var action : RingAction.values()) {
            var p = at(action.angle(), MID);
            assertEquals(action, RingAction.at(p[0], p[1], INNER, OUTER));
        }
        // the hole and the outside belong to no segment
        assertNull(RingAction.at(0, 0, INNER, OUTER));
        var outside = at(0, OUTER + 1);
        assertNull(RingAction.at(outside[0], outside[1], INNER, OUTER));
    }

    @Test
    void rightSegmentSpansPlusMinus22_5Degrees() {
        var in1 = at(22.4, MID);
        var in2 = at(-22.4, MID);
        var out1 = at(22.6, MID);
        var out2 = at(-22.6, MID);
        assertEquals(RingAction.RIGHT, RingAction.at(in1[0], in1[1], INNER, OUTER));
        assertEquals(RingAction.RIGHT, RingAction.at(in2[0], in2[1], INNER, OUTER));
        assertEquals(RingAction.ROLL_CW, RingAction.at(out1[0], out1[1], INNER, OUTER));
        assertEquals(RingAction.HOME, RingAction.at(out2[0], out2[1], INNER, OUTER));
    }

    @Test
    void homeAndFlipOnlyReactToClicks() {
        assertFalse(RingAction.HOME.isHoldable());
        assertFalse(RingAction.FLIP.isHoldable());
        assertTrue(RingAction.LEFT.isHoldable());
        assertTrue(RingAction.ROLL_CW.isHoldable());
    }

    @Test
    void shapedButtonsPickOnlyTheirSector() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var ring = new ViewActionRing(CUBE);
            assertEquals(OUTER, ring.getOuterRadius(), 1e-9);
            // as in a scene: the ring is resized and lays out its segments
            new javafx.scene.Scene(new javafx.scene.Group(ring));
            ring.applyCss();
            ring.resize(2 * OUTER, 2 * OUTER);
            ring.layout();
            for (var action : RingAction.values()) {
                var segment = ring.segment(action);
                assertTrue(segment.getGraphic() instanceof FontIcon);
                for (var other : RingAction.values()) {
                    var p = at(other.angle(), MID);
                    boolean inside = segment.contains(OUTER + p[0], OUTER + p[1]);
                    assertEquals(other == action, inside, action + " at the centre of " + other);
                }
                assertFalse(segment.contains(OUTER, OUTER), action + " in the hole");
            }
        });
    }
}
