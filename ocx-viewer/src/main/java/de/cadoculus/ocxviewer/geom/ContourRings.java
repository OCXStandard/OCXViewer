/*
 * Copyright 2027 Carsten Zerbst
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

import javax.vecmath.Point3d;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Chains the curves of a contour by their end points. The order and the orientation of the curves in a file are not
 * trusted.
 *
 * @author Carsten Zerbst
 */
public final class ContourRings {

    /** End points closer than this (mm) are the same point. */
    private static final double TOLERANCE = 1;

    private ContourRings() {
    }

    /**
     * @param points the polyline
     * @param closed whether it is a ring: its first and last point coincide
     */
    public record Loop(List<Point3d> points, boolean closed) {
    }

    /** @return the chains built from the curves, each curve used once; empty curves are dropped */
    public static List<Loop> chain(List<List<Point3d>> curves) {
        var open = new ArrayList<>(curves.stream().filter(c -> c.size() > 1).toList());
        var loops = new ArrayList<Loop>();
        while (!open.isEmpty()) {
            var chain = new LinkedList<>(open.removeFirst());
            var extended = true;
            while (extended && !closes(chain)) {
                extended = false;
                for (var iterator = open.iterator(); iterator.hasNext(); ) {
                    var curve = iterator.next();
                    if (same(chain.getLast(), curve.getFirst())) {
                        chain.addAll(curve.subList(1, curve.size()));
                    } else if (same(chain.getLast(), curve.getLast())) {
                        chain.addAll(curve.reversed().subList(1, curve.size()));
                    } else if (same(chain.getFirst(), curve.getLast())) {
                        chain.addAll(0, curve.subList(0, curve.size() - 1));
                    } else if (same(chain.getFirst(), curve.getFirst())) {
                        chain.addAll(0, curve.reversed().subList(0, curve.size() - 1));
                    } else {
                        continue;
                    }
                    iterator.remove();
                    extended = true;
                    break;
                }
            }
            loops.add(new Loop(List.copyOf(chain), closes(chain)));
        }
        return loops;
    }

    private static boolean closes(LinkedList<Point3d> chain) {
        return chain.size() > 2 && same(chain.getFirst(), chain.getLast());
    }

    private static boolean same(Point3d a, Point3d b) {
        return a.distance(b) <= TOLERANCE;
    }
}
