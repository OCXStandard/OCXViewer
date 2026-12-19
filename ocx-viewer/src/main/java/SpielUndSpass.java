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
package de.cadoculus.ocxviewer;

import de.cadoculus.ocxviewer.views.SubSceneResizer;
import javafx.animation.RotateTransition;
import javafx.application.Application;
import javafx.geometry.Point3D;
import javafx.scene.*;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.BorderPane;
import javafx.scene.transform.Rotate;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.Locale;

public class SpielUndSpass extends Application {

    private Group axisGroup;
    private Group world;
    private Label positionLabel;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        BorderPane container = new BorderPane();
        container.setTop(new Label("Hello World"));

        var group = createWorld();


        SubScene subScene = new SubScene(group, 300, 300, true, SceneAntialiasing.BALANCED);


        var camera = new PerspectiveCamera(true);
        camera.setNearClip(1.0);
        camera.setFarClip(250000.0);
        camera.setTranslateZ(-500);
        var cameraGroup = new Group(camera);
        cameraGroup.setRotationAxis(Rotate.Y_AXIS);
        subScene.setCamera(camera);

        group.getChildren().add(cameraGroup);

        SubSceneResizer subSceneResizer = new SubSceneResizer(subScene);
        container.setCenter(subSceneResizer);

        // show the 3D position under the mouse below the 3D view
        positionLabel = new Label();
        positionLabel.setStyle("-fx-font-family: monospace; -fx-padding: 4;");
        container.setBottom(positionLabel);
        updatePositionLabel(null);
        subScene.addEventHandler(MouseEvent.MOUSE_MOVED, e -> updatePositionLabel(e.getPickResult()));
        subScene.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> updatePositionLabel(e.getPickResult()));
        subScene.addEventHandler(MouseEvent.MOUSE_EXITED, e -> updatePositionLabel(null));


        RotateTransition rotateTransition = new RotateTransition();

        //Setting the duration for the transition
        rotateTransition.setDuration(Duration.seconds(20));

        //Setting the node for the transition
        rotateTransition.setNode(cameraGroup);

        //Setting the angle of the rotation
        rotateTransition.setByAngle(360);

        //Setting the cycle count for the transition
        rotateTransition.setCycleCount(50);

        //Setting auto reverse value to false
        rotateTransition.setAutoReverse(false);

        //Playing the animation
        rotateTransition.play();

        var scene = new Scene(container, 300, 300, true, SceneAntialiasing.BALANCED);
        primaryStage.setTitle("spiel und spass");
        primaryStage.setScene(scene);
        primaryStage.show();




    }

    /**
     * Show the 3D position of the first object hit by the ray through the mouse position.
     * <p>
     * JavaFX casts the pick ray from the camera through the 2D mouse position and returns the
     * closest intersected node together with the intersection point in that node's local
     * coordinates. This point is transformed to the world coordinate system (z up).
     *
     * @param pickResult the pick result of the mouse event, null if the mouse left the view
     */
    private void updatePositionLabel(PickResult pickResult) {
        Node node = pickResult == null ? null : pickResult.getIntersectedNode();
        Point3D hitLocal = pickResult == null ? null : pickResult.getIntersectedPoint();
        if (node == null || hitLocal == null || !isInWorld(node)) {
            positionLabel.setText("X: -  Y: -  Z: -");
            return;
        }
        Point3D hitWorld = world.sceneToLocal(node.localToScene(hitLocal));
        String name = node.getId() != null ? node.getId() : node.getClass().getSimpleName();
        positionLabel.setText(String.format(Locale.US, "X: %.2f  Y: %.2f  Z: %.2f  on %s  (distance %.1f)",
                hitWorld.getX(), hitWorld.getY(), hitWorld.getZ(), name, pickResult.getIntersectedDistance()));
    }

    private boolean isInWorld(Node node) {
        for (Node n = node; n != null; n = n.getParent()) {
            if (n == world) {
                return true;
            }
        }
        return false;
    }

    private Group createWorld() {
        var root = new Group(); // y down, z forward, x right
        world = new Group();
        world.setRotationAxis(new Point3D(1,0,0));
        world.setRotate(90);
        root.getChildren().add(world);
        var coosys1 = new Group();
        world.getChildren().add(coosys1);


        final Box xAxis = new Box(120, 2, 2);
        xAxis.setTranslateX(60.0);
        final Box yAxis = new Box(2, 120, 2);
        yAxis.setTranslateY(60.0);
        final Box zAxis = new Box(2, 2, 120);
        zAxis.setTranslateZ(60.0);

        xAxis.setMaterial(new PhongMaterial(Color.RED));
        yAxis.setMaterial(new PhongMaterial(Color.GREEN));
        zAxis.setMaterial(new PhongMaterial(Color.BLUE));

        xAxis.setId("x-axis");
        yAxis.setId("y-axis");
        zAxis.setId("z-axis");

        // something larger to hit with the mouse
        final Box cube = new Box(40, 40, 40);
        cube.setId("cube");
        cube.setTranslateX(60);
        cube.setTranslateY(60);
        cube.setTranslateZ(20);
        cube.setMaterial(new PhongMaterial(Color.LIGHTGRAY));
        world.getChildren().add(cube);

        axisGroup = new Group();
        axisGroup.getChildren().addAll(xAxis, yAxis, zAxis);
        world.getChildren().add(axisGroup);


        return root;
    }
}
