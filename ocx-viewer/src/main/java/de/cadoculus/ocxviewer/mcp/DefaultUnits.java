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

import de.cadoculus.ocxviewer.models.UnitPrefixEnum;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import oasis.unitsml.EnumeratedRootUnit;
import oasis.unitsml.Unit;

import java.util.Set;
import java.util.function.DoubleUnaryOperator;

/**
 * The units in which queries compare quantities: mm, mm², mm³, kg and degrees. Quantities of other kinds are compared
 * with the number in the file.
 *
 * @author Carsten Zerbst
 */
final class DefaultUnits {

    private static final Set<String> LENGTHS = Set.of("meter", "inch", "foot", "yard");

    private DefaultUnits() {
    }

    /**
     * @param unit the unit of a quantity
     * @return the conversion to the default unit, null if the unit is of another kind
     */
    static DoubleUnaryOperator conversion(Unit unit) {
        if (unit == null || unit.getRootUnits() == null
                || unit.getRootUnits().getEnumeratedRootUnits().size() != 1) {
            return null;
        }
        EnumeratedRootUnit root = unit.getRootUnits().getEnumeratedRootUnits().getFirst();
        var name = root.getUnit();
        if (name == null) {
            return null;
        }
        Number numerator = root.getPowerNumerator();
        int power = numerator == null ? 1 : numerator.intValue();
        if (LENGTHS.contains(name) && power >= 1 && power <= 3) {
            double factor = UnitHelper.getScaleFactor(unit);
            return value -> value * factor;
        }
        if (power != 1) {
            return null;
        }
        return switch (name) {
            case "gram" -> {
                double grams = root.getPrefix() == null ? 1 : UnitPrefixEnum.parse(root.getPrefix()).getFactor();
                yield value -> value * grams / 1000;
            }
            case "metric_ton" -> value -> value * 1000;
            case "radian" -> Math::toDegrees;
            case "arc_degree" -> value -> value;
            default -> null;
        };
    }
}
