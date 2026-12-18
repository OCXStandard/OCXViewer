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
import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import jakarta.xml.bind.JAXBElement;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.ocx_schema.v3x.CompositeCurve3DT;
import org.ocx_schema.v3x.Curve3DT;
import org.ocx_schema.v3x.ExternalGeometryRef;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.Inclination;
import org.ocx_schema.v3x.Line3DT;
import org.ocx_schema.v3x.Penetration;
import org.ocx_schema.v3x.PillarT;
import org.ocx_schema.v3x.SectionRefT;
import org.ocx_schema.v3x.StructurePartT;
import org.ocx_schema.v3x.TraceLineT;

import java.util.List;

/**
 * A page displaying information about a Pillar.
 * The PillarPage is not intended to be navigated directly, but rather as a logical child.
 * <p>
 * The layout follows the {@link StiffenerPage}. The ConnectionConfigurations are not shown yet.
 * </p>
 *
 * @author Carsten Zerbst
 */
public class PillarPage extends AbstractDataViewSubPage<PillarT> {
    public static final String NAME = "Pillar";
    private static final Logger LOG = LogManager.getLogger(PillarPage.class);

    private final GridPane gridPane;

    public PillarPage(PillarT pillar, Page parent) {
        super(pillar, parent, "Pillar «" + pillar.getId() + "»");

        // now we can build the page
        final var bcs = getBreadcrumbs();

        createTitle(bcs, getName(), "Information about an OCX Pillar");

        ScrollPane scrollPane = new ScrollPane();
        this.setCenter(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        gridPane = createDefaultGrid();
        scrollPane.setContent(gridPane);

        int row = 0;
        row = addIdentification(row, pillar);

        //
        // physical properties until 3.1.0, mass properties from 3.2.0
        //
        row = addMassProperties(gridPane, row, pillar, "pillar");

        row = addRawMaterial(row, pillar);
        row = addTraceLine(row, pillar.getTraceLine());
        row = addPositioning(row, pillar.getInclinations());
        row = addLimits(row, pillar);
        row = addHoles(row, pillar);
        row = addPenetrations(row, pillar.getPenetrations());
        row = addExternalGeometry(row, pillar.getExternalGeometryRef());

        addCustomProperties(gridPane, row++, 0);
    }

    private int addIdentification(int row, PillarT pillar) {
        addSectionTitle(gridPane, row++, "Identification");

        var label = new Label("Id");
        label.setTooltip(new Tooltip("The pillar's Id"));
        gridPane.add(label, 0, row);
        var textField = new TextField();
        gridPane.add(textField, 1, row);
        bindToBean(textField.textProperty(), pillar, "id", String.class);

        label = new Label("Name");
        label.setTooltip(new Tooltip("The pillar's name"));
        gridPane.add(label, 2, row);
        textField = new TextField();
        gridPane.add(textField, 3, row++);
        bindToBean(textField.textProperty(), pillar, "name", String.class);

        label = new Label("GUID");
        label.setTooltip(new Tooltip("The pillar's GUID"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        gridPane.add(textField, 1, row++);
        bindToBean(textField.textProperty(), pillar, "GUIDRef", String.class);
        row = addGuidCheck(gridPane, row, textField, pillar.getGUIDRef());

        label = new Label("Function Type");
        label.setTooltip(new Tooltip("The pillar's function type"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        gridPane.add(textField, 1, row++);
        bindToBean(textField.textProperty(), pillar, "functionType", String.class);

        if (StringUtils.isNotBlank(pillar.getDescription())) {
            label = new Label("Description");
            label.setTooltip(new Tooltip("The pillar's description"));
            gridPane.add(label, 0, row);
            textField = readOnlyText(pillar.getDescription().strip());
            gridPane.add(textField, 1, row++, 3, 1);
        }
        return row;
    }

    /**
     * The material and the cross section with its offsets.
     */
    private int addRawMaterial(int row, PillarT pillar) {
        addSectionTitle(gridPane, row++, "Raw Material");

        if (pillar.getMaterialRef() == null) {
            row = addWarning(row, "No MaterialRef found in Pillar/MaterialRef !");
        } else {
            var label = new Label("Material Quality");
            label.setTooltip(new Tooltip("The pillar's material"));
            gridPane.add(label, 0, row);
            gridPane.add(createReferenceNode(pillar.getMaterialRef(), "Material"), 1, row++);
        }

        final var sectionRef = pillar.getSectionRef();
        if (sectionRef == null) {
            return addWarning(row, "No SectionRef found in Pillar/SectionRef !");
        }

        var label = new Label("Cross Section");
        label.setTooltip(new Tooltip("The pillar's cross section"));
        gridPane.add(label, 0, row);
        gridPane.add(createReferenceNode(sectionRef, "Cross section"), 1, row++);

        label = new Label("Offset U");
        label.setTooltip(new Tooltip("The pillar's cross section offset in U direction"));
        gridPane.add(label, 0, row);
        gridPane.add(createOrRebind(null, sectionRef.getOffsetU(), false), 1, row);

        label = new Label("Offset V");
        label.setTooltip(new Tooltip("The pillar's cross section offset in V direction"));
        gridPane.add(label, 2, row);
        gridPane.add(createOrRebind(null, sectionRef.getOffsetV(), false), 3, row++);

        // renewal thickness and voluntary thickness addition were added with 3.2.0
        if (isInSchema(SectionRefT.class, "flangeRenewalThickness")) {
            label = new Label("Flange Renewal Thickness");
            label.setTooltip(new Tooltip("The flange thickness at which the pillar must be renewed"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, sectionRef.getFlangeRenewalThickness(), false), 1, row);

            label = new Label("Web Renewal Thickness");
            label.setTooltip(new Tooltip("The web thickness at which the pillar must be renewed"));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, sectionRef.getWebRenewalThickness(), false), 3, row++);
        }
        if (isInSchema(SectionRefT.class, "voluntaryFlangeThicknessAddition")) {
            label = new Label("Voluntary Flange Addition");
            label.setTooltip(new Tooltip("The flange thickness voluntarily added by the owner or builder as margin against corrosion"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, sectionRef.getVoluntaryFlangeThicknessAddition(), false), 1, row);

            label = new Label("Voluntary Web Addition");
            label.setTooltip(new Tooltip("The web thickness voluntarily added by the owner or builder as margin against corrosion"));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, sectionRef.getVoluntaryWebThicknessAddition(), false), 3, row++);
        }
        return row;
    }

    /**
     * The trace line is either an explicit composite curve or a reference to a bounded entity.
     */
    private int addTraceLine(int row, TraceLineT traceLine) {
        addSectionTitle(gridPane, row++, "Trace Line");

        if (traceLine == null) {
            return addWarning(row, "No TraceLine found in Pillar/TraceLine !");
        }

        final var boundedRef = traceLine.getBoundedRef();
        if (boundedRef != null && boundedRef.getValue() != null) {
            var label = new Label("Reference");
            label.setTooltip(new Tooltip("The trace line is given by a reference"));
            gridPane.add(label, 0, row);
            gridPane.add(createReferenceNode(boundedRef.getValue(), boundedRef.getName().getLocalPart()), 1, row++, 3, 1);
        }

        final CompositeCurve3DT curve = traceLine.getCompositeCurve3D();
        if (curve == null) {
            if (boundedRef == null) {
                row = addWarning(row, "The TraceLine contains neither a CompositeCurve3D nor a reference !");
            }
            return row;
        }

        final List<Curve3DT> segments = curve.getPolyLine3DsAndLine3DsAndNURBS3DS();

        var label = new Label("Curve Length");
        label.setTooltip(new Tooltip("The length of the trace line"));
        gridPane.add(label, 0, row);
        gridPane.add(createOrRebind(null, curve.getCurveLength(), false), 1, row);

        label = new Label("Segments");
        label.setTooltip(new Tooltip("The number of curves the trace line consists of"));
        gridPane.add(label, 2, row);
        gridPane.add(new Label(Integer.toString(segments == null ? 0 : segments.size())), 3, row++);

        if (segments == null) {
            return row;
        }
        for (int i = 0; i < segments.size(); i++) {
            final Curve3DT segment = segments.get(i);

            label = new Label("Segment " + (i + 1));
            label.setTooltip(new Tooltip("Curve no. " + (i + 1) + " of the trace line"));
            gridPane.add(label, 0, row);
            gridPane.add(new Label(typeName(segment) + (segment.getId() != null ? " «" + segment.getId() + "»" : "")), 1, row);

            label = new Label("    Length");
            label.setTooltip(new Tooltip("The length of curve no. " + (i + 1)));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, segment.getCurveLength(), false), 3, row++);

            if (segment instanceof Line3DT line) {
                label = new Label("    Start Point");
                label.setTooltip(new Tooltip("The start point of line no. " + (i + 1)));
                gridPane.add(label, 0, row);
                gridPane.add(createOrRebind(null, line.getStartPoint(), true), 1, row);

                label = new Label("    End Point");
                label.setTooltip(new Tooltip("The end point of line no. " + (i + 1)));
                gridPane.add(label, 2, row);
                gridPane.add(createOrRebind(null, line.getEndPoint(), true), 3, row++);
            }
        }
        return row;
    }

    private int addPositioning(int row, List<Inclination> inclinations) {
        if (inclinations == null || inclinations.isEmpty()) {
            return row;
        }
        addSectionTitle(gridPane, row++, "Positioning");

        for (int i = 0; i < inclinations.size(); i++) {
            final Inclination inclination = inclinations.get(i);

            var label = new Label("Inclination " + (i + 1));
            label.setTooltip(new Tooltip("The pillar's inclination no. " + (i + 1)));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, inclination.getPosition(), true), 1, row++, 3, 1);

            label = new Label("    Flange Direction no. " + (i + 1));
            label.setTooltip(new Tooltip("The flange direction for inclination no. " + (i + 1)));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, inclination.getFlangeDirection(), true), 1, row);

            label = new Label("    Web Direction  no. " + (i + 1));
            label.setTooltip(new Tooltip("The web direction for inclination no. " + (i + 1)));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, inclination.getWebDirection(), true), 3, row++);
        }
        return row;
    }

    private int addLimits(int row, PillarT pillar) {
        if (pillar.getLimitedBy() == null || pillar.getLimitedBy().getFreeEdgeCurve3DsAndBoundedReves() == null
                || pillar.getLimitedBy().getFreeEdgeCurve3DsAndBoundedReves().isEmpty()) {
            return row;
        }
        addSectionTitle(gridPane, row++, "Limits");
        return addEntries(row, pillar.getLimitedBy().getFreeEdgeCurve3DsAndBoundedReves(), "Limit");
    }

    private int addHoles(int row, PillarT pillar) {
        if (pillar.getCutBy() == null || pillar.getCutBy().getHole2DContoursAndInnerContours() == null
                || pillar.getCutBy().getHole2DContoursAndInnerContours().isEmpty()) {
            return row;
        }
        addSectionTitle(gridPane, row++, "Holes");
        return addEntries(row, pillar.getCutBy().getHole2DContoursAndInnerContours(), "Hole");
    }

    /**
     * One row per entry, showing its type and a link to the referenced object or its id.
     */
    private int addEntries(int row, List<?> entries, String entryName) {
        for (int i = 0; i < entries.size(); i++) {
            Object entry = entries.get(i);
            final String type = typeName(entry);
            if (entry instanceof JAXBElement<?> element) {
                entry = element.getValue();
            }

            var label = new Label(entryName + " " + (i + 1));
            label.setTooltip(new Tooltip(entryName + " no. " + (i + 1) + " of type " + type));
            gridPane.add(label, 0, row);

            Node value;
            if (entry instanceof ReferenceBaseTImpl ref) {
                value = createReferenceNode(ref, type);
            } else if (entry instanceof IdBaseT idBase && idBase.getId() != null) {
                value = new Label(type + " «" + idBase.getId() + "»");
            } else {
                value = new Label(type);
            }
            gridPane.add(value, 1, row++, 3, 1);
        }
        return row;
    }

    private int addPenetrations(int row, List<Penetration> penetrations) {
        if (penetrations == null || penetrations.isEmpty()) {
            return row;
        }
        addSectionTitle(gridPane, row++, "Penetrations");

        for (int i = 0; i < penetrations.size(); i++) {
            final Penetration penetration = penetrations.get(i);

            var label = new Label("Penetration " + (i + 1));
            label.setTooltip(new Tooltip("The pillar's penetration no. " + (i + 1)));
            gridPane.add(label, 0, row);
            gridPane.add(new Label(penetration.getId() != null ? "Penetration «" + penetration.getId() + "»" : "Penetration"), 1, row);

            label = new Label("    Tightness");
            label.setTooltip(new Tooltip("The tightness of penetration no. " + (i + 1)));
            gridPane.add(label, 2, row);
            gridPane.add(readOnlyText(penetration.getTightness()), 3, row++);
        }
        return row;
    }

    private int addExternalGeometry(int row, ExternalGeometryRef externalGeometryRef) {
        if (externalGeometryRef == null || !isInSchema(StructurePartT.class, "externalGeometryRef")) {
            return row;
        }
        addSectionTitle(gridPane, row++, "External Geometry");

        var label = new Label("Reference");
        label.setTooltip(new Tooltip("The reference to the external geometry"));
        gridPane.add(label, 0, row);
        gridPane.add(readOnlyText(externalGeometryRef.getExternalRef()), 1, row);

        label = new Label("Format");
        label.setTooltip(new Tooltip("The format of the external geometry"));
        gridPane.add(label, 2, row);
        gridPane.add(readOnlyText(externalGeometryRef.getGeometryFormat()), 3, row++);
        return row;
    }

    private int addWarning(int row, String text) {
        var warning = new atlantafx.base.controls.Message("Warning", text, new FontIcon(MaterialDesignA.ALERT));
        warning.getStyleClass().add(Styles.WARNING);
        gridPane.add(warning, 0, row++, 4, 1);
        LOG.warn("pillar {} ({}): {}", getObject().getId(), getObject().getGUIDRef(), text);
        return row;
    }

    private static TextField readOnlyText(Object value) {
        var textField = new TextField(value != null ? value.toString() : "");
        textField.setEditable(false);
        return textField;
    }

    /**
     * The OCX type name of an entry: the element name of a JAXBElement, else the class name without the "T" suffix.
     */
    private static String typeName(Object entry) {
        if (entry instanceof JAXBElement<?> element) {
            return element.getName().getLocalPart();
        }
        var name = entry.getClass().getSimpleName();
        return name.length() > 1 && name.endsWith("T") ? name.substring(0, name.length() - 1) : name;
    }
}
