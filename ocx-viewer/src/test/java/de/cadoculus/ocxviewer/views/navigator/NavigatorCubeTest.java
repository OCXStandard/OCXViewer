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

import javafx.geometry.Point3D;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavigatorCubeTest {

    @Test
    void cubeHas26PickableFacetsWithTheirNormals() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var cube = new NavigatorCube(60);
            assertEquals(60 * NavigatorCube.SCENE_FACTOR, cube.getWidth(), 1e-9);

            var views = cube.getFacetViews();
            assertEquals(26, views.size());
            var normals = new HashSet<List<Integer>>();
            views.forEach((view, facet) -> {
                assertFalse(view.isMouseTransparent());
                assertTrue(view.getUserData() instanceof CubeGeometry.Facet);
                normals.add(List.of(facet.nx(), facet.ny(), facet.nz()));
            });
            assertEquals(26, normals.size());
        });
    }

    @Test
    void labelledFacesGetATextureOthersTheBackgroundColour() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var cube = new NavigatorCube(60);
            var colours = new NavigatorColours(Color.RED, Color.BLUE, Color.BLACK, Color.YELLOW);
            cube.setColours(colours);
            cube.getFacetViews().forEach((view, facet) -> {
                var material = (PhongMaterial) view.getMaterial();
                if (facet.label() != null) {
                    assertNotNull(material.getDiffuseMap(), facet.name());
                } else {
                    assertEquals(Color.RED, material.getDiffuseColor(), facet.name());
                }
            });
        });
    }

    @Test
    void resizeRebuilds() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var cube = new NavigatorCube(60);
            cube.setCubeWidth(100);
            assertEquals(100 * NavigatorCube.SCENE_FACTOR, cube.getWidth(), 1e-9);
            assertEquals(26, cube.getFacetViews().size());
            cube.setOrientation(CameraPose.looking(Point3D.ZERO, new Point3D(0, 0, -1), new Point3D(0, 1, 0), 10));
        });
    }
}
