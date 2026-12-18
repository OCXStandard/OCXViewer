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
package de.cadoculus.ocxviewer.io;

import de.cadoculus.ocxviewer.logging.LoggerHelper;
import de.cadoculus.ocxviewer.utils.UnboundedGeometryHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Compartment;
import org.ocx_schema.v3x.Panel;
import org.ocx_schema.v3x.PhysicalSpace;
import org.ocx_schema.v3x.Vessel;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Check that the arrangement is read and that the references shown by the CompartmentPage and the
 * PhysicalSpacePage (face geometry, cell boundaries) are resolved.
 */
class ArrangementReadTest {

    @BeforeAll
    static void setUp() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    @Test
    void readsCompartments310() throws Exception {
        var vessel = read(new File("data/Schema310/brackets.3docx"), OCXSchemaVersion.V310);
        var spaces = vessel.getArrangement().getCompartmentsAndPhysicalSpaces();
        assertEquals(2, spaces.size());
        for (var space : spaces) {
            var compartment = assertInstanceOf(Compartment.class, space);
            assertNotNull(compartment.getCompartmentProperties());
            assertFalse(compartment.getCompartmentFaces().isEmpty());
            assertFacesResolved(compartment);
        }
    }

    @Test
    void readsPhysicalSpaces320() throws Exception {
        var vessel = read(new File("data/TestRound5/TR05 Model Uploads/Validated/tr05_tc09_mbrh.3docx"), OCXSchemaVersion.V320);
        var spaces = vessel.getArrangement().getCompartmentsAndPhysicalSpaces();
        assertEquals(2, spaces.stream().filter(Compartment.class::isInstance).count());
        assertEquals(2, spaces.stream().filter(PhysicalSpace.class::isInstance).count());

        for (var space : spaces) {
            if (space instanceof Compartment compartment) {
                assertFacesResolved(compartment);
            } else if (space instanceof PhysicalSpace physicalSpace) {
                assertFalse(physicalSpace.getCells().isEmpty());
                for (var cell : physicalSpace.getCells()) {
                    assertFalse(cell.getCellBoundaries().isEmpty(), "cell " + cell.getId() + " has boundaries");
                    for (var boundary : cell.getCellBoundaries()) {
                        assertEquals("Panel", boundary.getRefType().getLocalPart());
                        assertInstanceOf(Panel.class, boundary.getLocalRef(), "cell boundary of " + cell.getId() + " is resolved");
                    }
                }
            }
        }
    }

    private static void assertFacesResolved(Compartment compartment) {
        for (var face : compartment.getCompartmentFaces()) {
            assertNotNull(face.getUnboundedGeometry(), "face " + face.getId() + " has a geometry");
            // the geometry is given by surface references, grid references or inline surfaces
            var refs = new java.util.ArrayList<>(UnboundedGeometryHelper.getSurfaceRefs(face.getUnboundedGeometry()));
            refs.addAll(UnboundedGeometryHelper.getGridRefs(face.getUnboundedGeometry()));
            var inline = face.getUnboundedGeometry().getSurfaces();
            assertFalse(refs.isEmpty() && inline.isEmpty(), "face " + face.getId() + " has a surface or grid");
            for (var ref : refs) {
                assertNotNull(ref.getLocalRef(), "surface reference of face " + face.getId() + " is resolved");
            }
            assertNotNull(face.getFaceBoundaryCurve(), "face " + face.getId() + " has a boundary");
        }
    }

    private static Vessel read(File file, OCXSchemaVersion expected) throws Exception {
        assertTrue(file.canRead(), "missing test file " + file.getAbsolutePath());
        var result = new OCXParser(file).parse();
        assertEquals(expected, result.schemaVersion());
        return (Vessel) result.ocx().getForm().getValue();
    }
}
