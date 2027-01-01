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

import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class LazySearchTest {

    @Test
    void searchesOnce() throws Exception {
        FxToolkit.assumeStarted();
        var runs = new AtomicInteger();
        var events = new ArrayList<String>();
        var done = new CountDownLatch(1);
        var search = new LazySearch<>(runs::incrementAndGet, busy -> events.add("busy " + busy), result -> {
            events.add("found " + result);
            done.countDown();
        }, failure -> events.add("failed"));
        assertEquals(LazySearch.State.NOT_STARTED, search.state());
        FxToolkit.runAndWait(() -> {
            search.request();
            search.request();
            assertEquals(LazySearch.State.RUNNING, search.state());
        });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        FxToolkit.runAndWait(search::request);
        assertEquals(1, runs.get());
        assertEquals(LazySearch.State.DONE, search.state());
        assertEquals(List.of("busy true", "busy false", "found 1"), events);
    }

    @Test
    void endsBusyAfterAFailure() throws Exception {
        FxToolkit.assumeStarted();
        var events = new ArrayList<String>();
        var done = new CountDownLatch(1);
        var search = new LazySearch<String>(() -> {
            throw new IllegalStateException("broken");
        }, busy -> events.add("busy " + busy), result -> events.add("found"), failure -> {
            events.add(failure.getMessage());
            done.countDown();
        });
        FxToolkit.runAndWait(search::request);
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(List.of("busy true", "busy false", "broken"), events);
    }
}
