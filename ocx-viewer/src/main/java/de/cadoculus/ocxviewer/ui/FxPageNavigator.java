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

import de.cadoculus.ocxviewer.mcp.ModelGraph;
import de.cadoculus.ocxviewer.mcp.PageNavigator;
import javafx.application.Platform;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Hands a request of an MCP client from the server thread to the JavaFX thread and waits for the outcome. A request
 * which the JavaFX thread did not start within the time limit is given up and never executed.
 *
 * @author Carsten Zerbst
 */
public final class FxPageNavigator implements PageNavigator {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final PageNavigator onFxThread;
    private final Duration timeout;
    private final Executor fxThread;

    /** @param onFxThread opens the page, it is called on the JavaFX thread */
    public FxPageNavigator(PageNavigator onFxThread) {
        this(onFxThread, TIMEOUT, Platform::runLater);
    }

    FxPageNavigator(PageNavigator onFxThread, Duration timeout, Executor fxThread) {
        this.onFxThread = onFxThread;
        this.timeout = timeout;
        this.fxThread = fxThread;
    }

    @Override
    public String open(ModelGraph model, String nodeId, String page) {
        var claimed = new AtomicBoolean();
        var result = new CompletableFuture<String>();
        fxThread.execute(() -> {
            if (!claimed.compareAndSet(false, true)) {
                return;
            }
            try {
                result.complete(onFxThread.open(model, nodeId, page));
            } catch (Throwable e) {
                result.completeExceptionally(e);
            }
        });
        try {
            try {
                return result.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                if (claimed.compareAndSet(false, true)) {
                    throw new IllegalStateException("The viewer is busy, the page was not opened.");
                }
                // already running, so the outcome is still to come
                return result.get();
            }
        } catch (ExecutionException e) {
            if (e.getCause() instanceof IllegalArgumentException cause) {
                throw cause;
            }
            throw new IllegalStateException(e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The request was interrupted.", e);
        }
    }
}
