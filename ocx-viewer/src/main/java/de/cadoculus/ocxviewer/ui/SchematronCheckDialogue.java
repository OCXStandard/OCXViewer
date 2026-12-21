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

import de.cadoculus.ocxviewer.io.SchematronIssue;
import de.cadoculus.ocxviewer.io.SchematronValidator;
import de.cadoculus.ocxviewer.models.WorkingContext;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignE;
import org.kordamp.ikonli.materialdesign2.MaterialDesignF;
import org.kordamp.ikonli.materialdesign2.MaterialDesignI;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Dialogue to pick an OCX file and a Schematron rules file, run the Schematron
 * validation and list the findings. Shown inside the main window, mirroring
 * {@link SchemaCheckDialogue}.
 * The layout is in {@code schematron-check-dialogue.fxml}, with this dialogue as its controller;
 * the cell factories and the behaviour are set up here.
 */
public class SchematronCheckDialogue {

    private static final Logger LOG = LogManager.getLogger(SchematronCheckDialogue.class);

    private final BorderPane root;
    @FXML
    private TextField ocxField;
    @FXML
    private Button ocxBrowseButton;
    @FXML
    private TextField rulesField;
    @FXML
    private Button rulesBrowseButton;
    @FXML
    private Button validateButton;
    @FXML
    private TableView<SchematronIssue> table;
    @FXML
    private TableColumn<SchematronIssue, SchematronIssue.Severity> severityCol;
    @FXML
    private TableColumn<SchematronIssue, String> locationCol;
    @FXML
    private TableColumn<SchematronIssue, String> messageCol;
    @FXML
    private Label summaryLabel;
    @FXML
    private ProgressBarWithText progressBar;

    private File selectedOcxFile;
    private File selectedRulesFile;

    public SchematronCheckDialogue() {

        root = loadContent();
        setupTable();

        // preselect the file currently opened in the viewer, if any
        var currentFile = WorkingContext.getInstance().getOCXFile();
        if (currentFile != null && currentFile.canRead()) {
            setOcxFile(currentFile);
        }
        // preselect the last used rules file, if available
        var rulesFile = WorkingContext.getInstance().getSchematronFile();
        if (rulesFile != null && rulesFile.canRead()) {
            setRulesFile(rulesFile.getAbsoluteFile());
        }
    }

