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

import com.techsenger.jeditermfx.core.Color;
import com.techsenger.jeditermfx.core.TerminalColor;
import com.techsenger.jeditermfx.core.TtyConnector;
import com.techsenger.jeditermfx.core.model.StyleState;
import com.techsenger.jeditermfx.core.model.TerminalTextBuffer;
import com.techsenger.jeditermfx.ui.JediTermFxWidget;
import com.techsenger.jeditermfx.ui.TerminalActionPresentation;
import com.techsenger.jeditermfx.ui.TerminalCopyPasteHandler;
import com.techsenger.jeditermfx.ui.TerminalPanel;
import com.techsenger.jeditermfx.ui.settings.DefaultSettingsProvider;
import com.techsenger.jeditermfx.ui.settings.SettingsProvider;
import de.cadoculus.ocxviewer.models.WorkingContext;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;

/**
 * A terminal showing one program at a time. It follows the theme of the application and keeps the keys
 * pressed in it, so that they do not trigger the shortcuts of the application.
 *
 * @author Carsten Zerbst
 */
public class TerminalView extends StackPane {

    private final Settings settings = new Settings();
    private JediTermFxWidget widget;

    public TerminalView() {
        getStyleClass().add("terminal-view");
        setMinSize(0, 0);
        // whatever the terminal did not handle itself ends here instead of reaching the accelerators
        addEventHandler(KeyEvent.KEY_PRESSED, KeyEvent::consume);
        addEventHandler(KeyEvent.KEY_RELEASED, KeyEvent::consume);
        addEventFilter(MouseEvent.MOUSE_PRESSED, event -> focusTerminal());
        WorkingContext.getInstance().darkModeProperty().addListener((obs, old, dark) -> {
            if (widget != null) {
                widget.getTerminalPanel().repaint();
            }
        });
    }

    /**
     * Connect a new terminal to a program, replacing the output of the previous one.
     *
     * @param connector the program's input and output
     */
    public void open(TtyConnector connector) {
        close();
        widget = new Widget(settings);
        widget.setTtyConnector(connector);
        getChildren().setAll(widget.getPane());
        widget.start();
        focusTerminal();
    }

    /** Give the keyboard focus to the terminal, if there is one. */
    public void focusTerminal() {
        if (widget != null) {
            // the keys are handled by the canvas, not by the node the widget names as preferred
            Node canvas = widget.getTerminalPanel().getCanvas();
            canvas.setFocusTraversable(true);
            Platform.runLater(canvas::requestFocus);
        }
    }

    /** @return the text currently on the screen of the terminal */
    public String screenText() {
        return widget == null ? "" : widget.getTerminalTextBuffer().getScreenLines();
    }

    /** Release the terminal. */
    public void close() {
        if (widget != null) {
            widget.close();
            widget = null;
            getChildren().clear();
        }
    }

    /** The widget using the clipboard of JavaFX, as the one of AWT does not see what JavaFX puts there. */
    private static final class Widget extends JediTermFxWidget {

        private Widget(SettingsProvider settings) {
            super(100, 30, settings);
        }

        @Override
        protected TerminalPanel createTerminalPanel(@NotNull SettingsProvider settings, @NotNull StyleState styleState,
                                                    @NotNull TerminalTextBuffer buffer) {
            return new TerminalPanel(settings, buffer, styleState) {
                @Override
                protected TerminalCopyPasteHandler createCopyPasteHandler() {
                    return new FxClipboard();
                }
            };
        }
    }

    private static final class FxClipboard implements TerminalCopyPasteHandler {

        @Override
        public void setContents(@NotNull String text, boolean useSystemSelectionClipboardIfAvailable) {
            var content = new ClipboardContent();
            content.putString(text);
            Clipboard.getSystemClipboard().setContent(content);
        }

        @Override
        public String getContents(boolean useSystemSelectionClipboardIfAvailable) {
            return Clipboard.getSystemClipboard().getString();
        }
    }

    private static final class Settings extends DefaultSettingsProvider {

        private static final TerminalColor FOREGROUND = new TerminalColor(
                () -> dark() ? new Color(0xe6e6e6) : new Color(0x1c1c1e));
        private static final TerminalColor BACKGROUND = new TerminalColor(
                () -> dark() ? new Color(0x1c1c1e) : new Color(0xffffff));

        private static boolean dark() {
            return WorkingContext.getInstance().darkModeProperty().get();
        }

        @Override
        public @NotNull TerminalColor getDefaultForeground() {
            return FOREGROUND;
        }

        @Override
        public @NotNull TerminalColor getDefaultBackground() {
            return BACKGROUND;
        }

        @Override
        public boolean audibleBell() {
            return false;
        }

        // these keys belong to the program, e.g. Ctrl+F and Ctrl+L

        @Override
        public @NotNull TerminalActionPresentation getFindActionPresentation() {
            return unbound("Find");
        }

        @Override
        public @NotNull TerminalActionPresentation getClearBufferActionPresentation() {
            return unbound("Clear Buffer");
        }

        @Override
        public @NotNull TerminalActionPresentation getLineUpActionPresentation() {
            return unbound("Line Up");
        }

        @Override
        public @NotNull TerminalActionPresentation getLineDownActionPresentation() {
            return unbound("Line Down");
        }

        private static TerminalActionPresentation unbound(String name) {
            return new TerminalActionPresentation(name, Collections.emptyList());
        }
    }
}
