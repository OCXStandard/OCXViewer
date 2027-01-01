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

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;

/**
 * Splits the bytes of a file into rows: a row is a line, or a piece of at most {@link #MAX_ROW} bytes of a longer
 * line, cut at a character boundary. Lines end with LF, CRLF or CR.
 *
 * @author Carsten Zerbst
 */
final class RowSplitter {

    static final int MAX_ROW = 4096;
    /** The bytes needed from the start of a row to tell where it ends. */
    static final int LOOKAHEAD = MAX_ROW + 2;

    private final CharsetDecoder decoder;
    private final boolean multiByte;
    private final CharBuffer scratch = CharBuffer.allocate(MAX_ROW + 1);

    /** The end of the text of the row found last. */
    int contentEnd;
    /** The start of the following row. */
    int next;
    /** Whether the row ends its line. */
    boolean endsLine;

    RowSplitter(Charset charset) {
        decoder = charset.newDecoder().onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        multiByte = charset.newEncoder().maxBytesPerChar() > 1;
    }

    /**
     * @param bytes the buffer
     * @param from  the start of a row
     * @param limit the end of the valid bytes, at least {@link #LOOKAHEAD} behind from unless the file ends there
     * @param atEnd whether the file ends at the limit
     * @return false if there is no row, else the fields describe it
     */
    boolean split(byte[] bytes, int from, int limit, boolean atEnd) {
        if (from >= limit) {
            return false;
        }
        if (!atEnd && limit - from < LOOKAHEAD) {
            throw new IllegalStateException("not enough bytes to split a row");
        }
        var max = Math.min(from + MAX_ROW, limit);
        var i = from;
        while (i < max && bytes[i] != '\n' && bytes[i] != '\r') {
            i++;
        }
        if (i < limit && (bytes[i] == '\n' || bytes[i] == '\r')) {
            contentEnd = i;
            next = bytes[i] == '\r' && i + 1 < limit && bytes[i + 1] == '\n' ? i + 2 : i + 1;
            endsLine = true;
        } else if (i == limit) {
            contentEnd = limit;
            next = limit;
            endsLine = true;
        } else {
            contentEnd = multiByte ? characterBoundary(bytes, from, i) : i;
            next = contentEnd;
            endsLine = false;
        }
        return true;
    }

    /** @return the end of the last character which is complete before the cut */
    private int characterBoundary(byte[] bytes, int from, int cut) {
        var in = ByteBuffer.wrap(bytes, from, cut - from);
        decoder.reset();
        scratch.clear();
        decoder.decode(in, scratch, false);
        return in.position() > from ? in.position() : cut;
    }
}