    /** Load the layout from its FXML file and inject the controls into this dialogue. */
    private BorderPane loadContent() {
        var loader = new FXMLLoader(SchematronCheckDialogue.class.getResource("schematron-check-dialogue.fxml"));
        loader.setController(this);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot load schematron-check-dialogue.fxml", e);
        }
    }

    /** The root pane, for tests. */
    BorderPane getRoot() {
        return root;
    }

    public void show() {
        WorkingContext.getInstance().getMainController().showFullWindowPane(root);
    }

    @FXML
    private void close() {
        WorkingContext.getInstance().getMainController().restoreMainView();
    }

    private void setupTable() {

        severityCol.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().severity()));
        severityCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(SchematronIssue.Severity item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.name());
                    switch (item) {
                        case WARNING -> setGraphic(new FontIcon(MaterialDesignE.EXCLAMATION_THICK));
                        case INFO -> setGraphic(new FontIcon(MaterialDesignI.INFORMATION_OUTLINE));
                        default -> setGraphic(new FontIcon(MaterialDesignF.FLASH));
                    }
                }
            }
        });

        locationCol.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().location()));
        locationCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                    var tooltip = new Tooltip(item);
                    tooltip.setWrapText(true);
                    tooltip.setMaxWidth(600);
                    setTooltip(tooltip);
                }
            }
        });

        messageCol.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().message()));
        messageCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                    var issue = getTableRow() == null ? null : getTableRow().getItem();
                    var tip = item;
                    if (issue != null && issue.test() != null && !issue.test().isBlank()) {
                        tip = item + "\n\nTest: " + issue.test();
                    }
                    var tooltip = new Tooltip(tip);
                    tooltip.setWrapText(true);
                    tooltip.setMaxWidth(600);
                    setTooltip(tooltip);
                }
            }
        });

        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(SchematronIssue item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (item.severity() == SchematronIssue.Severity.WARNING
                        || item.severity() == SchematronIssue.Severity.INFO) {
                    setStyle(getIndex() % 2 == 0
                            ? "-fx-background-color: -color-warning-0"
                            : "-fx-background-color: -color-warning-1");
                } else {
                    setStyle(getIndex() % 2 == 0
                            ? "-fx-background-color: -color-danger-0"
                            : "-fx-background-color: -color-danger-1");
                }
            }
        });
    }

    @FXML
    private void chooseOcxFile() {
        var fileChooser = new FileChooser();
        fileChooser.setTitle("Select OCX File");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("OCX Files", "*.3docx", "*.ocx", "*.xml"),
                new FileChooser.ExtensionFilter("All Files", "*.*"));
        fileChooser.setInitialDirectory(new File(WorkingContext.getInstance().getLastOpenDir()));

        var file = fileChooser.showOpenDialog(WorkingContext.getInstance().getMainScene().getWindow());
        if (file == null) {
            return;
        }
        if (!(file.exists() && file.canRead())) {
            warn("The selected file is not readable or does not exist.");
            return;
        }
        // remember the directory so the next chooser (here or File > Open) starts here
        WorkingContext.getInstance().rememberLastOpenDir(file);
        setOcxFile(file);
    }

    @FXML
    private void chooseRulesFile() {
        var fileChooser = new FileChooser();
        fileChooser.setTitle("Select Schematron Rules File");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Schematron Rules", "*.sch"),
                new FileChooser.ExtensionFilter("All Files", "*.*"));
        var initialDir = selectedRulesFile != null && selectedRulesFile.getParentFile() != null
                ? selectedRulesFile.getParentFile()
                : new File(WorkingContext.getInstance().getLastOpenDir());
        fileChooser.setInitialDirectory(initialDir);

        var file = fileChooser.showOpenDialog(WorkingContext.getInstance().getMainScene().getWindow());
        if (file == null) {
            return;
        }
        if (!(file.exists() && file.canRead())) {
            warn("The selected rules file is not readable or does not exist.");
            return;
        }
        setRulesFile(file);
    }

    private void setOcxFile(File file) {
        selectedOcxFile = file;
        ocxField.setText(file.getAbsolutePath());
        updateValidateButton();
    }

    private void setRulesFile(File file) {
        selectedRulesFile = file;
        rulesField.setText(file.getAbsolutePath());
        // remember the choice so it is preselected next time (mirrors WorkingContext.setOCXFile)
        WorkingContext.getInstance().setSchematronFile(file);
        updateValidateButton();
    }

    private void updateValidateButton() {
        validateButton.setDisable(selectedOcxFile == null || selectedRulesFile == null);
    }

    private void warn(String message) {
        var alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Schematron Check");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void runValidation() {
        final var ocx = selectedOcxFile;
        final var rules = selectedRulesFile;
        if (ocx == null || rules == null) {
            return;
        }

        table.getItems().clear();
        setRunning(true);

        // bind progress and status on the FX thread before starting the worker
        final var validator = new SchematronValidator(ocx, rules);
        progressBar.progressProperty().unbind();
        progressBar.progressProperty().bind(validator.progressProperty());
        summaryLabel.textProperty().bind(validator.statusProperty());
        summaryLabel.setStyle("");

        new Thread(() -> {
            try {
                var issues = validator.validate();
                Platform.runLater(() -> showResults(issues, validator.getFiredRuleCount()));
            } catch (Throwable exp) {
                LOG.error("schematron validation of {} with {} failed", ocx, rules, exp);
                Platform.runLater(() -> showFailure(exp));
            } finally {
                Platform.runLater(() -> setRunning(false));
            }
        }, "SchematronCheckValidation").start();
    }

    private void showResults(List<SchematronIssue> issues, int firedRuleCount) {
        summaryLabel.textProperty().unbind();
        table.getItems().setAll(issues);

        long errors = issues.stream()
                .filter(i -> i.severity() == SchematronIssue.Severity.ERROR
                        || i.severity() == SchematronIssue.Severity.FATAL)
                .count();
        long warnings = issues.size() - errors;

        if (firedRuleCount == 0) {
            var text = "No Schematron rule matched the document - check that the rules file "
                    + "targets the file's OCX namespace/version.";
            summaryLabel.setText(text);
            summaryLabel.setStyle("-fx-text-fill: -color-warning-fg");
            table.setPlaceholder(new Label(text));
            LOG.warn("no Schematron rule fired for {} with {}",
                    selectedOcxFile.getName(), selectedRulesFile.getName());
        } else if (errors == 0) {
            var text = "No Schematron violations found (" + firedRuleCount + " rules fired)"
                    + (warnings > 0 ? " - " + warnings + " warnings" : "");
            summaryLabel.setText(text);
            summaryLabel.setStyle("-fx-text-fill: -color-success-fg");
            if (issues.isEmpty()) {
                table.setPlaceholder(new Label("No findings - " + text));
            }
            LOG.info("{} passed the Schematron check ({} rules fired)",
                    selectedOcxFile.getName(), firedRuleCount);
        } else {
            var text = issues.size() + " violations: " + errors + " errors, " + warnings + " warnings";
            summaryLabel.setText(text);
            summaryLabel.setStyle("-fx-text-fill: -color-danger-fg");
            LOG.warn("{} failed the Schematron check: {} errors, {} warnings",
                    selectedOcxFile.getName(), errors, warnings);
        }
    }

    private void showFailure(Throwable exp) {
        summaryLabel.textProperty().unbind();
        var cause = exp.getMessage() != null ? exp.getMessage() : exp.getClass().getSimpleName();
        summaryLabel.setText("Validation failed: " + cause);
        summaryLabel.setStyle("-fx-text-fill: -color-danger-fg");
    }

    private void setRunning(boolean running) {
        progressBar.setVisible(running);
        ocxBrowseButton.setDisable(running);
        rulesBrowseButton.setDisable(running);
        validateButton.setDisable(running || selectedOcxFile == null || selectedRulesFile == null);
    }
}
