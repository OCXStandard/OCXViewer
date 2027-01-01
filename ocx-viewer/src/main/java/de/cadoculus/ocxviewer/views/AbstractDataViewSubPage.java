/*
 * Copyright 2025 Carsten Zerbst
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

import atlantafx.base.controls.Breadcrumbs;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.ExternalGeometryRef;
import org.ocx_schema.v3x.Penetration;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The base class for sub page data views
 *
 * @author Carsten Zerbst
 */
public abstract class AbstractDataViewSubPage<T extends org.ocx_schema.v3x.IdBaseT> extends AbstractDataViewPage implements SubPage {

    private static final Logger LOG = LogManager.getLogger(AbstractDataViewSubPage.class);
    private final Page parentPage;
    protected final T object;

    protected AbstractDataViewSubPage(T object, Page parentPage, String name) {
        super(name);
        if (object == null) throw new IllegalArgumentException("object is null");
        if (parentPage == null) throw new IllegalArgumentException("parentPage is null");
        this.object = object;
        this.parentPage = parentPage;

        LOG.info("created a new sub page {} for {}", name, object);
        LOG.info("   parent {}, breadcrumps {}", getParentPage(), getBreadcrumbs());
    }

    /**
     * Add the custom properties like a normal attribute: a label and, in the next column, a button with a table
     * icon which opens the custom properties table of the object.
     *
     * @param grid   the grid
     * @param row    the row to use
     * @param column the column of the label, the button takes the one after it
     */
    protected void addCustomProperties(GridPane grid, int row, int column) {
        var label = new Label("Custom Properties");

        var button = new Button(null, new FontIcon(MaterialDesignT.TABLE));
        button.setTooltip(new Tooltip("View Custom Properties"));
        button.getStyleClass().add(Styles.BUTTON_ICON);
        button.setOnAction(e -> {
            var robert = new ArrayList<>(getBreadcrumbs());
            robert.add(new BreadcrumbRecord("Custom Properties", CustomPropertiesPage.class, null, getObject()));
            DefaultEventBus.getInstance().publish(new SelectionEvent(robert));
        });

        grid.add(label, column, row);
        grid.add(button, column + 1, row);
    }

    /**
     * Add the section "External Geometry" with the reference and the format of an external geometry.
     * Nothing is added when there is no external geometry. Callers check whether the file's version
     * defines the external geometry for their element.
     *
     * @param grid                the grid
     * @param row                 the first row to use
     * @param externalGeometryRef the external geometry, may be null
     * @return the next free row
     */
    protected int addExternalGeometry(GridPane grid, int row, ExternalGeometryRef externalGeometryRef) {
        if (externalGeometryRef == null) {
            return row;
        }
        addSectionTitle(grid, row++, "External Geometry");

        var label = new Label("Reference");
        label.setTooltip(new Tooltip("The reference to the external geometry"));
        grid.add(label, 0, row);
        grid.add(readOnlyText(externalGeometryRef.getExternalRef()), 1, row);

        label = new Label("Format");
        label.setTooltip(new Tooltip("The format of the external geometry"));
        grid.add(label, 2, row);
        grid.add(readOnlyText(externalGeometryRef.getGeometryFormat()), 3, row++);
        return row;
    }

    /**
     * A text field showing a value which cannot be edited.
     *
     * @param value the value, shown by its string representation, may be null
     * @return the text field
     */
    protected static TextField readOnlyText(Object value) {
        var textField = new TextField(value != null ? value.toString() : "");
        textField.setEditable(false);
        return textField;
    }

    /** @return the link to the page of a penetration of the object shown by this page */
    protected Node createPenetrationLink(Penetration penetration) {
        var link = new Hyperlink("Penetration «" + penetration.getId() + "»");
        link.setOnAction(e -> DefaultEventBus.getInstance()
                .publish(new SelectionEvent(createBreadcrumbs(getBreadcrumbs(), penetration))));
        return link;
    }

    @Override
    public Page getParentPage() {
        return parentPage;
    }

    public T getObject() {
        return object;
    }

    @Override
    public boolean equals(Object o) {
        if (this.getClass() != o.getClass()) {
            // Same page class
            return false;
        }
        var other = (AbstractDataViewSubPage<?>) o;
        return Objects.equals(object, other.object);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), object);
    }

    /**
     * Get the breadcrumbs for this page. As this is a children page, the path is created from the parents path + one for this page
     *
     * @return the list of breadcrumbs
     */
    @Override
    public List<BreadcrumbRecord> getBreadcrumbs() {
        var robert = new ArrayList<>(parentPage.getBreadcrumbs());
        robert.add(new BreadcrumbRecord(getName(), this.getClass(), this, getObject()));
        return robert;
    }

    protected <U> Breadcrumbs.BreadCrumbItem<U> getTreeItemByIndex(Breadcrumbs.BreadCrumbItem<U> node, int index) {
        var counter = index;
        var current = node;
        while (counter > 0 && current.getParent() != null) {
            current = (Breadcrumbs.BreadCrumbItem<U>) current.getParent();
            counter--;
        }
        return current;
    }

}
