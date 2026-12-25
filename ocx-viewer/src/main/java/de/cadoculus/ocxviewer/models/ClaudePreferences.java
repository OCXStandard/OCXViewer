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
package de.cadoculus.ocxviewer.models;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The user settings of the embedded Claude: the project folder it runs in and the location of the program.
 *
 * @author Carsten Zerbst
 */
public class ClaudePreferences {

    static final String PREF_FOLDER = "claude.projectFolder";
    static final String PREF_PROGRAM = "claude.program";

    private static final Logger LOG = LogManager.getLogger(ClaudePreferences.class);

    private final Preferences preferences;

    public ClaudePreferences(Preferences preferences) {
        this.preferences = preferences;
    }

    /** @return the folder used when none is set */
    public static Path defaultProjectFolder() {
        return Path.of(System.getProperty("user.home"), "OCXViewer-Claude");
    }

    /** @return the folder Claude runs in */
    public Path getProjectFolder() {
        var folder = preferences.get(PREF_FOLDER, "");
        if (!folder.isBlank()) {
            try {
                return Path.of(folder).toAbsolutePath();
            } catch (InvalidPathException e) {
                LOG.warn("invalid Claude project folder '{}', use the default", folder, e);
            }
        }
        return defaultProjectFolder();
    }

    /** @return the location of the program as set by the user, empty to search for it */
    public String getProgram() {
        return preferences.get(PREF_PROGRAM, "");
    }

    /**
     * Store both settings.
     *
     * @param projectFolder the folder, empty or the default folder to use the default
     * @param program       the program location, empty to search for it
     */
    public void update(String projectFolder, String program) {
        var folder = projectFolder == null ? "" : projectFolder.strip();
        put(PREF_FOLDER, folder.equals(defaultProjectFolder().toString()) ? "" : folder);
        put(PREF_PROGRAM, program == null ? "" : program.strip());
        try {
            preferences.flush();
        } catch (BackingStoreException e) {
            LOG.warn("failed to flush the Claude preferences", e);
        }
    }

    private void put(String key, String value) {
        if (value.isEmpty()) {
            preferences.remove(key);
        } else {
            preferences.put(key, value);
        }
    }
}
