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

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Bracket;
import org.ocx_schema.v3x.BracketParameters;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BracketPageTest {

    @BeforeAll
    static void setUp() throws Exception {
        WorkingContext.getInstance().setOcx(new OCXParser(new File("data/Endcut/endcuts_v330.3docx")).parse().ocx());
    }

    private static Bracket bracket(double angle, Integer supports) {
        var mm = UnitHelper.getMilliMeterUnit();
        var parameters = new BracketParameters();
        parameters.setOrigin(UnitHelper.toPoint(new Point3d(), mm));
        parameters.setUDirection(UnitHelper.toVector(new Vector3d(1, 0, 0)));
        parameters.setVDirection(UnitHelper.toVector(
                new Vector3d(Math.cos(Math.toRadians(angle)), Math.sin(Math.toRadians(angle)), 0)));
        parameters.setArmLengthU(UnitHelper.toQuantity(200, mm));
        parameters.setArmLengthV(UnitHelper.toQuantity(150, mm));
        parameters.setNumberOfSupports(supports);
        var bracket = new Bracket();
        bracket.setId("b1");
        bracket.setName("bracket");
        bracket.setBracketParameters(parameters);
        return bracket;
    }

    /** The Dimensions tab of the page of a bracket. */
    private static GridPane dimensions(BracketPage page) {
        var tabs = (TabPane) ((GridPane) page.getCenter()).getChildren().stream()
                .filter(TabPane.class::isInstance).findFirst().orElseThrow();
        assertEquals(List.of("Sketch", "Dimensions"), tabs.getTabs().stream().map(Tab::getText).toList());
        return (GridPane) ((ScrollPane) tabs.getTabs().get(1).getContent()).getContent();
    }

    /** The label texts of the grid by their position "column/row". */
    private static Map<String, String> labels(GridPane grid) {
        var labels = new HashMap<String, String>();
        for (Node node : grid.getChildren()) {
            if (node instanceof Label label) {
                labels.put(GridPane.getColumnIndex(node) + "/" + GridPane.getRowIndex(node), label.getText());
            }
        }
        return labels;
    }

    private static List<String> warnings(GridPane grid) {
        return grid.getChildren().stream()
                .filter(atlantafx.base.controls.Message.class::isInstance)
                .map(node -> ((atlantafx.base.controls.Message) node).getDescription())
                .filter(text -> text.contains("opening angle"))
                .toList();
    }

    private static Page parent() {
        return new AbstractDataViewPage("Brackets") {
        };
    }

    @Test
    void twoColumnsWithDashesForAbsentValues() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var labels = labels(dimensions(new BracketPage(bracket(90, 2), parent())));
            var expected = List.of(
                    List.of("Origin"),
                    List.of("U-Direction", "V-Direction"),
                    List.of("Arm Length U", "Arm Length V"),
                    List.of("U Nose", "V Nose"),
                    List.of("Free Edge Radius"),
                    List.of("Feature Cope Radius"),
                    List.of("Feature Cope Length (U)", "Feature Cope Height (V)"),
                    List.of("Has Edge Reinforcement", "Reinforcement Type"),
                    List.of("Number of Supports"));
            var first = labels.entrySet().stream().filter(e -> e.getValue().equals("Origin")).findFirst().orElseThrow();
            int row = Integer.parseInt(first.getKey().split("/")[1]);
            for (var names : expected) {
                assertEquals(names.getFirst(), labels.get("0/" + row));
                if (names.size() > 1) {
                    assertEquals(names.get(1), labels.get("2/" + row));
                } else {
                    assertNull(labels.get("2/" + row));
                }
                row++;
            }
            // the nose row has no values
            assertEquals("-", labels.get("1/" + (row - 6)));
            assertEquals("-", labels.get("3/" + (row - 6)));
            // the data file is 3.3.0, the supports are shown for every version with a value
            assertEquals("2", labels.get("1/" + (row - 1)));
        });
    }

    @Test
    void sketchCanvasFillsItsPaneAfterLayout() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var page = new BracketPage(bracket(90, null), parent());
            var root = new BorderPane();
            new Scene(root, 1200, 900);
            root.applyCss();
            root.layout();
            root.setCenter(page);
            root.applyCss();
            root.layout();

            var tabs = (TabPane) ((GridPane) page.getCenter()).getChildren().stream()
                    .filter(TabPane.class::isInstance).findFirst().orElseThrow();
            var pane = (Pane) tabs.getTabs().getFirst().getContent();
            var canvas = (Canvas) pane.getChildren().stream()
                    .filter(Canvas.class::isInstance).findFirst().orElseThrow();
            assertTrue(pane.getHeight() > 100, "pane height " + pane.getHeight());
            assertEquals(pane.getWidth(), canvas.getWidth(), 0.5);
            assertEquals(pane.getHeight(), canvas.getHeight(), 0.5);
        });
    }

    @Test
    void openingAngleWarning() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            assertTrue(warnings(dimensions(new BracketPage(bracket(120, null), parent()))).isEmpty());
            var wide = warnings(dimensions(new BracketPage(bracket(135, null), parent())));
            assertEquals(1, wide.size());
            assertTrue(wide.getFirst().contains("135"), wide.getFirst());
        });
    }
}
