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

import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.QuantityT;
import org.ocx_schema.v3x.SlotParameters;

import javax.vecmath.Point2d;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlotDimensionsTest {

    /** A web 10 thick and 100 high. */
    private static final SectionOutline FLAT = new SectionOutline(List.of(List.of(
            new Point2d(0, 0), new Point2d(10, 0), new Point2d(10, 100), new Point2d(0, 100))));

    private static QuantityT mm(double value) {
        var quantity = new QuantityT();
        quantity.setNumericvalue(value);
        return quantity;
    }

    private static SlotParameters parameters(double lower) {
        var parameters = new SlotParameters();
        parameters.setWidth(mm(80));
        parameters.setHeight(mm(150));
        parameters.setUpperRadius(mm(20));
        parameters.setLowerRadius(mm(lower));
        parameters.setConnectionLength(mm(40));
        return parameters;
    }

    private static List<String> labels(SlotDimensions dimensions) {
        var linear = dimensions.linear().stream().map(SlotDimensions.Linear::label);
        var radii = dimensions.radii().stream().map(SlotDimensions.Radius::label);
        return java.util.stream.Stream.concat(linear, radii).map(l -> l.replace(',', '.')).toList();
    }

    @Test
    void dimensionsAConnectedSlotAndItsLugs() {
        var slot = new SlotOutline.Slot(SlotOutline.SlotKind.OPEN_CONNECTED_ASYMMETRIC, 80, 150, 20, 10, 40);
        var dimensions = SlotDimensions.of(slot, parameters(10), FLAT, List.of(new SlotDimensions.Lug(90, 10)));

        assertEquals(List.of("w 80.0", "h 150.0", "c 40.0", "above 10.0", "lug c 90.0", "R 20.0", "r 10.0"),
                labels(dimensions));
        var width = dimensions.linear().getFirst();
        assertEquals(80, width.baseTo().x - width.baseFrom().x, 1e-6);
    }

    @Test
    void leavesOutZeroValues() {
        var slot = new SlotOutline.Slot(SlotOutline.SlotKind.OPEN_CONNECTED_ASYMMETRIC, 80, 150, 20, 0, 40);
        var dimensions = SlotDimensions.of(slot, parameters(0), FLAT, List.of(new SlotDimensions.Lug(0, Double.NaN)));

        assertEquals(List.of("w 80.0", "h 150.0", "c 40.0", "R 20.0"), labels(dimensions));
    }

    @Test
    void dimensionsOnlyTheLugsWithoutASlot() {
        var dimensions = SlotDimensions.of(null, null, FLAT, List.of(new SlotDimensions.Lug(90, 0)));

        assertEquals(List.of("lug c 90.0"), labels(dimensions));
    }
}
