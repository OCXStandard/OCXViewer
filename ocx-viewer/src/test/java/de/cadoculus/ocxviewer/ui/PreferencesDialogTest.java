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

import de.cadoculus.ocxviewer.models.ClaudePreferences;
import de.cadoculus.ocxviewer.models.DrawingPreferences;
import de.cadoculus.ocxviewer.models.NavigatorPreferences;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The preferences dialog loads its content from FXML, shows the current values and stores them only on OK. */
class PreferencesDialogTest {

    private Preferences prefs;
    private NavigatorPreferences navigatorPreferences;

    @BeforeEach
    void setUp() {
        prefs = Preferences.userRoot().node("ocxviewer-test-preferencesDialog-" + System.nanoTime());
        navigatorPreferences = new NavigatorPreferences(prefs);
        navigatorPreferences.update(NavigatorPreferences.Position.BOTTOM_RIGHT, 80, false);
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    @SuppressWarnings("unchecked")
    @Test
    void showsCurrentValuesAndStoresThemOnOk() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var dialog = new PreferencesDialog(null, navigatorPreferences, new ClaudePreferences(prefs),
                    new DrawingPreferences(prefs));
            var grid = assertInstanceOf(GridPane.class, dialog.getDialogPane().getContent());

            var position = (ComboBox<NavigatorPreferences.Position>) grid.lookup("#positionCombo");
            var size = (Spinner<Integer>) grid.lookup("#cubeSizeSpinner");
            var animated = (CheckBox) grid.lookup("#animatedCheck");
            assertEquals(NavigatorPreferences.Position.BOTTOM_RIGHT, position.getValue());
            assertEquals(80, size.getValue());
            assertTrue(size.isEditable());
            assertFalse(animated.isSelected());

            var folder = (TextField) grid.lookup("#claudeFolderField");
            var program = (TextField) grid.lookup("#claudeProgramField");
            assertEquals(ClaudePreferences.defaultProjectFolder().toString(), folder.getText());
            assertEquals("", program.getText());
            program.setText("/opt/claude");

            var sectionBreak = (CheckBox) grid.lookup("#sectionBreakCheck");
            assertFalse(sectionBreak.isSelected(), "the zig-zag break line is the default");
            sectionBreak.setSelected(true);

            position.setValue(NavigatorPreferences.Position.TOP_RIGHT);
            size.getEditor().setText("100");
            animated.setSelected(true);

            dialog.getResultConverter().call(ButtonType.CANCEL);
            assertEquals(80, navigatorPreferences.getCubeSize(), "cancel keeps the stored values");

            assertEquals("", new ClaudePreferences(prefs).getProgram(), "cancel keeps the Claude settings");
            assertFalse(new DrawingPreferences(prefs).isSectionBreak(), "cancel keeps the sketch settings");

            dialog.getResultConverter().call(ButtonType.OK);
            assertEquals("/opt/claude", new ClaudePreferences(prefs).getProgram());
            assertEquals(NavigatorPreferences.Position.TOP_RIGHT, navigatorPreferences.getPosition());
            assertEquals(100, navigatorPreferences.getCubeSize());
            assertTrue(navigatorPreferences.isAnimated());
            assertTrue(new DrawingPreferences(prefs).isSectionBreak());
        });
    }
}
