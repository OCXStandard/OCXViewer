/*
 * Copyright 2025 Carsten Zerbst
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

import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.io.SchemaValidationIssue;
import de.cadoculus.ocxviewer.io.SchemaValidator;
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

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Dialogue for schema checking options and results.
 * The layout is in {@code schema-check-dialogue.fxml}, with this dialogue as its controller;
 * the cell factories and the behaviour are set up here.
 *
 * @author Carsten Zerbst
 */
public class SchemaCheckDialogue {

    private static final Logger LOG = LogManager.getLogger(SchemaCheckDialogue.class);

    private final BorderPane root;
    @FXML
    private TextField fileField;
    @FXML
    private Button browseButton;
    @FXML
    private ComboBox<OCXSchemaVersion> versionCombo;
    @FXML
    private Button validateButton;
    @FXML
    private Label detectedLabel;
    @FXML
    private TableView<SchemaValidationIssue> table;
    @FXML
    private TableColumn<SchemaValidationIssue, SchemaValidationIssue.Severity> severityCol;
    @FXML
    private TableColumn<SchemaValidationIssue, Number> lineCol;
    @FXML
    private TableColumn<SchemaValidationIssue, Number> columnCol;
    @FXML
    private TableColumn<SchemaValidationIssue, String> messageCol;
    @FXML
    private Label summaryLabel;
    @FXML
    private ProgressBarWithText progressBar;

    private File selectedFile;
    private OCXSchemaVersion detectedVersion;

