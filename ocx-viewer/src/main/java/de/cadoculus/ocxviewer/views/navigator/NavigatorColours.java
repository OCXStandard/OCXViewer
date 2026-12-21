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
package de.cadoculus.ocxviewer.views.navigator;

import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.layout.Background;
import javafx.scene.layout.Border;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;

/**
 * The colours of the navigator cube, taken from the buttons of the current theme.
 *
 * @param background the button background colour, used for the facets
 * @param border     the button border colour, used for the facet edges
 * @param text       the button text colour, used for the labels
 * @param hover      the background colour of a hovered button, used for the facet under the mouse
 */
public record NavigatorColours(Color background, Color border, Color text, Color hover) {

    /** The colours used when the theme cannot be read, the greys of the old orientation cube. */
    public static final NavigatorColours FALLBACK =
            new NavigatorColours(Color.LIGHTGRAY, Color.DIMGRAY, Color.BLACK, Color.WHITESMOKE);

    /**
     * A button that is never shown; it is only styled by CSS so its colours can be read.
     * The hover probe has the {@code :hover} pseudo-class switched on permanently.
     */
    static final class ProbeButton extends Button {
        private static final PseudoClass HOVER = PseudoClass.getPseudoClass("hover");

        ProbeButton(boolean hover) {
            super("X");
            setManaged(false);
            setMouseTransparent(true);
            setFocusTraversable(false);
            setOpacity(0);
            if (hover) {
                pseudoClassStateChanged(HOVER, true);
            }
        }
    }

    /**
     * Read the colours from two probe buttons that are part of a scene.
     *
     * @param normal a probe button in normal state
     * @param hover  a probe button in hover state
     * @return the colours; each colour that cannot be read is taken from {@link #FALLBACK}
     */
    static NavigatorColours read(Button normal, Button hover) {
        normal.applyCss();
        hover.applyCss();
        return new NavigatorColours(
                or(backgroundOf(normal.getBackground()), FALLBACK.background),
                or(borderOf(normal.getBorder(), normal.getBackground()), FALLBACK.border),
                or(colourOf(normal.getTextFill()), FALLBACK.text),
                or(backgroundOf(hover.getBackground()), FALLBACK.hover));
    }

    private static Color or(Color value, Color fallback) {
        return value != null ? value : fallback;
    }

    private static Color colourOf(Paint paint) {
        return paint instanceof Color c && c.getOpacity() > 0 ? c : null;
    }

    private static Color backgroundOf(Background background) {
        if (background == null || background.getFills().isEmpty()) {
            return null;
        }
        // the last fill is drawn on top, so it is the visible colour
        return colourOf(background.getFills().getLast().getFill());
    }

    private static Color borderOf(Border border, Background background) {
        if (border != null && !border.getStrokes().isEmpty()) {
            var c = colourOf(border.getStrokes().getFirst().getTopStroke());
            if (c != null) {
                return c;
            }
        }
        // themes often draw the border as an outer background fill below the inner one
        if (background != null && background.getFills().size() > 1) {
            return colourOf(background.getFills().getFirst().getFill());
        }
        return null;
    }
}
