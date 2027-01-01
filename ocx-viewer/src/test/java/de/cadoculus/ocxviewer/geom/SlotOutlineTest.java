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

import javax.vecmath.Point2d;

import static org.junit.jupiter.api.Assertions.*;

class SlotOutlineTest {

    private static void assertEnds(java.util.List<Point2d> edge, double from, double to, double top) {
        assertTrue(edge.getFirst().epsilonEquals(new Point2d(from, 0), 1e-9), edge::toString);
        assertTrue(edge.getLast().epsilonEquals(new Point2d(to, 0), 1e-9), edge::toString);
        var highest = edge.stream().mapToDouble(p -> p.y).max().orElse(0);
        assertTrue(Math.abs(highest - top) < 1e-9, edge::toString);
    }

    @Test
    void outlinesAnOpenUnconnectedSymmetricSlot() {
        var slot = new SlotOutline.Slot(SlotOutline.SlotKind.OPEN_UNCONNECTED_SYMMETRIC, 140, 160, 30, 0, 0);
        var edge = SlotOutline.paintOpenUnconnectedSymmetric(slot, 0);
        assertEnds(edge, -70, 70, 160);
        assertTrue(edge.stream().allMatch(p -> Math.abs(p.x) <= 70 + 1e-9), edge::toString);
    }

    @Test
    void outlinesAnOpenConnectedAsymmetricSlot() {
        var slot = new SlotOutline.Slot(SlotOutline.SlotKind.OPEN_CONNECTED_ASYMMETRIC, 120, 140, 25, 15, 40);
        var edge = SlotOutline.paintOpenConnectedAsymmetric(slot, 0);
        // the scallop starts the lower radius behind the web, the width counts from the half circle
        assertEnds(edge, -15, 95, 140);
        var leftmost = edge.stream().mapToDouble(p -> p.x).min().orElse(0);
        assertTrue(Math.abs(leftmost + 25) < 1e-9, edge::toString);
        // the connection runs along the web
        assertTrue(edge.stream().anyMatch(p -> p.epsilonEquals(new Point2d(0, 15), 1e-9)), edge::toString);
        assertTrue(edge.stream().anyMatch(p -> p.epsilonEquals(new Point2d(0, 55), 1e-9)), edge::toString);
    }

    private static void assertPasses(java.util.List<Point2d> edge, double... uv) {
        for (int i = 0; i < uv.length; i += 2) {
            var expected = new Point2d(uv[i], uv[i + 1]);
            assertTrue(edge.stream().anyMatch(p -> p.epsilonEquals(expected, 1e-9)), () -> expected + " " + edge);
        }
    }

    @Test
    void outlinesASymmetricSlit() {
        var slot = new SlotOutline.Slot(SlotOutline.SlotKind.SLIT_SYMMETRIC, 120, 160, 15, 10, 40);
        // a web of 10 mm
        var edge = SlotOutline.paintSlitSymmetric(slot, -5, 5);
        assertEnds(edge, -15, 15, 160);
        assertPasses(edge, -5, 10, -5, 50, -45, 50, -60, 65, -60, 145, 60, 145, 45, 50, 5, 50, 5, 10);
    }

    @Test
    void outlinesAnAsymmetricSlit() {
        var slot = new SlotOutline.Slot(SlotOutline.SlotKind.SLIT_ASYMMETRIC, 120, 80, 15, 10, 40);
        var edge = SlotOutline.paintSlitAsymmetric(slot, 0, 10);
        assertEnds(edge, -10, 20, 80);
        // the height is twice the radius above the connection: half circles, the left one from the web
        assertPasses(edge, 0, 50, -15, 65, 0, 80, 105, 65, 10, 50);
    }
}
