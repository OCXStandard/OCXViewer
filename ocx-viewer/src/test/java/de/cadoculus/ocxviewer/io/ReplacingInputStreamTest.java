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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ReplacingInputStreamTest {

    @Test
    void replacesAllOccurrences() throws IOException {
        assertReplaced("", "abc", "x");
        assertReplaced("ab", "abc", "x");
        assertReplaced("abc", "abc", "x");
        assertReplaced("abcabc-ab", "abc", "longer");
        assertReplaced("aaab aaaab", "aab", "");
        assertReplaced("aaaaa", "aa", "b");
        assertReplaced("Größe urn:a Größe", "urn:a", "urn:b");
    }

    @Test
    void replacesMatchesAcrossBlockBoundaries() throws IOException {
        var search = "https://example.org/namespace";
        // shift the match over the boundary of the 64 KiB block
        for (int offset = 64 * 1024 - search.length() - 1; offset <= 64 * 1024 + 1; offset++) {
            assertReplaced("-".repeat(offset) + search + "-".repeat(100) + search, search, "urn:short");
        }
    }

    private static void assertReplaced(String input, String search, String replacement) throws IOException {
        var expected = input.replace(search, replacement);

        // in one go, in small pieces, byte by byte and from a source delivering only a few bytes per call
        try (var stream = new ReplacingInputStream(source(input), search, replacement)) {
            assertEquals(expected, new String(stream.readAllBytes(), UTF_8));
        }
        try (var stream = new ReplacingInputStream(trickle(source(input)), search, replacement)) {
            var out = new ByteArrayOutputStream();
            var piece = new byte[7];
            for (int count = stream.read(piece); count >= 0; count = stream.read(piece)) {
                out.write(piece, 0, count);
            }
            assertEquals(expected, out.toString(UTF_8));
        }
        try (var stream = new ReplacingInputStream(source(input), search, replacement)) {
            var out = new ByteArrayOutputStream();
            for (int c = stream.read(); c >= 0; c = stream.read()) {
                out.write(c);
            }
            assertEquals(expected, out.toString(UTF_8));
        }
    }

    private static InputStream source(String input) {
        return new ByteArrayInputStream(input.getBytes(UTF_8));
    }

    private static InputStream trickle(InputStream in) {
        return new FilterInputStream(in) {
            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                return super.read(b, off, Math.min(len, 3));
            }
        };
    }
}
