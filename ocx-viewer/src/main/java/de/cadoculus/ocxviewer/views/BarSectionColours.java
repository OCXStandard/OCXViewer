/*
 * Copyright 2027 Carsten Zerbst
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
package de.cadoculus.ocxviewer.views;

import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.CssToColorHelper;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The colours of the bar section sketch as the stylesheet of the theme defines them, one rule per colour. Also used
 * for the profile on the penetration page.
 *
 * @author Carsten Zerbst
 */
public final class BarSectionColours {

    private static final Logger LOG = LogManager.getLogger(BarSectionColours.class);

    /** The id of each CSS rule and the value of the light theme, used when the rule is missing. */
    enum Role {
        TEXT("barSection-text", Color.BLACK),
        DIMENSION("barSection-dimension", Color.BLACK),
        COSYS("barSection-cosys", Color.web("#537297")),
        CONTOUR("barSection-contour", Color.web("#86444a")),
        HATCH_AREA("barSection-hatchArea", Color.RED),
        HATCH_STRIPE("barSection-hatchStripe", Color.WHITE),
        HATCH_EDGE("barSection-hatchEdge", Color.LIGHTGRAY);

        final String id;
        final Color fallback;

        Role(String id, Color fallback) {
            this.id = id;
            this.fallback = fallback;
        }
    }

    private static final Map<Role, Color> COLOURS = new EnumMap<>(Role.class);

    private BarSectionColours() {
    }

    /** Read the colours from the stylesheets of the main scene, call on the FX thread after they changed. */
    public static void reload() {
        var scene = WorkingContext.getInstance().getMainScene();
        reload(scene == null ? List.of() : scene.getStylesheets());
    }

    static void reload(List<String> stylesheets) {
        var root = new Group();
        var helpers = new EnumMap<Role, CssToColorHelper>(Role.class);
        for (var role : Role.values()) {
            var helper = new CssToColorHelper();
            helper.setId(role.id);
            helpers.put(role, helper);
            root.getChildren().add(helper);
        }
        // only a node in a scene can be styled
        new Scene(root).getStylesheets().addAll(stylesheets);
        root.applyCss();
        helpers.forEach((role, helper) -> {
            var colour = helper.getNamedColor();
            if (colour == null) {
                LOG.warn("no colour defined for #{}, using {}", role.id, role.fallback);
                colour = role.fallback;
            }
            LOG.debug("#{} is {}", role.id, colour);
            COLOURS.put(role, colour);
        });
    }

    static Color get(Role role) {
        return COLOURS.getOrDefault(role, role.fallback);
    }

    static Color text() {
        return get(Role.TEXT);
    }

    static Color dimension() {
        return get(Role.DIMENSION);
    }

    static Color cosys() {
        return get(Role.COSYS);
    }

    static Color contour() {
        return get(Role.CONTOUR);
    }

    /** @return the hatching of the cut profile */
    static ImagePattern hatch() {
        return ProfileHatch.create(get(Role.HATCH_AREA), get(Role.HATCH_STRIPE), get(Role.HATCH_EDGE), false);
    }
}
