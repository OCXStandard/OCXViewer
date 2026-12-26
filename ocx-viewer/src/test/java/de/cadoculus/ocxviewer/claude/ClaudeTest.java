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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Finding the Claude program, preparing its project folder, the status check and the terminal session. */
class ClaudeTest {

    private static final String URL = "http://127.0.0.1:8766/mcp";

    @TempDir
    Path temp;

    private Path program(Path directory, String name, String script) throws IOException {
        Files.createDirectories(directory);
        var file = Files.writeString(directory.resolve(name), "#!/bin/sh\n" + script);
        assertTrue(file.toFile().setExecutable(true));
        return file;
    }

    @Test
    void findsPreferenceThenPathThenLocalBin() throws IOException {
        var home = temp.resolve("home");
        var onPath = program(temp.resolve("bin"), "claude", "");
        var local = program(home.resolve(".local/bin"), "claude", "");
        var configured = program(temp.resolve("other"), "my-claude", "");
        var env = Map.of("PATH", temp.resolve("bin").toString());

        assertEquals(configured, ClaudeProgram.find(configured.toString(), env, home, false).orElseThrow());
        assertEquals(onPath, ClaudeProgram.find("", env, home, false).orElseThrow());
        assertEquals(local, ClaudeProgram.find("", Map.of("PATH", "/nowhere"), home, false).orElseThrow(),
                "~/.local/bin is searched although it is not on the PATH");
        assertTrue(ClaudeProgram.find("", Map.of(), temp.resolve("empty"), false).isEmpty());
        assertTrue(ClaudeProgram.find(temp.resolve("missing").toString(), env, home, false).isEmpty(),
                "a wrong preference is reported, not replaced");
    }

    @Test
    void findsWindowsNamesAndRunsCmdThroughTheShell() throws IOException {
        var cmd = program(temp.resolve("bin"), "claude.cmd", "");
        var env = Map.of("Path", temp.resolve("bin").toString());

        var found = ClaudeProgram.find("", env, temp, true).orElseThrow();

        assertEquals(cmd, found);
        assertEquals(List.of("cmd.exe", "/c", cmd.toString(), "--settings", ClaudeProject.SETTINGS_FILE),
                ClaudeProgram.command(found));
    }

    @Test
    void removesTheVariablesOfASurroundingSession() {
        var env = ClaudeProgram.environment(Map.of("CLAUDECODE", "1", "CLAUDE_CODE_SESSION_ID", "x",
                "CLAUDE_CODE_USE_BEDROCK", "1", "PATH", "/bin"));

        assertEquals(Map.of("CLAUDE_CODE_USE_BEDROCK", "1", "PATH", "/bin", "TERM", "xterm-256color",
                "COLORTERM", "truecolor", "CLAUDE_CODE_DISABLE_ALTERNATE_SCREEN", "1"), env);
    }

    @Test
    void preparesANewFolder() throws IOException {
        var folder = temp.resolve("a/project");

        ClaudeProject.prepare(folder, URL);

        var mapper = JsonMapper.builder().build();
        var mcp = mapper.readTree(Files.readString(folder.resolve(".mcp.json")));
        assertEquals(URL, mcp.at("/mcpServers/ocxviewer/url").asString());
        assertEquals("http", mcp.at("/mcpServers/ocxviewer/type").asString());
        var settings = mapper.readTree(Files.readString(folder.resolve(ClaudeProject.SETTINGS_FILE)));
        assertEquals("ocxviewer", settings.at("/enabledMcpjsonServers/0").asString());
        assertEquals(5, settings.at("/permissions/allow").size());
        assertFalse(settings.at("/promptSuggestionEnabled").asBoolean(true));
        assertEquals(1, settings.at("/companyAnnouncements").size());
        assertTrue(Files.readString(folder.resolve("CLAUDE.md")).contains("list_models"));
        assertTrue(Files.readString(folder.resolve("CLAUDE.md")).contains("`query`"));
        assertTrue(Files.readString(folder.resolve("CLAUDE.md")).contains("`open_page`"));
        assertTrue(Files.readString(folder.resolve("CLAUDE.md")).contains("`ocx:<id>`"));
    }

