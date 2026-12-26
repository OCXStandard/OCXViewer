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

import com.pty4j.PtyProcess;
import com.pty4j.PtyProcessBuilder;
import com.pty4j.WinSize;
import com.techsenger.jeditermfx.core.ProcessTtyConnector;
import com.techsenger.jeditermfx.core.TtyConnector;
import com.techsenger.jeditermfx.core.util.TermSize;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * A program running on a pseudo terminal.
 *
 * @author Carsten Zerbst
 */
public final class ClaudeSession {

    /** A program ending with an error within this time did not start properly. */
    public static final Duration START_PHASE = Duration.ofSeconds(10);

    private static final Logger LOG = LogManager.getLogger(ClaudeSession.class);

    private final PtyProcess process;
    private final CompletableFuture<Exit> exit = new CompletableFuture<>();
    private volatile boolean terminated;
    private final Runnable end = this::terminate;

    /**
     * How a program ended.
     *
     * @param code       the exit code
     * @param runtime    how long it ran
     * @param terminated true if the application ended it
     */
    public record Exit(int code, Duration runtime, boolean terminated) {

        /**
         * @return why the start has to be reported as failed, or empty for a normal end
         */
        public Optional<String> startFailure() {
            if (terminated || code == 0 || runtime.compareTo(START_PHASE) > 0) {
                return Optional.empty();
            }
            return Optional.of("Claude ended with exit code " + code + " right after the start. "
                    + "The terminal may show more.");
        }
    }

    private ClaudeSession(PtyProcess process) {
        this.process = process;
        long started = System.nanoTime();
        ClaudeProcesses.add(end);
        var watcher = new Thread(() -> {
            try {
                int code = process.waitFor();
                ClaudeProcesses.remove(end);
                exit.complete(new Exit(code, Duration.ofNanos(System.nanoTime() - started), terminated));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "claude-exit");
        watcher.setDaemon(true);
        watcher.start();
    }

    /**
     * Start a program.
     *
     * @param command     the command line
     * @param folder      its working directory
     * @param environment its environment
     * @return the running session
     * @throws IOException if the program cannot be launched
     */
    public static ClaudeSession start(List<String> command, Path folder, Map<String, String> environment)
            throws IOException {
        try {
            var process = new PtyProcessBuilder(command.toArray(String[]::new))
                    .setDirectory(folder.toString())
                    .setEnvironment(environment)
                    .setInitialColumns(100)
                    .setInitialRows(30)
                    .start();
            return new ClaudeSession(process);
        } catch (RuntimeException | LinkageError e) {
            // e.g. the native part of the pseudo terminal cannot be loaded
            throw new IOException(e.getMessage(), e);
        }
    }

    /** @return completed when the program has ended, on a background thread */
    public CompletableFuture<Exit> exit() {
        return exit;
    }

    public boolean isRunning() {
        return process.isAlive();
    }

    /** @return the connection between the terminal and the program */
    public TtyConnector connector() {
        return new ProcessTtyConnector(process, StandardCharsets.UTF_8) {
            private final ControlSequenceFilter filter = new ControlSequenceFilter(super::read);

            @Override
            public int read(char[] buffer, int offset, int length) throws IOException {
                return filter.read(buffer, offset, length);
            }

            @Override
            public boolean ready() throws IOException {
                return filter.hasBuffered() || super.ready();
            }

            @Override
            public String getName() {
                return "Claude";
            }

            @Override
            public void resize(TermSize size) {
                if (process.isAlive()) {
                    process.setWinSize(new WinSize(size.getColumns(), size.getRows()));
                }
            }
        };
    }

    /**
     * Ask Claude to end by entering {@code /exit} in its terminal, and end it by force if it does not.
     *
     * @param patience how long to wait for Claude to end by itself
     * @return completed when the program has ended or was killed, on a background thread
     */
    public CompletableFuture<Void> quit(Duration patience) {
        var done = new CompletableFuture<Void>();
        if (!process.isAlive()) {
            done.complete(null);
            return done;
        }
        terminated = true;
        // typing may block if the program does not read, so it must not delay the time limit
        daemon("claude-type-exit", () -> {
            try {
                // Ctrl+C interrupts an answer and clears what was typed, which "/exit" would be appended to
                type("\u0003", 500);
                // Enter separately, text arriving at once is taken as pasted
                type("/exit", 300);
                type("\r", 0);
            } catch (IOException e) {
                LOG.debug("failed to enter /exit", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        daemon("claude-quit", () -> {
            try {
                exit.get(patience.toMillis(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                LOG.warn("Claude did not end within {} s after /exit", patience.toSeconds());
            } catch (ExecutionException e) {
                LOG.warn("failed to wait for Claude", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            terminate();
            done.complete(null);
        });
        return done;
    }

    private void type(String keys, long pause) throws IOException, InterruptedException {
        var input = process.getOutputStream();
        input.write(keys.getBytes(StandardCharsets.UTF_8));
        input.flush();
        Thread.sleep(pause);
    }

    private static void daemon(String name, Runnable task) {
        var thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    /** End the program and the processes it started. Returns when it has ended or was killed. */
    public synchronized void terminate() {
        if (!process.isAlive()) {
            return;
        }
        terminated = true;
        var children = ProcessHandle.of(process.pid()).map(p -> p.descendants().toList()).orElse(List.of());
        process.destroy();
        try {
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                LOG.warn("Claude did not end, killing it");
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
        }
        children.forEach(child -> {
            child.destroy();
            try {
                child.onExit().get(500, TimeUnit.MILLISECONDS);
            } catch (ExecutionException | TimeoutException e) {
                child.destroyForcibly();
            } catch (InterruptedException e) {
                child.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        });
    }
}
