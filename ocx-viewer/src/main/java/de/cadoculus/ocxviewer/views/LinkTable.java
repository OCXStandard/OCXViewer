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
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;

import java.util.List;

/**
 * A small table inside a data page: a header row and one row of arbitrary nodes per entry, e.g. with links. Other
 * than a TableView it takes the height its content needs, so the page around it scrolls.
 *
 * @author Carsten Zerbst
 */
class LinkTable extends GridPane {

    private int rows = 1;

    LinkTable(String... headers) {
        setHgap(16);
        setVgap(6);
        for (int column = 0; column < headers.length; column++) {
            var header = new Label(headers[column]);
            header.getStyleClass().add(Styles.TEXT_BOLD);
            header.setMinWidth(USE_PREF_SIZE);
            add(header, column, 0);
        }
    }

    /** Add a row, a null cell stays empty. */
    void addRow(List<? extends Node> cells) {
        for (int column = 0; column < cells.size(); column++) {
            if (cells.get(column) != null) {
                keepReadable(cells.get(column));
                add(cells.get(column), column, rows);
            }
        }
        rows++;
    }

    /** A column must not cut off its content, only a long warning is wrapped instead. */
    private static void keepReadable(Node cell) {
        if (cell instanceof Label label && label.getStyleClass().contains(Styles.WARNING)) {
            label.setWrapText(true);
            label.setPrefWidth(180);
            label.setMinWidth(180);
        } else if (cell instanceof Region region) {
            region.setMinWidth(USE_PREF_SIZE);
        }
    }
}
