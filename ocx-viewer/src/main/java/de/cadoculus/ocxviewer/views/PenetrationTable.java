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
import de.cadoculus.ocxviewer.geom.StiffenerEndCutGeometry;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.Penetration;
import org.ocx_schema.v3x.QuantityT;
import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The table of the penetrations of a stiffener or pillar, one row per penetration, with a search field.
 *
 * @author Carsten Zerbst
 */
final class PenetrationTable {

    static final double ROW_HEIGHT = 40;
    /** More rows are reached by scrolling the table. */
    private static final int MAX_ROWS = 12;

    private PenetrationTable() {
    }

    /**
     * @param penetrations  the penetrations to show
     * @param link          creates the link to the page of a penetration
     * @param referenceNode creates the link to a referenced object of the given type
     * @return the search field and the table
     */
    static VBox create(List<Penetration> penetrations, Function<Penetration, Node> link,
                       BiFunction<ReferenceBaseTImpl, String, Node> referenceNode) {
        return searchable(penetrations, "search Penetration by name",
                (penetration, wanted) -> contains(penetration.getName(), wanted)
                        || contains(penetration.getId(), wanted),
                List.of(
                        nodeColumn("ID", Penetration::getId, p -> withText(link.apply(p), p.getId())),
                        column("Name", Penetration::getName),
                        column("Position", p -> ConnectionConfigurationTable.position(p.getPoint3D())),
                        nodeColumn("Plate", p -> plateId(p.getPlateRef()),
                                p -> withText(referenceNode.apply(p.getPlateRef(), "Plate"), plateId(p.getPlateRef()))),
                        column("Tightness", p -> text(p.getTightness())),
                        column("Slot", p -> p.getSlotParameters() == null ? null
                                : text(p.getSlotParameters().getSlotType())),
                        column("Asym.", p -> p.getSlotParameters() == null ? null
                                : p.getSlotParameters().isAsymmetric() ? "yes" : "no"),
                        quantityColumn("H [mm]", p -> p.getSlotParameters() == null ? null
                                : p.getSlotParameters().getHeight()),
                        quantityColumn("W [mm]", p -> p.getSlotParameters() == null ? null
                                : p.getSlotParameters().getWidth())),
                // wide enough that at the smallest window only names are cut off
                new int[]{80, 70, 144, 52, 80, 56, 54, 62, 68});
    }

    /**
     * A table with a search field above it, as high as its rows.
     *
     * @param items   the rows
     * @param prompt  the text of the empty search field
     * @param matches whether a row contains the searched text
     * @param columns the columns
     * @param widths  the smallest width of each column
     */
    static <T> VBox searchable(List<T> items, String prompt, BiPredicate<T, String> matches,
                               List<TableColumn<T, ?>> columns, int[] widths) {
        var filtered = new FilteredList<>(FXCollections.observableArrayList(items));
        var sorted = new SortedList<>(filtered);

        var filterText = new CustomTextField();
        filterText.setLeft(new FontIcon(MaterialDesignT.TABLE_SEARCH));
        filterText.setPrefWidth(100);
        filterText.setPadding(new Insets(10, 0, 10, 0));
        filterText.setPromptText(prompt);
        filterText.textProperty().addListener((observable, oldValue, newValue) ->
                filtered.setPredicate(item -> newValue == null || newValue.isEmpty() || matches.test(item, newValue)));

        var table = new TableView<>(sorted);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.getColumns().setAll(columns);
        for (int i = 0; i < widths.length; i++) {
            columns.get(i).setMinWidth(widths[i]);
            columns.get(i).setPrefWidth(widths[i]);
        }
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(ROW_HEIGHT);
        // as high as its rows, plus the header
        var height = (Math.min(items.size(), MAX_ROWS) + 1) * ROW_HEIGHT + 2;
        table.setMinHeight(height);
        table.setPrefHeight(height);
        table.setMaxHeight(height);
        table.setMaxWidth(Double.MAX_VALUE);

        var box = new VBox(filterText, table);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    static boolean contains(String text, String wanted) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(wanted.toLowerCase(Locale.ROOT));
    }

    /** The column says what a link leads to, so the ID is enough; warnings keep their text. */
    static Node withText(Node node, String text) {
        if (node instanceof Hyperlink link && text != null) {
            link.setText(text);
        }
        return node;
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    private static String plateId(ReferenceBaseTImpl ref) {
        if (ref == null) {
            return null;
        }
        var target = ref.getLocalRef() instanceof org.ocx_schema.v3x.IdBaseT local ? local : ref.getReferenced();
        return target instanceof org.ocx_schema.v3x.IdBaseT element ? element.getId() : null;
    }

    static <T> TableColumn<T, String> column(String title, Function<T, String> value) {
        var column = new TableColumn<T, String>(title);
        column.setCellValueFactory(c -> new SimpleObjectProperty<>(value.apply(c.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTooltip(empty || item == null ? null : new Tooltip(item));
                setAlignment(Pos.CENTER_LEFT);
            }
        });
        return column;
    }

    /** A column showing a node per penetration, e.g. a link or a warning, sorted by the given text. */
    static <T> TableColumn<T, T> nodeColumn(String title, Function<T, String> key, Function<T, Node> node) {
        var column = new TableColumn<T, T>(title);
        column.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        column.setComparator(java.util.Comparator.comparing(key,
                java.util.Comparator.nullsLast(java.util.Comparator.<String>naturalOrder())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                var content = empty || item == null ? null : node.apply(item);
                setGraphic(content);
                // a narrow column cuts a warning off
                setTooltip(content instanceof Labeled labeled ? new Tooltip(labeled.getText()) : null);
                setAlignment(Pos.CENTER_LEFT);
            }
        });
        return column;
    }

    static <T> TableColumn<T, Double> quantityColumn(String title, Function<T, QuantityT> value) {
        var column = new TableColumn<T, Double>(title);
        column.setCellValueFactory(c -> new SimpleObjectProperty<>(
                StiffenerEndCutGeometry.length(value.apply(c.getValue()))));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null || item.isNaN() ? null : number(item));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        return column;
    }

    private static String format(double millimetres) {
        return Double.isNaN(millimetres) ? "" : number(millimetres) + " mm";
    }

    private static String number(double value) {
        return new DecimalFormat("0.##").format(value);
    }

    static String millimetres(QuantityT quantity) {
        return format(StiffenerEndCutGeometry.length(quantity));
    }
}
