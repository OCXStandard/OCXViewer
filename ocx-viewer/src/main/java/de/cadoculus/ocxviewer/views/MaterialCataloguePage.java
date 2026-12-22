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

import atlantafx.base.controls.CustomTextField;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.MaterialHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.ClassCatalogue;
import org.ocx_schema.v3x.MaterialCatalogue;
import org.ocx_schema.v3x.NamedEntityT;
import org.ocx_schema.v3x.OcxXMLT;

import java.util.ArrayList;

/**
 * This class displays the materials contained in the OCX file.
 * These are the old style Materials (until schema version 3.1.0) and the MetallicMaterials like Steel and Aluminium
 * (from schema version 3.2.0).
 *
 * @author Carsten Zerbst
 */
public class MaterialCataloguePage extends AbstractDataViewPage implements Page {
    public static final String NAME = "Material Catalogue";
    private static final Logger LOG = LogManager.getLogger(MaterialCataloguePage.class);


    private final ObservableList<NamedEntityT> materials = FXCollections.observableArrayList();
    private final FilteredList<NamedEntityT> filteredMaterials = new FilteredList<>(materials, p -> true);

    public MaterialCataloguePage() {
        super(NAME);

        createTitle("Display the content of the material catalogue.");

        //
        // Define the table
        //
        var vbox = new VBox();
        setCenter(vbox);

        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText("search Material by name");
        vbox.getChildren().add(filterText);

        filterText.textProperty().addListener((observable, oldValue, newValue) ->
        {
            filteredMaterials.setPredicate(material -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }
                String lowerCaseFilter = newValue.toLowerCase();

                if (material.getName() != null && material.getName().toLowerCase().contains(lowerCaseFilter)) {
                    return true; // Filter matches name
                } else if (material.getId() != null && material.getId().toLowerCase().contains(lowerCaseFilter)) {
                    return true; // Filter matches id
                }
                return false; // Does not match
            });
        });

        // the columns
        var tableColumn1 = new TableColumn<NamedEntityT, NamedEntityT>("ID");
        tableColumn1.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        tableColumn1.setCellFactory(createHyperlinkCellfactory(this::selectedMaterial));

        var tableColumn2 = new TableColumn<NamedEntityT, String>("GUID");
        tableColumn2.setCellValueFactory(
                c -> new SimpleStringProperty(MaterialHelper.getGUIDRef(c.getValue()))
        );

        var tableColumn3 = new TableColumn<NamedEntityT, String>("Name");
        tableColumn3.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getName()));

        var tableColumn4 = new TableColumn<NamedEntityT, String>("Type");
        tableColumn4.setCellValueFactory(
                c -> new SimpleStringProperty(MaterialHelper.getTypeName(c.getValue()))
        );

        var tableColumn5 = new TableColumn<NamedEntityT, String>("Grade / Alloy");
        tableColumn5.setCellValueFactory(
                c -> new SimpleStringProperty(MaterialHelper.getGradeOrAlloy(c.getValue()))
        );

        // the table itself
        TableView<NamedEntityT> table = new TableView<>(filteredMaterials);
        table.getColumns().setAll(tableColumn1, tableColumn2, tableColumn3, tableColumn4, tableColumn5);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);

        final OcxXMLT ocx = WorkingContext.getInstance().getOcx();

        // ClassCatalogue and MaterialCatalogue are optional, the loaded model stays unchanged
        ClassCatalogue classCatalogue = ocx.getClassCatalogue();
        if (classCatalogue == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No ClassCatalogue found in /ocx:ocxXML/ocx:ClassCatalogue !",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);

            var warningIcon = new FontIcon(MaterialDesignA.ALERT);
            warningIcon.getStyleClass().add(Styles.WARNING);

            vbox.getChildren().add(warning);

            classCatalogue = new ClassCatalogue();
        }

        MaterialCatalogue materialCatalogue = classCatalogue.getMaterialCatalogue();
        if (materialCatalogue == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No MaterialCatalogue found in /ocx:ocxXML/ocx:ClassCatalogue/ocx:MaterialCatalogue !",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);
            var warningIcon = new FontIcon(MaterialDesignA.ALERT);
            warningIcon.getStyleClass().add(Styles.WARNING);
            vbox.getChildren().add(warning);

            materialCatalogue = new MaterialCatalogue();
        }

        var allMaterials = MaterialHelper.getAllMaterials(materialCatalogue);
        if (allMaterials.isEmpty()) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No Material found in /ocx:ocxXML/ocx:ClassCatalogue/ocx:MaterialCatalogue !",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);
            var warningIcon = new FontIcon(MaterialDesignA.ALERT);
            warningIcon.getStyleClass().add(Styles.WARNING);
            vbox.getChildren().add(warning);
        }

        materials.addAll(allMaterials);
        LOG.debug("found #{} materials", materials.size());

        vbox.getChildren().add(table);
        VBox.setVgrow(table, Priority.ALWAYS);


    }

    private void selectedMaterial(NamedEntityT selected) {
        LOG.debug("selected material {}", selected);
        if (selected == null) {
            // no change
            return;
        }

        var robert = new ArrayList<>(getBreadcrumbs());
        robert.add(new BreadcrumbRecord(selected.getId(), MaterialPage.class, null, selected));

        var event = new SelectionEvent(robert);
        DefaultEventBus.getInstance().publish(event);
    }


}
