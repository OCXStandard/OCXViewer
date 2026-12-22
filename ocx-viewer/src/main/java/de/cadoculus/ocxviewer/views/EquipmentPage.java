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

import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import org.apache.commons.lang3.StringUtils;
import org.ocx_schema.v3x.Equipment;

/**
 * This page shows the details of an OCX Equipment: its identification, the reference to its
 * external geometry and its custom properties.
 * <p>
 * In all supported schema versions an Equipment is an entity with an optional external geometry
 * reference only, so no version checks are needed.
 * </p>
 */
public class EquipmentPage extends AbstractDataViewSubPage<Equipment> {

    private final GridPane gridPane;

    public EquipmentPage(Equipment equipment, Page parent) {
        super(equipment, parent, "Equipment «" + equipment.getId() + "»");

        createTitle(getBreadcrumbs(), getName(), "Information about an OCX Equipment");

        ScrollPane scrollPane = new ScrollPane();
        this.setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = 0;
        row = addIdentification(row, equipment);
        row = addExternalGeometry(gridPane, row, equipment.getExternalGeometryRef());

        if (equipment.getCustomProperties() != null
                && !equipment.getCustomProperties().getCustomProperties().isEmpty()) {
            addCustomProperties(gridPane, row, 0);
        }
    }

    private int addIdentification(int row, Equipment equipment) {
        addSectionTitle(gridPane, row++, "Identification");

        var label = new Label("Id");
        label.setTooltip(new Tooltip("The equipment's Id"));
        gridPane.add(label, 0, row);
        var textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row);
        bindToBean(textField.textProperty(), equipment, "id", String.class);

        label = new Label("Name");
        label.setTooltip(new Tooltip("The equipment's name"));
        gridPane.add(label, 2, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 3, row++);
        bindToBean(textField.textProperty(), equipment, "name", String.class);

        label = new Label("GUID");
        label.setTooltip(new Tooltip("The equipment's GUID"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row++);
        bindToBean(textField.textProperty(), equipment, "GUIDRef", String.class);
        row = addGuidCheck(gridPane, row, textField, equipment.getGUIDRef());

        if (StringUtils.isNotBlank(equipment.getDescription())) {
            label = new Label("Description");
            label.setTooltip(new Tooltip("The equipment's description"));
            gridPane.add(label, 0, row);
            gridPane.add(readOnlyText(equipment.getDescription().strip()), 1, row++, 3, 1);
        }
        return row;
    }

    @Override
    public void afterShow() {
        // nothing to do
    }
}
