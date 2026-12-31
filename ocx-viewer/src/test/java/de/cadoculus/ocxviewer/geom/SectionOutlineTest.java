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
import de.cadoculus.ocxviewer.models.SectionType;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.BarSection;

import java.io.File;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class SectionOutlineTest {

    @Test
    void everyParametricSectionOfTheSampleHasAnOutline() throws Exception {
        var ocx = new OCXParser(new File("data/BarSections/barsections_v330.3docx"))
                .parse().ocx();
        var drawn = EnumSet.noneOf(SectionType.class);
        for (BarSection section : ocx.getClassCatalogue().getXSectionCatalogue().getBarSections()) {
            var type = SectionType.getType(section);
            if (type == SectionType.USER_DEFINED_BAR_SECTION || type == SectionType.UNKNOWN) {
                assertTrue(SectionOutline.of(section).isEmpty());
                continue;
            }
            var outline = SectionOutline.of(section);
            assertFalse(outline.isEmpty(), type + " " + section.getId());
            assertTrue(outline.height() > 0 && outline.maxU() > outline.minU(), type.toString());
            drawn.add(type);
        }
        assertFalse(drawn.isEmpty());
    }

    @Test
    void spanOfAnLBar() {
        var factory = new org.ocx_schema.v3x.ObjectFactory();
        var bar = factory.createLBar();
        double[] values = {200, 90, 10, 14};
        var quantities = java.util.Arrays.stream(values).mapToObj(value -> {
            var quantity = factory.createQuantityT();
            quantity.setNumericvalue(value);
            return quantity;
        }).toList();
        bar.setHeight(quantities.get(0));
        bar.setWidth(quantities.get(1));
        bar.setWebThickness(quantities.get(2));
        bar.setFlangeThickness(quantities.get(3));
        var section = new BarSection();
        section.setLBar(bar);

        var outline = SectionOutline.of(section);
        assertArrayEquals(new double[]{0, 10}, outline.span(100), 1e-9);
        assertArrayEquals(new double[]{0, 90}, outline.span(195), 1e-9);
        assertNull(outline.span(250));
    }
}