    @Test
    void updatesThePortAndKeepsTheUsersEntriesAndInstructions() throws IOException {
        Files.writeString(temp.resolve(".mcp.json"), """
                {"mcpServers": {"own": {"type": "stdio", "command": "x"},
                                "ocxviewer": {"type": "http", "url": "http://127.0.0.1:8765/mcp"}},
                 "other": 1}""");
        Files.writeString(temp.resolve("CLAUDE.md"), "mine");

        ClaudeProject.prepare(temp, URL);

        var mcp = JsonMapper.builder().build().readTree(Files.readString(temp.resolve(".mcp.json")));
        assertEquals(URL, mcp.at("/mcpServers/ocxviewer/url").asString());
        assertEquals("x", mcp.at("/mcpServers/own/command").asString());
        assertEquals(1, mcp.at("/other").asInt());
        assertEquals("mine", Files.readString(temp.resolve("CLAUDE.md")));
    }

    @Test
    void leavesAnInvalidConfigurationUnchanged() throws IOException {
        for (var content : List.of("{ not json", "[]", "{\"mcpServers\": 1}", "")) {
            var file = Files.writeString(temp.resolve(".mcp.json"), content);

            var error = assertThrows(IOException.class, () -> ClaudeProject.prepare(temp, URL), content);

            assertTrue(error.getMessage().contains(".mcp.json"), error.getMessage());
            assertEquals(content, Files.readString(file));
        }
    }

    @Test
    void reportsAFolderWhichCannotBeUsed() throws IOException {
        var file = Files.writeString(temp.resolve("file"), "");

        var error = assertThrows(IOException.class, () -> ClaudeProject.prepare(file.resolve("project"), URL));

        assertTrue(error.getMessage().contains("cannot be created"), error.getMessage());
    }

