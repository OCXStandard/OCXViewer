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

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The list of the most recently opened OCX files, newest first, persisted in the user preferences.
 * <p>
 * On creation the stored entries are read and every file that no longer exists on disc is dropped.
 * The list must only be changed from the JavaFX application thread, as the menu observes it.
 * </p>
 */
public class RecentFiles {

    /** The maximum number of files remembered. */
    public static final int MAX_ENTRIES = 5;
    /** Preference key prefix; the entries are stored as recentFile0 ... recentFile4. */
    static final String PREF_RECENT_FILE = "recentFile";

    private static final Logger LOG = LogManager.getLogger(RecentFiles.class);

    private final Preferences preferences;
    private final ObservableList<File> files = FXCollections.observableArrayList();

    /**
     * Load the recent files from the given preferences node, skipping files that vanished.
     *
     * @param preferences the node to read from and store to
     */
    public RecentFiles(Preferences preferences) {
        this.preferences = preferences;

        var loaded = new ArrayList<File>();
        for (int i = 0; i < MAX_ENTRIES; i++) {
            var path = preferences.get(PREF_RECENT_FILE + i, null);
            if (path == null || path.isBlank()) {
                continue;
            }
            var file = new File(path).getAbsoluteFile();
            if (file.isFile() && !loaded.contains(file)) {
                loaded.add(file);
            } else {
                LOG.info("dropping recent file {}, it no longer exists", path);
            }
        }
        files.setAll(loaded);
        store();
    }

    /**
     * The recent files, newest first. Read-only for callers; use {@link #add(File)} and {@link #remove(File)}.
     *
     * @return an unmodifiable, observable view of the recent files
     */
    public ObservableList<File> getFiles() {
        return FXCollections.unmodifiableObservableList(files);
    }

    /**
     * Put the given file at the top of the list. A file already in the list moves to the top,
     * the oldest entry is dropped when more than {@link #MAX_ENTRIES} would be remembered.
     *
     * @param file the file that was opened
     */
    public void add(File file) {
        var absolute = file.getAbsoluteFile();
        var updated = new ArrayList<>(files);
        updated.remove(absolute);
        updated.addFirst(absolute);
        while (updated.size() > MAX_ENTRIES) {
            updated.removeLast();
        }
        files.setAll(updated);
        store();
    }

    /**
     * Remove the given file from the list.
     *
     * @param file the file to forget
     */
    public void remove(File file) {
        if (files.remove(file.getAbsoluteFile())) {
            store();
        }
    }

    private void store() {
        List<File> current = List.copyOf(files);
        for (int i = 0; i < MAX_ENTRIES; i++) {
            if (i < current.size()) {
                preferences.put(PREF_RECENT_FILE + i, current.get(i).getPath());
            } else {
                preferences.remove(PREF_RECENT_FILE + i);
            }
        }
        try {
            preferences.flush();
        } catch (BackingStoreException e) {
            LOG.warn("failed to flush preferences", e);
        }
    }
}
