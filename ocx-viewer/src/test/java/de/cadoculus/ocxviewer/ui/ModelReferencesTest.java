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
package de.cadoculus.ocxviewer.ui;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests which parts of a line become links to model elements.
 *
 * @author Carsten Zerbst
 */
class ModelReferencesTest {

    private final List<String> opened = new ArrayList<>();

    @Test
    void findsEveryReference() {
        var line = "Stiffener ocx:4B3AB511-4A97 and plate ocx:_pl.7 are welded.";

        assertEquals(List.of("ocx:4B3AB511-4A97", "ocx:_pl.7"), links(line));
        assertEquals(List.of("4B3AB511-4A97", "_pl.7"), opened);
    }

    @Test
    void leavesTheFullStopAndTheFrameOutside() {
        assertEquals(List.of("ocx:_s1"), links("See ocx:_s1."));
        assertEquals(List.of("ocx:_s12"), links("│ ocx:_s12 │ 12 mm │"));
        assertEquals(List.of("ocx:Träger_2"), links("(ocx:Träger_2), then"));
    }

    @Test
    void ignoresOtherText() {
        assertNull(filter().apply("No reference here, ocx: alone, the elements ocx:Panel and ocx:Plate."));
        assertNull(filter().apply("aocx:_s1"));
    }

    @Test
    void doesNotLinkAnIdWhichMayBeTheStartOfAnother() {
        // "_s1" is cut off from "_s12" at the end of a line or a table cell
        assertNull(filter().apply("the stiffener ocx:_s1"));
        assertNull(filter().apply("the stiffener ocx:_s1   "));
        assertNull(filter().apply("│ ocx:_s1 │ 12 mm │"));
        // followed by text it is complete
        assertEquals(List.of("ocx:_s12"), links("the stiffener ocx:_s12"));
    }

    private List<String> links(String line) {
        var result = filter().apply(line);
        return result.getItems().stream().map(item -> {
            item.getLinkInfo().navigate();
            return line.substring(item.getStartOffset(), item.getEndOffset());
        }).toList();
    }

    private ModelReferences filter() {
        return new ModelReferences(() -> Stream.of("_s12", "_pl.7"), opened::add);
    }
}
