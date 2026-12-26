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

import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import org.junit.jupiter.api.Test;
import org.kordamp.ikonli.javafx.FontIcon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the looks of the start and stop button of the Claude pane.
 *
 * @author Carsten Zerbst
 */
class ClaudeButtonTest {

    @Test
    void offersToStartOrToStop() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var button = new ClaudeButton();
            assertLook(button, false, "Start Claude", "mdi2p-play-circle", Styles.SUCCESS, Styles.DANGER);

            button.setDisable(true);
            button.offerStop();
            assertLook(button, true, "Stop Claude", "mdi2s-stop-circle", Styles.DANGER, Styles.SUCCESS);

            button.setDisable(true);
            button.offerStart();
            assertLook(button, false, "Start Claude", "mdi2p-play-circle", Styles.SUCCESS, Styles.DANGER);
        });
    }

    private static void assertLook(ClaudeButton button, boolean stops, String text, String icon, String style,
                                   String otherStyle) {
        assertEquals(stops, button.stops());
        assertEquals(text, button.getText());
        assertEquals(icon, ((FontIcon) button.getGraphic()).getIconCode().getDescription());
        assertTrue(button.getStyleClass().contains(style));
        assertFalse(button.getStyleClass().contains(otherStyle));
        assertFalse(button.isDisabled());
    }
}
