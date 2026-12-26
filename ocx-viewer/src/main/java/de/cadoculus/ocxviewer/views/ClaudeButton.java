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
import javafx.scene.control.Button;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * The button starting and stopping Claude. While Claude is starting or stopping it is disabled.
 *
 * @author Carsten Zerbst
 */
class ClaudeButton extends Button {

    static final String START_ICON = "mdi2p-play-circle";
    static final String STOP_ICON = "mdi2s-stop-circle";

    private boolean stops;

    ClaudeButton() {
        setId("claudeStartStop");
        setMinWidth(USE_PREF_SIZE);
        offerStart();
    }

    /** Green, to start Claude. */
    void offerStart() {
        offer(false, "Start Claude", START_ICON, Styles.SUCCESS);
    }

    /** Red, to stop the running Claude. */
    void offerStop() {
        offer(true, "Stop Claude", STOP_ICON, Styles.DANGER);
    }

    /** @return true if pressing the button stops Claude */
    boolean stops() {
        return stops;
    }

    private void offer(boolean stop, String text, String icon, String style) {
        stops = stop;
        setText(text);
        setGraphic(new FontIcon(icon));
        getStyleClass().removeAll(Styles.SUCCESS, Styles.DANGER);
        getStyleClass().add(style);
        setDisable(false);
    }
}
