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

import de.cadoculus.ocxviewer.MainController;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BarSectionColoursTest {

    private static List<Color> load(List<String> stylesheets) {
        FxToolkit.runAndWait(() -> BarSectionColours.reload(stylesheets));
        return Arrays.stream(BarSectionColours.Role.values()).map(BarSectionColours::get).toList();
    }

    private static List<String> theme(String name) {
        return List.of(MainController.class.getResource(name + ".css").toExternalForm());
    }

    private static List<Color> expected(Color text, String cosys, String contour) {
        return List.of(text, text, Color.web(cosys), Color.web(contour), Color.RED, Color.WHITE, Color.LIGHTGRAY);
    }

    @Test
    void readsBothThemesAndFallsBackToLight() {
        FxToolkit.assumeStarted();
        assertEquals(expected(Color.WHITE, "#bccadc", "#d29097"), load(theme("dark")));
        assertEquals(expected(Color.BLACK, "#537297", "#86444a"), load(theme("light")));
        load(theme("dark"));
        assertEquals(expected(Color.BLACK, "#537297", "#86444a"), load(List.of()));
    }
}
