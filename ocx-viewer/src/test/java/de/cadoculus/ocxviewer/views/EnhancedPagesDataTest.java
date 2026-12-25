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
import de.cadoculus.ocxviewer.io.OCXReadResult;
import de.cadoculus.ocxviewer.logging.LoggerHelper;
import de.cadoculus.ocxviewer.models.SectionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.ClassificationData;
import org.ocx_schema.v3x.Panel;
import org.ocx_schema.v3x.Stiffener;
import org.ocx_schema.v3x.Vessel;

import java.io.File;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The sample files of the classification data, particulars, bar section and end cut pages are read completely. */
class EnhancedPagesDataTest {

    @BeforeAll
    static void setUp() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    private static OCXReadResult parse(String file) throws Exception {
        return new OCXParser(new File(file)).parse();
    }

    private static ClassificationData classificationData(OCXReadResult result) {
        return ((Vessel) result.ocx().getForm().getValue()).getClassificationData();
    }

    @Test
    void classificationData() throws Exception {
        var data = classificationData(parse("data/Classification/classification_v330.3docx"));
        assertEquals("5188754", data.getIdentification());
        assertEquals("OTHER", data.getNewbuildingSociety().name());
        assertEquals("Example Class", data.getNewbuildingSocietyName());
        assertEquals("IRS", data.getSociety().name());
    }

    @Test
    void principalParticulars() throws Exception {
        var particulars = classificationData(parse("data/PrincipalParticulars/particulars_v330.3docx"))
                .getPrincipalParticulars();
        assertEquals(0, particulars.getNumberOfDecksAbove());
        assertEquals(Boolean.FALSE, particulars.isHasBilgeKeel());
        assertEquals(Boolean.TRUE, particulars.isHasDeadweightLessThan());
        assertEquals("B", particulars.getFreeboardType());
        assertNull(particulars.getAPPos());
    }

    @Test
    void barSectionAttributes() throws Exception {
        var sections = parse("data/BarSections/barsections_v330.3docx").ocx().getClassCatalogue()
                .getXSectionCatalogue().getBarSections();
        var tube = sections.getFirst();
        assertEquals("RHS", tube.getTypeCode());
        assertEquals("R120", tube.getShortID());
        assertEquals("Rolled", tube.getManufacture());
        assertNotNull(tube.getRectangularTube().getThickness());
        assertNotNull(sections.get(1).getUserDefinedBarSection().getSectionInnerShape());
    }

    @Test
    void onePanelStiffenerPerBarSectionType() throws Exception {
        var result = parse("data/BarSections/all_barsections_v320.3docx");
        var panel = (Panel) ((Vessel) result.ocx().getForm().getValue()).getPanels().getFirst();
        var types = EnumSet.noneOf(SectionType.class);
        var stiffeners = panel.getStiffenedBy().getStiffenersAndEdgeReinforcements();
        for (var entry : stiffeners) {
            var section = (org.ocx_schema.v3x.BarSection) ((Stiffener) entry).getSectionRef().getReferenced();
            types.add(SectionType.getType(section));
        }
        assertEquals(17, stiffeners.size());
        assertEquals(EnumSet.complementOf(EnumSet.of(SectionType.UNKNOWN)), types);
    }

    @Test
    void endCuts() throws Exception {
        var vessel = (Vessel) parse("data/Endcut/endcuts_v330.3docx").ocx().getForm().getValue();
        var stiffener = (Stiffener) vessel.getStiffeners().getFirst();
        assertEquals(2, stiffener.getEndCutEnd1().getFeatureCopes().size());
        assertNotNull(stiffener.getEndCutEnd1().getCustomProperties());
        assertNull(stiffener.getEndCutEnd2().getWebNoseHeight());
    }
}
