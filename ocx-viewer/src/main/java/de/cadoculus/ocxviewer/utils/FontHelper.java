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
package de.cadoculus.ocxviewer.utils;

import de.cadoculus.ocxviewer.OCXViewerApplication;
import javafx.scene.text.Font;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;

/**
 * Loads the fonts bundled with the application, so the CSS files can refer to them by family name.
 * <p>
 * The IBM Plex fonts are licensed under the SIL Open Font License 1.1, see fonts/IBM-Plex-LICENSE.txt.
 * <p>
 * Note: JavaFX registers a font under the legacy family name stored in the font file. For the non-regular
 * weights of IBM Plex this name contains the weight, so the CSS has to use the names in the constants below.
 */
public final class FontHelper {

    private static final Logger LOG = LogManager.getLogger(FontHelper.class);

    /** the default font, used for normal text, labels, text fields, tooltips; regular and bold are bundled */
    public static final String FAMILY_SANS = "IBM Plex Sans";
    /** the font for the headers, the file is the medium variant */
    public static final String FAMILY_SERIF = "IBM Plex Serif Medm";

    private static final String[] FONT_FILES = {
            "fonts/IBMPlexSans-Regular.ttf",
            "fonts/IBMPlexSans-Bold.ttf",
            "fonts/IBMPlexSerif-Medium.ttf",
    };

    private static boolean loaded = false;

    private FontHelper() {
    }

    /**
     * Load the bundled fonts. This must be called before the first stylesheet is applied.
     */
    public static synchronized void loadFonts() {
        if (loaded) {
            return;
        }
        for (String file : FONT_FILES) {
            try (InputStream is = OCXViewerApplication.class.getResourceAsStream(file)) {
                if (is == null) {
                    LOG.warn("font resource {} not found", file);
                    continue;
                }
                Font font = Font.loadFont(is, 12);
                if (font == null) {
                    LOG.warn("could not load font {}", file);
                } else {
                    LOG.debug("loaded font {}: family '{}', name '{}'", file, font.getFamily(), font.getName());
                }
            } catch (IOException e) {
                LOG.warn("could not read font {}", file, e);
            }
        }
        loaded = true;
    }
}
