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
package de.cadoculus.ocxviewer.utils;

import oasis.unitsml.EnumeratedRootUnit;
import oasis.unitsml.RootUnits;
import de.cadoculus.ocxviewer.models.UnitPrefixEnum;
import oasis.unitsml.Unit;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.QuantityT;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Length units are converted to millimetres with the exact international factors. */
class UnitHelperTest {

    private static Unit unit(String name, String prefix) {
        return unit(name, prefix, 1);
    }

    private static Unit unit(String name, String prefix, int power) {
        var rootUnit = new EnumeratedRootUnit();
        rootUnit.setUnit(name);
        rootUnit.setPrefix(prefix);
        rootUnit.setPowerNumerator((byte) power);
        var unit = new Unit();
        unit.setRootUnits(new RootUnits());
        unit.getRootUnits().getEnumeratedRootUnits().add(rootUnit);
        return unit;
    }

    @Test
    void lengthUnitsScaleToMillimetres() {
        assertEquals(1.0, UnitHelper.getScaleFactor(unit("meter", "m")), 1e-12);
        assertEquals(1000.0, UnitHelper.getScaleFactor(unit("meter", null)), 1e-9);
        assertEquals(25.4, UnitHelper.getScaleFactor(unit("inch", null)), 1e-12);
        assertEquals(304.8, UnitHelper.getScaleFactor(unit("foot", null)), 1e-12);
        assertEquals(914.4, UnitHelper.getScaleFactor(unit("yard", null)), 1e-12);
    }

    @Test
    void imperialQuantitiesConvertExactly() {
        var quantity = new QuantityT();
        quantity.setNumericvalue(12.0);
        quantity.setUnit(unit("inch", null));
        assertEquals(304.8, UnitHelper.toDefaultUnit(quantity), 1e-9, "12 inch are one foot");

        quantity.setUnit(unit("foot", null));
        quantity.setNumericvalue(3.0);
        assertEquals(914.4, UnitHelper.toDefaultUnit(quantity), 1e-9, "3 foot are one yard");
    }

    @Test
    void powersScaleWithTheirExponent() {
        assertEquals(1.0, UnitHelper.getScaleFactor(unit("meter", "m", 2)), 1e-12, "mm^2");
        assertEquals(1e6, UnitHelper.getScaleFactor(unit("meter", null, 2)), 1e-6, "m^2 -> mm^2");
        assertEquals(1e9, UnitHelper.getScaleFactor(unit("meter", null, 3)), 1e-3, "m^3 -> mm^3");
        assertEquals(1e6, UnitHelper.getScaleFactor(unit("meter", "k", 1)), 1e-6, "km -> mm");
    }

    @Test
    void prefixesFollowUnitsML() {
        assertEquals(UnitPrefixEnum.MEGA, UnitPrefixEnum.parse("M"));
        assertEquals(1e9, UnitHelper.getScaleFactor(unit("meter", "M")), 1e-3, "Mm -> mm");
        assertEquals(Math.pow(1024, 3), UnitPrefixEnum.parse("Gi").getFactor());
        assertEquals(Math.pow(1024, 4), UnitPrefixEnum.parse("Ti").getFactor());
        assertEquals(Math.pow(1024, 5), UnitPrefixEnum.parse("Zi").getFactor(), "the UnitsML schema uses Zi for pebi");
        assertEquals(Math.pow(1024, 6), UnitPrefixEnum.parse("Ei").getFactor());
        assertEquals(Math.pow(1024, 8), UnitPrefixEnum.parse("Yi").getFactor());
    }
}
