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

import java.io.IOException;
import java.util.List;

/**
 * Removes control sequences which Claude sends and the terminal does not support, so they do not cause warnings.
 * The terminal would ignore them anyway. All other output is passed on unchanged, also when a sequence is split
 * between two reads.
 *
 * @author Carsten Zerbst
 */
final class ControlSequenceFilter {

    /** Where the program's output is read from, like {@link java.io.Reader#read(char[], int, int)}. */
    @FunctionalInterface
    interface Source {
        int read(char[] buffer, int offset, int length) throws IOException;
    }

    private static final char ESC = 0x1b;

    private static final List<String> DROPPED = List.of(
            // synchronized output
            "[?2026h", "[?2026l",
            // reset of modified keys
            "[>4m",
            // colour scheme reports
            "[?2031h", "[?2031l",
            // pixel mouse reports
            "[?1016h", "[?1016l",
            // query for the keyboard protocol, no answer is the answer of a terminal without it
            "[?u"
    ).stream().map(sequence -> ESC + sequence).toList();

    private final Source source;
    /** Filtered output not yet delivered. */
    private final StringBuilder ready = new StringBuilder();
    /** The start of a sequence which may be one to drop, waiting for the rest. */
    private String held = "";

    ControlSequenceFilter(Source source) {
        this.source = source;
    }

    /** @return whether output can be delivered without reading from the source */
    boolean hasBuffered() {
        return !ready.isEmpty();
    }

    int read(char[] buffer, int offset, int length) throws IOException {
        if (length == 0) {
            return 0;
        }
        while (ready.isEmpty()) {
            var chunk = new char[length];
            int count = source.read(chunk, 0, length);
            if (count < 0) {
                if (held.isEmpty()) {
                    return count;
                }
                // the program ended within a sequence
                ready.append(held);
                held = "";
            } else {
                filter(held + new String(chunk, 0, count));
            }
        }
        int count = Math.min(length, ready.length());
        ready.getChars(0, count, buffer, offset);
        ready.delete(0, count);
        return count;
    }

    private void filter(String text) {
        held = "";
        int position = 0;
        while (position < text.length()) {
            int escape = text.indexOf(ESC, position);
            if (escape < 0) {
                ready.append(text, position, text.length());
                return;
            }
            ready.append(text, position, escape);
            var rest = text.substring(escape);
            var dropped = DROPPED.stream().filter(rest::startsWith).findFirst();
            if (dropped.isPresent()) {
                position = escape + dropped.get().length();
            } else if (DROPPED.stream().anyMatch(sequence -> sequence.startsWith(rest))) {
                held = rest;
                return;
            } else {
                ready.append(ESC);
                position = escape + 1;
            }
        }
    }
}