    @Test
    void readsTheStatusReportedByClaude() {
        var connected = McpStatusCheck.parse("ocxviewer:\n  Status: \u2714 Connected\n  Type: http\n");
        assertTrue(connected.connected());

        var refused = McpStatusCheck.parse("ocxviewer:\n  Status: \u2718 Failed to connect\n"
                + "  Issue: ECONNREFUSED: Unable to connect.\n  Type: http\n");
        assertFalse(refused.connected());
        assertTrue(refused.message().contains("Failed to connect"));
        assertTrue(refused.message().contains("ECONNREFUSED"));

        var pending = McpStatusCheck.parse("ocxviewer:\n  Status: \u23f8 Pending approval\n");
        assertFalse(pending.connected());
        assertTrue(pending.message().contains("Pending approval"));

        var unknown = McpStatusCheck.parse("error: unknown option '--settings'\n");
        assertFalse(unknown.connected());
        assertEquals("error: unknown option '--settings'", unknown.message());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void abortsAStatusCheckWhichDoesNotAnswer() throws IOException {
        var slow = program(temp, "claude", "sleep 30\n");

        var result = McpStatusCheck.run(slow, temp, System.getenv(), Duration.ofSeconds(1), process -> {
        });

        assertFalse(result.connected());
        assertTrue(result.message().contains("did not finish"), result.message());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void runsAProgramOnATerminalAndReportsItsExit() throws Exception {
        var script = program(temp, "claude", "test -t 0 && echo \"terminal $TERM\"\nexit 3\n");
        var session = ClaudeSession.start(List.of(script.toString()), temp,
                ClaudeProgram.environment(System.getenv()));

        var buffer = new char[1024];
        int read = session.connector().read(buffer, 0, buffer.length);
        var exit = session.exit().get(10, TimeUnit.SECONDS);

        assertEquals("terminal xterm-256color",
                new String(buffer, 0, read).strip());
        assertEquals(3, exit.code());
        assertTrue(exit.startFailure().orElseThrow().contains("exit code 3"));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void terminatesTheProgramAndItsChildren() throws Exception {
        var pid = temp.resolve("pid");
        var script = program(temp, "claude", "sleep 60 &\necho $! > pid\nwait\n");
        var session = ClaudeSession.start(List.of(script.toString()), temp, System.getenv());
        for (int i = 0; i < 100 && (Files.notExists(pid) || Files.size(pid) == 0); i++) {
            Thread.sleep(50);
        }
        var child = ProcessHandle.of(Long.parseLong(Files.readString(pid, StandardCharsets.UTF_8).strip()))
                .orElseThrow();

        session.terminate();

        var exit = session.exit().get(10, TimeUnit.SECONDS);
        child.onExit().get(10, TimeUnit.SECONDS);
        assertFalse(session.isRunning());
        assertTrue(exit.startFailure().isEmpty(), "ended by the application, not a failed start");
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void killsAProgramWhichKeepsRunning() throws Exception {
        var script = program(temp, "claude", "trap '' TERM HUP\necho ready\nwhile true; do sleep 0.2; done\n");
        var session = ClaudeSession.start(List.of(script.toString()), temp, System.getenv());
        session.connector().read(new char[64], 0, 64);
        var process = ProcessHandle.current().descendants()
                .filter(p -> p.info().arguments().map(a -> String.join(" ", a).contains(script.toString())).orElse(false))
                .findFirst().orElseThrow();

        session.terminate();

        process.onExit().get(10, TimeUnit.SECONDS);
        assertFalse(session.isRunning());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void asksAProgramToExit() throws Exception {
        // ends only if it reads /exit on a line of its own, Ctrl+C is ignored
        var script = program(temp, "polite", "trap '' INT\nwhile read line; do case \"$line\" in */exit) exit 0;; esac; done\n");
        var session = ClaudeSession.start(List.of(script.toString()), temp, System.getenv());
        Thread.sleep(500);

        session.quit(Duration.ofSeconds(8)).get(15, TimeUnit.SECONDS);

        var exit = session.exit().get(5, TimeUnit.SECONDS);
        assertEquals(0, exit.code());
        assertTrue(exit.startFailure().isEmpty());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void killsAProgramWhichIgnoresExit() throws Exception {
        var script = program(temp, "stubborn", "trap '' INT TERM HUP\nwhile true; do sleep 1; done\n");
        var session = ClaudeSession.start(List.of(script.toString()), temp, System.getenv());
        Thread.sleep(500);

        session.quit(Duration.ofSeconds(1)).get(15, TimeUnit.SECONDS);

        session.exit().get(5, TimeUnit.SECONDS);
        assertFalse(session.isRunning());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void shutdownEndsRunningPrograms() throws Exception {
        var script = program(temp, "forgotten", "sleep 60\n");
        var session = ClaudeSession.start(List.of(script.toString()), temp, System.getenv());

        ClaudeProcesses.endAll();

        session.exit().get(10, TimeUnit.SECONDS);
        assertFalse(session.isRunning());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void reportsAProgramWhichCannotBeLaunched() throws Exception {
        var broken = Files.writeString(temp.resolve("claude"), "not a program");

        try {
            var session = ClaudeSession.start(List.of(broken.toString()), temp, System.getenv());
            // the pseudo terminal may report it only by the exit code
            assertTrue(session.exit().get(10, TimeUnit.SECONDS).startFailure().isPresent());
        } catch (IOException e) {
            assertNotNull(e.getMessage());
        }
    }

    @Test
    void onlyAnEarlyErrorIsAFailedStart() {
        var early = Duration.ofSeconds(2);
        assertTrue(new ClaudeSession.Exit(1, early, false).startFailure().isPresent());
        assertTrue(new ClaudeSession.Exit(0, early, false).startFailure().isEmpty(), "/exit");
        assertTrue(new ClaudeSession.Exit(1, Duration.ofMinutes(5), false).startFailure().isEmpty());
        assertTrue(new ClaudeSession.Exit(143, early, true).startFailure().isEmpty());
    }
}
