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

import com.techsenger.jeditermfx.core.TtyConnector;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.event.EventType;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests what the mouse does in the terminal.
 *
 * @author Carsten Zerbst
 */
class TerminalViewTest {

    /** Switch to the whole screen, as Claude does, and show a text to wait for. */
    private static final String WHOLE_SCREEN = "\u001b[?1049h";
    /** Ask for mouse events. */
    private static final String MOUSE = "\u001b[?1000h\u001b[?1006h";

    @Test
    void theWheelDoesNotTypeArrowKeys() throws Exception {
        assertTrue(sentForWheel(WHOLE_SCREEN).isEmpty());
    }

    @Test
    void aProgramAskingForTheMouseGetsTheWheelOnly() throws Exception {
        var sent = sentForWheel(WHOLE_SCREEN + MOUSE);

        // 64 is the wheel turned up in the xterm protocol
        assertTrue(sent.startsWith("\u001b[<64;"), sent);
        assertFalse(sent.contains("\u001b[A") || sent.contains("\u001bOA"), sent);
    }

    @Test
    void aClickOnAReferenceOpensItAndTypesNothing() throws Exception {
        FxToolkit.assumeStarted();
        var program = new Program("ocx:_stiffener7 ready");
        var opened = new LinkedBlockingQueue<String>();
        var view = new AtomicReference<TerminalView>();
        FxToolkit.runAndWait(() -> {
            view.set(new TerminalView());
            view.get().setLinks(new ModelReferences(Stream::empty, opened::add));
            view.get().resize(800, 400);
            view.get().open(program);
        });
        try {
            var clicked = (String) null;
            for (int i = 0; i < 100 && clicked == null; i++) {
                Thread.sleep(50);
                FxToolkit.runAndWait(() -> {
                    var canvas = canvas(view.get());
                    // over the first line, the pointer has to be there for the click to follow the link
                    canvas.fireEvent(mouse(MouseEvent.MOUSE_MOVED, MouseButton.NONE, 0));
                    canvas.fireEvent(mouse(MouseEvent.MOUSE_CLICKED, MouseButton.PRIMARY, 1));
                });
                clicked = opened.poll();
            }
            Thread.sleep(200);

            assertEquals("_stiffener7", clicked);
            assertEquals("", program.sent.toString(StandardCharsets.UTF_8));
        } finally {
            FxToolkit.runAndWait(view.get()::close);
            program.close();
        }
    }

    private static MouseEvent mouse(EventType<MouseEvent> type, MouseButton button, int clicks) {
        return new MouseEvent(type, 30, 8, 30, 8, button, clicks, false, false, false, false,
                button == MouseButton.PRIMARY, false, false, false, false, true, null);
    }

    /** @return what the program receives when the wheel is turned up, after it has printed the given text */
    private static String sentForWheel(String output) throws Exception {
        FxToolkit.assumeStarted();
        var program = new Program(output + "ready");
        var view = new AtomicReference<TerminalView>();
        FxToolkit.runAndWait(() -> {
            view.set(new TerminalView());
            view.get().open(program);
        });
        try {
            var screen = new AtomicReference<>("");
            for (int i = 0; i < 100 && !screen.get().contains("ready"); i++) {
                Thread.sleep(50);
                FxToolkit.runAndWait(() -> screen.set(view.get().screenText()));
            }
            assertTrue(screen.get().contains("ready"), screen.get());
            FxToolkit.runAndWait(() -> canvas(view.get()).fireEvent(new ScrollEvent(ScrollEvent.SCROLL, 10, 10, 10, 10,
                    false, false, false, false, false, false, 0, 40, 0, 40,
                    ScrollEvent.HorizontalTextScrollUnits.NONE, 0, ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null)));
            // the terminal writes on a thread of its own
            Thread.sleep(300);
            return program.sent.toString(StandardCharsets.UTF_8);
        } finally {
            FxToolkit.runAndWait(view.get()::close);
            program.close();
        }
    }

    private static Canvas canvas(Node node) {
        if (node instanceof Canvas canvas) {
            return canvas;
        }
        if (node instanceof Parent parent) {
            for (var child : parent.getChildrenUnmodifiable()) {
                var found = canvas(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** A program printing a text once and remembering what it receives. */
    private static final class Program implements TtyConnector {

        private final LinkedBlockingQueue<String> output = new LinkedBlockingQueue<>();
        private final ByteArrayOutputStream sent = new ByteArrayOutputStream();
        private volatile boolean closed;

        private Program(String text) {
            output.add(text);
        }

        @Override
        public int read(char[] buffer, int offset, int length) {
            try {
                var text = output.take();
                if (closed) {
                    return -1;
                }
                text.getChars(0, text.length(), buffer, offset);
                return text.length();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return -1;
            }
        }

        @Override
        public void write(byte[] bytes) {
            sent.writeBytes(bytes);
        }

        @Override
        public void write(String text) {
            write(text.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public boolean isConnected() {
            return !closed;
        }

        @Override
        public int waitFor() {
            return 0;
        }

        @Override
        public boolean ready() {
            return !output.isEmpty();
        }

        @Override
        public String getName() {
            return "test";
        }

        @Override
        public void close() {
            closed = true;
            output.add("");
        }
    }
}
