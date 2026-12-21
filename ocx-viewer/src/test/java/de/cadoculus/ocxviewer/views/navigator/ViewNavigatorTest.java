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

import de.cadoculus.ocxviewer.models.NavigatorPreferences;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertSame;

class ViewNavigatorTest {

    private Preferences prefs;

    @BeforeEach
    void setUp() {
        prefs = Preferences.userRoot().node("ocxviewer-test-viewNavigator-" + System.nanoTime());
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    /** a host without geometry; the test only looks at which part of the navigator takes the mouse */
    private static final class Host implements NavigatorHost {
        private CameraPose pose = CameraPose.looking(Point3D.ZERO, new Point3D(0, 1, 0), new Point3D(0, 0, 1), 10);

        @Override
        public CameraPose currentPose() {
            return pose;
        }

        @Override
        public void setPose(CameraPose newPose) {
            pose = newPose;
        }

        @Override
        public Bounds selectionBounds() {
            return null;
        }

        @Override
        public Bounds geometryBounds() {
            return null;
        }

        @Override
        public double tanHalfFovV() {
            return Math.tan(Math.toRadians(15));
        }

        @Override
        public double aspect() {
            return 1;
        }
    }

    /** The topmost child of the navigator that takes the mouse at the point, as JavaFX picking does. */
    private static Node topmostAt(ViewNavigator navigator, Point2D p) {
        var children = new ArrayList<>(navigator.getChildren());
        for (int i = children.size() - 1; i >= 0; i--) {
            var child = children.get(i);
            if (child.isMouseTransparent()) {
                continue;
            }
            var local = child.parentToLocal(p);
            if (child == navigator.getRing()) {
                for (var action : RingAction.values()) {
                    var segment = navigator.getRing().segment(action);
                    if (segment.contains(segment.parentToLocal(local))) {
                        return child;
                    }
                }
            } else if (child == navigator.getCube() && child.contains(local)) {
                return child;
            }
        }
        return null;
    }

    @Test
    void diagonalIconsAreNotCoveredByTheCube() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var navigator = new ViewNavigator(new Host(), new NavigatorPreferences(prefs));
            new Scene(new Group(navigator), 400, 400);
            navigator.resize(400, 400);
            navigator.applyCss();
            navigator.layout();
            // the ring is visible while the mouse is near the cube
            navigator.getRing().setMouseTransparent(false);

            var ring = navigator.getRing();
            var centre = new Point2D(ring.getLayoutX() + ring.getOuterRadius(), ring.getLayoutY() + ring.getOuterRadius());
            double mid = (ring.getInnerRadius() + ring.getOuterRadius()) / 2;
            for (var action : RingAction.values()) {
                double rad = Math.toRadians(action.angle());
                // the icon sits at the middle of the segment, the inner part is where the cube's square reaches
                for (double r : new double[]{mid, ring.getInnerRadius() + 2}) {
                    var p = centre.add(r * Math.cos(rad), -r * Math.sin(rad));
                    assertSame(ring, topmostAt(navigator, p), action + " at radius " + r);
                }
            }
            assertSame(navigator.getCube(), topmostAt(navigator, centre), "the cube in the middle");
        });
    }
}
