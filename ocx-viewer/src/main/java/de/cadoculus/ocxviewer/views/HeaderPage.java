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
package de.cadoculus.ocxviewer.views;

import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.DesktopApi;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.ocx_schema.v3x.Header;

import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Page to display the header information of the OCX file.
 *
 * @author Carsten Zerbst
 */
public class HeaderPage extends AbstractDataViewPage implements Page {

    public static final String NAME = "Header";
    private static final Logger LOG = LogManager.getLogger(HeaderPage.class);


    public HeaderPage() {
        super(NAME);

        createTitle("Information from the OCX file's header.");


        ScrollPane scrollPane = new ScrollPane();
        this.setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        GridPane gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = 0;


        var label = new Label("File Information");
        label.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(label, 0, row++, 2, 1);
        GridPane.setHalignment(label, HPos.LEFT);

        label = new Label("File Name");
        gridPane.add(label, 0, row);

        var hbox = new HBox();
        gridPane.add(hbox, 1, row++, 3, 1);

        var textField = new TextField();
        textField.setEditable(false);
        textField.setText(WorkingContext.getInstance().getOCXFile().getName());
        hbox.getChildren().add(textField);
        HBox.setHgrow(textField, Priority.ALWAYS);

        var openButton = new Button("");
        hbox.getChildren().add(openButton);
        openButton.setGraphic(new FontIcon("mdi2f-folder-open"));
        openButton.setTooltip(new Tooltip("Open folder containing the OCX File"));
        openButton.setOnAction(actionEvent -> {
            var path = WorkingContext.getInstance().getOCXFile().getParentFile();
            DesktopApi.open(path);
        });

        label = new Label("File Size ");
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row++);
        textField.setText(readableFileSize(WorkingContext.getInstance().getOCXFile().length()));


        label = new Label("OCX Schema");
        label.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(label, 0, row++, 2, 1);
        GridPane.setHalignment(label, HPos.LEFT);

        label = new Label("Schema");
        label.setTooltip(new Tooltip("The OCX Schema version referenced in the XML header."));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        textField.setText(WorkingContext.getInstance().getTargetNamespace());
        gridPane.add(textField, 1, row++, 3, 1);

        label = new Label("Version");
        label.setTooltip(new Tooltip("The OCX schema version of the file, derived from the namespace or the schemaVersion attribute. "
                + "It decides which elements and attributes are shown."));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        var schemaVersionAttribute = WorkingContext.getInstance().getOcx().getSchemaVersion();
        var version = WorkingContext.getInstance().getSchemaVersion();
        textField.setText(version.getDisplayName()
                + (schemaVersionAttribute != null && !version.getDisplayName().equals(schemaVersionAttribute.trim())
                ? "  (schemaVersion attribute: " + schemaVersionAttribute + ")" : ""));
        gridPane.add(textField, 1, row++);


        label = new Label("File Identification");
        label.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(label, 0, row++, 2, 1);
        GridPane.setHalignment(label, HPos.LEFT);

        // the header is mandatory, but the file may be invalid. The rest of the page is shown anyway.
        var header = WorkingContext.getInstance().getOcx().getHeader();
        var problem = headerProblem(header);
        if (problem != null) {
            LOG.warn(problem);
            var warning = new atlantafx.base.controls.Message("Warning", problem, new FontIcon(MaterialDesignA.ALERT));
            warning.getStyleClass().add(Styles.WARNING);
            gridPane.add(warning, 0, row++, 4, 1);
        }
        if (header == null) {
            return;
        }

        label = new Label("Author");
        label.setTooltip(new Tooltip("Name of the XML instance."));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        bindToBean(textField.textProperty(), header, "author", String.class);
        gridPane.add(textField, 1, row);


        label = new Label("Organization");
        label.setTooltip(new Tooltip("Name of originating organization."));
        gridPane.add(label, 2, row);
        textField = new TextField();
        textField.setEditable(false);
        bindToBean(textField.textProperty(), header, "organization", String.class);
        gridPane.add(textField, 3, row++);


        label = new Label("Time Stamp");
        label.setTooltip(new Tooltip("Time stamp of the instance."));
        gridPane.add(label, 2, row);
        textField = new TextField();
        textField.setEditable(false);

        bindToBean(textField.textProperty(), header, "timeStamp", LocalDateTime.class);
        gridPane.add(textField, 3, row++);


        label = new Label("Source System");
        label.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(label, 0, row++, 2, 1);
        GridPane.setHalignment(label, HPos.LEFT);
        GridPane.setMargin(label, new Insets(10, 0, 10, 0));

        label = new Label("Originating System");
        label.setTooltip(new Tooltip("Name of originating system or application."));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        bindToBean(textField.textProperty(), header, "originatingSystem", String.class);
        gridPane.add(textField, 1, row);


        label = new Label("Application Version");
        label.setTooltip(new Tooltip("Version of originating application."));
        gridPane.add(label, 2, row);

        textField = new TextField();
        textField.setEditable(false);
        bindToBean(textField.textProperty(), header, "applicationVersion", String.class);
        gridPane.add(textField, 3, row++);

        label = new Label("Documentation");
        label.getStyleClass().add(Styles.TITLE_4);
        label.setTooltip(new Tooltip("Documentation of the content of the XML file."));
        gridPane.add(label, 0, row, 2, 1);
        GridPane.setMargin(label, new Insets(10, 0, 10, 0));
        GridPane.setHalignment(label, HPos.LEFT);

        textField = new TextField();
        textField.setEditable(false);
        bindToBean(textField.textProperty(), header, "documentation", String.class);
        gridPane.add(textField, 1, row, 3, 1);


    }

    /** What is wrong with the header, or null if all required information is there. */
    private static String headerProblem(Header header) {
        if (header == null) {
            return "The file has no Header element, author, time stamp and source system are unknown.";
        }
        var required = new LinkedHashMap<String, Object>();
        required.put("time_stamp", header.getTimeStamp());
        required.put("name", header.getName());
        required.put("author", header.getAuthor());
        required.put("organization", header.getOrganization());
        required.put("originating_system", header.getOriginatingSystem());
        required.put("application_version", header.getApplicationVersion());
        var missing = required.entrySet().stream()
                .filter(entry -> entry.getValue() == null)
                .map(Map.Entry::getKey)
                .toList();
        return missing.isEmpty() ? null
                : "The Header lacks the required attribute(s) " + String.join(", ", missing) + ".";
    }

    // See https://stackoverflow.com/questions/3263892/format-file-size-as-mb-gb-etc
    public static String readableFileSize(long size) {
        if (size <= 0) return "0";
        final String[] units = new String[]{"B", "kB", "MB", "GB", "TB", "PB", "EB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        return new DecimalFormat("#,##0.#").format(size / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }

}
