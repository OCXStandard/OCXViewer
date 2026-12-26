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

import com.techsenger.jeditermfx.core.model.hyperlinks.HyperlinkFilter;
import com.techsenger.jeditermfx.core.model.hyperlinks.LinkInfo;
import com.techsenger.jeditermfx.core.model.hyperlinks.LinkResult;
import com.techsenger.jeditermfx.core.model.hyperlinks.LinkResultItem;

import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Turns references to model elements, written as {@code ocx:<node ID>}, into links of the terminal. It is called on
 * the terminal's thread with one line at a time.
 *
 * @author Carsten Zerbst
 */
public final class ModelReferences implements HyperlinkFilter {

    private static final Pattern REFERENCE =
            Pattern.compile("(?<![\\p{L}\\p{N}])ocx:([\\p{L}\\p{N}_][\\p{L}\\p{N}_.\\-]*)");
    /** Names of OCX XML elements, e.g. ocx:Panel, consist of letters only, IDs do not. */
    private static final Pattern ELEMENT_NAME = Pattern.compile("\\p{L}+");
    /** What may follow on the line if the terminal or a table cell ends there: blanks and frames. */
    private static final Pattern END_OF_TEXT = Pattern.compile("[\\s\\x00│|]*(│.*|\\|.*)?");

    private final Supplier<Stream<String>> ids;
    private final Consumer<String> open;

    /**
     * @param ids  the IDs of the open model, none if they are not known
     * @param open called with the node ID when a link is clicked
     */
    public ModelReferences(Supplier<Stream<String>> ids, Consumer<String> open) {
        this.ids = ids;
        this.open = open;
    }

    @Override
    public LinkResult apply(String line) {
        var links = new ArrayList<LinkResultItem>();
        var matcher = REFERENCE.matcher(line);
        while (matcher.find()) {
            var id = matcher.group(1);
            // a full stop ends the sentence, not the ID
            while (id.endsWith(".")) {
                id = id.substring(0, id.length() - 1);
            }
            int end = matcher.start(1) + id.length();
            if (ELEMENT_NAME.matcher(id).matches() || maybeCutOff(id, line.substring(end))) {
                continue;
            }
            var target = id;
            links.add(new LinkResultItem(matcher.start(), end, new LinkInfo(() -> open.accept(target))));
        }
        return links.isEmpty() ? null : new LinkResult(links);
    }

    /**
     * Claude breaks a word too long for the line or the table cell. The first part must not become a link if it could
     * be the beginning of another ID, which it then would open.
     */
    private boolean maybeCutOff(String id, String rest) {
        if (!END_OF_TEXT.matcher(rest).matches()) {
            return false;
        }
        return ids.get().anyMatch(other -> other.length() > id.length() && other.startsWith(id));
    }
}
