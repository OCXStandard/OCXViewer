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
package de.cadoculus.ocxviewer.io;

import de.cadoculus.ocxviewer.logging.LoggerHelper;
import de.cadoculus.ocxviewer.utils.UnboundedGeometryHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.SurfaceCollection;
import org.ocx_schema.v3x.UnboundedSurfaceRefT;
import org.ocx_schema.v3x.Vessel;

import java.io.File;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Check that files of the different OCX schema versions are read into the merged model
 * and that the schema version is detected.
 * <p>
 * The repository contains test files for 3.1.0 and 3.2.0 only, files for 3.0.0 and 3.3.0 are still missing.
 * </p>
 */
class OCXParserVersionTest {

    private static final String NS = "https://3docx.org/fileadmin//ocx_schema//%s//OCX_Schema.xsd";

    @BeforeAll
    static void setUp() {

        System.out.println("Running " + OCXParserVersionTest.class.getSimpleName() + " in " + new File(".").getAbsolutePath());
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    @Test
    void reads310File() throws Exception {
        assertReadsAs(new File("data/Schema310/AVEVA/V3.1.0/TR3_TC12-AE3D.3docx"), OCXSchemaVersion.V310);
    }

    @Test
    void reads320File() throws Exception {
        var result = assertReadsAs(new File("data/TestRound5/TR05 Model Uploads/mbe (Rhino)/tr05_tc04b_mbrh.3docx"), OCXSchemaVersion.V320);

        // from 3.2.0 on the panel references its surface with an UnboundedSurfaceRef instead of a SurfaceRef
        var panel = ((Vessel) result.ocx().getForm().getValue()).getPanels().getFirst();
        var surfaceRefs = UnboundedGeometryHelper.getSurfaceRefs(panel.getUnboundedGeometry());
        assertEquals(1, surfaceRefs.size());
        assertInstanceOf(UnboundedSurfaceRefT.class, surfaceRefs.getFirst());
        // the file references a SurfaceCollection (refType ocx:Surface), which is only allowed from 3.3.0 on,
        // but exporters already use it with 3.2.0. The PanelTopologyAndGeometryPage must handle both.
        assertInstanceOf(SurfaceCollection.class, surfaceRefs.getFirst().getLocalRef(), "the surface reference is resolved");
    }

    private static OCXReadResult assertReadsAs(File file, OCXSchemaVersion expected) throws Exception {
        assertTrue(file.canRead(), "missing test file " + file.getAbsolutePath());

        var result = new OCXParser(file).parse();

        assertEquals(expected, result.schemaVersion());
        assertTrue(result.versionDetected());
        assertNotNull(result.originalNamespace());
        assertNotNull(result.ocx());
        assertInstanceOf(Vessel.class, result.ocx().getForm().getValue());
        return result;
    }

    @Test
    void namespaceDecides() {
        assertEquals(Optional.of(OCXSchemaVersion.V300), OCXParser.detectSchemaVersion(NS.formatted("V300"), "3.0.0"));
        assertEquals(Optional.of(OCXSchemaVersion.V310), OCXParser.detectSchemaVersion(NS.formatted("V310"), null));
        assertEquals(Optional.of(OCXSchemaVersion.V320), OCXParser.detectSchemaVersion(NS.formatted("V320rc6"), "3.2.0"));
        assertEquals(Optional.of(OCXSchemaVersion.V330), OCXParser.detectSchemaVersion(NS.formatted("V330"), "3.3.0"));
        // on a mismatch the namespace wins, as it decides how the file is validated
        assertEquals(Optional.of(OCXSchemaVersion.V310), OCXParser.detectSchemaVersion(NS.formatted("V310"), "3.2.0"));
    }

    @Test
    void attributeIsFallback() {
        assertEquals(Optional.of(OCXSchemaVersion.V320), OCXParser.detectSchemaVersion(NS.formatted("V399"), "3.2.0"));
    }

    @Test
    void unknownVersionIsEmpty() {
        assertEquals(Optional.empty(), OCXParser.detectSchemaVersion(NS.formatted("V399"), "3.9.9"));
        assertEquals(Optional.empty(), OCXParser.detectSchemaVersion(NS.formatted("V399"), null));
    }
}
