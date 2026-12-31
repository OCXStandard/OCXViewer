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
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Window;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * The modal preferences dialog of View › Preferences…. It edits copies of the settings and stores them
 * only when the user presses OK; Cancel or closing the dialog leaves them unchanged.
 * The content is laid out in {@code preferences-dialog.fxml}, with this dialog as its controller;
 * new settings are added as further rows of the grid there.
 */
public class PreferencesDialog extends Dialog<ButtonType> {

    private final NavigatorPreferences navigatorPreferences;
    @FXML
    private ComboBox<NavigatorPreferences.Position> positionCombo;
    @FXML
    private Spinner<Integer> cubeSizeSpinner;
    @FXML
    private CheckBox animatedCheck;
    private final ClaudePreferences claudePreferences;
    @FXML
    private TextField claudeFolderField;
    @FXML
    private TextField claudeProgramField;
    private final DrawingPreferences drawingPreferences;
    @FXML
    private CheckBox sectionBreakCheck;

    /**
     * Create the dialog showing the values currently in effect.
     *
     * @param owner                the window the dialog is modal to, may be null
     * @param navigatorPreferences the navigator settings to edit
     * @param claudePreferences    the settings of the embedded Claude to edit
     * @param drawingPreferences   the settings of the 2D sketches to edit
     */
    public PreferencesDialog(Window owner, NavigatorPreferences navigatorPreferences,
                             ClaudePreferences claudePreferences, DrawingPreferences drawingPreferences) {
        this.drawingPreferences = drawingPreferences;
        this.navigatorPreferences = navigatorPreferences;
        this.claudePreferences = claudePreferences;
        if (owner != null) {
            initOwner(owner);
        }
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Preferences");
        setHeaderText(null);

        getDialogPane().setContent(loadContent());

        positionCombo.getItems().addAll(NavigatorPreferences.Position.values());
        positionCombo.setValue(navigatorPreferences.getPosition());

        cubeSizeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                NavigatorPreferences.MIN_CUBE_SIZE, NavigatorPreferences.MAX_CUBE_SIZE,
                navigatorPreferences.getCubeSize(), 5));

        animatedCheck.setSelected(navigatorPreferences.isAnimated());
        claudeFolderField.setText(claudePreferences.getProjectFolder().toString());
        claudeProgramField.setText(claudePreferences.getProgram());
        sectionBreakCheck.setSelected(drawingPreferences.isSectionBreak());

        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        setResultConverter(buttonType -> {
            if (buttonType == ButtonType.OK) {
                commit();
            }
            return buttonType;
        });
    }

    /** Load the dialog content from its FXML file and inject the controls into this dialog. */
    private Node loadContent() {
        var loader = new FXMLLoader(PreferencesDialog.class.getResource("preferences-dialog.fxml"));
        loader.setController(this);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot load preferences-dialog.fxml", e);
        }
    }

    private void commit() {
        // an edited spinner text only reaches the value on commit, so read the editor as well
        Integer size = cubeSizeSpinner.getValue();
        try {
            size = Integer.parseInt(cubeSizeSpinner.getEditor().getText().trim());
        } catch (NumberFormatException ignored) {
            // keep the spinner value
        }
        navigatorPreferences.update(positionCombo.getValue(),
                size != null ? size : NavigatorPreferences.DEFAULT_CUBE_SIZE,
                animatedCheck.isSelected());
        claudePreferences.update(claudeFolderField.getText(), claudeProgramField.getText());
        drawingPreferences.update(sectionBreakCheck.isSelected());
    }
}
