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

import de.cadoculus.ocxviewer.utils.UnboundedGeometryHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import org.ocx_schema.v3x.Compartment;
import org.ocx_schema.v3x.CompartmentFace;

import java.util.function.Function;

/**
 * A page displaying a Compartment of the arrangement. A compartment is a closed volume bounded by its
 * compartment faces, each defined by a surface and a boundary curve.
 *
 * @author Carsten Zerbst
 */
public class CompartmentPage extends AbstractSpacePage<Compartment> {
    public static final String NAME = "Compartment";

    public CompartmentPage(Compartment compartment, Page parent) {
        super(compartment, parent, NAME + " «" + compartment.getId() + "»",
                "A compartment of the vessel arrangement, a closed volume defined by its enclosing faces.");

        int row = 0;
        row = addIdentification(row, "compartment", compartment.getCompartmentPurpose(), compartment.getUserDefinedPurpose(), Compartment.class);
        row = addProperties(row, compartment.getCompartmentProperties(), "compartment");
        row = addCargo(row, compartment.getBulkCargo(), compartment.getLiquidCargo(), compartment.getUnitCargo(), "compartment");
        row = addExternalGeometry(row, compartment.getExternalGeometryRef());

        addSectionTitle(gridPane, row++, "Compartment Faces (" + compartment.getCompartmentFaces().size() + ")");
        if (compartment.getCompartmentFaces().isEmpty()) {
            addWarning(row, "The compartment has no faces, expect at least one");
            return;
        }

        var idColumn = new TableColumn<CompartmentFace, String>("ID");
        idColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));

        var nameColumn = new TableColumn<CompartmentFace, String>("Name");
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        var geometryColumn = new TableColumn<CompartmentFace, CompartmentFace>("Geometry");
        geometryColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        geometryColumn.setCellFactory(nodeCellFactory(this::createGeometryNode));

        var boundaryColumn = new TableColumn<CompartmentFace, String>("Boundary Curves");
        boundaryColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getFaceBoundaryCurve() != null ? Integer.toString(c.getValue().getFaceBoundaryCurve().getCurve3Ds().size()) : "missing"));

        var table = new TableView<>(FXCollections.observableArrayList(compartment.getCompartmentFaces()));
        table.getColumns().setAll(idColumn, nameColumn, geometryColumn, boundaryColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);
        gridPane.add(table, 0, row, 4, 1);

        // the table gets all remaining space
        for (int r = 0; r < row; r++) {
            gridPane.getRowConstraints().add(new RowConstraints());
        }
        var tableRow = new RowConstraints();
        tableRow.setVgrow(Priority.ALWAYS);
        gridPane.getRowConstraints().add(tableRow);
    }

    /**
     * The geometry of a face is given by its UnboundedGeometry: references to surfaces or grids, or inline surfaces
     */
    private Node createGeometryNode(CompartmentFace face) {
        var geometry = face.getUnboundedGeometry();
        if (geometry == null) {
            var label = new Label("no UnboundedGeometry");
            label.getStyleClass().add(atlantafx.base.theme.Styles.WARNING);
            return label;
        }
        var box = new VBox();
        for (var ref : UnboundedGeometryHelper.getSurfaceRefs(geometry)) {
            box.getChildren().add(createReferenceNode(ref, "Surface"));
        }
        for (var ref : UnboundedGeometryHelper.getGridRefs(geometry)) {
            box.getChildren().add(createReferenceNode(ref, "Grid"));
        }
        for (var surfaceElement : geometry.getSurfaces()) {
            var surface = surfaceElement.getValue();
            var breadcrumbs = createBreadcrumbs(getBreadcrumbs(), surface);
            var link = new Hyperlink("inline " + surfaceElement.getName().getLocalPart() + " «" + surface.getId() + "»");
            link.setOnAction(e -> DefaultEventBus.getInstance().publish(new SelectionEvent(breadcrumbs)));
            box.getChildren().add(link);
        }
        if (box.getChildren().isEmpty()) {
            var label = new Label("empty UnboundedGeometry");
            label.getStyleClass().add(atlantafx.base.theme.Styles.WARNING);
            return label;
        }
        return box;
    }

    /**
     * A cell factory showing a node created for the cell value
     */
    static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> nodeCellFactory(Function<T, Node> nodeFunction) {
        return column -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : nodeFunction.apply(item));
            }
        };
    }
}
