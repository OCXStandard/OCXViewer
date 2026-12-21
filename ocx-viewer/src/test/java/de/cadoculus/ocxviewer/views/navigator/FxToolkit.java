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
package de.cadoculus.ocxviewer.views.navigator;

import javafx.application.Platform;
import org.junit.jupiter.api.Assumptions;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Starts the JavaFX toolkit once for tests that need controls or 3D nodes. Without a display the toolkit
 * cannot start; those tests are then skipped.
 */
public final class FxToolkit {

    private static Boolean started;

    private FxToolkit() {
    }

    public static synchronized void assumeStarted() {
        if (started == null) {
            try {
                var latch = new CountDownLatch(1);
                Platform.startup(latch::countDown);
                started = latch.await(10, TimeUnit.SECONDS);
            } catch (IllegalStateException alreadyRunning) {
                started = true;
            } catch (Throwable noDisplay) {
                started = false;
            }
        }
        Assumptions.assumeTrue(started, "JavaFX toolkit not available");
    }

    /** Run on the JavaFX thread and rethrow assertion errors in the test thread. */
    public static void runAndWait(Runnable runnable) {
        var failure = new AtomicReference<Throwable>();
        var latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                latch.countDown();
            }
        });
        try {
            if (!latch.await(30, TimeUnit.SECONDS)) {
                throw new AssertionError("timeout on the JavaFX thread");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
        if (failure.get() instanceof Error error) {
            throw error;
        }
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
