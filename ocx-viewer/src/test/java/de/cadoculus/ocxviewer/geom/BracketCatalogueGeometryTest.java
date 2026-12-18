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

import de.cadoculus.ocxviewer.logging.LoggerHelper;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Check the geometry of 3.3.0 brackets, which reference a catalogue bracket and place it with a Transformation.
 */
class BracketCatalogueGeometryTest {

    private static final double EPS = 1e-6;

    @BeforeAll
    static void setUp() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    private static Bracket createBracket(TransformationT transformation) {
        var mm = UnitHelper.getMilliMeterUnit();

        var parameters = new CatalogueBracketParametersT();
        parameters.setOrigin(UnitHelper.toPoint(new Point3d(0, 0, 0), mm));
        parameters.setUDirection(UnitHelper.toVector(new Vector3d(1, 0, 0)));
        parameters.setVDirection(UnitHelper.toVector(new Vector3d(0, 1, 0)));
        parameters.setArmLengthU(UnitHelper.toQuantity(200, mm));
        parameters.setArmLengthV(UnitHelper.toQuantity(150, mm));

        var catalogueBracket = new CatalogueBracket();
        catalogueBracket.setId("cb1");
        catalogueBracket.setCatalogueBracketParameters(parameters);

        var ref = new CatalogueBracketRefT();
        ref.setLocalRef(catalogueBracket);

        var bracket = new Bracket();
        bracket.setId("b1");
        bracket.setCatalogueBracketRef(ref);
        bracket.setTransformation(transformation);
        return bracket;
    }

    private static TransformationT transformation(Point3d origin, Vector3d primary, Vector3d secondary) {
        var transformation = new TransformationT();
        transformation.setOrigin(UnitHelper.toPoint(origin, UnitHelper.getMilliMeterUnit()));
        transformation.setPrimaryAxis(UnitHelper.toVector(primary));
        transformation.setSecondaryAxis(UnitHelper.toVector(secondary));
        return transformation;
    }

    @Test
    void catalogueBracketIsPlacedByTransformation() {
        var bracket = createBracket(transformation(new Point3d(1000, 2000, 3000), new Vector3d(0, 1, 0), new Vector3d(0, 0, 1)));

        var bg = new BracketGeometry(bracket);
        assertEquals(0, bg.getIssues().size(), "unexpected issues " + bg.getIssues());

        var points = bg.getBracketGeometry();
        assertNotNull(points);
        assertTrue(points.origin().epsilonEquals(new Point3d(1000, 2000, 3000), EPS), "origin " + points.origin());
        assertTrue(points.uDirection().epsilonEquals(new Vector3d(0, 1, 0), EPS), "u " + points.uDirection());
        assertTrue(points.vDirection().epsilonEquals(new Vector3d(0, 0, 1), EPS), "v " + points.vDirection());
        assertTrue(points.p1().epsilonEquals(new Point3d(1000, 2200, 3000), EPS), "p1 " + points.p1());
        assertTrue(points.p2().epsilonEquals(new Point3d(1000, 2000, 3150), EPS), "p2 " + points.p2());
    }

    @Test
    void missingTransformationIsAnIssue() {
        var bracket = createBracket(null);

        var bg = new BracketGeometry(bracket);
        assertNull(bg.getBracketGeometry());
        assertTrue(bg.getIssues().stream().anyMatch(i -> i.contains("Transformation")), "issues " + bg.getIssues());
    }

    @Test
    void parallelAxesAreAnIssue() {
        var bracket = createBracket(transformation(new Point3d(0, 0, 0), new Vector3d(1, 0, 0), new Vector3d(2, 0, 0)));

        var bg = new BracketGeometry(bracket);
        assertNull(bg.getBracketGeometry());
        assertTrue(bg.getIssues().stream().anyMatch(i -> i.contains("parallel")), "issues " + bg.getIssues());
    }

    @Test
    void secondaryAxisIsOrthogonalised() {
        var matrix = BracketGeometry.toMatrix(transformation(new Point3d(0, 0, 0), new Vector3d(1, 0, 0), new Vector3d(1, 1, 0)));
        var y = new Vector3d();
        var tmp = new double[4];
        matrix.getColumn(1, tmp);
        y.set(tmp[0], tmp[1], tmp[2]);
        assertTrue(y.epsilonEquals(new Vector3d(0, 1, 0), EPS), "y " + y);
    }
}
