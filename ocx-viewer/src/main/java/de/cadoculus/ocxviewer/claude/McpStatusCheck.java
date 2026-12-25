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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Asks Claude Code whether it can connect to the application's MCP server, with the configuration of the
 * project folder. This makes no model request.
 *
 * @author Carsten Zerbst
 */
public final class McpStatusCheck {

    public static final Duration TIMEOUT = Duration.ofSeconds(30);

    /**
     * @param connected true if Claude Code reports a connection
     * @param message   what Claude Code reported
     */
    public record Result(boolean connected, String message) {
    }

    private McpStatusCheck() {
    }

    /**
     * Run {@code claude mcp get ocxviewer} in the project folder.
     *
     * @param program     the Claude program
     * @param folder      the project folder
     * @param environment the environment of the process
     * @param timeout     how long to wait for the answer
     * @param started     receives the process, so that it can be ended with {@link #kill(Process)}
     * @return the result, a failed one if the check itself could not be done
     */
    public static Result run(Path program, Path folder, Map<String, String> environment, Duration timeout,
                             Consumer<Process> started) {
        Path output = null;
        Runnable end = null;
        try {
            output = Files.createTempFile("ocxviewer-mcp-status", ".txt");
            var builder = new ProcessBuilder(ClaudeProgram.command(program, "mcp", "get", ClaudeProject.SERVER))
                    .directory(folder.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(output.toFile());
            builder.environment().clear();
            builder.environment().putAll(environment);
            var process = builder.start();
            end = () -> kill(process);
            ClaudeProcesses.add(end);
            started.accept(process);
            process.getOutputStream().close();
            try {
                if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                    kill(process);
                    return new Result(false,
                            "The check did not finish within " + timeout.toSeconds() + " seconds.");
                }
            } catch (InterruptedException e) {
                process.destroyForcibly();
                Thread.currentThread().interrupt();
                return new Result(false, "The check was interrupted.");
            }
            return parse(new String(Files.readAllBytes(output), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return new Result(false, "The check could not be run: " + e.getMessage());
        } finally {
            if (end != null) {
                ClaudeProcesses.remove(end);
            }
            if (output != null) {
                output.toFile().delete();
            }
        }
    }

    /** End a check which is still running, with the processes it started. */
    public static void kill(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    /**
     * Read the output of {@code claude mcp get}. Its exit code does not tell whether the server is reachable.
     *
     * @param output what the command printed
     * @return connected if the status line carries a check mark, otherwise the status and issue lines, or the
     * whole output if there are none
     */
    public static Result parse(String output) {
        var text = output.replaceAll("\u001B\\[[0-9;?]*[A-Za-z]", "").strip();
        var reported = new ArrayList<String>();
        for (var line : text.lines().map(String::strip).toList()) {
            if (line.startsWith("Status:")) {
                if (line.contains("\u2714")) {
                    return new Result(true, line);
                }
                reported.add(line);
            } else if (line.startsWith("Issue:")) {
                reported.add(line);
            }
        }
        if (!reported.isEmpty()) {
            return new Result(false, String.join(System.lineSeparator(), reported));
        }
        return new Result(false, text.isEmpty() ? "Claude Code did not report a status." : text);
    }
}
