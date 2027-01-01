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

import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.ocx_schema.v3x.ConnectionConfigurationT;
import org.ocx_schema.v3x.Point3DT;
import oasis.unitsml.Unit;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * The table of the connection configurations of a stiffener or pillar, one row per configuration.
 *
 * @author Carsten Zerbst
 */
final class ConnectionConfigurationTable {

    /** A reference and the type of object it points to, e.g. "Bracket". */
    record Reference(String type, ReferenceBaseTImpl ref) {
    }

    /** The content of one row. Empty strings and lists stand for values which are not given. */
    record Row(String id, String name, String position, String type, List<Reference> brackets,
               List<Reference> webStiffeners, List<Reference> connected) {
    }

    private ConnectionConfigurationTable() {
    }

    /**
     * @param configurations  the configurations to show
     * @param referenceNode   creates the link to a referenced object of the given type
     * @return the table
     */
    static LinkTable create(List<? extends ConnectionConfigurationT> configurations,
                            BiFunction<ReferenceBaseTImpl, String, Node> referenceNode) {
        var table = new LinkTable("Id", "Name", "Position", "Type", "Brackets", "Web Stiffener", "Connected");
        for (var configuration : configurations) {
            var row = row(configuration);
            table.addRow(List.of(new Label(row.id()), new Label(row.name()), new Label(row.position()),
                    new Label(row.type()), links(row.brackets(), referenceNode),
                    links(row.webStiffeners(), referenceNode), links(row.connected(), referenceNode)));
        }
        return table;
    }

    private static Node links(List<Reference> references, BiFunction<ReferenceBaseTImpl, String, Node> referenceNode) {
        var box = new VBox(2);
        references.forEach(r -> box.getChildren().add(referenceNode.apply(r.ref(), r.type())));
        return box;
    }

    static Row row(ConnectionConfigurationT configuration) {
        var type = "";
        var brackets = new ArrayList<Reference>();
        var webStiffeners = new ArrayList<Reference>();
        var connected = new ArrayList<Reference>();

        if (configuration.getSingleBracket() != null) {
            type = "Single Bracket";
            add(brackets, "Bracket", configuration.getSingleBracket().getConnectedBracketRef());
        } else if (configuration.getDoubleBracket() != null) {
            type = "Double Bracket";
            configuration.getDoubleBracket().getConnectedBracketReves().forEach(r -> add(brackets, "Bracket", r));
        } else if (configuration.getWebStiffener() != null) {
            type = "Web Stiffener";
            add(webStiffeners, "Stiffener", configuration.getWebStiffener().getWebStiffenerRef());
        } else if (configuration.getWebStiffenerWithSingleBracket() != null) {
            type = "Web Stiffener with Single Bracket";
            var choice = configuration.getWebStiffenerWithSingleBracket();
            add(brackets, "Bracket", choice.getConnectedBracketRef());
            add(webStiffeners, "Stiffener", choice.getWebStiffenerRef());
        } else if (configuration.getWebStiffenerWithDoubleBracket() != null) {
            type = "Web Stiffener with Double Bracket";
            var choice = configuration.getWebStiffenerWithDoubleBracket();
            choice.getConnectedBracketReves().forEach(r -> add(brackets, "Bracket", r));
            add(webStiffeners, "Stiffener", choice.getWebStiffenerRef());
        }
        add(connected, "Plate", configuration.getPlateRef());
        add(connected, "Pillar", configuration.getPillarRef());
        add(connected, "Stiffener", configuration.getStiffenerRef());
        add(connected, "Bracket", configuration.getBracketRef());

        return new Row(text(configuration.getId()), text(configuration.getName()),
                position(configuration.getPoint3D()), type, brackets, webStiffeners, connected);
    }

    private static void add(List<Reference> references, String type, Object ref) {
        if (ref instanceof ReferenceBaseTImpl reference) {
            references.add(new Reference(type, reference));
        }
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    /** The coordinates with the name of their unit, empty if there is no point. */
    static String position(Point3DT point) {
        if (point == null || point.getCoordinates() == null || point.getCoordinates().size() != 3) {
            return "";
        }
        var format = new DecimalFormat("0.####");
        var c = point.getCoordinates();
        var unit = point.getUnit() instanceof Unit u ? " [" + AbstractDataViewPage.getUnitNameOrFallback(u) + "]" : "";
        return "(%s, %s, %s)%s".formatted(format.format(c.get(0)), format.format(c.get(1)), format.format(c.get(2)), unit);
    }
}
