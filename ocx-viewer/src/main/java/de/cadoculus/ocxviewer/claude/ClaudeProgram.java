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

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Where the installed Claude Code program is and how it is started.
 *
 * @author Carsten Zerbst
 */
public final class ClaudeProgram {

    /** Variables a surrounding Claude session sets, e.g. when the viewer was started from one. */
    private static final List<String> SESSION_VARIABLES = List.of("CLAUDECODE", "CLAUDE_PID", "CLAUDE_EFFORT",
            "CLAUDE_CODE_CHILD_SESSION", "CLAUDE_CODE_SESSION_ID", "CLAUDE_CODE_SESSION_ATTENDED",
            "CLAUDE_CODE_ENTRYPOINT", "CLAUDE_CODE_EXECPATH", "CLAUDE_CODE_SSE_PORT",
            "CLAUDE_CODE_MESSAGING_SOCKET", "CLAUDE_CODE_MESSAGING_TOKEN", "CLAUDE_CODE_CHILD_NOTES_DIR",
            "CLAUDE_CODE_STARTER_READS_FOLDER_SETTINGS", "CLAUDE_CODE_PERSONS_COREDUMP_FILTER");

    private ClaudeProgram() {
    }

    public static boolean isWindows() {
        return System.getProperty("os.name", "").startsWith("Windows");
    }

    /**
     * Find the program: the configured location if there is one, otherwise the {@code PATH} and then
     * {@code ~/.local/bin}, where the native installer puts it.
     *
     * @param configured  the location set in the preferences, may be empty
     * @param environment the environment providing {@code PATH}
     * @param home        the user's home directory
     * @param windows     true to look for the Windows program names
     * @return the program, or empty if there is none
     */
    public static Optional<Path> find(String configured, Map<String, String> environment, Path home, boolean windows) {
        if (configured != null && !configured.isBlank()) {
            return path(configured.strip()).filter(Files::isRegularFile);
        }
        var directories = new ArrayList<Path>();
        var searchPath = environment.getOrDefault("PATH", environment.getOrDefault("Path", ""));
        for (var entry : searchPath.split(Pattern.quote(windows ? ";" : ":"))) {
            if (!entry.isBlank()) {
                path(entry).ifPresent(directories::add);
            }
        }
        directories.add(home.resolve(".local").resolve("bin"));
        var names = windows ? List.of("claude.exe", "claude.cmd") : List.of("claude");
        for (var directory : directories) {
            for (var name : names) {
                var candidate = directory.resolve(name);
                if (Files.isRegularFile(candidate) && (windows || Files.isExecutable(candidate))) {
                    return Optional.of(candidate.toAbsolutePath());
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<Path> path(String text) {
        try {
            return Optional.of(Path.of(text));
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    /**
     * The command line running the program with the settings of the application's project folder.
     *
     * @param program   the program found
     * @param arguments arguments following the settings
     * @return the command line
     */
    public static List<String> command(Path program, String... arguments) {
        var command = new ArrayList<String>();
        var name = program.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".cmd") || name.endsWith(".bat")) {
            command.add("cmd.exe");
            command.add("/c");
        }
        command.add(program.toString());
        command.add("--settings");
        command.add(ClaudeProject.SETTINGS_FILE);
        command.addAll(List.of(arguments));
        return command;
    }

    /**
     * The environment of the Claude process.
     *
     * @param inherited the environment of the application
     * @return a copy suitable for a terminal, without the variables of a surrounding Claude session
     */
    public static Map<String, String> environment(Map<String, String> inherited) {
        var environment = new java.util.HashMap<>(inherited);
        SESSION_VARIABLES.forEach(environment::remove);
        environment.put("TERM", "xterm-256color");
        environment.put("COLORTERM", "truecolor");
        // On the full screen Claude keeps the conversation to itself. In its classic display the earlier messages are
        // in the terminal, so the mouse wheel and the scroll bar reach them.
        environment.put("CLAUDE_CODE_DISABLE_ALTERNATE_SCREEN", "1");
        return environment;
    }
}
