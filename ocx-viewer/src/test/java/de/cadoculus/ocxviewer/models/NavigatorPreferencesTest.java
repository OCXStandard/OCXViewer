/*
Copyright 2026 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.models;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavigatorPreferencesTest {

    private Preferences prefs;

    @BeforeEach
    void setUp() {
        // a throwaway node, so the test never touches the real application preferences
        prefs = Preferences.userRoot().node("ocxviewer-test-navigator-" + System.nanoTime());
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    @Test
    void emptyNodeGivesDefaults() {
        var navigator = new NavigatorPreferences(prefs);

        assertEquals(NavigatorPreferences.Position.TOP_RIGHT, navigator.getPosition());
        assertEquals(60, navigator.getCubeSize());
        assertTrue(navigator.isAnimated());
    }

    @Test
    void valuesSurviveARoundTrip() {
        new NavigatorPreferences(prefs).update(NavigatorPreferences.Position.BOTTOM_RIGHT, 80, false);

        var reloaded = new NavigatorPreferences(prefs);
        assertEquals(NavigatorPreferences.Position.BOTTOM_RIGHT, reloaded.getPosition());
        assertEquals(80, reloaded.getCubeSize());
        assertFalse(reloaded.isAnimated());
    }

    @Test
    void storedCubeSizeIsClamped() {
        prefs.putInt(NavigatorPreferences.PREF_CUBE_SIZE, 500);
        assertEquals(120, new NavigatorPreferences(prefs).getCubeSize());

        prefs.putInt(NavigatorPreferences.PREF_CUBE_SIZE, 3);
        assertEquals(40, new NavigatorPreferences(prefs).getCubeSize());
    }

    @Test
    void unknownPositionFallsBackToTopRight() {
        prefs.put(NavigatorPreferences.PREF_POSITION, "MIDDLE_LEFT");
        assertEquals(NavigatorPreferences.Position.TOP_RIGHT, new NavigatorPreferences(prefs).getPosition());
    }

    @Test
    void updateChangesTheProperties() {
        var navigator = new NavigatorPreferences(prefs);
        var seen = new int[1];
        navigator.cubeSizeProperty().addListener((obs, oldValue, newValue) -> seen[0] = newValue.intValue());

        navigator.update(NavigatorPreferences.Position.TOP_RIGHT, 100, true);

        assertEquals(100, seen[0]);
    }
}
