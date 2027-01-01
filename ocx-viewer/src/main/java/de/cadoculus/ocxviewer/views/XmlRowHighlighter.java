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

import java.util.ArrayList;
import java.util.List;

/**
 * Splits one row of XML into coloured pieces. It only looks at that row, no XML parsing: comments and attribute
 * values spanning several rows may be coloured wrongly.
 *
 * @author Carsten Zerbst
 */
final class XmlRowHighlighter {

    enum Kind {TEXT, TAG, ATTRIBUTE, VALUE, COMMENT}

    record Token(Kind kind, String text) {
    }

    private XmlRowHighlighter() {
    }

    /** @return the pieces of the row, together they are the row again */
    static List<Token> tokenize(String row) {
        var tokens = new ArrayList<Token>();
        var i = 0;
        var commentEnd = row.indexOf("-->");
        var commentStart = row.indexOf("<!--");
        var open = row.indexOf('<');
        var close = row.indexOf('>');
        if (commentEnd >= 0 && (commentStart < 0 || commentEnd < commentStart)) {
            // the end of a comment started in an earlier row
            i = add(tokens, Kind.COMMENT, row, 0, commentEnd + 3);
        } else if (close >= 0 && (open < 0 || close < open)) {
            // the row starts inside a tag
            i = tag(tokens, row, 0);
        }
        while (i < row.length()) {
            if (row.startsWith("<!--", i)) {
                var end = row.indexOf("-->", i + 4);
                i = add(tokens, Kind.COMMENT, row, i, end < 0 ? row.length() : end + 3);
            } else if (row.charAt(i) == '<') {
                var name = i + 1;
                while (name < row.length() && "/?!".indexOf(row.charAt(name)) >= 0) {
                    name++;
                }
                while (name < row.length() && !isDelimiter(row.charAt(name))) {
                    name++;
                }
                i = tag(tokens, row, add(tokens, Kind.TAG, row, i, name));
            } else {
                var end = row.indexOf('<', i);
                i = add(tokens, Kind.TEXT, row, i, end < 0 ? row.length() : end);
            }
        }
        return tokens;
    }

    /** The inside of a tag up to and including its end, return the position behind it. */
    private static int tag(List<Token> tokens, String row, int i) {
        while (i < row.length()) {
            var c = row.charAt(i);
            if (c == '>') {
                return add(tokens, Kind.TAG, row, i, i + 1);
            }
            if ((c == '/' || c == '?') && i + 1 < row.length() && row.charAt(i + 1) == '>') {
                return add(tokens, Kind.TAG, row, i, i + 2);
            }
            if (c == '"' || c == '\'') {
                var end = row.indexOf(c, i + 1);
                i = add(tokens, Kind.VALUE, row, i, end < 0 ? row.length() : end + 1);
            } else if (isDelimiter(c)) {
                i = add(tokens, Kind.TEXT, row, i, i + 1);
            } else {
                var end = i + 1;
                while (end < row.length() && !isDelimiter(row.charAt(end))) {
                    end++;
                }
                i = add(tokens, Kind.ATTRIBUTE, row, i, end);
            }
        }
        return i;
    }

    private static boolean isDelimiter(char c) {
        return Character.isWhitespace(c) || "=<>\"'/?".indexOf(c) >= 0;
    }

    private static int add(List<Token> tokens, Kind kind, String row, int from, int to) {
        if (to > from) {
            var last = tokens.isEmpty() ? null : tokens.getLast();
            if (last != null && last.kind() == kind) {
                tokens.set(tokens.size() - 1, new Token(kind, last.text() + row.substring(from, to)));
            } else {
                tokens.add(new Token(kind, row.substring(from, to)));
            }
        }
        return to;
    }
}
