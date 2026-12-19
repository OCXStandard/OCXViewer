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
package de.cadoculus.ocxviewer.views;

import atlantafx.base.controls.CustomTextField;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.models.WorkingContext;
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
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.Equipment;
import org.ocx_schema.v3x.OcxXMLT;

import java.util.ArrayList;
import java.util.List;


/**
 * This class displays the equipments contained in the OCX file.
 * <p>
 * In the schema the Equipments container is a sibling of the Vessel below the document root,
 * so the equipments are collected from the ocxXML element, not from the Vessel.
 * </p>
 */
public class EquipmentsPage extends AbstractDataViewPage implements Page {
    public static final String NAME = "Equipments";
    private static final Logger LOG = LogManager.getLogger(EquipmentsPage.class);

    private final ObservableList<Equipment> equipments = FXCollections.observableArrayList();
    private final FilteredList<Equipment> filteredEquipments = new FilteredList<>(equipments, e -> true);

    public EquipmentsPage() {
        super(NAME);

        // the content
        equipments.addAll(collectEquipments(WorkingContext.getInstance().getOcx()));

        if (equipments.isEmpty()) {
            LOG.info("no Equipments found in OCX file");
            createTitle("The OCX file contains no equipment.");
        } else {
            createTitle("An overview on the #" + equipments.size() + " equipments contained in the OCX file.");
        }

        var vbox = new VBox();
        setCenter(vbox);

        //
        // Define the table
        //
        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText("search equipment by name");
        vbox.getChildren().add(filterText);

        filterText.textProperty().addListener((observable, oldValue, newValue) -> filterEquipments(newValue));

        var tableColumn1 = new TableColumn<Equipment, Equipment>("ID");
        tableColumn1.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        tableColumn1.setCellFactory(createHyperlinkCellfactory(this::selectedEquipment));

        var tableColumn2 = new TableColumn<Equipment, String>("GUID");
        tableColumn2.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getGUIDRef()));

        var tableColumn3 = new TableColumn<Equipment, String>("Name");
        tableColumn3.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getName()));

        var tableColumn4 = new TableColumn<Equipment, String>("External Geometry");
        tableColumn4.setCellValueFactory(
                c -> new SimpleStringProperty(externalGeometry(c.getValue())));

        TableView<Equipment> table = new TableView<>(filteredEquipments);
        vbox.getChildren().add(table);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.getColumns().setAll(tableColumn1, tableColumn2, tableColumn3, tableColumn4);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);
        table.setMaxHeight(1500);

        LOG.debug("found #{} equipments ", equipments.size());
    }

    /**
     * Pick the equipments from the OCX document's Equipments container.
     *
     * @param ocx the OCX document, may be null
     * @return the equipments, in document order; empty if there is no document, no container or no equipment
     */
    static List<Equipment> collectEquipments(OcxXMLT ocx) {
        var result = new ArrayList<Equipment>();
        if (ocx == null || ocx.getEquipments() == null) {
            return result;
        }
        for (var equipment : ocx.getEquipments().getEquipments()) {
            if (equipment != null) {
                result.add(equipment);
            }
        }
        return result;
    }

    /**
     * The reference to the external geometry of an equipment, or an empty text if there is none.
     */
    static String externalGeometry(Equipment equipment) {
        if (equipment == null || equipment.getExternalGeometryRef() == null
                || equipment.getExternalGeometryRef().getExternalRef() == null) {
            return "";
        }
        return equipment.getExternalGeometryRef().getExternalRef();
    }

    private void filterEquipments(String newValue) {
        filteredEquipments.setPredicate(equipment -> matchesFilter(equipment, newValue));
    }

    /**
     * Whether an equipment's name or id contains the filter text, ignoring case. An empty filter matches all.
     */
    static boolean matchesFilter(Equipment equipment, String filter) {
        if (filter == null || filter.isEmpty()) {
            return true;
        }
        String lowerCaseFilter = filter.toLowerCase();

        if (equipment.getName() != null && equipment.getName().toLowerCase().contains(lowerCaseFilter)) {
            return true; // Filter matches name
        }
        return equipment.getId() != null && equipment.getId().toLowerCase().contains(lowerCaseFilter);
    }

    private void selectedEquipment(Equipment selected) {
        LOG.debug("selected equipment {}", selected);
        if (selected == null) {
            // no change
            return;
        }

        var robert = new ArrayList<>(getBreadcrumbs());
        robert.add(new BreadcrumbRecord(selected.getId(), EquipmentPage.class, null, selected));

        var event = new SelectionEvent(robert);
        DefaultEventBus.getInstance().publish(event);
    }

    @Override
    public void afterShow() {
        // nothing to do
    }
}
