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

import atlantafx.base.theme.Styles;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.ocx_schema.v3x.BulkCargo;
import org.ocx_schema.v3x.CompartmentProperties;
import org.ocx_schema.v3x.EntityBaseT;
import org.ocx_schema.v3x.ExternalGeometryRef;
import org.ocx_schema.v3x.LiquidCargo;
import org.ocx_schema.v3x.UnitCargo;

import java.util.Objects;

/**
 * The common parts of the pages for the two kinds of spaces of an arrangement: a {@link org.ocx_schema.v3x.Compartment},
 * which is bounded by surfaces, and a {@link org.ocx_schema.v3x.PhysicalSpace}, which is made of cells bounded by
 * structure. Both have the same properties, cargo and external geometry, but share no common type in the schema.
 *
 * @param <T> the type of the space
 * @author Carsten Zerbst
 */
public abstract class AbstractSpacePage<T extends EntityBaseT> extends AbstractDataViewSubPage<T> {

    protected final GridPane gridPane;

    protected AbstractSpacePage(T space, Page parent, String name, String description) {
        super(space, parent, name);

        createTitle(getBreadcrumbs(), getName(), description);

        var scrollPane = new ScrollPane();
        setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);
    }

    /**
     * Add the identification and the purpose of the space
     *
     * @return the next free row
     */
    protected int addIdentification(int row, String kind, String purpose, String userDefinedPurpose, Class<?> spaceClass) {
        addSectionTitle(gridPane, row++, "Identification");

        addText(row, 0, "Id", object.getId(), "The " + kind + "'s Id");
        addText(row++, 2, "Name", object.getName(), "The " + kind + "'s name");
        addText(row, 0, "GUID", object.getGUIDRef(), "The " + kind + "'s GUID");
        addText(row++, 2, "Description", object.getDescription(), "The " + kind + "'s description");

        addText(row, 0, "Purpose", purpose, "The compartment function or purpose after ISO 10303-215:2004");
        if (isInSchema(spaceClass, "userDefinedPurpose")) {
            addText(row, 2, "User Defined Purpose", userDefinedPurpose, "A user defined purpose (OCX 3.3.0 and later)");
        }
        return row + 1;
    }

    /**
     * Add the CompartmentProperties
     *
     * @return the next free row
     */
    protected int addProperties(int row, CompartmentProperties properties, String kind) {
        if (properties == null) {
            return addWarning(row, "No CompartmentProperties found in the " + kind);
        }
        addSectionTitle(gridPane, row++, "Properties");

        var label = new Label("Volume");
        label.setTooltip(new Tooltip("The " + kind + "'s volume"));
        gridPane.add(label, 0, row);
        gridPane.add(createOrRebind(null, properties.getVolume(), true), 1, row);

        label = new Label("Center of Gravity");
        label.setTooltip(new Tooltip("The center of gravity of the " + kind + "'s volume"));
        gridPane.add(label, 2, row);
        gridPane.add(createOrRebind(null, properties.getCenterOfGravity(), true), 3, row++);

        if (properties.getAirPipeHeight() != null || properties.getFillingHeight() != null) {
            label = new Label("Air Pipe Height");
            label.setTooltip(new Tooltip("The height of the air pipe top"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, properties.getAirPipeHeight(), false), 1, row);

            label = new Label("Filling Height");
            label.setTooltip(new Tooltip("The maximum height for filling the tank"));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, properties.getFillingHeight(), false), 3, row++);
        }
        if (properties.getReliefValvePressure() != null) {
            label = new Label("Relief Valve Pressure");
            label.setTooltip(new Tooltip("The relief valve pressure"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, properties.getReliefValvePressure(), false), 1, row++);
        }
        return row;
    }

    /**
     * Add the cargo. The schema requires exactly one of bulk, liquid or unit cargo.
     *
     * @return the next free row
     */
    protected int addCargo(int row, BulkCargo bulkCargo, LiquidCargo liquidCargo, UnitCargo unitCargo, String kind) {
        if (bulkCargo != null) {
            addSectionTitle(gridPane, row++, "Bulk Cargo");
            addText(row++, 0, "Type", bulkCargo.getBulkCargoType(), "The bulk cargo type after ISO 10303-215:2004");
            if (isInSchema(BulkCargo.class, "density")) {
                row = addQuantity(row, "Density", bulkCargo.getDensity(), "The density of the dry cargo (OCX 3.2.0 and later)");
            }
            row = addQuantity(row, "Stowage Factor", bulkCargo.getStowageFactor(), "The stowage factor");
            row = addQuantity(row, "Permeability", bulkCargo.getPermeability(), "The permeability");
            row = addQuantity(row, "Angle of Repose", bulkCargo.getAngleOfRepose(), "The angle of repose");
        } else if (liquidCargo != null) {
            addSectionTitle(gridPane, row++, "Liquid Cargo");
            addText(row++, 0, "Type", liquidCargo.getLiquidCargoType(), "The liquid cargo type after ISO 10303-215:2004");
            row = addQuantity(row, "Density", liquidCargo.getDensity(), "The density of the liquid cargo");
            row = addQuantity(row, "Carriage Pressure", liquidCargo.getCarriagePressure(), "The required pressure of the compartment");
        } else if (unitCargo != null) {
            addSectionTitle(gridPane, row++, "Unit Cargo");
            addText(row++, 0, "Type", unitCargo.getUnitCargoType(), "The unit cargo type after ISO 10303-215:2004");
        } else {
            row = addWarning(row, "No cargo (bulk, liquid or unit cargo) found in the " + kind);
        }
        return row;
    }

    /**
     * Add the reference to an external geometry, if given
     *
     * @return the next free row
     */
    protected int addExternalGeometry(int row, ExternalGeometryRef externalGeometryRef) {
        if (externalGeometryRef == null) {
            return row;
        }
        addSectionTitle(gridPane, row++, "External Geometry");
        addText(row, 0, "Reference", externalGeometryRef.getExternalRef(), "The reference to the external geometry");
        addText(row++, 2, "Format", externalGeometryRef.getGeometryFormat(), "The format of the external geometry");
        return row;
    }

    protected int addWarning(int row, String text) {
        var warning = new atlantafx.base.controls.Message("Warning", text, new FontIcon(MaterialDesignA.ALERT));
        warning.getStyleClass().add(Styles.WARNING);
        gridPane.add(warning, 0, row++, 4, 1);
        return row;
    }

    private int addQuantity(int row, String name, org.ocx_schema.v3x.QuantityT quantity, String tooltip) {
        if (quantity == null) {
            return row;
        }
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, 0, row);
        gridPane.add(createOrRebind(null, quantity, false), 1, row);
        return row + 1;
    }

    protected void addText(int row, int column, String name, String value, String tooltip) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, column, row);
        var field = new TextField(Objects.toString(value, ""));
        field.setEditable(false);
        gridPane.add(field, column + 1, row);
    }
}
