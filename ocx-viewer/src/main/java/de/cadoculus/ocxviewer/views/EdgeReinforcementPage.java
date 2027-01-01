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

import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.models.WorkingContext;
import jakarta.xml.bind.JAXBElement;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import org.apache.commons.lang3.StringUtils;
import org.ocx_schema.v3x.*;

import java.io.Serializable;
import java.util.List;

/**
 * A page displaying information about an EdgeReinforcement. The layout follows the {@link StiffenerPage}.
 *
 * @author Carsten Zerbst
 */
public class EdgeReinforcementPage extends AbstractDataViewSubPage<EdgeReinforcement> {
    public static final String NAME = "Edge Reinforcement";

    private final GridPane gridPane;

    public EdgeReinforcementPage(EdgeReinforcement edgeReinforcement, Page parent) {
        super(edgeReinforcement, parent, "Edge Reinforcement «" + edgeReinforcement.getId() + "»");

        createTitle(getBreadcrumbs(), getName(), "Information about an OCX Edge Reinforcement");

        var scrollPane = new ScrollPane();
        setCenter(scrollPane);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);
        gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = addIdentification(edgeReinforcement);
        row = addMassProperties(gridPane, row, edgeReinforcement, "edge reinforcement");
        row = addRawMaterial(gridPane, row, edgeReinforcement.getMaterialRef(), edgeReinforcement.getSectionRef(),
                "edge reinforcement", "EdgeReinforcement");
        row = addPositioning(gridPane, row, null, edgeReinforcement.getInclinations(), "edge reinforcement");
        addLandingReferences(row, edgeReinforcement.getEdgeCurveRevesAndHoleContourRevesAndGridReves());
    }

    private int addIdentification(EdgeReinforcement part) {
        int row = 0;
        addSectionTitle(gridPane, row++, "Identification");

        addField(row, 0, "Id", "The edge reinforcement's Id", part.getId());
        addField(row++, 2, "Name", "The edge reinforcement's name", part.getName());

        var guid = addField(row, 0, "GUID", "The edge reinforcement's GUID", part.getGUIDRef());
        addCustomProperties(gridPane, row++, 2);
        row = addGuidCheck(gridPane, row, guid, part.getGUIDRef());

        addField(row++, 0, "Function Type", "The edge reinforcement's function type", part.getFunctionType());
        // OrientationRule was added with 3.2.0
        if (isInSchema(EdgeReinforcement.class, "orientationRule")) {
            addField(row++, 0, "Orientation Rule", "The rule used to orient the cross section", part.getOrientationRule());
        }
        if (StringUtils.isNotBlank(part.getDescription())) {
            addField(row++, 0, "Description", "The edge reinforcement's description", part.getDescription().strip());
        }
        return row;
    }

    private TextField addField(int row, int column, String name, String tooltip, String value) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        gridPane.add(label, column, row);
        var field = readOnlyText(value);
        gridPane.add(field, column + 1, row);
        return field;
    }

    /** What the edge reinforcement lands on: edge curves, hole contours, grids or an own trace line. */
    private void addLandingReferences(int row, List<?> landings) {
        if (landings == null || landings.isEmpty()) {
            return;
        }
        addSectionTitle(gridPane, row++, "Landing Geometry");
        for (Object landing : landings) {
            if (landing instanceof JAXBElement<?> element) {
                landing = element.getValue();
            }
            switch (landing) {
                case EdgeCurveRefT ref -> {
                    addLandingRow(row, "Edge Curve", withOwner(ref, "Edge Curve"));
                    row = addOffset(row, ref.getOffset());
                }
                case GridRefT ref -> {
                    addLandingRow(row, "Grid", new HBox(createReferenceNode(ref, "Grid")));
                    row = addOffset(row, ref.getOffset());
                }
                case HoleContourRefT ref -> addLandingRow(row++, "Hole Contour", withOwner(ref, "Hole Contour"));
                case TraceLineT traceLine -> {
                    var curve = traceLine.getCompositeCurve3D();
                    var text = curve == null ? "without a curve"
                            : curve.getPolyLine3DsAndLine3DsAndNURBS3DS().size() + " curve segment(s)";
                    addLandingRow(row++, "Trace Line", new HBox(new Label(text)));
                }
                default -> addLandingRow(row++, "Reference", new HBox(new Label(landing.getClass().getSimpleName())));
            }
        }
    }

    private void addLandingRow(int row, String name, HBox value) {
        var label = new Label(name);
        label.setTooltip(new Tooltip("A landing reference of the edge reinforcement"));
        gridPane.add(label, 0, row);
        gridPane.add(value, 1, row);
    }

    private int addOffset(int row, QuantityT offset) {
        if (offset != null) {
            gridPane.add(new Label("Offset"), 2, row);
            gridPane.add(createOrRebind(null, offset, false), 3, row);
        }
        return row + 1;
    }

    /**
     * The referenced curve, and a link to the panel, plate or bracket the curve belongs to.
     */
    private HBox withOwner(de.cadoculus.ocxviewer.io.ReferenceBaseTImpl ref, String type) {
        var box = new HBox(12, createReferenceNode(ref, type));
        Object curve = ref.getLocalRef() instanceof IdBaseT target ? target : ref.getReferenced();
        var owner = curve == null ? null
                : EdgeReinforcements.ownerOfCurve(WorkingContext.getInstance().getVessel(), curve);
        if (owner != null) {
            var breadcrumbs = createBreadcrumbs(getBreadcrumbs(), owner);
            var link = new Hyperlink("of " + owner.getClass().getSimpleName() + " «" + owner.getId() + "»");
            link.setOnAction(e -> DefaultEventBus.getInstance().publish(new SelectionEvent(breadcrumbs)));
            box.getChildren().add(link);
        }
        return box;
    }
}
