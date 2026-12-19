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

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.logging.LoggerHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Equipment;
import org.ocx_schema.v3x.ObjectFactory;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentsPageTest {

    private static final File EQUIPMENT_FILE = new File("data/Equipment/equipments_v330.3docx");

    @BeforeAll
    static void setUp() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    @Test
    void equipmentsAreCollectedInDocumentOrder() {
        var factory = new ObjectFactory();
        var first = factory.createEquipment();
        first.setId("EQ1");
        var second = factory.createEquipment();
        second.setId("EQ2");
        var container = factory.createEquipments();
        container.getEquipments().addAll(List.of(first, second));
        var ocx = factory.createOcxXMLT();
        ocx.setEquipments(container);

        assertEquals(List.of(first, second), EquipmentsPage.collectEquipments(ocx));
    }

    @Test
    void noDocumentOrNoContainerYieldsNoEquipment() {
        assertTrue(EquipmentsPage.collectEquipments(null).isEmpty());
        assertTrue(EquipmentsPage.collectEquipments(new ObjectFactory().createOcxXMLT()).isEmpty());
    }

    @Test
    void externalGeometryIsEmptyWhenNotGiven() {
        assertEquals("", EquipmentsPage.externalGeometry(new Equipment()));
        assertEquals("", EquipmentsPage.externalGeometry(null));
    }

    @Test
    void testFileContainsThreeEquipments() throws Exception {
        assertTrue(EQUIPMENT_FILE.canRead(), "missing test file " + EQUIPMENT_FILE.getAbsolutePath());
        var result = new OCXParser(EQUIPMENT_FILE).parse();
        assertEquals(OCXSchemaVersion.V330, result.schemaVersion());

        var equipments = EquipmentsPage.collectEquipments(result.ocx());
        assertEquals(List.of("EQ_WINDLASS", "EQ_WINCH", "EQ_CAPSTAN"),
                equipments.stream().map(Equipment::getId).toList());

        var windlass = equipments.getFirst();
        assertEquals("Windlass", windlass.getName());
        assertEquals("windlass.stp", EquipmentsPage.externalGeometry(windlass));
        assertEquals(".stp", windlass.getExternalGeometryRef().getGeometryFormat());
        assertNotNull(windlass.getDescription());

        var winch = equipments.get(1);
        assertNotNull(winch.getCustomProperties());
        assertEquals(2, winch.getCustomProperties().getCustomProperties().size());

        assertEquals("EQ-1", equipments.get(2).getGUIDRef());

        // typing "wind" in the search field leaves only the windlass
        assertEquals(List.of(windlass),
                equipments.stream().filter(e -> EquipmentsPage.matchesFilter(e, "wind")).toList());
    }

    @Test
    void filterMatchesNameOrIdIgnoringCase() {
        var equipment = new Equipment();
        equipment.setId("EQ_WINCH");
        equipment.setName("Mooring Winch");
        assertTrue(EquipmentsPage.matchesFilter(equipment, "WINCH"));
        assertTrue(EquipmentsPage.matchesFilter(equipment, "eq_"));
        assertTrue(EquipmentsPage.matchesFilter(equipment, ""));
        assertTrue(EquipmentsPage.matchesFilter(equipment, null));
        assertFalse(EquipmentsPage.matchesFilter(equipment, "capstan"));
    }
}
