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

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The user settings of the 2D sketches.
 *
 * @author Carsten Zerbst
 */
public class DrawingPreferences {

    static final String PREF_SECTION_BREAK = "drawing.sectionBreak";

    private static final Logger LOG = LogManager.getLogger(DrawingPreferences.class);

    private final Preferences preferences;
    private final BooleanProperty sectionBreak = new SimpleBooleanProperty();

    public DrawingPreferences(Preferences preferences) {
        this.preferences = preferences;
        sectionBreak.set(preferences.getBoolean(PREF_SECTION_BREAK, false));
    }

    /** @return true if a shortened view is broken through its cross section, false for the zig-zag break line */
    public BooleanProperty sectionBreakProperty() {
        return sectionBreak;
    }

    public boolean isSectionBreak() {
        return sectionBreak.get();
    }

    /** Store the setting. */
    public void update(boolean showSectionBreak) {
        preferences.putBoolean(PREF_SECTION_BREAK, showSectionBreak);
        try {
            preferences.flush();
        } catch (BackingStoreException e) {
            LOG.warn("failed to flush the drawing preferences", e);
        }
        sectionBreak.set(showSectionBreak);
    }
}
