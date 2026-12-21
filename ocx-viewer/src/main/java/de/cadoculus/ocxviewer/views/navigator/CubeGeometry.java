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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * The geometry of the navigator cube: an axis-aligned cube of width {@code w}, centred at the origin, whose
 * edges are chamfered by {@link #CHAMFER_FACTOR} of the width and whose corners each carry one triangular
 * facet. This gives 26 facets: 6 square faces, 12 rectangular chamfers and 8 triangular corners. All 24
 * vertices are the permutations of (±a, ±a, ±h) with h = w/2 and a = h − chamfer.
 * <p>
 * Pure geometry, independent of the JavaFX scene graph, so it can be unit tested.
 */
public final class CubeGeometry {

    /** The chamfer of each edge, as a fraction of the cube width. */
    public static final double CHAMFER_FACTOR = 0.15;

    /** The kind of a facet. */
    public enum Kind { FACE, CHAMFER, CORNER }

    /**
     * One facet of the cube.
     *
     * @param kind      face, chamfer or corner
     * @param nx        x of the integer outward normal, -1, 0 or 1
     * @param ny        y of the integer outward normal
     * @param nz        z of the integer outward normal
     * @param polygon   the vertices, counter-clockwise when seen from outside
     * @param label     the label of a face (FORE, AFT, PS, SB, TOP, BOT), null for chamfers and corners
     * @param textRight for a face, the direction in which its label text runs; null otherwise
     * @param textUp    for a face, the direction that is up for its label text; null otherwise
     */
    public record Facet(Kind kind, int nx, int ny, int nz, List<Point3D> polygon,
                        String label, Point3D textRight, Point3D textUp) {

        /** @return the outward normal, not normalised */
        public Point3D normal() {
            return new Point3D(nx, ny, nz);
        }

        /** @return the centre of the polygon */
        public Point3D centre() {
            var sum = Point3D.ZERO;
            for (var p : polygon) {
                sum = sum.add(p);
            }
            return sum.multiply(1.0 / polygon.size());
        }

        /** @return a readable name, e.g. "TOP", "TOP/AFT" or "TOP/AFT/PS" */
        public String name() {
            var parts = new ArrayList<String>();
            if (nz != 0) parts.add(nz > 0 ? "TOP" : "BOT");
            if (nx != 0) parts.add(nx > 0 ? "FORE" : "AFT");
            if (ny != 0) parts.add(ny > 0 ? "PS" : "SB");
            return String.join("/", parts);
        }
    }

    private static final double EPS = 1e-9;

    private CubeGeometry() {
    }

    /**
     * Build the 26 facets of a navigator cube.
     *
     * @param width the cube width
     * @return the facets: first the 6 faces, then the 12 chamfers, then the 8 corners
     */
    public static List<Facet> facets(double width) {
        double h = width / 2.0;
        double a = h - CHAMFER_FACTOR * width;
        var vertices = vertices(h, a);

        var result = new ArrayList<Facet>();
        for (int[] n : normals()) {
            int count = Math.abs(n[0]) + Math.abs(n[1]) + Math.abs(n[2]);
            Kind kind = count == 1 ? Kind.FACE : count == 2 ? Kind.CHAMFER : Kind.CORNER;
            var normal = new Point3D(n[0], n[1], n[2]);
            var polygon = supportPolygon(vertices, normal);
            String label = null;
            Point3D textRight = null;
            Point3D textUp = null;
            if (kind == Kind.FACE) {
                label = faceLabel(n);
                // the label reads upright when looking at the face from outside in the view of that face
                var forward = normal.multiply(-1);
                textUp = ViewMath.screenUpFor(forward);
                textRight = forward.crossProduct(textUp);
            }
            result.add(new Facet(kind, n[0], n[1], n[2], polygon, label, textRight, textUp));
        }
        return result;
    }

    private static String faceLabel(int[] n) {
        if (n[0] != 0) return n[0] > 0 ? "FORE" : "AFT";
        if (n[1] != 0) return n[1] > 0 ? "PS" : "SB";
        return n[2] > 0 ? "TOP" : "BOT";
    }

    /** All 26 integer normals: faces, then chamfers, then corners. */
    private static List<int[]> normals() {
        var faces = new ArrayList<int[]>();
        var chamfers = new ArrayList<int[]>();
        var corners = new ArrayList<int[]>();
        // order the faces like the labels are usually read: FORE, AFT, PS, SB, TOP, BOT
        int[][] faceOrder = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        Collections.addAll(faces, faceOrder);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    int count = Math.abs(x) + Math.abs(y) + Math.abs(z);
                    if (count == 2) chamfers.add(new int[]{x, y, z});
                    else if (count == 3) corners.add(new int[]{x, y, z});
                }
            }
        }
        var all = new ArrayList<int[]>(faces);
        all.addAll(chamfers);
        all.addAll(corners);
        return all;
    }

    /** The 24 vertices: all permutations of (±a, ±a, ±h). */
    private static List<Point3D> vertices(double h, double a) {
        var result = new ArrayList<Point3D>();
        for (int axis = 0; axis < 3; axis++) {
            for (int s0 = -1; s0 <= 1; s0 += 2) {
                for (int s1 = -1; s1 <= 1; s1 += 2) {
                    for (int s2 = -1; s2 <= 1; s2 += 2) {
                        double[] c = {s0 * a, s1 * a, s2 * a};
                        c[axis] = c[axis] / a * h;
                        result.add(new Point3D(c[0], c[1], c[2]));
                    }
                }
            }
        }
        return result;
    }

    /**
     * The facet with the given normal is spanned by the vertices that go furthest in the normal direction;
     * they are sorted counter-clockwise around the normal.
     */
    private static List<Point3D> supportPolygon(List<Point3D> vertices, Point3D normal) {
        double max = vertices.stream().mapToDouble(normal::dotProduct).max().orElseThrow();
        var selected = vertices.stream()
                .filter(v -> Math.abs(normal.dotProduct(v) - max) < EPS * Math.max(1, Math.abs(max)))
                .toList();
        var centre = Point3D.ZERO;
        for (var p : selected) {
            centre = centre.add(p);
        }
        final var c = centre.multiply(1.0 / selected.size());
        var n = normal.normalize();
        // a reference direction in the facet plane
        var u = selected.getFirst().subtract(c).normalize();
        var v = n.crossProduct(u);
        var sorted = new ArrayList<>(selected);
        sorted.sort(Comparator.comparingDouble(p -> {
            var d = p.subtract(c);
            return Math.atan2(d.dotProduct(v), d.dotProduct(u));
        }));
        return List.copyOf(sorted);
    }
}
