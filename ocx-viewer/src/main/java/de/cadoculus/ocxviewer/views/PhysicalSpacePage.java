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
package de.cadoculus.ocxviewer.views;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import org.ocx_schema.v3x.Cell;
import org.ocx_schema.v3x.CellBoundary;
import org.ocx_schema.v3x.CrossFlow;
import org.ocx_schema.v3x.PhysicalSpace;

/**
 * A page displaying a PhysicalSpace of the arrangement. A physical space is a closed volume made of cells,
 * each bounded by structure (panels, and from 3.3.0 on also plates, stiffeners, edge reinforcements or pillars).
 * Cells which are not adjacent may be connected by cross flows.
 *
 * @author Carsten Zerbst
 */
public class PhysicalSpacePage extends AbstractSpacePage<PhysicalSpace> {
    public static final String NAME = "Physical Space";

    public PhysicalSpacePage(PhysicalSpace space, Page parent) {
        super(space, parent, NAME + " «" + space.getId() + "»",
                "A physical space of the vessel arrangement, a closed volume made of cells which are bounded by the structure.");

        int row = 0;
        row = addIdentification(row, "physical space", space.getCompartmentPurpose(), space.getUserDefinedPurpose(), PhysicalSpace.class);
        row = addProperties(row, space.getCompartmentProperties(), "physical space");
        row = addCargo(row, space.getBulkCargo(), space.getLiquidCargo(), space.getUnitCargo(), "physical space");
        row = addExternalGeometry(row, space.getExternalGeometryRef());

        addSectionTitle(gridPane, row++, "Cells (" + space.getCells().size() + ")");
        if (space.getCells().isEmpty()) {
            row = addWarning(row, "The physical space has no cells, expect at least one");
        } else {
            var idColumn = new TableColumn<Cell, String>("ID");
            idColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));

            var nameColumn = new TableColumn<Cell, String>("Name");
            nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

            var boundaryColumn = new TableColumn<Cell, Cell>("Boundaries");
            boundaryColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
            boundaryColumn.setCellFactory(CompartmentPage.nodeCellFactory(this::createBoundariesNode));

            var table = new TableView<>(FXCollections.observableArrayList(space.getCells()));
            table.getColumns().setAll(idColumn, nameColumn, boundaryColumn);
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            table.setMaxWidth(Double.MAX_VALUE);
            table.setMinHeight(150);
            gridPane.add(table, 0, row++, 4, 1);
        }

        if (!space.getCrossFlows().isEmpty()) {
            addSectionTitle(gridPane, row++, "Cross Flows (" + space.getCrossFlows().size() + ")");

            var idColumn = new TableColumn<CrossFlow, String>("ID");
            idColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));

            var cellsColumn = new TableColumn<CrossFlow, CrossFlow>("Connected Cells");
            cellsColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
            cellsColumn.setCellFactory(CompartmentPage.nodeCellFactory(this::createCrossFlowNode));

            var table = new TableView<>(FXCollections.observableArrayList(space.getCrossFlows()));
            table.getColumns().setAll(idColumn, cellsColumn);
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            table.setMaxWidth(Double.MAX_VALUE);
            table.setMinHeight(100);
            gridPane.add(table, 0, row, 4, 1);
        }
    }

    private Node createBoundariesNode(Cell cell) {
        var pane = new FlowPane(10, 2);
        for (CellBoundary boundary : cell.getCellBoundaries()) {
            var type = boundary.getRefType() != null ? boundary.getRefType().getLocalPart() : "Boundary";
            pane.getChildren().add(createReferenceNode(boundary, type));
        }
        if (pane.getChildren().isEmpty()) {
            var label = new Label("no cell boundaries");
            label.getStyleClass().add(atlantafx.base.theme.Styles.WARNING);
            return label;
        }
        return pane;
    }

    private Node createCrossFlowNode(CrossFlow crossFlow) {
        var box = new HBox(10);
        if (crossFlow.getCellConnection() == null) {
            var label = new Label("no cell connection");
            label.getStyleClass().add(atlantafx.base.theme.Styles.WARNING);
            return label;
        }
        for (var cellRef : crossFlow.getCellConnection().getCellReves()) {
            box.getChildren().add(createReferenceNode(cellRef, "Cell"));
        }
        if (crossFlow.getCellConnection().getCellReves().size() != 2) {
            var label = new Label("expect 2 cells, found " + crossFlow.getCellConnection().getCellReves().size());
            label.getStyleClass().add(atlantafx.base.theme.Styles.WARNING);
            box.getChildren().add(label);
        }
        return box;
    }
}
