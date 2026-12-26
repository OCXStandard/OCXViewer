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
package de.cadoculus.ocxviewer.ui;

import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.application.Platform;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the hand over from the server thread to the JavaFX thread.
 *
 * @author Carsten Zerbst
 */
class FxPageNavigatorTest {

    @Test
    void aCallFromABackgroundThreadRunsOnTheFxThread() {
        FxToolkit.assumeStarted();
        var onFxThread = new AtomicBoolean();
        var navigator = new FxPageNavigator((model, nodeId, page) -> {
            onFxThread.set(Platform.isFxApplicationThread());
            return page;
        });

        assertFalse(Platform.isFxApplicationThread());
        assertEquals("Header", navigator.open(null, null, "Header"));
        assertTrue(onFxThread.get());
    }

    @Test
    void errorsReachTheCaller() {
        var navigator = new FxPageNavigator((model, nodeId, page) -> {
            throw new IllegalArgumentException("no such page");
        }, Duration.ofSeconds(1), Runnable::run);

        var error = assertThrows(IllegalArgumentException.class, () -> navigator.open(null, null, "x"));
        assertEquals("no such page", error.getMessage());
    }

    @Test
    void aBusyViewerGivesUpAndDoesNotOpenThePageLater() {
        var queued = new ArrayList<Runnable>();
        var opened = new AtomicBoolean();
        var navigator = new FxPageNavigator((model, nodeId, page) -> {
            opened.set(true);
            return page;
        }, Duration.ofMillis(50), queued::add);

        var error = assertThrows(IllegalStateException.class, () -> navigator.open(null, null, "Header"));
        assertTrue(error.getMessage().contains("busy"), error.getMessage());

        queued.forEach(Runnable::run);
        assertFalse(opened.get());
    }
}
