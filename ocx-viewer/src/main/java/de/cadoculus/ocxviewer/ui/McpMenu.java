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
package de.cadoculus.ocxviewer.ui;

import de.cadoculus.ocxviewer.mcp.McpServerService;
import de.cadoculus.ocxviewer.models.WorkingContext;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;


/**
 * The "MCP" menu of the menu bar: start and stop the MCP server and show its status. The server can only be
 * started while a model is open. The title of the menu glows
 * while the server is running.
 *
 * @author Carsten Zerbst
 */
public class McpMenu {

    private static final String RUNNING_STYLE = "running";

    private final McpController controller;

    private final Label title = new Label("MCP", new FontIcon("mdi2l-lan"));
    private final MenuItem status = new MenuItem();
    private final MenuItem toggle = new MenuItem();
    private final Timeline glow;

    public McpMenu(Menu menu, McpController controller) {
        this.controller = controller;
        title.getStyleClass().add("mcp-menu-title");
        menu.setText("");
        menu.setGraphic(title);
        status.setDisable(true);
        toggle.setOnAction(event -> {
            if (controller.statusProperty().get().phase() == McpController.Phase.RUNNING) {
                controller.stop();
            } else {
                start();
            }
        });
        menu.getItems().setAll(status, new SeparatorMenuItem(), toggle);

        var effect = new DropShadow(2, Color.web("#2ecc71"));
        effect.setSpread(0.4);
        glow = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(effect.radiusProperty(), 2)),
                new KeyFrame(Duration.seconds(1.5), new KeyValue(effect.radiusProperty(), 9)));
        glow.setAutoReverse(true);
        glow.setCycleCount(Animation.INDEFINITE);
        glow.statusProperty().addListener((obs, old, state) ->
                title.setEffect(state == Animation.Status.RUNNING ? effect : null));

        showStopped();
        controller.modelLoadedProperty().addListener((obs, old, loaded) -> {
            if (controller.statusProperty().get().phase() == McpController.Phase.STOPPED) {
                showStopped();
            }
        });
        controller.statusProperty().addListener((obs, old, state) -> {
            switch (state.phase()) {
                case RUNNING -> showRunning(state.port());
                case STOPPED -> showStopped();
                case STARTING -> showBusy("Starting …");
                case STOPPING -> showBusy("Stopping …");
            }
        });
    }

    private void start() {
        controller.start().exceptionally(e -> {
            warn(e.getMessage());
            return null;
        });
    }

    private void showBusy(String text) {
        toggle.setDisable(true);
        status.setText(text);
    }

    private void showRunning(int port) {
        title.setText("MCP :" + port);
        title.getStyleClass().add(RUNNING_STYLE);
        status.setText("Running at " + McpServerService.url(port));
        toggle.setText("Stop MCP server");
        toggle.setGraphic(new FontIcon("mdi2s-stop"));
        toggle.setDisable(false);
        glow.playFromStart();
    }

    private void showStopped() {
        glow.stop();
        title.setText("MCP");
        title.getStyleClass().remove(RUNNING_STYLE);
        var loaded = controller.modelLoadedProperty().get();
        status.setText(loaded ? "Stopped" : "Stopped - open a file first");
        toggle.setText("Start MCP server");
        toggle.setGraphic(new FontIcon("mdi2p-play"));
        toggle.setDisable(!loaded);
    }

    private static void warn(String message) {
        var alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setTitle("MCP server");
        alert.setHeaderText("The MCP server could not be started");
        var scene = WorkingContext.getInstance().getMainScene();
        if (scene != null) {
            alert.initOwner(scene.getWindow());
        }
        alert.showAndWait();
    }
}
