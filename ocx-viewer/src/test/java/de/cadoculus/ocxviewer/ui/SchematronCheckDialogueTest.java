/*
Copyright 2026 Carsten Zerbst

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
package de.cadoculus.ocxviewer.ui;

import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Schematron check loads its layout from FXML and wires the controls into the dialogue. */
class SchematronCheckDialogueTest {

    @Test
    void loadsLayoutFromFxml() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var root = new SchematronCheckDialogue().getRoot();
            assertNotNull(root);

            assertNotNull(root.lookup("#ocxField"));
            assertNotNull(root.lookup("#rulesField"));

            var table = (TableView<?>) root.lookup("#table");
            assertEquals(3, table.getColumns().size());
            table.getColumns().forEach(c -> assertNotNull(c.getCellValueFactory(), c.getText()));

            // Validate needs both an OCX file and a rules file
            var ocx = (TextField) root.lookup("#ocxField");
            var rules = (TextField) root.lookup("#rulesField");
            var validate = (Button) root.lookup("#validateButton");
            assertEquals(ocx.getText().isEmpty() || rules.getText().isEmpty(), validate.isDisable());
            assertTrue(root.getStyleClass().contains("content-pane"));
        });
    }
}
