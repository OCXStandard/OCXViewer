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
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/**
 * The warning shown when Claude cannot be started: what is needed and how to check it.
 *
 * @author Carsten Zerbst
 */
public final class ClaudeStartWarning {

    public static final String SETUP_URL = "https://code.claude.com/docs/en/setup";

    private ClaudeStartWarning() {
    }

    /**
     * Show the warning and wait until it is closed.
     *
     * @param reason what went wrong
     */
    public static void show(String reason) {
        create(reason).showAndWait();
    }

    static Alert create(String reason) {
        var requirement = text("OCX Viewer needs an installed Claude Code, available as \"claude\" on your "
                + "standard PATH.");
        var cause = text("Reason: " + reason);
        var advice = text("To check, run \"claude --version\" in a terminal. If that fails, install Claude Code "
                + "as described below, then restart OCX Viewer. If it works there but not here, set the "
                + "location of the program in the preferences (menu View).");
        // selectable, so it can be copied into a browser
        var link = new TextField(SETUP_URL);
        link.setEditable(false);

        var alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Claude");
        alert.setHeaderText("Claude could not be started");
        var content = new VBox(10, requirement, cause, advice, link);
        content.setPrefWidth(480);
        alert.getDialogPane().setContent(content);
        var scene = WorkingContext.getInstance().getMainScene();
        if (scene != null) {
            alert.initOwner(scene.getWindow());
            alert.getDialogPane().getStylesheets().setAll(scene.getStylesheets());
        }
        return alert;
    }

    private static Label text(String text) {
        var label = new Label(text);
        label.setWrapText(true);
        label.setMinHeight(Label.USE_PREF_SIZE);
        return label;
    }
}
