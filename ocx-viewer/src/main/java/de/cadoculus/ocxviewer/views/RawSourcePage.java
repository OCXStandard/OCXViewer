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

import atlantafx.base.controls.Message;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.io.RawSource;
import de.cadoculus.ocxviewer.io.SourceLocated;
import de.cadoculus.ocxviewer.models.WorkingContext;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.ObservableListBase;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.ocx_schema.v3x.IdBaseT;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The loaded OCX file as text, positioned at an element. Only the rows in view are read; the page is read only.
 *
 * @author Carsten Zerbst
 */
public class RawSourcePage extends AbstractDataViewSubPage<IdBaseT> {

    public static final String NAME = "Source";
    private static final Logger LOG = LogManager.getLogger(RawSourcePage.class);
    /** The lines shown before and after the requested one. */
    private static final int CONTEXT = 10;
    private static final int CHUNK = 128;
    private static final int MAX_CACHED_ROWS = 2048;
    private static final int MAX_COPIED_ROWS = 100_000;
    private static final double ROW_HEIGHT = 20;
    /** Longer rows are shown in one colour, their many coloured pieces would make scrolling sluggish. */
    private static final int COLOUR_LIMIT = 1500;
    private static final PseudoClass TARGET = PseudoClass.getPseudoClass("target");
    /** Reading rows, apart from the indexing which may take long. */
    private static final ExecutorService READER = Executors.newSingleThreadExecutor(daemon("raw-source-reader"));

