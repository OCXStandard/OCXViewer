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

import javafx.geometry.HPos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.EndCutT;
import org.ocx_schema.v3x.QuantityT;

/**
 * A page displaying information about an Endcut.
 * The EndcutPage is not intended to be navigated directly, but rather as a logical child.
 *
 * @author Carsten Zerbst
 */
public class EndcutPage extends AbstractDataViewSubPage<EndCutT> {
    public static final String NAME = "Endcut";
    private static final Logger LOG = LogManager.getLogger(EndcutPage.class);

    public EndcutPage(EndCutT endCutT, Page parent) {
        super(endCutT, parent, "Endcut «" + endCutT.getId() + "»");

        // now we can build the page
        final var bcs = getBreadcrumbs();

        createTitle(bcs, getName(), "Information about an OCX Endcut");

        ScrollPane scrollPane = new ScrollPane();
        this.setCenter(scrollPane);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        GridPane gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = 0;
        addSectionTitle(gridPane, row++, "Identification");
        addText(gridPane, row, 0, "Id", "The end cut's Id", endCutT.getId());
        addText(gridPane, row++, 2, "Name", "The end cut's name", endCutT.getName());
        if (endCutT.getDescription() != null && !endCutT.getDescription().isBlank()) {
            addText(gridPane, row++, 0, "Description", "The end cut's description", endCutT.getDescription());
        }
        addCustomProperties(gridPane, row++, 0);

        addSectionTitle(gridPane, row++, "Cut-back");
        addQuantity(gridPane, row, 0, "Cutback Distance",
                "Distance from stiffener logical end position to the start of the web cutback.",
                endCutT.getCutbackDistance(), true);
        addQuantity(gridPane, row++, 2, "Web Cutback Angle",
                "Snipe angle of stiffener web, measured between the web cut-back line and the trace line. "
                        + "A square cut corresponds to 90 degrees.",
                endCutT.getWebCutBackAngle(), true);
        addQuantity(gridPane, row, 0, "Web Nose Height", "Nose height of sniped stiffener web.",
                endCutT.getWebNoseHeight(), false);
        addQuantity(gridPane, row++, 2, "Flange Cutback Angle", "Cut angle of stiffener flange.",
                endCutT.getFlangeCutBackAngle(), false);
        addQuantity(gridPane, row++, 0, "Flange Nose Height", "Nose height of sniped stiffener flange.",
                endCutT.getFlangeNoseHeight(), false);
        addText(gridPane, row, 0, "Sniped", "Whether the end is sniped", endCutT.isSniped() ? "yes" : "no");
        addText(gridPane, row++, 2, "Symmetric Flange", "Whether the flange is cut symmetrically",
                endCutT.isSymmetricFlange() ? "yes" : "no");

        addSectionTitle(gridPane, row++, "Feature Copes");
        var copes = endCutT.getFeatureCopes();
        if (copes.isEmpty()) {
            addLeft(gridPane, row, new Label("No feature cope given."));
        }
        for (int i = 0; i < copes.size(); i++) {
            var cope = copes.get(i);
            addLeft(gridPane, row++, new Label("Feature Cope " + (i + 1)));
            addQuantity(gridPane, row, 0, "Cope Radius", "Radius of the cope", cope.getCopeRadius(), true);
            addQuantity(gridPane, row++, 2, "Cope Length", "Length of the cope", cope.getCopeLength(), false);
            addQuantity(gridPane, row++, 0, "Cope Height", "Height of the cope", cope.getCopeHeight(), false);
        }
    }

    private static void addLeft(GridPane gridPane, int row, Label label) {
        gridPane.add(label, 0, row, 4, 1);
        GridPane.setHalignment(label, HPos.LEFT);
    }

    private static void addText(GridPane gridPane, int row, int column, String name, String tooltip, String value) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, column, row);
        gridPane.add(readOnlyText(value), column + 1, row);
    }

    private void addQuantity(GridPane gridPane, int row, int column, String name, String tooltip,
                             QuantityT quantity, boolean mandatory) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, column, row);
        gridPane.add(createAndBind(quantity, mandatory), column + 1, row);
    }

}
