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
package de.cadoculus.ocxviewer.views;

import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;

/**
 * The diagonal stripes filling the cut faces of the sketches.
 *
 * @author Carsten Zerbst
 */
final class ProfileHatch {

    private static final int SIZE = 100;

    private ProfileHatch() {
    }

    /**
     * @param fill     the area colour
     * @param stripe   the middle of a stripe
     * @param edge     the edges of a stripe
     * @param mirrored false for stripes falling to the right as on the profiles, true for rising ones
     */
    static ImagePattern create(Color fill, Color stripe, Color edge, boolean mirrored) {
        var hatch = new WritableImage(SIZE, SIZE);
        var pixels = hatch.getPixelWriter();
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                var offset = Math.abs((mirrored ? SIZE - 1 - x : x) - y);
                pixels.setColor(x, y, offset == 0 ? stripe : offset <= 2 ? edge : fill);
            }
        }
        return new ImagePattern(hatch, 0, 0, SIZE, SIZE, false);
    }
}
