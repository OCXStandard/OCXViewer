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

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

/**
 * A text file read in rows, without holding it in memory and without keeping it open. A sparse index stores where
 * every {@value #ROWS_PER_ENTRY}th row starts; it is built by {@link #index} and can be used while it grows. Blocks
 * read for showing rows are kept in a small cache.
 * <p>
 * All methods are thread safe, {@link #index} runs on a background thread.
 * </p>
 *
 * @author Carsten Zerbst
 */
public final class RawSource {

    static final int ROWS_PER_ENTRY = 256;
    static final int BLOCK_SIZE = 64 * 1024;
    static final int MAX_BLOCKS = 64;
    /** How far the start of a tag is searched backwards. */
    private static final int MAX_TAG_ROWS = 100;
    private static final int CHUNK_SIZE = 1024 * 1024;
    private static final Pattern ENCODING = Pattern.compile("<\\?xml[^>]*encoding\\s*=\\s*[\"']([^\"']+)[\"']");

    /**
     * A row of the file.
     *
     * @param index        the number of the row, from 0
     * @param line         the number of its line, from 1
     * @param continuation true for the further rows of a long line
     * @param text         the text without the line break
     */
    public record Row(long index, long line, boolean continuation, String text) {
    }

    private final Path file;
    private final Map<Long, byte[]> blocks = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, byte[]> eldest) {
            return size() > MAX_BLOCKS;
        }
    };

    private FileStamp stamp;
    private Charset charset;
    private int start;

    // the index: offset, line and continuation flag of every ROWS_PER_ENTRY'th row
    private long[] offsets = new long[1024];
    private long[] lines = new long[1024];
    private boolean[] continuations = new boolean[1024];
    private int entries;
    private long rowCount;
    private long lineCount;
    private boolean complete;
    // changes whenever the index is dropped, a running scan of the old content stops then
    private int generation;
    // the generation being indexed, 0 if none
    private int indexing;

    public RawSource(Path file) {
        this.file = file;
    }

    /**
     * Read the current state of the file and its encoding. Drops what is known about an earlier content.
     *
     * @throws IOException if the file cannot be read or its encoding is not supported
     */
    public synchronized void open() throws IOException {
        var current = FileStamp.of(file);
        var head = new byte[(int) Math.min(current.size(), 512)];
        read(0, head, head.length);
        detectEncoding(head);
        stamp = current;
        blocks.clear();
        entries = 0;
        rowCount = 0;
        lineCount = 0;
        complete = false;
        generation++;
    }

    private void detectEncoding(byte[] head) throws IOException {
        start = 0;
        charset = StandardCharsets.UTF_8;
        if (head.length >= 2 && (head[0] == 0 || head[1] == 0 || (head[0] & 0xfe) == 0xfe && (head[1] & 0xfe) == 0xfe)) {
            throw new IOException("The encoding of the file is not supported, only encodings compatible to ASCII are.");
        }
        if (head.length >= 3 && head[0] == (byte) 0xef && head[1] == (byte) 0xbb && head[2] == (byte) 0xbf) {
            start = 3;
            return;
        }
        var match = ENCODING.matcher(new String(head, StandardCharsets.ISO_8859_1));
        if (match.find()) {
            var name = match.group(1);
            var ascii = "<?xml\r\n";
            if (!Charset.isSupported(name) || !Arrays.equals(ascii.getBytes(Charset.forName(name)),
                    ascii.getBytes(StandardCharsets.US_ASCII))) {
                throw new IOException("The encoding '" + name + "' of the file is not supported.");
            }
            charset = Charset.forName(name);
        }
    }

    /** @return the state of the file when opened, null before */
    public synchronized FileStamp stamp() {
        return stamp;
    }

    public synchronized long rowCount() {
        return rowCount;
    }

    public synchronized boolean isComplete() {
        return complete;
    }

    /** @return the number of blocks held in memory */
    synchronized int cachedBlocks() {
        return blocks.size();
    }

    /**
     * @return true if the file is not the one opened any more
     * @throws IOException if it cannot be read at all
     */
    public boolean isChanged() throws IOException {
        var current = FileStamp.of(file);
        // a locked file shall be reported even if everything wanted is still cached
        FileChannel.open(file, StandardOpenOption.READ).close();
        synchronized (this) {
            return !current.equals(stamp);
        }
    }

    /**
     * Scan the file and build the index. Returns at once if it is complete or being built. Returns early if cancelled or the file is opened again meanwhile.
     *
     * @param progress  called after each chunk, when more rows are reachable
     * @param cancelled asked between chunks
     * @throws IOException if the file cannot be read or got shorter
     */
    public void index(Runnable progress, BooleanSupplier cancelled) throws IOException {
        final int scanned;
        final long size;
        final RowSplitter splitter;
        long offset;
        synchronized (this) {
            if (complete || indexing == generation) {
                return;
            }
            indexing = generation;
            scanned = generation;
            size = stamp.size();
            splitter = new RowSplitter(charset);
            offset = start;
            entries = 0;
            rowCount = 0;
            lineCount = 0;
            complete = false;
        }
        try {
            var buffer = new byte[CHUNK_SIZE + RowSplitter.LOOKAHEAD];
            var line = 1L;
            var continuation = false;
            var rows = 0L;
            while (offset < size) {
                if (cancelled.getAsBoolean()) {
                    return;
                }
                var length = (int) Math.min(buffer.length, size - offset);
                read(offset, buffer, length);
                var atEnd = offset + length == size;
                var position = 0;
                synchronized (this) {
                    if (scanned != generation) {
                        return;
                    }
                    while ((atEnd || length - position >= RowSplitter.LOOKAHEAD)
                            && splitter.split(buffer, position, length, atEnd)) {
                        if (rows % ROWS_PER_ENTRY == 0) {
                            addEntry(offset + position, line, continuation);
                        }
                        rows++;
                        lineCount = line;
                        continuation = !splitter.endsLine;
                        if (splitter.endsLine) {
                            line++;
                        }
                        position = splitter.next;
                    }
                    rowCount = rows;
                }
                offset += position;
                progress.run();
            }
            synchronized (this) {
                if (scanned != generation) {
                    return;
                }
                complete = true;
            }
            progress.run();
        } finally {
            synchronized (this) {
                // cancelled or failed: another call may try again
                if (indexing == scanned) {
                    indexing = 0;
                }
            }
        }
    }

    private void addEntry(long offset, long line, boolean continuation) {
        if (entries == offsets.length) {
            offsets = Arrays.copyOf(offsets, entries * 2);
            lines = Arrays.copyOf(lines, entries * 2);
            continuations = Arrays.copyOf(continuations, entries * 2);
        }
        offsets[entries] = offset;
        lines[entries] = line;
        continuations[entries] = continuation;
        entries++;
    }

    /**
     * @param from  the first row, from 0
     * @param count the number of rows wanted
     * @return the rows which are indexed, possibly fewer than wanted
     * @throws IOException if the file cannot be read or got shorter
     */
    public synchronized List<Row> rows(long from, int count) throws IOException {
        var result = new ArrayList<Row>();
        var end = Math.min(rowCount, from + count);
        if (from < 0 || from >= end) {
            return result;
        }
        var entry = (int) (from / ROWS_PER_ENTRY);
        var splitter = new RowSplitter(charset);
        var window = new byte[2 * BLOCK_SIZE];
        var offset = offsets[entry];
        var line = lines[entry];
        var continuation = continuations[entry];
        var length = 0;
        var position = 0;
        var windowOffset = offset;
        for (long row = (long) entry * ROWS_PER_ENTRY; row < end; row++) {
            if (length - position < RowSplitter.LOOKAHEAD && windowOffset + length < stamp.size()) {
                windowOffset += position;
                length = fill(windowOffset, window);
                position = 0;
            }
            if (!splitter.split(window, position, length, windowOffset + length >= stamp.size())) {
                break;
            }
            if (row >= from) {
                result.add(new Row(row, line, continuation,
                        new String(window, position, splitter.contentEnd - position, charset)));
            }
            continuation = !splitter.endsLine;
            if (splitter.endsLine) {
                line++;
            }
            position = splitter.next;
        }
        return result;
    }

    /** Copy the cached blocks from the offset on into the window, return the number of bytes. */
    private int fill(long offset, byte[] window) throws IOException {
        var length = 0;
        while (length < window.length && offset + length < stamp.size()) {
            var position = offset + length;
            var number = position / BLOCK_SIZE;
            var block = blocks.get(number);
            if (block == null) {
                block = new byte[(int) Math.min(BLOCK_SIZE, stamp.size() - number * BLOCK_SIZE)];
                read(number * BLOCK_SIZE, block, block.length);
                blocks.put(number, block);
            }
            var inBlock = (int) (position - number * BLOCK_SIZE);
            var copy = Math.min(block.length - inBlock, window.length - length);
            System.arraycopy(block, inBlock, window, length, copy);
            length += copy;
        }
        return length;
    }

    /** Read exactly the given number of bytes, the file is only open meanwhile. */
    private void read(long position, byte[] target, int length) throws IOException {
        try (var channel = FileChannel.open(file, StandardOpenOption.READ)) {
            var buffer = ByteBuffer.wrap(target, 0, length);
            while (buffer.hasRemaining()) {
                if (channel.read(buffer, position + buffer.position()) < 0) {
                    throw new IOException("The file got shorter while reading it.");
                }
            }
        }
    }

    /**
     * @return true once the line is indexed completely enough that {@link #findTag} can answer for it
     */
    public synchronized boolean isReachable(long line) {
        return complete || lineCount > line;
    }

    /**
     * Find the row on which the start tag of an element begins.
     *
     * @param line   the line on which the start tag ends, from 1
     * @param column the column behind the start tag, from 1
     * @return the row, the last row if the file has no such line any more
     * @throws IOException if the file cannot be read
     */
    public synchronized long findTag(long line, long column) throws IOException {
        if (rowCount == 0) {
            return 0;
        }
        // the last entry before the start of the line
        var low = 0;
        var high = entries - 1;
        while (low < high) {
            var middle = (low + high + 1) / 2;
            if (lines[middle] < line || lines[middle] == line && !continuations[middle]) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        var row = (long) low * ROWS_PER_ENTRY;
        // forward to the row holding the column
        var characters = 0L;
        Row end = null;
        search:
        while (row < rowCount) {
            for (var candidate : rows(row, ROWS_PER_ENTRY)) {
                if (candidate.line() > line) {
                    break search;
                }
                end = candidate;
                if (candidate.line() == line) {
                    characters += candidate.text().length();
                    // the '>' of the tag is two characters before the column, counted from 1
                    if (characters > column - 2) {
                        characters -= candidate.text().length();
                        break search;
                    }
                }
            }
            row += ROWS_PER_ENTRY;
        }
        if (end == null) {
            return rowCount - 1;
        }
        if (end.line() < line) {
            return rowCount - 1;
        }
        // backwards to the '<', which cannot occur inside an attribute value
        var index = (int) Math.min(Math.max(column - 2 - characters, 0), end.text().length() - 1L);
        var current = end;
        for (int steps = 0; steps < MAX_TAG_ROWS; steps++) {
            if (index >= 0 && current.text().lastIndexOf('<', index) >= 0) {
                return current.index();
            }
            if (current.index() == 0) {
                break;
            }
            current = rows(current.index() - 1, 1).getFirst();
            index = current.text().length() - 1;
        }
        return end.index();
    }
}
