/*
Copyright 2025 Carsten Zerbst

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

import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.io.SourceLocated;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.kordamp.ikonli.materialdesign2.MaterialDesignF;
import org.kordamp.ikonli.javafx.FontIcon;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.Stiffener;

import java.util.ArrayList;

/**
 * A page displaying information about a Stiffener.
 * The StiffenerPage is not intended to be navigated directly, but rather as a logical child.
 *
 * @author Carsten Zerbst
 */
public class StiffenerPage extends AbstractDataViewSubPage<Stiffener> {
    public static final String NAME = "Stiffener";
    private static final Logger LOG = LogManager.getLogger(StiffenerPage.class);

    public StiffenerPage(Stiffener stiffener, Page parent) {
        super(stiffener, parent, "Stiffener «" + stiffener.getId() + "»");

        // now we can build the page
        final var bcs = getBreadcrumbs();

        createTitle(bcs, getName(), "Information about an OCX Stiffener");

        ScrollPane scrollPane = new ScrollPane();
        this.setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        GridPane gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = 0;


        var titelLabel = new Label("Identification");
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(titelLabel, 0, row++, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));

        // ocx:Name
        var label = new Label("Id");
        label.setTooltip(new Tooltip("The stiffener's Id"));
        gridPane.add(label, 0, row);
        var textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row);
        bindToBean(textField.textProperty(), stiffener, "id", String.class);

        label = new Label("Name");
        label.setTooltip(new Tooltip("The stiffener's name"));
        gridPane.add(label, 2, row);

        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 3, row++);
        bindToBean(textField.textProperty(), stiffener, "name", String.class);

        // ocx:Guid
        label = new Label("GUID");
        label.setTooltip(new Tooltip("The stiffener's GUID"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row);
        addCustomProperties(gridPane, row, 2);
        row++;
        bindToBean(textField.textProperty(), stiffener, "GUIDRef", String.class);
        row = addGuidCheck(gridPane, row, textField, stiffener.getGUIDRef());


        // on its own line below the custom properties, beside the function type
        gridPane.add(new Label("OCX Source"), 2, row);
        gridPane.add(sourceButton(stiffener), 3, row);

        label = new Label("Function Type");
        label.setTooltip(new Tooltip("The stiffener's function type"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row++);
        bindToBean(textField.textProperty(), stiffener, "functionType", String.class);


        // OrientationRule was added with 3.2.0
        if (isInSchema(Stiffener.class, "orientationRule")) {
            label = new Label("Orientation Rule");
            label.setTooltip(new Tooltip("The rule used to orient the stiffener's cross section"));
            gridPane.add(label, 0, row);
            textField = new TextField();
            textField.setEditable(false);
            gridPane.add(textField, 1, row++);
            bindToBean(textField.textProperty(), stiffener, "orientationRule", String.class);
        }

        //
        // physical properties until 3.1.0, mass properties from 3.2.0
        //
        row = addMassProperties(gridPane, row, stiffener, "stiffener");

        row = addRawMaterial(gridPane, row, stiffener.getMaterialRef(), stiffener.getSectionRef(), "stiffener", "Stiffener");
        row = addPositioning(gridPane, row, stiffener.getOffset(), stiffener.getInclinations(), "stiffener");


        //
        // Endcuts
        //
        var endcutsLink = new Hyperlink("Endcut Sketch And Dimension");
        endcutsLink.setTooltip(new Tooltip("Sketch and dimensions of both end cuts"));
        titelLabel = new Label("Endcuts");
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        var endcutsTitle = new HBox(15, titelLabel, endcutsLink);
        endcutsTitle.setAlignment(Pos.BASELINE_LEFT);
        gridPane.add(endcutsTitle, 0, row++, 4, 1);
        GridPane.setMargin(endcutsTitle, new Insets(20, 0, 10, 0));
        endcutsLink.setOnAction(e -> {
            var path = new ArrayList<>(getBreadcrumbs());
            path.add(new BreadcrumbRecord(StiffenerEndcutsPage.NAME, StiffenerEndcutsPage.class, null, stiffener));
            DefaultEventBus.getInstance().publish(new SelectionEvent(path));
        });

        //
        // Connection Configuration
        //
        if (!stiffener.getConnectionConfigurations().isEmpty()) {
            addSectionTitle(gridPane, row++, "Connection Configuration");
            gridPane.add(ConnectionConfigurationTable.create(stiffener.getConnectionConfigurations(),
                    this::createReferenceNode), 0, row++, 4, 1);
        }

        //
        // Penetrations
        //
        if (!stiffener.getPenetrations().isEmpty()) {
            addSectionTitle(gridPane, row++, "Penetrations");
            gridPane.add(PenetrationTable.create(stiffener.getPenetrations(), this::createPenetrationLink,
                    this::createReferenceNode), 0, row++, 4, 1);
        }
    }

    /** The button showing the OCX file at the stiffener. */
    private Button sourceButton(Stiffener stiffener) {
        var button = new Button(null, new FontIcon(MaterialDesignF.FILE_EYE_OUTLINE));
        button.setTooltip(new Tooltip("View OCX Source"));
        button.getStyleClass().add(Styles.BUTTON_ICON);
        button.setDisable(stiffener.sourceLine() == SourceLocated.UNKNOWN
                || WorkingContext.getInstance().getOCXFile() == null);
        button.setOnAction(e -> {
            var path = new ArrayList<>(getBreadcrumbs());
            path.add(new BreadcrumbRecord(RawSourcePage.NAME, RawSourcePage.class, null, stiffener));
            DefaultEventBus.getInstance().publish(new SelectionEvent(path));
        });
        return button;
    }

}
