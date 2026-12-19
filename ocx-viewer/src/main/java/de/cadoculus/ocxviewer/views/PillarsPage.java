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
import jakarta.xml.bind.JAXBElement;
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
import org.ocx_schema.v3x.CatalogueRefT;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.PillarT;

import java.util.ArrayList;
import java.util.List;


/**
 * This class displays the pillars directly contained in the OCX file's Vessel.
 * <p>
 * In the schema a Pillar is a member of the substitution group ocx:Member, so the pillars are
 * collected from the Vessel's members.
 * </p>
 */
public class PillarsPage extends AbstractDataViewPage implements Page {
    public static final String NAME = "Pillars";
    private static final Logger LOG = LogManager.getLogger(PillarsPage.class);

    private final ObservableList<PillarT> pillars = FXCollections.observableArrayList();
    private final FilteredList<PillarT> filteredPillars = new FilteredList<>(pillars, p -> true);

    public PillarsPage() {
        super(NAME);

        // the content
        final var vessel = WorkingContext.getInstance().getVessel();
        if (vessel == null) {
            LOG.info("no vessel found");
        } else {
            pillars.addAll(collectPillars(vessel.getMembers()));
            if (pillars.isEmpty()) {
                LOG.info("no Pillars found in OCX file's vessel");
            }
        }

        createTitle("An overview on the #" + pillars.size() + " pillars contained directly in the Vessel.");

        var vbox = new VBox();
        setCenter(vbox);

        //
        // Define the table
        //
        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText("search pillar by name");
        vbox.getChildren().add(filterText);

        filterText.textProperty().addListener((observable, oldValue, newValue) -> filterPillars(newValue));

        var tableColumn1 = new TableColumn<PillarT, PillarT>("ID");
        tableColumn1.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        tableColumn1.setCellFactory(createHyperlinkCellfactory(this::selectedPillar));

        var tableColumn2 = new TableColumn<PillarT, String>("GUID");
        tableColumn2.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getGUIDRef()));

        var tableColumn3 = new TableColumn<PillarT, String>("Name");
        tableColumn3.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getName()));

        // TODO: better material representation
        var tableColumn4 = new TableColumn<PillarT, String>("Material");
        tableColumn4.setCellValueFactory(cell ->
                new SimpleStringProperty(referencedId(cell.getValue().getMaterialRef())));

        var tableColumn5 = new TableColumn<PillarT, String>("Section");
        tableColumn5.setCellValueFactory(cell ->
                new SimpleStringProperty(referencedId(cell.getValue().getSectionRef())));

        var tableColumn6 = new TableColumn<PillarT, String>("Function");
        tableColumn6.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getFunctionType()));

        TableView<PillarT> table = new TableView<>(filteredPillars);
        vbox.getChildren().add(table);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.getColumns().setAll(tableColumn1, tableColumn2, tableColumn3, tableColumn4, tableColumn5, tableColumn6);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);
        table.setMaxHeight(1500);

        LOG.debug("found #{} pillars ", pillars.size());
    }

    /**
     * Pick the pillars from the Vessel's members (the ocx:Member substitution group).
     *
     * @param members the members of the vessel, may be null
     * @return the pillars, in document order
     */
    static List<PillarT> collectPillars(List<? extends JAXBElement<?>> members) {
        var result = new ArrayList<PillarT>();
        if (members == null) {
            return result;
        }
        for (var member : members) {
            if (member != null && member.getValue() instanceof PillarT pillar) {
                result.add(pillar);
            }
        }
        return result;
    }

    /**
     * The id of the catalogue entry a reference points to, or its GUID, or an empty text if unresolved.
     */
    private static String referencedId(CatalogueRefT ref) {
        if (ref == null) {
            return "";
        }
        if (ref.getLocalRef() instanceof IdBaseT target) {
            return target.getId();
        }
        if (ref.getLocalRef() != null) {
            return ref.getLocalRef().toString();
        }
        return ref.getGUIDRef() != null ? ref.getGUIDRef() : "";
    }

    private void filterPillars(String newValue) {
        filteredPillars.setPredicate(pillar -> {
            if (newValue == null || newValue.isEmpty()) {
                return true;
            }
            String lowerCaseFilter = newValue.toLowerCase();

            if (pillar.getName() != null && pillar.getName().toLowerCase().contains(lowerCaseFilter)) {
                return true; // Filter matches name
            } else if (pillar.getId() != null && pillar.getId().toLowerCase().contains(lowerCaseFilter)) {
                return true; // Filter matches id
            }
            return false; // Does not match
        });
    }

    private void selectedPillar(PillarT selected) {
        LOG.debug("selected pillar {}", selected);
        if (selected == null) {
            // no change
            return;
        }

        var robert = new ArrayList<>(getBreadcrumbs());
        robert.add(new BreadcrumbRecord(selected.getId(), PillarPage.class, null, selected));

        var event = new SelectionEvent(robert);
        DefaultEventBus.getInstance().publish(event);
    }

    @Override
    public void afterShow() {
        // nothing to do
    }
}
