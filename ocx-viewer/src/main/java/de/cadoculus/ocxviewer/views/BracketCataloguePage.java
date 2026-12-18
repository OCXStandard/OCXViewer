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
import javafx.scene.layout.VBox;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.CatalogueBracket;

import java.util.ArrayList;
import java.util.Objects;

/**
 * This page shows the standard brackets from the bracket catalogue, which was added with OCX 3.3.0.
 *
 * @author Carsten Zerbst
 */
public class BracketCataloguePage extends AbstractDataViewPage implements Page {
    public static final String NAME = "Bracket Catalogue";
    private static final Logger LOG = LogManager.getLogger(BracketCataloguePage.class);

    private final ObservableList<CatalogueBracket> catalogueBrackets = FXCollections.observableArrayList();
    private final FilteredList<CatalogueBracket> filteredBrackets = new FilteredList<>(catalogueBrackets, p -> true);

    public BracketCataloguePage() {
        super(NAME);

        createTitle("The standard brackets from the bracket catalogue (OCX 3.3.0 and later).");

        var vbox = new VBox();
        setCenter(vbox);

        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText("search catalogue bracket by name or id");
        vbox.getChildren().add(filterText);

        filterText.textProperty().addListener((observable, oldValue, newValue) ->
                filteredBrackets.setPredicate(bracket -> {
                    if (newValue == null || newValue.isEmpty()) {
                        return true;
                    }
                    String lowerCaseFilter = newValue.toLowerCase();
                    return (bracket.getName() != null && bracket.getName().toLowerCase().contains(lowerCaseFilter))
                            || (bracket.getId() != null && bracket.getId().toLowerCase().contains(lowerCaseFilter));
                }));

        var idColumn = new TableColumn<CatalogueBracket, CatalogueBracket>("ID");
        idColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        idColumn.setCellFactory(createHyperlinkCellfactory(this::selectedBracket));

        var guidColumn = new TableColumn<CatalogueBracket, String>("GUID");
        guidColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGUIDRef()));

        var nameColumn = new TableColumn<CatalogueBracket, String>("Name");
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        var kindColumn = new TableColumn<CatalogueBracket, String>("Connection Kind");
        kindColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getConnectionKind()));

        var shapeColumn = new TableColumn<CatalogueBracket, String>("Shape");
        shapeColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCatalogueBracketParameters() != null ? Objects.toString(c.getValue().getCatalogueBracketParameters().getBracketShape(), "")
                        : (c.getValue().getOuterContour() != null ? "contour" : "")));

        TableView<CatalogueBracket> table = new TableView<>(filteredBrackets);
        vbox.getChildren().add(table);
        table.getColumns().setAll(idColumn, guidColumn, nameColumn, kindColumn, shapeColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setMaxWidth(Double.MAX_VALUE);
        table.setMinHeight(150);

        var ocx = WorkingContext.getInstance().getOcx();
        if (ocx.getClassCatalogue() == null || ocx.getClassCatalogue().getBracketCatalogue() == null) {
            LOG.info("no bracket catalogue found");
            return;
        }
        catalogueBrackets.addAll(ocx.getClassCatalogue().getBracketCatalogue().getCatalogueBrackets());
        LOG.debug("found #{} catalogue brackets", catalogueBrackets.size());
    }

    private void selectedBracket(CatalogueBracket selected) {
        if (selected == null) {
            return;
        }
        var robert = new ArrayList<>(getBreadcrumbs());
        robert.add(new BreadcrumbRecord(selected.getId(), CatalogueBracketPage.class, null, selected));
        DefaultEventBus.getInstance().publish(new SelectionEvent(robert));
    }
}
