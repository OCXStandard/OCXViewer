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
package de.cadoculus.ocxviewer.views;

import org.junit.jupiter.api.Test;
import oasis.unitsml.Unit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests the display value of units.
 *
 * @author Carsten Zerbst
 */
class UnitDisplayValueTest {

    @Test
    void unitWithoutSymbolOrNameShowsItsId() {
        var unit = new Unit();
        unit.setId("U42");

        assertEquals("U42", AbstractDataViewPage.getUnitDisplayValue(unit));
        assertEquals("U42", AbstractDataViewPage.getUnitNameOrFallback(unit));
    }
}
