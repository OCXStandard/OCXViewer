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
package de.cadoculus.ocxviewer.claude;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The running Claude processes. A shutdown hook of the Java virtual machine ends those still running, so none is
 * left behind however the application ends, except when the virtual machine itself is killed.
 *
 * @author Carsten Zerbst
 */
final class ClaudeProcesses {

    private static final Set<Runnable> RUNNING = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(ClaudeProcesses::endAll, "claude-shutdown"));
    }

    private ClaudeProcesses() {
    }

    /** @param end ends a process which was started */
    static void add(Runnable end) {
        RUNNING.add(end);
    }

    /** @param end as given to {@link #add(Runnable)}, its process has ended */
    static void remove(Runnable end) {
        RUNNING.remove(end);
    }

    /** End all processes still running. */
    static void endAll() {
        RUNNING.forEach(Runnable::run);
    }
}