    private final RawSource source = WorkingContext.getInstance().getRawSource();
    private final Rows rows = new Rows();
    private final ListView<Integer> list = new ListView<>(rows);
    private final Label status = new Label("Opening the file ...");
    private final VBox messages = new VBox(5);
    private final Map<Long, RawSource.Row> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, RawSource.Row> eldest) {
            return size() > MAX_CACHED_ROWS;
        }
    };
    private final Set<Long> requested = new HashSet<>();
    private final Timeline poll = new Timeline(new KeyFrame(Duration.millis(20), e -> update()));

    private long pressed = System.nanoTime();
    private long opened;
    private long reached;
    private long shown;
    private long targetRow = -1;
    private boolean changed;
    private boolean failed;
    private boolean finding;

    public RawSourcePage(IdBaseT element, Page parent) {
        super(element, parent, NAME);
        createTitle(getBreadcrumbs(), getName(), "The OCX file at " + element.getClass().getSimpleName().replaceAll("T$", "")
                + " «" + element.getId() + "»");

        list.getStyleClass().add("raw-source");
        list.setFixedCellSize(ROW_HEIGHT);
        list.setCellFactory(view -> new RowCell());
        list.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        var copy = new MenuItem("Copy");
        copy.setOnAction(e -> copy());
        list.setContextMenu(new ContextMenu(copy));
        var shortcut = new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN);
        list.setOnKeyPressed(e -> {
            if (shortcut.match(e)) {
                copy();
                e.consume();
            }
        });

        var box = new VBox(5, messages, list, status);
        box.setPadding(new Insets(0, 10, 10, 10));
        VBox.setVgrow(list, javafx.scene.layout.Priority.ALWAYS);
        setCenter(box);

        poll.setCycleCount(Timeline.INDEFINITE);
        load();
    }

    private static java.util.concurrent.ThreadFactory daemon(String name) {
        return task -> {
            var thread = new Thread(task, name);
            thread.setDaemon(true);
            return thread;
        };
    }

    /** Open the file if needed and start the indexing. */
    private void load() {
        failed = false;
        finding = false;
        targetRow = -1;
        changed = false;
        messages.getChildren().clear();
        if (source == null) {
            fail(new IOException("No file is loaded."));
            return;
        }
        READER.execute(() -> {
            try {
                if (source.stamp() == null || source.isChanged()) {
                    source.open();
                }
                var modified = !source.stamp().equals(WorkingContext.getInstance().getLoadedStamp());
                Platform.runLater(() -> {
                    opened = System.nanoTime();
                    if (modified) {
                        warnChanged();
                    }
                    startIndexing();
                    poll.play();
                });
            } catch (IOException e) {
                Platform.runLater(() -> fail(e));
            }
        });
    }

    private void startIndexing() {
        daemon("raw-source-index").newThread(() -> {
            try {
                source.index(() -> {
                }, () -> source != WorkingContext.getInstance().getRawSource());
            } catch (IOException e) {
                Platform.runLater(() -> fail(e));
            }
        }).start();
    }

    /** Take over what the indexing found so far. */
    private void update() {
        var count = (int) Math.min(source.rowCount(), Integer.MAX_VALUE);
        rows.setSize(count);
        var line = object.sourceLine();
        if (targetRow < 0 && !finding && line != SourceLocated.UNKNOWN && source.isReachable(line)) {
            finding = true;
            var column = object.sourceColumn();
            READER.execute(() -> {
                try {
                    var row = source.findTag(line, column);
                    var around = source.rows(Math.max(0, row - CONTEXT), 2 * CONTEXT + 1);
                    // the rows behind the target may not be indexed yet
                    if (around.size() < Math.min(row, CONTEXT) + CONTEXT + 1 && !source.isComplete()) {
                        Platform.runLater(() -> finding = false);
                        return;
                    }
                    Platform.runLater(() -> show(row, around));
                } catch (IOException e) {
                    Platform.runLater(() -> fail(e));
                }
            });
        }
        if (source.isComplete() && (targetRow >= 0 || line == SourceLocated.UNKNOWN)) {
            poll.stop();
        }
    }

    private void show(long row, List<RawSource.Row> around) {
        reached = System.nanoTime();
        around.forEach(r -> cache.put(r.index(), r));
        rows.setSize((int) Math.min(source.rowCount(), Integer.MAX_VALUE));
        targetRow = row;
        list.refresh();
        list.scrollTo((int) Math.max(0, row - CONTEXT));
        // behind the next layout pass the rows are on the screen
        Platform.runLater(() -> {
            if (shown != 0) {
                return;
            }
            shown = System.nanoTime();
            var text = "File opened in %d ms · line reached after %d ms · shown after %d ms"
                    .formatted(millis(opened), millis(reached), millis(shown));
            status.setText(text);
            LOG.info("raw source of {}: {}", object.getId(), text);
        });
    }

    private long millis(long at) {
        return (at - pressed) / 1_000_000;
    }

    private void warnChanged() {
        if (!changed) {
            changed = true;
            messages.getChildren().add(message("Changed", "The file was changed after it was loaded, the line "
                    + "positions may not match any more. Its current content is shown.", null));
        }
    }

    private void fail(IOException e) {
        if (failed) {
            return;
        }
        failed = true;
        poll.stop();
        LOG.warn("cannot read the source file", e);
        if (shown == 0) {
            status.setText("");
        }
        var reason = e instanceof java.nio.file.NoSuchFileException ? "the file does not exist any more"
                : e instanceof java.nio.file.AccessDeniedException ? "access to the file is denied" : e.getMessage();
        var retry = new Button("Try again");
        var error = new VBox();
        retry.setOnAction(a -> {
            requested.clear();
            if (targetRow < 0) {
                pressed = System.nanoTime();
                status.setText("Opening the file ...");
                load();
            } else {
                failed = false;
                messages.getChildren().remove(error);
                startIndexing();
                poll.play();
                list.refresh();
            }
        });
        error.getChildren().add(message("Not available", "The file cannot be read: " + reason, retry));
        messages.getChildren().add(error);
    }

    private static Region message(String title, String text, Button action) {
        var message = new Message(title, text, new FontIcon(MaterialDesignA.ALERT));
        message.getStyleClass().add(Styles.WARNING);
        return action == null ? message : new VBox(5, message, action);
    }

    /** Read the chunk of rows holding the given one. */
    private void request(long row) {
        var chunk = row / CHUNK;
        if (failed || source == null || !requested.add(chunk)) {
            return;
        }
        READER.execute(() -> {
            try {
                var modified = source.isChanged();
                if (modified) {
                    source.open();
                }
                var read = source.rows(chunk * CHUNK, CHUNK);
                Platform.runLater(() -> {
                    requested.remove(chunk);
                    if (modified) {
                        // what was read before belongs to the old content
                        cache.clear();
                        warnChanged();
                        startIndexing();
                        targetRow = -1;
                        finding = false;
                        poll.play();
                    }
                    read.forEach(r -> cache.put(r.index(), r));
                    if (!read.isEmpty()) {
                        list.refresh();
                    }
                });
            } catch (IOException e) {
                Platform.runLater(() -> fail(e));
            }
        });
    }

    /** Put the text of the selected rows on the clipboard, without the line numbers. */
    private void copy() {
        var selected = list.getSelectionModel().getSelectedIndices().stream().limit(MAX_COPIED_ROWS)
                .mapToInt(Integer::intValue).toArray();
        if (selected.length == 0) {
            return;
        }
        READER.execute(() -> {
            try {
                var text = text(source, selected);
                Platform.runLater(() -> {
                    var content = new ClipboardContent();
                    content.putString(text);
                    Clipboard.getSystemClipboard().setContent(content);
                });
            } catch (IOException e) {
                Platform.runLater(() -> fail(e));
            }
        });
    }

    /** The text of rows given in ascending order, the rows of a long line are joined again. */
    static String text(RawSource source, int[] selected) throws IOException {
        var text = new StringBuilder();
        for (int from = 0; from < selected.length; ) {
            var to = from + 1;
            while (to < selected.length && selected[to] == selected[to - 1] + 1) {
                to++;
            }
            for (var row : source.rows(selected[from], to - from)) {
                if (!text.isEmpty() && !row.continuation()) {
                    text.append('\n');
                }
                text.append(row.text());
            }
            from = to;
        }
        return text.toString();
    }

    /** The row numbers, without holding them. */
    private static final class Rows extends ObservableListBase<Integer> {
        private int size;

        @Override
        public Integer get(int index) {
            Objects.checkIndex(index, size);
            return index;
        }

        @Override
        public int size() {
            return size;
        }

        void setSize(int newSize) {
            if (newSize == size) {
                return;
            }
            beginChange();
            if (newSize > size) {
                var old = size;
                size = newSize;
                nextAdd(old, newSize);
            } else {
                var old = size;
                size = newSize;
                nextRemove(newSize, java.util.stream.IntStream.range(newSize, old).boxed().toList());
            }
            endChange();
        }
    }

    private final class RowCell extends ListCell<Integer> {
        private final Label number = new Label();
        private final TextFlow text = new TextFlow();
        private final HBox box = new HBox(12, number, text);

        private RowCell() {
            number.getStyleClass().add("line-number");
            number.setMinWidth(80);
            number.setAlignment(Pos.CENTER_RIGHT);
            // never wrap, a row has a fixed height
            text.setMinWidth(Region.USE_PREF_SIZE);
        }

        @Override
        protected void updateItem(Integer item, boolean empty) {
            super.updateItem(item, empty);
            pseudoClassStateChanged(TARGET, !empty && item != null && item == targetRow);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            var row = cache.get((long) item);
            if (row == null) {
                request(item);
                number.setText("");
                text.getChildren().setAll(piece("...", XmlRowHighlighter.Kind.TEXT));
            } else {
                number.setText(row.continuation() ? "" : Long.toString(row.line()));
                var content = row.text().replace("\t", "    ");
                var tokens = content.length() > COLOUR_LIMIT
                        ? List.of(new XmlRowHighlighter.Token(XmlRowHighlighter.Kind.TEXT, content))
                        : XmlRowHighlighter.tokenize(content);
                text.getChildren().setAll(tokens.stream().map(t -> piece(t.text(), t.kind())).toList());
            }
            setGraphic(box);
        }

        private Text piece(String content, XmlRowHighlighter.Kind kind) {
            var piece = new Text(content);
            piece.getStyleClass().add("xml-" + kind.name().toLowerCase(Locale.ROOT));
            return piece;
        }
    }
}
