/*
Copyright 2025 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.io;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

/**
 * This is based on an idea from Simon Lang published on <a href="https://stackoverflow.com/questions/41302330/given-inputstream-replace-character-and-produce-outputstream">https://stackoverflow.com/questions/41302330/given-inputstream-replace-character-and-produce-outputstream</a>.
 * It reads from an underlying InputStream and replaces all occurrences of a given byte sequence with another byte sequence.
 * THis is used to replace non-standard namespace declarations in OCX XML files on-the-fly during parsing, so we could use standard JAXB parsing
 * even for OCX files from a different namespace.
 * <p>
 * The underlying stream is read in blocks and unchanged stretches are copied as a whole, as OCX files may have
 * a size of many megabytes.
 * </p>
 * <p>
 * This will not use for OCX 2.7.8 files, as they have big differences in the XML structure e.g. for all coordinates.
 *
 * @author Carsten Zerbst
 */
class ReplacingInputStream extends FilterInputStream {

    private static final int BUFFER_SIZE = 64 * 1024;

    private final byte[] search, replacement;
    // the not yet processed input is buffer[start, end)
    private final byte[] buffer;
    private int start;
    private int end;
    private boolean eof;
    // position of the next replacement byte to deliver, replacement.length if no replacement is pending
    private int replacementPos;

    public ReplacingInputStream(InputStream in, String search, String replacement) {
        super(in);
        if (search.isEmpty()) {
            throw new IllegalArgumentException("search string must not be empty");
        }
        this.search = search.getBytes(StandardCharsets.UTF_8);
        this.replacement = replacement.getBytes(StandardCharsets.UTF_8);
        this.buffer = new byte[Math.max(BUFFER_SIZE, 2 * this.search.length)];
        this.replacementPos = this.replacement.length;
    }

    /**
     * Ensure that the buffer holds at least as many bytes as the search sequence, unless the input is exhausted.
     */
    private void fill() throws IOException {
        if (eof || end - start >= search.length) {
            return;
        }
        // keep the not yet processed bytes, they could be the begin of a match
        System.arraycopy(buffer, start, buffer, 0, end - start);
        end -= start;
        start = 0;

        while (!eof && end < search.length) {
            int count = in.read(buffer, end, buffer.length - end);
            if (count < 0) {
                eof = true;
            } else {
                end += count;
            }
        }
    }

    private boolean isMatchAt(int pos) {
        return buffer[pos] == search[0]
                && Arrays.equals(buffer, pos, pos + search.length, search, 0, search.length);
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        Objects.checkFromIndexSize(off, len, b.length);
        if (len == 0) {
            return 0;
        }

        int written = 0;
        while (written < len) {
            if (replacementPos < replacement.length) {
                int count = Math.min(len - written, replacement.length - replacementPos);
                System.arraycopy(replacement, replacementPos, b, off + written, count);
                replacementPos += count;
                written += count;
                continue;
            }

            fill();
            if (start == end) {
                break;
            }

            // positions from this one on cannot be decided, as the buffer holds only part of a possible match
            int undecided = eof ? end : end - search.length + 1;
            int limit = Math.min(undecided, start + (len - written));
            // the last position at which a complete match fits into the buffer
            int lastCandidate = end - search.length;

            int pos = start;
            while (pos < limit && !(pos <= lastCandidate && isMatchAt(pos))) {
                pos++;
            }

            if (pos > start) {
                System.arraycopy(buffer, start, b, off + written, pos - start);
                written += pos - start;
                start = pos;
            } else {
                // a match at the start position
                start += search.length;
                replacementPos = 0;
            }
        }
        return written == 0 ? -1 : written;
    }

    @Override
    public int read() throws IOException {
        byte[] single = new byte[1];
        return read(single, 0, 1) < 0 ? -1 : single[0] & 0xff;
    }

    @Override
    public long skip(long n) throws IOException {
        // the skip of the underlying stream would bypass the replacement
        byte[] skipped = new byte[(int) Math.max(0, Math.min(n, BUFFER_SIZE))];
        return Math.max(0, read(skipped, 0, skipped.length));
    }

    @Override
    public int available() {
        // the number of bytes after the replacement is not known without reading
        return 0;
    }

    @Override
    public boolean markSupported() {
        return false;
    }
}
