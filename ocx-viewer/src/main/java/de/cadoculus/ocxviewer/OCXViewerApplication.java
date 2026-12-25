/*
Copyright 2025 Carsten Zerbst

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
package de.cadoculus.ocxviewer;

import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import de.cadoculus.ocxviewer.actions.ActionDispatcher;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.WindowEvent;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.FontHelper;
import de.cadoculus.ocxviewer.views.LogoPage;
import javafx.application.Application;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.prefs.Preferences;

/**
 * The viewer application
 *
 * @author Carsten Zerbst
 */
public class OCXViewerApplication extends Application {

    private static final Logger LOG = LogManager.getLogger(OCXViewerApplication.class);

    private MainController controller;

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdown();
        }
    }

    @Override
    public void start(Stage stage) throws IOException {

        // closing the window exits the application, after asking if something is still running
        stage.setOnCloseRequest(event -> {
            event.consume();
            controller.requestExit();
        });

        // the bundled fonts must be registered before any stylesheet refers to them
        FontHelper.loadFonts();

        // This loads the main-view.fxml file and thus starts the complete UI of the application
        // See MainController for the actual logic
        FXMLLoader fxmlLoader = new FXMLLoader(OCXViewerApplication.class.getResource("main-view.fxml"));

        // get the last used screen size
        Rectangle2D primaryScreenBounds = Screen.getPrimary().getVisualBounds();
        int width = ((int)primaryScreenBounds.getWidth())-100;
        int height = ((int)primaryScreenBounds.getHeight()) -100;

        Preferences preferences = WorkingContext.getInstance().getPreferences();
        var pwidth = preferences.getInt(WorkingContext.PREF_WINDOW_WIDTH, width);
        var pheight = preferences.getInt(WorkingContext.PREF_WINDOW_HEIGHT, height);

        width = pwidth > width ? width:pwidth;
        height = pheight > height ? height:pheight;


        Scene scene = new Scene(fxmlLoader.load(), width, height);
        controller = fxmlLoader.getController();
        WorkingContext.getInstance().setMainScene(scene);
        stage.setTitle("OCX Viewer " + BuildVersion.getMvnVersion());
        stage.getIcons().addAll(
                new Image(OCXViewerApplication.class.getResourceAsStream("images/favicon-16x16.png")),
                new Image(OCXViewerApplication.class.getResourceAsStream("images/favicon-32x32.png"))
        );
        stage.setMinHeight(600);
        stage.setMinWidth(1024);
        stage.setScene(scene);


        // ... and the window events
        scene.widthProperty().addListener(new ChangeListener<>() {
            @Override
            public void changed(ObservableValue<? extends Number> observableValue, Number oldSceneWidth, Number newSceneWidth) {
                DefaultEventBus.getInstance().publish(new WindowEvent(scene));
            }
        });
        scene.heightProperty().addListener(new ChangeListener<>() {
            @Override
            public void changed(ObservableValue<? extends Number> observableValue, Number oldSceneHeight, Number newSceneHeight) {
                DefaultEventBus.getInstance().publish(new WindowEvent(scene));
            }
        });

        // listen for actions
        new ActionDispatcher(scene);

        // set the theme, restored from the user preferences
        if (!WorkingContext.getInstance().darkModeProperty().get()) {
            Application.setUserAgentStylesheet(new CupertinoLight().getUserAgentStylesheet());
            scene.getStylesheets().setAll(MainController.class.getResource("light.css").toExternalForm());
        } else {
            Application.setUserAgentStylesheet(new CupertinoDark().getUserAgentStylesheet());
            scene.getStylesheets().setAll(MainController.class.getResource("dark.css").toExternalForm());
        }
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}