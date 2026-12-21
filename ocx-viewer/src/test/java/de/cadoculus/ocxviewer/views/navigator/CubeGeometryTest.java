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

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CubeGeometryTest {

    private static final double W = 60;
    private static final double EPS = 1e-9;

    private final List<CubeGeometry.Facet> facets = CubeGeometry.facets(W);

    @Test
    void has26FacetsWithDistinctNormals() {
        assertEquals(26, facets.size());
        var normals = new HashSet<List<Integer>>();
        facets.forEach(f -> normals.add(List.of(f.nx(), f.ny(), f.nz())));
        assertEquals(26, normals.size());

        Map<CubeGeometry.Kind, Long> counts = facets.stream()
                .collect(Collectors.groupingBy(CubeGeometry.Facet::kind, Collectors.counting()));
        assertEquals(6, counts.get(CubeGeometry.Kind.FACE));
        assertEquals(12, counts.get(CubeGeometry.Kind.CHAMFER));
        assertEquals(8, counts.get(CubeGeometry.Kind.CORNER));
    }

    @Test
    void facetShapes() {
        for (var f : facets) {
            int expected = f.kind() == CubeGeometry.Kind.CORNER ? 3 : 4;
            assertEquals(expected, f.polygon().size(), f.name());
        }
    }

    @Test
    void verticesLieWithinTheCube() {
        for (var f : facets) {
            for (var p : f.polygon()) {
                assertTrue(Math.abs(p.getX()) <= W / 2 + EPS);
                assertTrue(Math.abs(p.getY()) <= W / 2 + EPS);
                assertTrue(Math.abs(p.getZ()) <= W / 2 + EPS);
            }
        }
    }

    @Test
    void facetsArePlanarAndCounterClockwiseFromOutside() {
        for (var f : facets) {
            var n = f.normal().normalize();
            var poly = f.polygon();
            double d = n.dotProduct(poly.getFirst());
            for (var p : poly) {
                assertEquals(d, n.dotProduct(p), EPS, "planar " + f.name());
            }
            // the polygon's own normal (Newell) points outwards
            var newell = Point3D.ZERO;
            for (int i = 0; i < poly.size(); i++) {
                var a = poly.get(i);
                var b = poly.get((i + 1) % poly.size());
                newell = newell.add(a.crossProduct(b));
            }
            assertEquals(1.0, newell.normalize().dotProduct(n), 1e-6, "orientation " + f.name());
        }
    }

    @Test
    void chamferIs15PercentOfTheWidth() {
        var top = facets.stream().filter(f -> f.nz() == 1 && f.nx() == 0 && f.ny() == 0).findFirst().orElseThrow();
        double maxX = top.polygon().stream().mapToDouble(Point3D::getX).max().orElseThrow();
        assertEquals(W / 2 - 0.15 * W, maxX, EPS);
    }

    @Test
    void labelsOnFacesOnly() {
        var labels = facets.stream().filter(f -> f.label() != null)
                .collect(Collectors.toMap(CubeGeometry.Facet::label, f -> List.of(f.nx(), f.ny(), f.nz())));
        assertEquals(Map.of(
                "FORE", List.of(1, 0, 0), "AFT", List.of(-1, 0, 0),
                "PS", List.of(0, 1, 0), "SB", List.of(0, -1, 0),
                "TOP", List.of(0, 0, 1), "BOT", List.of(0, 0, -1)), labels);
        facets.stream().filter(f -> f.kind() != CubeGeometry.Kind.FACE).forEach(f -> {
            assertNull(f.label());
            assertNull(f.textRight());
        });
    }

    @Test
    void labelDirectionsAreUpright() {
        var fore = facets.stream().filter(f -> "FORE".equals(f.label())).findFirst().orElseThrow();
        assertNotNull(fore.textRight());
        assertEquals(new Point3D(0, 1, 0), fore.textRight());
        assertEquals(new Point3D(0, 0, 1), fore.textUp());

        var top = facets.stream().filter(f -> "TOP".equals(f.label())).findFirst().orElseThrow();
        assertEquals(new Point3D(1, 0, 0), top.textRight());
        assertEquals(new Point3D(0, 1, 0), top.textUp());
    }

    @Test
    void names() {
        var corner = facets.stream().filter(f -> f.nx() == -1 && f.ny() == 1 && f.nz() == 1).findFirst().orElseThrow();
        assertEquals("TOP/AFT/PS", corner.name());
    }
}
