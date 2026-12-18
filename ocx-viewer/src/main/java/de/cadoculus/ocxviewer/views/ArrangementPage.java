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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.Compartment;
import org.ocx_schema.v3x.CompartmentProperties;
import org.ocx_schema.v3x.EntityBaseT;
import org.ocx_schema.v3x.PhysicalSpace;
import org.ocx_schema.v3x.QuantityT;

import java.util.ArrayList;

/**
 * This page shows the vessel arrangement: all compartments and physical spaces.
 *
 * @author Carsten Zerbst
 */
public class ArrangementPage extends AbstractDataViewPage implements Page {
    public static final String NAME = "Compartments";
    private static final Logger LOG = LogManager.getLogger(ArrangementPage.class);

    private final ObservableList<EntityBaseT> spaces = FXCollections.observableArrayList();
    private final FilteredList<EntityBaseT> filteredSpaces = new FilteredList<>(spaces, p -> true);

    /**
     * The values shown in the table, extracted from a Compartment or a PhysicalSpace
     */
    private record SpaceInfo(String kind, String purpose, String cargo, CompartmentProperties properties, String boundaries) {

        static SpaceInfo of(EntityBaseT space) {
            return switch (space) {
                case Compartment c -> new SpaceInfo("Compartment", c.getCompartmentPurpose(),
                        cargo(c.getBulkCargo() != null ? "Bulk " + nullToEmpty(c.getBulkCargo().getBulkCargoType()) : null,
                                c.getLiquidCargo() != null ? "Liquid " + nullToEmpty(c.getLiquidCargo().getLiquidCargoType()) : null,
                                c.getUnitCargo() != null ? "Unit " + nullToEmpty(c.getUnitCargo().getUnitCargoType()) : null),
                        c.getCompartmentProperties(), c.getCompartmentFaces().size() + " faces");
                case PhysicalSpace p -> new SpaceInfo("Physical Space", p.getCompartmentPurpose(),
                        cargo(p.getBulkCargo() != null ? "Bulk " + nullToEmpty(p.getBulkCargo().getBulkCargoType()) : null,
                                p.getLiquidCargo() != null ? "Liquid " + nullToEmpty(p.getLiquidCargo().getLiquidCargoType()) : null,
                                p.getUnitCargo() != null ? "Unit " + nullToEmpty(p.getUnitCargo().getUnitCargoType()) : null),
                        p.getCompartmentProperties(), p.getCells().size() + " cells");
                default -> new SpaceInfo(space.getClass().getSimpleName(), "", "", null, "");
            };
        }

        private static String cargo(String bulk, String liquid, String unit) {
            return bulk != null ? bulk : liquid != null ? liquid : unit != null ? unit : "";
        }

        private static String nullToEmpty(String value) {
            return value == null ? "" : value;
        }
    }

    public ArrangementPage() {
        super(NAME);

        createTitle("The vessel arrangement or capacity plan, defined by its compartments (closed by surfaces) "
                + "and physical spaces (made of cells bounded by the structure).");

        var vbox = new VBox();
        setCenter(vbox);

        var vessel = WorkingContext.getInstance().getVessel();
        var arrangement = vessel != null ? vessel.getArrangement() : null;
        if (arrangement != null && (arrangement.getName() != null || arrangement.getDescription() != null)) {
            var text = (arrangement.getName() != null ? arrangement.getName() + ": " : "")
                    + (arrangement.getDescription() != null ? arrangement.getDescription() : "");
            vbox.getChildren().add(new Label(text));
        }

        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText("search compartments by name, id or purpose");
        vbox.getChildren().add(filterText);

        filterText.textProperty().addListener((observable, oldValue, newValue) ->
                filteredSpaces.setPredicate(space -> {
                    if (newValue == null || newValue.isEmpty()) {
                        return true;
                    }
                    String lowerCaseFilter = newValue.toLowerCase();
                    var purpose = SpaceInfo.of(space).purpose();
                    return (space.getName() != null && space.getName().toLowerCase().contains(lowerCaseFilter))
                            || (space.getId() != null && space.getId().toLowerCase().contains(lowerCaseFilter))
                            || (purpose != null && purpose.toLowerCase().contains(lowerCaseFilter));
                }));

        var idColumn = new TableColumn<EntityBaseT, EntityBaseT>("ID");
        idColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        idColumn.setCellFactory(createHyperlinkCellfactory(this::selectedSpace));

        var nameColumn = new TableColumn<EntityBaseT, String>("Name");
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        var kindColumn = new TableColumn<EntityBaseT, String>("Kind");
        kindColumn.setCellValueFactory(c -> new SimpleStringProperty(SpaceInfo.of(c.getValue()).kind()));

        var purposeColumn = new TableColumn<EntityBaseT, String>("Purpose");
        purposeColumn.setCellValueFactory(c -> new SimpleStringProperty(SpaceInfo.of(c.getValue()).purpose()));

        var cargoColumn = new TableColumn<EntityBaseT, String>("Cargo");
        cargoColumn.setCellValueFactory(c -> new SimpleStringProperty(SpaceInfo.of(c.getValue()).cargo()));

        var volumeColumn = new TableColumn<EntityBaseT, QuantityT>("Volume");
        volumeColumn.setCellValueFactory(c -> {
            var properties = SpaceInfo.of(c.getValue()).properties();
            return new SimpleObjectProperty<>(properties != null ? properties.getVolume() : null);
        });
        volumeColumn.setCellFactory(createQuantityCellfactory());

        var boundariesColumn = new TableColumn<EntityBaseT, String>("Bounded by");
        boundariesColumn.setCellValueFactory(c -> new SimpleStringProperty(SpaceInfo.of(c.getValue()).boundaries()));

        TableView<EntityBaseT> table = new TableView<>(filteredSpaces);
        vbox.getChildren().add(table);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.getColumns().setAll(idColumn, nameColumn, kindColumn, purposeColumn, cargoColumn, volumeColumn, boundariesColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);

        if (arrangement == null) {
            LOG.info("no arrangement found");
            table.setPlaceholder(new Label("The vessel has no arrangement"));
            return;
        }
        spaces.addAll(arrangement.getCompartmentsAndPhysicalSpaces());
        LOG.debug("found #{} compartments and physical spaces", spaces.size());
    }

    private void selectedSpace(EntityBaseT selected) {
        if (selected == null) {
            return;
        }
        var pageClass = selected instanceof PhysicalSpace ? PhysicalSpacePage.class : CompartmentPage.class;
        var robert = new ArrayList<>(getBreadcrumbs());
        robert.add(new BreadcrumbRecord(selected.getId(), pageClass, null, selected));
        DefaultEventBus.getInstance().publish(new SelectionEvent(robert));
    }
}
