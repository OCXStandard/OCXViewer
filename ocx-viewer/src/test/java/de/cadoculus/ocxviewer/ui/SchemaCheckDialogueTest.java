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

import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The schema check loads its layout from FXML and wires the controls into the dialogue. */
class SchemaCheckDialogueTest {

    @SuppressWarnings("unchecked")
    @Test
    void loadsLayoutFromFxml() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var root = new SchemaCheckDialogue().getRoot();
            assertNotNull(root);

            var versions = (ComboBox<OCXSchemaVersion>) root.lookup("#versionCombo");
            assertEquals(OCXSchemaVersion.values().length, versions.getItems().size());
            assertNotNull(versions.getValue(), "a version is preselected");

            var table = (TableView<?>) root.lookup("#table");
            assertEquals(4, table.getColumns().size());
            table.getColumns().forEach(c -> assertNotNull(c.getCellValueFactory(), c.getText()));

            assertTrue(((Button) root.lookup("#validateButton")).isDisable(), "nothing to validate without a file");
        });
    }
}
