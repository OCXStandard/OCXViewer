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
import de.cadoculus.ocxviewer.event.NavigationEvent;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the selection of the navigation tree.
 *
 * @author Carsten Zerbst
 */
class PageTreeTest {

    @Test
    void theClaudeEntryIsAnActionAndKeepsTheSelection() {
        FxToolkit.assumeStarted();
        var tree = new AtomicReference<PageTree>();
        var opened = new AtomicInteger();
        List<Object> navigated = new ArrayList<>();
        FxToolkit.runAndWait(() -> {
            tree.set(new PageTree());
            tree.get().setOnClaude(opened::incrementAndGet);
            tree.get().selectPage(StiffenersPage.class);
            DefaultEventBus.getInstance().subscribe(NavigationEvent.class, event -> navigated.add(event.getPage()));
            tree.get().selectPage(ClaudeEntry.class);
        });
        // the selection is restored after the selection has been reported
        FxToolkit.runAndWait(() -> {
        });

        FxToolkit.runAndWait(() -> assertEquals("Stiffeners",
                tree.get().getSelectionModel().getSelectedItem().getValue().title()));
        assertEquals(1, opened.get());
        assertEquals(List.of(), navigated);

        FxToolkit.runAndWait(() -> tree.get().showSelection(PanelsPage.class));
        assertEquals(List.of(), navigated, "showing the selection does not navigate");
    }

    @Test
    void pagesAreFoundByTitle() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var tree = new PageTree();
            assertEquals(StiffenersPage.class, tree.pageClassOf("stiffeners"));
            assertThrows(IllegalArgumentException.class, () -> tree.pageClassOf("Claude"));
            assertThrows(IllegalArgumentException.class, () -> tree.pageClassOf("Hull Structure"));
        });
    }
}