    public SchemaCheckDialogue() {

        root = loadContent();

        versionCombo.getItems().addAll(OCXSchemaVersion.values());
        // preselect the version of the loaded file (or the latest), it is replaced by the detected version of a chosen file
        versionCombo.setValue(WorkingContext.getInstance().getOcx() != null
                ? WorkingContext.getInstance().getSchemaVersion() : OCXSchemaVersion.latest());
        versionCombo.setCellFactory(cb -> new ListCell<>() {
            @Override
            protected void updateItem(OCXSchemaVersion item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setDisable(false);
                } else {
                    setText(item.getDisplayName() + (item.isAvailable() ? "" : " (not bundled)"));
                    setDisable(!item.isAvailable());
                }
            }
        });
        versionCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateDetectedHint());

        setupTable();

        // preselect the file currently opened in the viewer, if any
        var currentFile = WorkingContext.getInstance().getOCXFile();
        if (currentFile != null && currentFile.canRead()) {
            setFile(currentFile);
        }
    }

    /** Load the layout from its FXML file and inject the controls into this dialogue. */
    private BorderPane loadContent() {
        var loader = new FXMLLoader(SchemaCheckDialogue.class.getResource("schema-check-dialogue.fxml"));
        loader.setController(this);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot load schema-check-dialogue.fxml", e);
        }
    }

    /**
     * Shows the schema check in the main window, replacing the navigation tree and data view.
     */
    public void show() {
        WorkingContext.getInstance().getMainController().showFullWindowPane(root);
    }

    /** The root pane, for tests. */
    BorderPane getRoot() {
        return root;
    }

    @FXML
    private void close() {
        WorkingContext.getInstance().getMainController().restoreMainView();
    }

    private void setupTable() {

        severityCol.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().severity()));
        severityCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(SchemaValidationIssue.Severity item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.name());
                    if (item == SchemaValidationIssue.Severity.WARNING) {
                        setGraphic(new FontIcon(MaterialDesignE.EXCLAMATION_THICK));
                    } else {
                        setGraphic(new FontIcon(MaterialDesignF.FLASH));
                    }
                }
            }
        });

        lineCol.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().line()));
        columnCol.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().column()));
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
                    var tooltip = new Tooltip(item);
                    tooltip.setWrapText(true);
                    tooltip.setMaxWidth(600);
                    setTooltip(tooltip);
                }
            }
        });

        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(SchemaValidationIssue item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (item.severity() == SchemaValidationIssue.Severity.WARNING) {
                    if (getIndex() % 2 == 0) {
                        setStyle("-fx-background-color: -color-warning-0");
                    } else {
                        setStyle("-fx-background-color: -color-warning-1");
                    }
                } else {
                    if (getIndex() % 2 == 0) {
                        setStyle("-fx-background-color: -color-danger-0");
                    } else {
                        setStyle("-fx-background-color: -color-danger-1");
                    }
                }
            }
        });
    }

    @FXML
    private void chooseFile() {

        FileChooser fileChooser = new FileChooser();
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
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Schema Check");
            alert.setHeaderText(null);
            alert.setContentText("The selected file is not readable or does not exist.");
            alert.showAndWait();
            return;
        }
        // remember the directory so the next chooser (here or File > Open) starts here
        WorkingContext.getInstance().rememberLastOpenDir(file);
        setFile(file);
    }

    private void setFile(File file) {
        selectedFile = file;
        fileField.setText(file.getAbsolutePath());
        validateButton.setDisable(false);
        detectedVersion = null;
        detectedLabel.setText("Detecting the file's OCX version ...");
        detectedLabel.setStyle("");

        new Thread(() -> {
            var namespace = SchemaValidator.detectNamespace(file);
            var version = OCXSchemaVersion.fromNamespace(namespace).orElse(null);
            Platform.runLater(() -> {
                detectedVersion = version;
                if (version != null && version.isAvailable()) {
                    versionCombo.setValue(version);
                }
                updateDetectedHint();
            });
        }, "SchemaCheckNamespaceDetection").start();
    }

    private void updateDetectedHint() {
        if (selectedFile == null) {
            detectedLabel.setText("");
            detectedLabel.setStyle("");
        } else if (detectedVersion == null) {
            detectedLabel.setText("Could not detect a known OCX version from the file's namespace.");
            detectedLabel.setStyle("");
        } else if (detectedVersion == versionCombo.getValue()) {
            detectedLabel.setText("The file declares OCX " + detectedVersion.getDisplayName() + ".");
            detectedLabel.setStyle("");
        } else {
            detectedLabel.setText("The file declares OCX " + detectedVersion.getDisplayName()
                    + " but will be validated against " + versionCombo.getValue().getDisplayName() + ".");
            detectedLabel.setStyle("-fx-text-fill: -color-warning-fg");
        }
    }

    @FXML
    private void runValidation() {
        final var file = selectedFile;
        final var version = versionCombo.getValue();
        if (file == null || version == null) {
            return;
        }

        table.getItems().clear();
        setRunning(true);

        // binding progress (in same JavaFX thread)
        final var validator = new SchemaValidator(file, version);
        progressBar.progressProperty().unbind();
        progressBar.progressProperty().bind(validator.progressProperty());
        summaryLabel.textProperty().bind(validator.statusProperty());
        summaryLabel.setStyle("");

        new Thread(() -> {
            try {
                var issues = validator.validate();
                Platform.runLater(() -> showResults(version, issues));
            } catch (Throwable exp) {
                LOG.error("schema validation of {} failed", file, exp);
                Platform.runLater(() -> showFailure(exp));
            } finally {
                Platform.runLater(() -> setRunning(false));
            }
        }, "SchemaCheckValidation").start();
    }

    private void showResults(OCXSchemaVersion version, List<SchemaValidationIssue> issues) {
        summaryLabel.textProperty().unbind();
        table.getItems().setAll(issues);

        long errors = issues.stream()
                .filter(i -> i.severity() != SchemaValidationIssue.Severity.WARNING)
                .count();
        long warnings = issues.size() - errors;

        if (errors == 0) {
            var text = "The file is valid against OCX " + version.getDisplayName()
                    + (warnings > 0 ? " (" + warnings + " warnings)" : "");
            summaryLabel.setText(text);
            summaryLabel.setStyle("-fx-text-fill: -color-success-fg");
            if (issues.isEmpty()) {
                table.setPlaceholder(new Label("No findings - " + text));
            }
            LOG.info("{} is valid against OCX {}", selectedFile.getName(), version.getDisplayName());
        } else {
            var text = "The file is NOT valid against OCX " + version.getDisplayName()
                    + ": " + errors + " errors, " + warnings + " warnings";
            summaryLabel.setText(text);
            summaryLabel.setStyle("-fx-text-fill: -color-danger-fg");
            LOG.warn("{} is not valid against OCX {}: {} errors, {} warnings",
                    selectedFile.getName(), version.getDisplayName(), errors, warnings);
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
        validateButton.setDisable(running || selectedFile == null);
        browseButton.setDisable(running);
        versionCombo.setDisable(running);
    }
}
