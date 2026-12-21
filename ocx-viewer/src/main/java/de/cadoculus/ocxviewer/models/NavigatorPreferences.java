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

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The user settings of the view navigator shown in every 3D view: its corner, the cube size and whether
 * view changes are animated. The values are loaded from and stored to a {@link Preferences} node; the
 * properties let open 3D views follow a change at once.
 */
public class NavigatorPreferences {

    /** The corner of the 3D view the navigator is drawn in. */
    public enum Position {
        TOP_RIGHT("Top right"),
        BOTTOM_RIGHT("Bottom right");

        private final String displayName;

        Position(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    static final String PREF_POSITION = "navigator.position";
    static final String PREF_CUBE_SIZE = "navigator.cubeSize";
    static final String PREF_ANIMATED = "navigator.animated";

    public static final int MIN_CUBE_SIZE = 40;
    public static final int MAX_CUBE_SIZE = 120;
    public static final int DEFAULT_CUBE_SIZE = 60;
    public static final Position DEFAULT_POSITION = Position.TOP_RIGHT;
    public static final boolean DEFAULT_ANIMATED = true;

    private static final Logger LOG = LogManager.getLogger(NavigatorPreferences.class);

    private final Preferences preferences;
    private final ObjectProperty<Position> position = new SimpleObjectProperty<>(DEFAULT_POSITION);
    private final IntegerProperty cubeSize = new SimpleIntegerProperty(DEFAULT_CUBE_SIZE);
    private final BooleanProperty animated = new SimpleBooleanProperty(DEFAULT_ANIMATED);

    /**
     * Load the navigator settings from the given node; missing or invalid values fall back to the defaults.
     *
     * @param preferences the node to read from and store to
     */
    public NavigatorPreferences(Preferences preferences) {
        this.preferences = preferences;
        position.set(parsePosition(preferences.get(PREF_POSITION, DEFAULT_POSITION.name())));
        cubeSize.set(clampCubeSize(preferences.getInt(PREF_CUBE_SIZE, DEFAULT_CUBE_SIZE)));
        animated.set(preferences.getBoolean(PREF_ANIMATED, DEFAULT_ANIMATED));
    }

    /**
     * Limit a cube size to the allowed range.
     *
     * @param size the requested size in pixels
     * @return the size clamped to {@link #MIN_CUBE_SIZE} … {@link #MAX_CUBE_SIZE}
     */
    public static int clampCubeSize(int size) {
        return Math.max(MIN_CUBE_SIZE, Math.min(MAX_CUBE_SIZE, size));
    }

    private static Position parsePosition(String value) {
        try {
            return Position.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException exp) {
            LOG.warn("unknown navigator position '{}', use {}", value, DEFAULT_POSITION);
            return DEFAULT_POSITION;
        }
    }

    /**
     * Set all values at once and store them in the preferences.
     *
     * @param newPosition the navigator corner
     * @param newCubeSize the cube size in pixels, clamped to the allowed range
     * @param newAnimated whether navigator view changes are animated
     */
    public void update(Position newPosition, int newCubeSize, boolean newAnimated) {
        position.set(newPosition != null ? newPosition : DEFAULT_POSITION);
        cubeSize.set(clampCubeSize(newCubeSize));
        animated.set(newAnimated);
        store();
    }

    private void store() {
        preferences.put(PREF_POSITION, position.get().name());
        preferences.putInt(PREF_CUBE_SIZE, cubeSize.get());
        preferences.putBoolean(PREF_ANIMATED, animated.get());
        try {
            preferences.flush();
        } catch (BackingStoreException e) {
            LOG.warn("failed to flush navigator preferences", e);
        }
    }

    public ObjectProperty<Position> positionProperty() {
        return position;
    }

    public Position getPosition() {
        return position.get();
    }

    public IntegerProperty cubeSizeProperty() {
        return cubeSize;
    }

    public int getCubeSize() {
        return cubeSize.get();
    }

    public BooleanProperty animatedProperty() {
        return animated;
    }

    public boolean isAnimated() {
        return animated.get();
    }
}
