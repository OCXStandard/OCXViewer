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
package de.cadoculus.ocxviewer.mcp;

import oasis.unitsml.EnumeratedRootUnit;
import oasis.unitsml.RootUnits;
import oasis.unitsml.Unit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DefaultUnitsTest {

    private static Unit unit(String name, String prefix, int power) {
        var root = new EnumeratedRootUnit();
        root.setUnit(name);
        root.setPrefix(prefix);
        root.setPowerNumerator((byte) power);
        var unit = new Unit();
        unit.setRootUnits(new RootUnits());
        unit.getRootUnits().getEnumeratedRootUnits().add(root);
        return unit;
    }

    private static double convert(String name, String prefix, int power, double value) {
        return DefaultUnits.conversion(unit(name, prefix, power)).applyAsDouble(value);
    }

    @Test
    void lengthsAreasAndVolumesAreInMillimetres() {
        assertEquals(12, convert("meter", null, 1, 0.012), 1e-9);
        assertEquals(10, convert("meter", "c", 1, 1), 1e-9);
        assertEquals(25.4, convert("inch", null, 1, 1), 1e-9);
        assertEquals(304.8, convert("foot", null, 1, 1), 1e-9);
        assertEquals(1e6, convert("meter", null, 2, 1), 1e-3);
        assertEquals(2e9, convert("meter", null, 3, 2), 1e-3);
    }

    @Test
    void weightsAreInKilograms() {
        assertEquals(7, convert("gram", "k", 1, 7), 1e-9);
        assertEquals(0.5, convert("gram", null, 1, 500), 1e-9);
        assertEquals(1500, convert("metric_ton", null, 1, 1.5), 1e-9);
    }

    @Test
    void anglesAreInDegrees() {
        assertEquals(90, convert("radian", null, 1, Math.PI / 2), 1e-9);
        assertEquals(45, convert("arc_degree", null, 1, 45), 1e-9);
    }

    @Test
    void otherUnitsAreLeftAlone() {
        assertNull(DefaultUnits.conversion(unit("meter", null, -3)));
        assertNull(DefaultUnits.conversion(unit("meter", "c", 4)));
        assertNull(DefaultUnits.conversion(unit("knot", null, 1)));
        assertNull(DefaultUnits.conversion(new Unit()));
    }
}
