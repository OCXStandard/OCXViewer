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

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class XmlRowHighlighterTest {

    /** The coloured pieces as "KIND:text", plain text is left out. */
    private static List<String> colours(String row) {
        var tokens = XmlRowHighlighter.tokenize(row);
        assertEquals(row, tokens.stream().map(XmlRowHighlighter.Token::text).collect(Collectors.joining()));
        return tokens.stream().filter(t -> t.kind() != XmlRowHighlighter.Kind.TEXT)
                .map(t -> t.kind() + ":" + t.text()).toList();
    }

    @Test
    void tagsAndAttributes() {
        assertEquals(List.of("TAG:<ocx:Plate", "ATTRIBUTE:id", "VALUE:\"p<1\"", "ATTRIBUTE:ocx:name", "VALUE:'a b'",
                "TAG:/>"), colours("  <ocx:Plate id=\"p<1\" ocx:name='a b'/>"));
        assertEquals(List.of("TAG:<a>", "TAG:</a>"), colours("<a>text = \"not a value\"</a>"));
        assertEquals(List.of("TAG:<?xml", "ATTRIBUTE:version", "VALUE:\"1.0\"", "TAG:?>"),
                colours("<?xml version=\"1.0\"?>"));
    }

    @Test
    void comments() {
        assertEquals(List.of("COMMENT:<!-- <a> -->", "TAG:<b>"), colours("<!-- <a> --><b>"));
        assertEquals(List.of("COMMENT:<!-- open"), colours("<!-- open"));
        assertEquals(List.of("COMMENT:the end -->", "TAG:<b/>"), colours("the end --><b/>"));
    }

    @Test
    void rowStartingInsideATag() {
        assertEquals(List.of("ATTRIBUTE:name", "VALUE:\"n\"", "TAG:><c/>"),
                colours("    name=\"n\"><c/>"));
    }

    @Test
    void unfinishedRows() {
        assertEquals(List.of("TAG:<a", "ATTRIBUTE:x", "VALUE:\"cut"), colours("<a x=\"cut"));
        assertEquals(List.of("TAG:<"), colours("<"));
        assertEquals(List.of(), colours(""));
    }
}
