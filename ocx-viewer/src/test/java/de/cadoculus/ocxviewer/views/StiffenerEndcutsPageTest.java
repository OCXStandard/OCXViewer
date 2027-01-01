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

import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Stiffener;
import org.ocx_schema.v3x.Vessel;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StiffenerEndcutsPageTest {

    private static Vessel vessel;

    @BeforeAll
    static void setUp() throws Exception {
        vessel = (Vessel) new OCXParser(new File("data/Endcut/endcuts_v330.3docx")).parse().ocx().getForm().getValue();
    }

    /** The texts below a node, including the content of tabs and scroll panes which are not yet shown. */
    private static List<String> texts(Node node, List<String> found) {
        if (node instanceof Labeled labeled && labeled.getText() != null) {
            found.add(labeled.getText());
        } else if (node instanceof TextInputControl input) {
            found.add(input.getText());
        } else if (node instanceof atlantafx.base.controls.Message message) {
            found.add(message.getDescription());
        } else if (node instanceof ScrollPane scrollPane) {
            texts(scrollPane.getContent(), found);
        } else if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> texts(child, found));
        }
        return found;
    }

    private static List<String> column(StiffenerEndcutsPage page, int number) {
        var tabs = (TabPane) page.getCenter();
        var content = (ScrollPane) tabs.getTabs().get(1).getContent();
        return texts(((Parent) content.getContent()).getChildrenUnmodifiable().get(number), new ArrayList<>());
    }

    private static Page parent() {
        return new AbstractDataViewPage("Stiffener") {
        };
    }

    @Test
    void breadcrumbsTabsAndColumns() {
        FxToolkit.assumeStarted();
        var stiffener = (Stiffener) vessel.getStiffeners().getFirst();
        FxToolkit.runAndWait(() -> {
            var page = new StiffenerEndcutsPage(stiffener, parent());
            assertEquals(List.of("Stiffener", "Endcuts"),
                    page.getBreadcrumbs().stream().map(BreadcrumbRecord::name).toList());
            var tabs = (TabPane) page.getCenter();
            assertEquals(List.of("Sketch", "Dimensions"), tabs.getTabs().stream().map(Tab::getText).toList());

            var first = column(page, 0);
            assertTrue(first.containsAll(List.of("Endcut1", "EC_FULL", "Feature Cope 1 Radius",
                    "Feature Cope 2 Radius")), first.toString());
            assertTrue(first.indexOf("Cutback Distance") < first.indexOf("Web Cutback Angle"));
            assertTrue(column(page, 1).containsAll(List.of("Endcut2", "EC_MINIMAL")));
        });
        // navigation creates sub pages with the only public constructor, from the object and the parent
        assertEquals(1, StiffenerEndcutsPage.class.getConstructors().length);
    }

    @Test
    void aMissingEndAndWarnings() {
        FxToolkit.assumeStarted();
        var stiffener = (Stiffener) vessel.getStiffeners().get(1);
        FxToolkit.runAndWait(() -> {
            var page = new StiffenerEndcutsPage(stiffener, parent());
            var second = column(page, 1);
            assertTrue(second.contains("No end cut defined."), second.toString());
        });
    }

    @Test
    void theStiffenerPageLinksToTheEndcuts() {
        FxToolkit.assumeStarted();
        var stiffener = (Stiffener) vessel.getStiffeners().getFirst();
        var events = new ArrayList<SelectionEvent>();
        DefaultEventBus.getInstance().subscribe(SelectionEvent.class, events::add);
        FxToolkit.runAndWait(() -> {
            var page = new StiffenerPage(stiffener, parent());
            var grid = (Parent) ((ScrollPane) page.getCenter()).getContent();
            // the link stands beside the section title, both in one box
            var endCutLinks = grid.getChildrenUnmodifiable().stream()
                    .flatMap(node -> node instanceof javafx.scene.layout.HBox box
                            ? box.getChildren().stream() : java.util.stream.Stream.of(node))
                    .filter(node -> node instanceof Hyperlink link && link.getText().contains("Endcut"))
                    .map(Hyperlink.class::cast)
                    .toList();
            assertEquals(List.of("Endcut Sketch And Dimension"), endCutLinks.stream().map(Hyperlink::getText).toList());
            endCutLinks.getFirst().fire();
        });
        // the bus may deliver on the JavaFX thread
        FxToolkit.runAndWait(() -> { });
        var target = events.getLast().getBreadcrumbs().getLast();
        assertEquals(StiffenerEndcutsPage.class, target.pageClazz());
        assertSame(stiffener, target.object());
    }
}
