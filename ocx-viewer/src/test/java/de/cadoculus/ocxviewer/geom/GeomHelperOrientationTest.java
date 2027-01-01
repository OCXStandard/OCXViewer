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
package de.cadoculus.ocxviewer.geom;

import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import jakarta.xml.bind.JAXBElement;
import oasis.unitsml.Unit;
import oasis.unitsml.UnitSet;
import oasis.unitsml.UnitsML;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import javax.xml.namespace.QName;

import static org.junit.jupiter.api.Assertions.*;

class GeomHelperOrientationTest {

    private static Unit mm;

    @BeforeAll
    static void setUp() {
        mm = UnitHelper.getMilliMeterUnit();
        var ocx = new OcxXMLT();
        ocx.setUnitsML(new UnitsML());
        ocx.getUnitsML().setUnitSet(new UnitSet());
        ocx.getUnitsML().getUnitSet().getUnits().add(mm);
        ocx.setForm(new JAXBElement<>(new QName("Form"), FormT.class, new Vessel()));
        WorkingContext.getInstance().setOcx(ocx);
    }

    private static Point3DT point(double x, double y, double z) {
        return UnitHelper.toPoint(new Point3d(x, y, z), mm);
    }

    private static Vector3DT vector(double x, double y, double z) {
        var vector = new Vector3DT();
        vector.getDirections().add(x);
        vector.getDirections().add(y);
        vector.getDirections().add(z);
        return vector;
    }

    private static Inclination inclination(double x, Vector3DT web, Vector3DT flange) {
        var inclination = new Inclination();
        inclination.setPosition(point(x, 0, 0));
        inclination.setWebDirection(web);
        inclination.setFlangeDirection(flange);
        return inclination;
    }

    /** Along X from 0 to 1000, web turning from Z to Y between 200 and 800, given in reverse order. */
    private static Stiffener stiffener() {
        var line = new Line3DT();
        line.setStartPoint(point(0, 0, 0));
        line.setEndPoint(point(1000, 0, 0));
        var curve = new CompositeCurve3DT();
        curve.getPolyLine3DsAndLine3DsAndNURBS3DS().add(line);
        var trace = new TraceLine();
        trace.setCompositeCurve3D(curve);
        var stiffener = new Stiffener();
        stiffener.setTraceLine(trace);
        stiffener.getInclinations().add(inclination(800, vector(0, 2, 0), vector(0, 0, -1)));
        stiffener.getInclinations().add(inclination(200, vector(0, 0, 1), vector(0, 1, 0)));
        return stiffener;
    }

    private static void assertDirection(double y, double z, Vector3d actual) {
        assertTrue(actual.epsilonEquals(new Vector3d(0, y, z), 1e-9), actual::toString);
    }

    @Test
    void turnsEvenlyBetweenTheInclinations() {
        var stiffener = stiffener();
        // a third of the quarter turn
        var angle = Math.toRadians(30);
        assertDirection(Math.sin(angle), Math.cos(angle), GeomHelper.getWebDirectionAt(stiffener, point(400, 0, 0)));
        assertDirection(Math.cos(angle), -Math.sin(angle), GeomHelper.getFlangeDirectionAt(stiffener, point(400, 0, 0)));
    }

    @Test
    void keepsTheDirectionsBeyondTheOuterInclinations() {
        var stiffener = stiffener();
        assertDirection(0, 1, GeomHelper.getWebDirectionAt(stiffener, point(0, 0, 0)));
        assertDirection(1, 0, GeomHelper.getWebDirectionAt(stiffener, point(1000, 0, 0)));
    }

    @Test
    void acceptsHalfAMetreAndNotMore() {
        var stiffener = stiffener();
        assertDirection(0, 1, GeomHelper.getWebDirectionAt(stiffener, point(100, 500, 0)));
        var error = assertThrows(IllegalArgumentException.class,
                () -> GeomHelper.getWebDirectionAt(stiffener, point(100, 500.1, 0)));
        assertTrue(error.getMessage().contains("away from the trace line"));
    }

    @Test
    void needsAnInclination() {
        var stiffener = stiffener();
        stiffener.getInclinations().clear();
        assertThrows(IllegalArgumentException.class, () -> GeomHelper.getWebDirectionAt(stiffener, point(100, 0, 0)));
    }
}
