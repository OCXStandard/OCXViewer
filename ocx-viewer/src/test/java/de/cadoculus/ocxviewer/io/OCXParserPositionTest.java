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

import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Stiffener;
import org.ocx_schema.v3x.Vessel;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The parser records where the elements are in the file. */
class OCXParserPositionTest {

    private static final File FILE = new File("data/Endcut/endcuts_v330.3docx");

    @Test
    void elementsKnowTheirLineAndColumn() throws IOException {
        var lines = Files.readAllLines(FILE.toPath());
        var vessel = (Vessel) new OCXParser(FILE).parse().ocx().getForm().getValue();

        assertEquals(2, vessel.getStiffeners().size());
        for (var part : vessel.getStiffeners()) {
            var stiffener = (Stiffener) part;
            var line = lines.get(stiffener.sourceLine() - 1);
            assertTrue(line.startsWith("<ocx:Stiffener id=\"" + stiffener.getId() + "\""), line);
            assertEquals(line.length() + 1, stiffener.sourceColumn());
            // references are located, too
            assertTrue(lines.get(stiffener.getSectionRef().sourceLine() - 1).contains("<ocx:SectionRef "));
        }
    }

    @Test
    void positionOfAnObjectWhichWasNotReadIsUnknown() {
        var stiffener = new Stiffener();
        assertEquals(SourceLocated.UNKNOWN, stiffener.sourceLine());
        assertEquals(SourceLocated.UNKNOWN, stiffener.sourceColumn());
    }

    @Test
    void everyKindOfModelClassCanBeLocated() {
        var classes = List.of(ReferenceBaseTImpl.class, oasis.unitsml.Unit.class, Stiffener.class,
                org.ocx_schema.v3x.OcxXMLT.class);
        classes.forEach(c -> assertTrue(SourceLocated.class.isAssignableFrom(c), c.getName()));
    }
}
