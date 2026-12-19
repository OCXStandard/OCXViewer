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
package de.cadoculus.ocxviewer.views.threed;

import de.cadoculus.ocxviewer.models.InformationProvider;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;

public class Point3D extends Group implements InformationProvider {


    private final double x;
    private final double y;
    private final double z;
    private final String information;
    private Color colour = Color.RED;
    private final PhongMaterial material = new PhongMaterial();

    public Point3D(String id, double x, double y, double z, String information) {
        this(id, 0.05, x, y, z, information, null);
    }

    public Point3D(String name, double size, double x, double y, double z,
                   String information, Color colour) {
        setId(name);
        this.x = x;
        this.y = y;
        this.z = z;
        this.information = information;

        this.colour = colour != null ? colour : this.colour;

        updateMaterial();

        var box = new javafx.scene.shape.Box(size, size, size);
        box.setMaterial(material);
        getChildren().add(box);
        setTranslateX(x);
        setTranslateY(y);
        setTranslateZ(z);

    }


    public Color getColour() {
        return colour;
    }

    public void setColour(Color colour) {
        if (colour == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        this.colour = colour;
        updateMaterial();
    }

    private void updateMaterial() {

        material.setDiffuseColor(colour);
        material.setSpecularColor(Color.gray(0.1));
        material.setSpecularPower(8);
    }


    @Override
    public String getName() {
        return getId();
    }

    @Override
    public String getInformation() {
        return information;
    }
}
