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
import de.cadoculus.ocxviewer.utils.MaterialHelper;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.AluminiumT;
import org.ocx_schema.v3x.Material;
import org.ocx_schema.v3x.MetallicMaterialT;
import org.ocx_schema.v3x.NamedEntityT;
import org.ocx_schema.v3x.QuantityT;
import org.ocx_schema.v3x.SteelT;

import java.util.ArrayList;
import java.util.List;

/**
 * A page displaying information about a catalogue material.
 * This is either an old style {@link Material} (until schema version 3.1.0) or a {@link MetallicMaterialT}
 * (from schema version 3.2.0), i.e. a {@link SteelT} or an {@link AluminiumT}.
 * The attributes shown depend on the type of the material.
 * The MaterialPage is not intended to be navigated directly, but rather as a logical child.
 *
 * @author Carsten Zerbst
 */
public class MaterialPage extends AbstractDataViewSubPage<NamedEntityT> {
    public static final String NAME = "Material";
    private static final Logger LOG = LogManager.getLogger(MaterialPage.class);
    private static final List<String> STEEL_GRADES = List.of("no grade given", "A", "B", "C", "D", "A32", "D32", "E32", "F32", "A36", "D36", "E36", "F36", "A40", "D40", "E40", "F40");

    private final GridPane gridPane;
    private int row = 0;

    public MaterialPage(NamedEntityT material, Page parent) {
        super(material, parent, MaterialHelper.getTypeName(material) + " «" + material.getId() + "»");

        if (!MaterialHelper.isMaterial(material)) {
            LOG.warn("expect a Material or MetallicMaterial, got a {}", material.getClass().getSimpleName());
        }

        // now we can build the page
        final var bcs = getBreadcrumbs();

        createTitle(bcs, getName(), "Information about the catalogue material of type " + MaterialHelper.getTypeName(material) + ".");

        ScrollPane scrollPane = new ScrollPane();
        this.setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        addIdentification(material);

        switch (material) {
            case Material m -> addMaterial(m);
            case MetallicMaterialT m -> addMetallicMaterial(m);
            default -> {
                // nothing more to show
            }
        }

        var link = new Hyperlink("View Custom Properties");
        link.setTooltip(new Tooltip("Goto Custom Properties page"));
        gridPane.add(link, 0, row++, 2, 1);
        link.setOnAction(e -> {
            var robert = new ArrayList<>(getBreadcrumbs());
            robert.add(new BreadcrumbRecord("Custom Properties", CustomPropertiesPage.class, null, getObject()));

            var event = new SelectionEvent(robert);
            DefaultEventBus.getInstance().publish(event);
        });

    }

    private void addSection(String title) {
        var titelLabel = new Label(title);
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(titelLabel, 0, row++, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));
    }

    /**
     * Add a label and a quantity field in the given column (0 = left, 2 = right).
     * After the right column the next row is started.
     */
    private void addQuantity(int column, String name, String tooltip, QuantityT quantity, boolean mandatory) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, column, row);
        gridPane.add(createAndBind(quantity, mandatory), column + 1, row);
        if (column > 0) {
            row++;
        }
    }

    private void addText(int column, String name, String tooltip, String property) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, column, row);
        var textField = new TextField();
        gridPane.add(textField, column + 1, row);
        bindToBean(textField.textProperty(), getObject(), property, String.class);
        if (column > 0) {
            row++;
        }
    }

    private void addGrade(String grade) {
        var label = new Label("Grade");
        label.setTooltip(new Tooltip("The material's grade"));
        gridPane.add(label, 0, row);
        var gradeBox = new ComboBox<String>();
        gradeBox.getItems().addAll(STEEL_GRADES);
        gridPane.add(gradeBox, 1, row++);
        gradeBox.setValue(grade);
    }

    private void addIdentification(NamedEntityT material) {
        addSection("Identification");

        addText(0, "Id", "The material's Id", "id");
        addText(2, "Name", "The material's name", "name");

        // the type is derived from the class, therefore it is read only
        var label = new Label("Type");
        label.setTooltip(new Tooltip("The type of the material"));
        gridPane.add(label, 0, row);
        var typeField = new TextField(MaterialHelper.getTypeName(material)
                + (material instanceof Material ? " (deprecated since 3.2.0)" : ""));
        typeField.setEditable(false);
        gridPane.add(typeField, 1, row);

        addText(2, "GUID", "The material's GUID", "GUIDRef");
        row = addGuidCheck(gridPane, row, null, MaterialHelper.getGUIDRef(material));
    }

    /**
     * The old style Material, used until schema version 3.1.0
     */
    private void addMaterial(Material material) {
        addSection("Strength");
        addGrade(material.getGrade());
        addQuantity(0, "Young's Modulus", "The material's Youngs modulus", material.getYoungsModulus(), true);
        addQuantity(2, "Poisson's Ratio", "The material's Poisson Ratio", material.getPoissonRatio(), true);
        addQuantity(0, "Yield Stress", "The material's yield stress", material.getYieldStress(), true);
        addQuantity(2, "Ultimate Stress", "The material's ultimate stress", material.getUltimateStress(), true);

        addSection("Miscellaneous");
        addQuantity(0, "Density", "The material's density", material.getDensity(), true);
        row++;
        addQuantity(0, "Thermal Expansion Coefficient", "The material's thermal expansion coefficient", material.getThermalExpansionCoefficient(), false);
        row++;
    }

    /**
     * The MetallicMaterial, used from schema version 3.2.0, with the specific attributes of Steel and Aluminium
     */
    private void addMetallicMaterial(MetallicMaterialT material) {
        switch (material) {
            case SteelT steel -> {
                addSection("Steel");
                addGrade(steel.getGrade());
                addQuantity(0, "Yield Stress", "The steel's yield stress", steel.getYieldStress(), true);
                addQuantity(2, "Ultimate Stress", "The steel's ultimate stress", steel.getUltimateStress(), true);
            }
            case AluminiumT aluminium -> {
                addSection("Aluminium");
                addText(0, "Alloy Designation", "The alloy according to e.g. the International Alloy Designation System (AA)", "alloyDesignation");
                addText(2, "Standard Reference", "A reference to the associated alloy standard", "standardReference");
                addQuantity(0, "Unwelded Yield Strength", "The yield strength of the unwelded aluminium", aluminium.getUnweldedYieldStrength(), true);
                addQuantity(2, "Welded Yield Strength", "The yield strength of the welded aluminium", aluminium.getWeldedYieldStrength(), true);
                addQuantity(0, "Unwelded Tensile Strength", "The tensile strength of the unwelded aluminium", aluminium.getUnweldedTensileStrength(), true);
                addQuantity(2, "Welded Tensile Strength", "The tensile strength of the welded aluminium", aluminium.getWeldedTensileStrength(), true);
            }
            default -> LOG.info("no specific attributes for MetallicMaterial type {}", material.getClass().getSimpleName());
        }

        addSection("Physical Properties");
        addQuantity(0, "Young's Modulus", "The material's Youngs modulus", material.getYoungsModulus(), true);
        addQuantity(2, "Poisson's Ratio", "The material's Poisson Ratio", material.getPoissonRatio(), true);
        addQuantity(0, "Density", "The material's density", material.getDensity(), true);
        addQuantity(2, "Thermal Expansion Coefficient", "The material's thermal expansion coefficient", material.getThermalExpansionCoefficient(), false);
    }

}
