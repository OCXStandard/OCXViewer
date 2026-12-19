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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecentFilesTest {

    private Preferences prefs;

    @BeforeEach
    void setUp() {
        // a throwaway node, so the test never touches the real application preferences
        prefs = Preferences.userRoot().node("ocxviewer-test-recentFiles-" + System.nanoTime());
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    @Test
    void newestFirstWithoutDuplicatesAndAtMostFive(@TempDir Path tmp) throws Exception {
        var files = createFiles(tmp, 7);
        var recent = new RecentFiles(prefs);

        files.forEach(recent::add);
        recent.add(files.get(3));

        assertEquals(List.of(files.get(3), files.get(6), files.get(5), files.get(4), files.get(2)),
                recent.getFiles());
    }

    @Test
    void listIsRestoredAndVanishedFilesAreDropped(@TempDir Path tmp) throws Exception {
        var files = createFiles(tmp, 3);
        var recent = new RecentFiles(prefs);
        files.forEach(recent::add);

        Files.delete(files.get(1).toPath());

        var restored = new RecentFiles(prefs);
        assertEquals(List.of(files.get(2), files.get(0)), restored.getFiles());
        // the vanished file is also gone from the stored preferences
        assertEquals(List.of(files.get(2), files.get(0)), new RecentFiles(prefs).getFiles());
    }

    @Test
    void removeForgetsTheFile(@TempDir Path tmp) throws Exception {
        var files = createFiles(tmp, 2);
        var recent = new RecentFiles(prefs);
        files.forEach(recent::add);

        recent.remove(files.get(1));

        assertEquals(List.of(files.get(0)), recent.getFiles());
        assertEquals(List.of(files.get(0)), new RecentFiles(prefs).getFiles());
        assertTrue(prefs.get(RecentFiles.PREF_RECENT_FILE + 1, null) == null);
    }

    private static List<File> createFiles(Path dir, int count) throws Exception {
        var files = new ArrayList<File>();
        for (int i = 0; i < count; i++) {
            files.add(Files.createFile(dir.resolve("model" + i + ".3docx")).toFile().getAbsoluteFile());
        }
        return files;
    }
}
