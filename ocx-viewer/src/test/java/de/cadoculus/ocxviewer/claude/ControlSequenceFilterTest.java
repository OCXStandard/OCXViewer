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
package de.cadoculus.ocxviewer.claude;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests which output of the program reaches the terminal.
 *
 * @author Carsten Zerbst
 */
class ControlSequenceFilterTest {

    private static final String ESC = "\u001b";

    /** Read everything through the filter, the source delivering the given parts one per read. */
    private static String filtered(String... parts) throws IOException {
        var rest = new ArrayList<>(Arrays.asList(parts));
        var filter = new ControlSequenceFilter((buffer, offset, length) -> {
            if (rest.isEmpty()) {
                return -1;
            }
            var part = rest.removeFirst();
            var count = Math.min(length, part.length());
            part.getChars(0, count, buffer, offset);
            if (count < part.length()) {
                rest.addFirst(part.substring(count));
            }
            return count;
        });
        var result = new StringBuilder();
        var buffer = new char[64];
        for (int count = filter.read(buffer, 0, buffer.length); count >= 0;
             count = filter.read(buffer, 0, buffer.length)) {
            result.append(buffer, 0, count);
        }
        return result.toString();
    }

    @Test
    void dropsEachListedSequence() throws IOException {
        for (var sequence : List.of("[?2026h", "[?2026l", "[>4m", "[?2031h", "[?2031l", "[?1016h", "[?1016l", "[?u")) {
            assertEquals("ab", filtered("a" + ESC + sequence + "b"), sequence);
        }
    }

    @Test
    void dropsASequenceSplitAnywhere() throws IOException {
        var text = "before" + ESC + "[?2026h" + "after";
        for (int i = 1; i < text.length(); i++) {
            assertEquals("beforeafter", filtered(text.substring(0, i), text.substring(i)), "split at " + i);
        }
        assertEquals("beforeafter", filtered(text.split("")), "one character per read");
    }

    @Test
    void keepsOtherSequencesAndText() throws IOException {
        var text = ESC + "[?2004h" + ESC + "[31mrot " + ESC + "[0m Ünïcode ✔ 𝄞" + ESC + ESC + "[?2026x";
        assertEquals(text, filtered(text));
        assertEquals(text, filtered(text.split("(?<=\\G.{3})")));
    }

    @Test
    void passesOnAnUnfinishedSequenceAtTheEnd() throws IOException {
        assertEquals("a" + ESC + "[?20", filtered("a" + ESC + "[?20"));
    }

    @Test
    void deliversInPiecesOfTheWantedLength() throws IOException {
        var filter = new ControlSequenceFilter(new java.io.StringReader("abcdef")::read);
        var buffer = new char[4];
        assertEquals(4, filter.read(buffer, 0, 4));
        assertEquals("abcd", new String(buffer));
        assertEquals(2, filter.read(buffer, 0, 4));
        assertEquals(-1, filter.read(buffer, 0, 4));
    }
}
