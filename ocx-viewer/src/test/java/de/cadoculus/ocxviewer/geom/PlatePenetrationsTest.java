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

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.models.WorkingContext;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Vessel;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class PlatePenetrationsTest {

    @Test
    void findsThePenetrationsOfTheSamplePlates() throws Exception {
        var ocx = new OCXParser(new File("data/Penetration/penetrations_v330.3docx")).parse().ocx();
        WorkingContext.getInstance().setOcx(ocx);
        var vessel = (Vessel) ocx.getForm().getValue();
        var plates = vessel.getPanels().stream().flatMap(p -> p.getComposedOf().getPlates().stream()).toList();

        var found = plates.stream().flatMap(plate -> PlatePenetrations.find(vessel, plate).stream().peek(f ->
                assertSame(plate, f.penetration().getPlateRef().getReferenced() != null
                        ? f.penetration().getPlateRef().getReferenced()
                        : f.penetration().getPlateRef().getLocalRef()))).toList();
        // one of the twelve references a plate which does not exist
        assertEquals(11, found.size());
        assertTrue(found.stream().anyMatch(f -> !f.outline().isEmpty()));
    }
}
