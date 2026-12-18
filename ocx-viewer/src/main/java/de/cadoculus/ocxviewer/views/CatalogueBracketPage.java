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

import atlantafx.base.theme.Styles;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.ocx_schema.v3x.CatalogueBracket;

import java.util.Objects;

/**
 * A page displaying a standard bracket from the bracket catalogue (OCX 3.3.0 and later).
 * Its parameters or its outer contour are given in the 2D catalogue space, brackets referencing it
 * place it into model space with their Transformation.
 * The page is not intended to be navigated directly, but rather as a logical child.
 *
 * @author Carsten Zerbst
 */
public class CatalogueBracketPage extends AbstractDataViewSubPage<CatalogueBracket> {
    public static final String NAME = "Catalogue Bracket";

    public CatalogueBracketPage(CatalogueBracket catalogueBracket, Page parent) {
        super(catalogueBracket, parent, NAME + " «" + catalogueBracket.getId() + "»");

        createTitle(getBreadcrumbs(), getName(), "A standard bracket from the bracket catalogue. "
                + "Its parameters are given in the catalogue space, brackets place it into model space with their Transformation.");

        var scrollPane = new ScrollPane();
        setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        var gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = 0;
        addSectionTitle(gridPane, row++, "Identification");
        row = addText(gridPane, row, "Name", catalogueBracket.getName(), "The name of the catalogue bracket");
        row = addText(gridPane, row, "GUIDRef", catalogueBracket.getGUIDRef(), "The unique identifier of the catalogue bracket");
        row = addGuidCheck(gridPane, row, null, catalogueBracket.getGUIDRef());
        row = addText(gridPane, row, "Connection Kind", catalogueBracket.getConnectionKind(),
                "Classification of the bracket by the kind of objects it connects");
        row = addText(gridPane, row, "Customer Catalogue Name", catalogueBracket.getCustomerCatalogRefName(),
                "Maps this catalogue entry to a vendor or project bracket catalogue entry");

        if (catalogueBracket.getCatalogueBracketParameters() != null) {
            addBracketParameters(gridPane, row, catalogueBracket.getCatalogueBracketParameters(), "Bracket Parameters (catalogue space)");
        } else if (catalogueBracket.getOuterContour() != null) {
            addSectionTitle(gridPane, row++, "Outer Contour");
            gridPane.add(new Label("The catalogue bracket is defined by its outer contour in the 2D catalogue space."), 0, row, 4, 1);
        } else {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "Neither parameters nor an outer contour found in the catalogue bracket",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);
            gridPane.add(warning, 0, row, 4, 1);
        }
    }

    private static int addText(javafx.scene.layout.GridPane gridPane, int row, String name, String value, String tooltip) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, 0, row);
        var field = new TextField(Objects.toString(value, ""));
        field.setEditable(false);
        gridPane.add(field, 1, row, 3, 1);
        return row + 1;
    }
}
