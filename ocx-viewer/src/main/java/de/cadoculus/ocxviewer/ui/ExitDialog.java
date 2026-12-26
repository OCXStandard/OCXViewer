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

import de.cadoculus.ocxviewer.models.WorkingContext;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;

/**
 * The dialogs shown when the application is left while Claude or the MCP server are running.
 *
 * @author Carsten Zerbst
 */
public final class ExitDialog {

    /**
     * @param exit     true if the application shall be left
     * @param neverAsk true if the question shall not be asked again
     */
    public record Answer(boolean exit, boolean neverAsk) {
    }

    private ExitDialog() {
    }

    /**
     * Ask whether to exit and wait for the answer.
     *
     * @param claudeRunning whether Claude is running
     * @param serverRunning whether the MCP server is running
     * @return the answer
     */
    public static Answer ask(boolean claudeRunning, boolean serverRunning) {
        var neverAsk = new CheckBox("Never ask again");
        var question = new Label(question(claudeRunning, serverRunning));
        question.setWrapText(true);
        question.setMinHeight(Label.USE_PREF_SIZE);
        var content = new VBox(15, question, neverAsk);
        content.setPrefWidth(420);

        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Exit OCX Viewer");
        alert.getDialogPane().setContent(content);
        style(alert);
        var scene = WorkingContext.getInstance().getMainScene();
        if (scene != null && scene.getWindow() != null) {
            alert.initOwner(scene.getWindow());
        }
        boolean exit = alert.showAndWait().filter(ButtonType.YES::equals).isPresent();
        return new Answer(exit, neverAsk.isSelected());
    }

    /** Tell that the application waits for Claude, until it exits. */
    public static void showClosingClaude() {
        var bar = new ProgressBar();
        bar.setPrefWidth(320);
        var dialog = new Dialog<Void>();
        dialog.setHeaderText("Closing Claude \u2026");
        dialog.getDialogPane().setContent(bar);
        style(dialog);
        dialog.show();
    }

    static String question(boolean claudeRunning, boolean serverRunning) {
        var running = claudeRunning && serverRunning ? "The MCP server and Claude are running"
                : claudeRunning ? "Claude is running" : "The MCP server is running";
        return running + ", really exit the application?";
    }

    private static void style(Dialog<?> dialog) {
        dialog.setTitle("Exit");
        var scene = WorkingContext.getInstance().getMainScene();
        if (scene != null) {
            dialog.initOwner(scene.getWindow());
            dialog.getDialogPane().getStylesheets().setAll(scene.getStylesheets());
        }
    }
}
