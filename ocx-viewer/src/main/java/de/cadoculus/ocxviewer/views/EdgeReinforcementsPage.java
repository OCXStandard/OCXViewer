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
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.EdgeReinforcement;

import java.util.ArrayList;
import java.util.Locale;

/**
 * The edge reinforcements of the vessel's panels and brackets.
 *
 * @author Carsten Zerbst
 */
public class EdgeReinforcementsPage extends AbstractDataViewPage implements Page {
    public static final String NAME = "Edge Reinforcements";

    public EdgeReinforcementsPage() {
        super(NAME);

        var reinforcements = FXCollections.observableArrayList(
                EdgeReinforcements.collect(WorkingContext.getInstance().getVessel()));
        var filtered = new FilteredList<>(reinforcements, p -> true);

        createTitle("An overview on the #" + reinforcements.size() + " edge reinforcements of the panels and brackets.");

        var vbox = new VBox();
        setCenter(vbox);

        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText("search edge reinforcement by name");
        vbox.getChildren().add(filterText);
        filterText.textProperty().addListener((observable, oldValue, newValue) ->
                filtered.setPredicate(part -> matches(part, newValue)));

        var idColumn = new TableColumn<EdgeReinforcement, EdgeReinforcement>("ID");
        idColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        idColumn.setCellFactory(createHyperlinkCellfactory(selected -> {
            if (selected == null) {
                return;
            }
            var breadcrumbs = new ArrayList<>(getBreadcrumbs());
            breadcrumbs.add(new BreadcrumbRecord(selected.getId(), EdgeReinforcementPage.class, null, selected));
            DefaultEventBus.getInstance().publish(new SelectionEvent(breadcrumbs));
        }));

        var guidColumn = new TableColumn<EdgeReinforcement, String>("GUID");
        guidColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGUIDRef()));

        var nameColumn = new TableColumn<EdgeReinforcement, String>("Name");
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        var materialColumn = this.<EdgeReinforcement>createMaterialColumn(
                row -> row.getMaterialRef(), EdgeReinforcementPage.class);

        var functionColumn = new TableColumn<EdgeReinforcement, String>("Function");
        functionColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFunctionType()));

        var table = new TableView<>(filtered);
        vbox.getChildren().add(table);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.getColumns().add(idColumn);
        table.getColumns().add(guidColumn);
        table.getColumns().add(nameColumn);
        table.getColumns().add(materialColumn);
        table.getColumns().add(functionColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);
        table.setMaxHeight(1500);
    }

    private static boolean matches(EdgeReinforcement part, String filter) {
        if (filter == null || filter.isEmpty()) {
            return true;
        }
        var lower = filter.toLowerCase(Locale.ROOT);
        return part.getName() != null && part.getName().toLowerCase(Locale.ROOT).contains(lower)
                || part.getId() != null && part.getId().toLowerCase(Locale.ROOT).contains(lower);
    }

    @Override
    public void afterShow() {
        // nothing to do
    }
}
