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

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Plate;
import org.ocx_schema.v3x.Vessel;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PlatePageTest {

    private static Plate plate;

    @BeforeAll
    static void setUp() throws Exception {
        var ocx = new OCXParser(new File("data/Penetration/penetrations_v330.3docx")).parse().ocx();
        WorkingContext.getInstance().setOcx(ocx);
        var vessel = (Vessel) ocx.getForm().getValue();
        plate = vessel.getPanels().stream().flatMap(p -> p.getComposedOf().getPlates().stream())
                .filter(p -> !de.cadoculus.ocxviewer.geom.PlatePenetrations.find(vessel, p).isEmpty())
                .findFirst().orElseThrow();
    }

    private static <T> List<T> find(Node node, Class<T> type, List<T> found) {
        if (type.isInstance(node)) {
            found.add(type.cast(node));
        }
        if (node instanceof ScrollPane scroll) {
            find(scroll.getContent(), type, found);
        } else if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> find(child, type, found));
        }
        return found;
    }

    private static TabPane tabs(PlatePage page) {
        return (TabPane) ((GridPane) page.getCenter()).getChildren().stream()
                .filter(TabPane.class::isInstance).findFirst().orElseThrow();
    }

    private static void await(LazySearch<?> search) throws InterruptedException {
        for (int i = 0; i < 1000 && search.state() != LazySearch.State.DONE; i++) {
            Thread.sleep(10);
        }
        assertEquals(LazySearch.State.DONE, search.state());
        // let the callbacks finish
        FxToolkit.runAndWait(() -> {
        });
    }

    private static PlatePage open() {
        var page = new AtomicReference<PlatePage>();
        FxToolkit.runAndWait(() -> page.set(new PlatePage(plate, new AbstractDataViewPage("Parent") {
        })));
        return page.get();
    }

    @Test
    void searchesOnlyWhenATabIsOpened() throws Exception {
        FxToolkit.assumeStarted();
        var page = open();
        assertEquals(List.of("Sketch", "Dimension", "CutBy", "Penetration"),
                tabs(page).getTabs().stream().map(Tab::getText).toList());
        assertEquals(LazySearch.State.NOT_STARTED, page.holeSearch.state());
        assertEquals(LazySearch.State.NOT_STARTED, page.penetrationSearch.state());

        FxToolkit.runAndWait(() -> {
            tabs(page).getSelectionModel().select(2);
            assertEquals(Cursor.WAIT, page.getCursor());
        });
        await(page.holeSearch);
        assertNull(page.getCursor());
        assertEquals(LazySearch.State.NOT_STARTED, page.penetrationSearch.state());
        var holes = tabs(page).getTabs().get(2).getContent();
        assertTrue(find(holes, Label.class, new ArrayList<>()).stream()
                .anyMatch(l -> l.getText().equals("No holes lie on this plate.")));
    }

    @Test
    void sharesThePenetrationSearchBetweenCheckBoxAndTab() throws Exception {
        FxToolkit.assumeStarted();
        var page = open();
        var box = find(tabs(page).getTabs().getFirst().getContent(), CheckBox.class, new ArrayList<>()).stream()
                .filter(c -> c.getText().equals("Draw Penetrations")).findFirst().orElseThrow();
        FxToolkit.runAndWait(() -> box.setSelected(true));
        await(page.penetrationSearch);
        FxToolkit.runAndWait(() -> tabs(page).getSelectionModel().select(3));
        var content = tabs(page).getTabs().get(3).getContent();
        var tables = find(content, TableView.class, new ArrayList<>());
        // one table: searched once
        assertEquals(1, tables.size());
        assertFalse(tables.getFirst().getItems().isEmpty());
    }
}
