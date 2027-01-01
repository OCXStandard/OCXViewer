/*
 * Copyright 2027 Carsten Zerbst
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

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * A search which runs at most once, in the background, the first time it is asked for. All methods and callbacks
 * belong to the FX thread.
 *
 * @author Carsten Zerbst
 */
final class LazySearch<T> {

    enum State {NOT_STARTED, RUNNING, DONE}

    private static final Executor BACKGROUND = task -> {
        var thread = new Thread(task, "plate-search");
        thread.setDaemon(true);
        thread.start();
    };

    private final Callable<T> search;
    private final Consumer<Boolean> busy;
    private final Consumer<T> found;
    private final Consumer<Throwable> failed;
    private State state = State.NOT_STARTED;

    /**
     * @param search runs off the FX thread and must only read
     * @param busy   true when the search starts, false when it ends
     * @param found  receives the result
     * @param failed receives the failure
     */
    LazySearch(Callable<T> search, Consumer<Boolean> busy, Consumer<T> found, Consumer<Throwable> failed) {
        this.search = search;
        this.busy = busy;
        this.found = found;
        this.failed = failed;
    }

    State state() {
        return state;
    }

    /** Start the search, does nothing if it is running or has run. */
    void request() {
        if (state != State.NOT_STARTED) {
            return;
        }
        state = State.RUNNING;
        busy.accept(true);
        var task = new Task<T>() {
            @Override
            protected T call() throws Exception {
                return search.call();
            }
        };
        task.setOnSucceeded(event -> {
            state = State.DONE;
            busy.accept(false);
            found.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            state = State.DONE;
            busy.accept(false);
            failed.accept(task.getException());
        });
        BACKGROUND.execute(task);
    }
}
