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
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RawSourceTest {

    @TempDir
    Path dir;

    private RawSource source(byte[] content) throws IOException {
        var file = dir.resolve("test.xml");
        Files.write(file, content);
        var source = new RawSource(file);
        source.open();
        source.index(() -> {
        }, () -> false);
        return source;
    }

    private RawSource source(String content) throws IOException {
        return source(content.getBytes(StandardCharsets.UTF_8));
    }

    private static List<String> texts(RawSource source) throws IOException {
        return source.rows(0, (int) source.rowCount()).stream()
                .map(r -> r.line() + (r.continuation() ? "+" : ":") + r.text()).toList();
    }

    @Test
    void allKindsOfLineBreaks() throws IOException {
        for (var breaking : List.of("\n", "\r\n", "\r")) {
            assertEquals(List.of("1:a", "2:", "3:b"), texts(source("a" + breaking + breaking + "b" + breaking)));
        }
    }

    @Test
    void noFinalNewlineAndEmptyFile() throws IOException {
        assertEquals(List.of("1:a", "2:b"), texts(source("a\nb")));
        var empty = source("");
        assertEquals(0, empty.rowCount());
        assertTrue(empty.isComplete());
        assertEquals(List.of(), empty.rows(0, 10));
        assertEquals(0, empty.findTag(1, 1));
    }

    @Test
    void longLinesAreCutAtCharacterBoundaries() throws IOException {
        // the euro sign takes 3 bytes and straddles the cut
        var line = "x".repeat(4095) + "€" + "y".repeat(5000);
        var rows = source(line + "\nnext").rows(0, 10);
        assertEquals(List.of(4095, 1 + 4093, 907, 4), rows.stream().map(r -> r.text().length()).toList());
        assertEquals(line, rows.subList(0, 3).stream().map(RawSource.Row::text).collect(Collectors.joining()));
        assertEquals(List.of(1L, 1L, 1L, 2L), rows.stream().map(RawSource.Row::line).toList());
    }

    @Test
    void lineOfExactlyOneRowHasNoEmptyContinuation() throws IOException {
        assertEquals(2, source("x".repeat(4096) + "\r\ny").rowCount());
        assertEquals(1, source("x".repeat(4096)).rowCount());
    }

    @Test
    void rowsAreFoundBehindTheIndexEntries() throws IOException {
        var content = IntStream.range(0, 40_000).mapToObj(i -> "line " + i).collect(Collectors.joining("\r\n"));
        var source = source(content);
        assertEquals(40_000, source.rowCount());
        for (var row : new long[]{0, 255, 256, 257, 12_345, 39_999}) {
            var found = source.rows(row, 1).getFirst();
            assertEquals("line " + row, found.text());
            assertEquals(row + 1, found.line());
        }
    }

    @Test
    void cacheIsBounded() throws IOException {
        var source = source(("z".repeat(200) + "\n").repeat(60_000));
        for (long row = 0; row < source.rowCount(); row += 100) {
            source.rows(row, 10);
        }
        assertEquals(RawSource.MAX_BLOCKS, source.cachedBlocks());
    }

    @Test
    void tagIsFoundBySearchingBackwards() throws IOException {
        var content = "<?xml version=\"1.0\"?>\n<a>\n  <b\n    x=\"1\"\n    y=\"2\">\n  </b><c/>\n</a>\n";
        var source = source(content);
        // <b ...> ends on line 5
        assertEquals(2, source.findTag(5, "    y=\"2\">".length() + 1));
        assertEquals(1, source.findTag(2, 4));
        assertEquals(5, source.findTag(6, "  </b><c/>".length() + 1));
        // a line which is not there
        assertEquals(source.rowCount() - 1, source.findTag(100, 5));
    }

    @Test
    void tagInALongLine() throws IOException {
        var before = "<a>" + "<e/>".repeat(3000);
        var content = before + "<target name=\"" + "n".repeat(5000) + "\">";
        var source = source(content);
        // the tag begins in the row which holds its '<' and ends two rows later
        assertEquals(before.length() / 4096, source.findTag(1, content.length() + 1));
    }

    @Test
    void encodings() throws IOException {
        var latin = "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\nÄ";
        assertEquals("2:Ä", texts(source(latin.getBytes(StandardCharsets.ISO_8859_1))).get(1));
        assertEquals("1:<a/>", texts(source("﻿<a/>")).getFirst());
        var utf16 = assertThrows(IOException.class, () -> source("<a/>".getBytes(StandardCharsets.UTF_16)));
        assertTrue(utf16.getMessage().contains("not supported"));
        assertThrows(IOException.class, () -> source("<?xml version=\"1.0\" encoding=\"nonsense\"?>"));
    }

    @Test
    void deletedTruncatedAndRewrittenFilesAreNoticed() throws IOException {
        var file = dir.resolve("changing.xml");
        Files.writeString(file, "first line\n".repeat(20_000));
        var source = new RawSource(file);
        source.open();
        source.index(() -> {
        }, () -> false);
        assertFalse(source.isChanged());

        Files.writeString(file, "short\n");
        assertTrue(source.isChanged());
        // rows of the old content which are not in the cache cannot be read any more
        assertThrows(IOException.class, () -> source.rows(19_000, 10));

        Files.delete(file);
        assertThrows(IOException.class, source::isChanged);
        assertThrows(IOException.class, source::open);

        // and a retry succeeds when the file is back
        Files.writeString(file, "new content\n");
        source.open();
        source.index(() -> {
        }, () -> false);
        assertEquals(List.of("1:new content"), texts(source));
    }

    @Test
    void fileIsNotKeptOpen() throws IOException {
        var file = dir.resolve("open.xml");
        var source = new RawSource(file);
        Files.writeString(file, "a\n".repeat(1000));
        source.open();
        source.index(() -> {
        }, () -> false);
        source.rows(0, 10);
        try (var links = Files.list(Path.of("/proc/self/fd"))) {
            assertTrue(links.noneMatch(link -> {
                try {
                    return Files.readSymbolicLink(link).equals(file.toRealPath());
                } catch (IOException e) {
                    return false;
                }
            }));
        } catch (java.nio.file.NoSuchFileException e) {
            // no /proc on this system
        }
    }
}
