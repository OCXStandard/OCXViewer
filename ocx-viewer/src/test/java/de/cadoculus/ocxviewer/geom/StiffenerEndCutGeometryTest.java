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

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.models.SectionType;
import oasis.unitsml.EnumeratedRootUnit;
import oasis.unitsml.RootUnits;
import oasis.unitsml.Unit;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.*;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class StiffenerEndCutGeometryTest {

    private static final ObjectFactory FACTORY = new ObjectFactory();

    private static QuantityT quantity(double value) {
        var quantity = FACTORY.createQuantityT();
        quantity.setNumericvalue(value);
        return quantity;
    }

    private static StiffenerEndCutGeometry.End end1(EndCutT endCut) {
        var stiffener = new Stiffener();
        stiffener.setEndCutEnd1(endCut);
        return StiffenerEndCutGeometry.of(stiffener).end1();
    }

    private static EndCutT endCut(double cutback, Double angle, Double nose) {
        var endCut = FACTORY.createEndCutT();
        endCut.setCutbackDistance(quantity(cutback));
        if (angle != null) endCut.setWebCutBackAngle(quantity(angle));
        if (nose != null) endCut.setWebNoseHeight(quantity(nose));
        return endCut;
    }

    @Test
    void noEndCutsAndNoSectionGiveASquareNominalProfile() {
        var geometry = StiffenerEndCutGeometry.of(new Stiffener());
        assertTrue(geometry.nominalHeight());
        assertEquals(StiffenerEndCutGeometry.NOMINAL_HEIGHT, geometry.height());
        assertEquals(0, geometry.end1().extent(geometry.height(), 0));
        assertEquals(90, geometry.end2().angle());
    }

    @Test
    void noseAndAngle() {
        var end = end1(endCut(25, 45.0, 15.0));
        assertEquals(25, end.cutback());
        assertEquals(15, end.nose());
        assertEquals(185, end.run(200), 1e-9);
        assertTrue(end.warnings().isEmpty());
    }

    @Test
    void missingAngleIsSquareAndWarnsOnlyWithANose() {
        assertEquals(0, end1(endCut(5, null, null)).run(200));
        assertTrue(end1(endCut(5, null, null)).warnings().isEmpty());
        assertEquals(1, end1(endCut(5, null, 15.0)).warnings().size());
    }

    @Test
    void anglesOutOfRangeAreDrawnSquare() {
        for (var angle : new double[]{0, 10, 100, -5}) {
            var end = end1(endCut(0, angle, null));
            assertEquals(90, end.angle());
            assertFalse(end.angleGiven());
            assertEquals(1, end.warnings().size());
        }
        for (var angle : new double[]{20, 90}) {
            assertTrue(end1(endCut(0, angle, null)).warnings().isEmpty());
        }
    }

    @Test
    void anglesInRadian() {
        var root = new EnumeratedRootUnit();
        root.setUnit("radian");
        var roots = new RootUnits();
        roots.getEnumeratedRootUnits().add(root);
        var unit = new Unit();
        unit.setRootUnits(roots);
        var endCut = endCut(0, 0.7854, null);
        endCut.getWebCutBackAngle().setUnit(unit);

        assertEquals(45, end1(endCut).angle(), 0.01);
        assertTrue(end1(endCut).warnings().isEmpty());
    }

    @Test
    void copeDefaultsAndMissingRadius() {
        var radiusOnly = FACTORY.createFeatureCopeT();
        radiusOnly.setCopeRadius(quantity(20));
        var noRadius = FACTORY.createFeatureCopeT();
        noRadius.setCopeLength(quantity(30));
        noRadius.setCopeHeight(quantity(30));
        var endCut = endCut(0, 90.0, null);
        endCut.getFeatureCopes().add(radiusOnly);
        endCut.getFeatureCopes().add(noRadius);

        var end = end1(endCut);
        assertEquals(java.util.List.of(new StiffenerEndCutGeometry.Cope(20, 20, 0, false, false)), end.copes());
        assertEquals(1, end.warnings().size());
        assertEquals(40, end.extent(200, 0));
    }

    @Test
    void aLongCutTakesAtMostAQuarterOfTheWidth() {
        var stiffener = new Stiffener();
        stiffener.setEndCutEnd1(endCut(500, 20.0, null));
        var geometry = StiffenerEndCutGeometry.of(stiffener);
        var scale = geometry.scale(1000, 300);
        assertEquals(250, geometry.end1().extent(geometry.height(), 0) * scale, 1e-9);
        // without cuts the height decides
        assertEquals(1.5, StiffenerEndCutGeometry.of(new Stiffener()).scale(1000, 300), 1e-9);
    }

    @Test
    void sampleFile() throws Exception {
        var vessel = (Vessel) new OCXParser(new File("data/Endcut/endcuts_v330.3docx")).parse().ocx()
                .getForm().getValue();
        var geometry = StiffenerEndCutGeometry.of((Stiffener) vessel.getStiffeners().getFirst());
        assertEquals(60, geometry.end1().angle());
        assertEquals(2, geometry.end1().copes().size());
        assertEquals(90, geometry.end2().angle());
    }

    @Test
    void heightOfEveryBarSectionType() throws Exception {
        var result = new OCXParser(new File("data/BarSections/all_barsections_v320.3docx")).parse();
        var panel = (Panel) ((Vessel) result.ocx().getForm().getValue()).getPanels().getFirst();
        for (var entry : panel.getStiffenedBy().getStiffenersAndEdgeReinforcements()) {
            var stiffener = (Stiffener) entry;
            var section = (BarSection) stiffener.getSectionRef().getReferenced();
            var geometry = StiffenerEndCutGeometry.of(stiffener);
            assertEquals(section.getUserDefinedBarSection() != null, geometry.nominalHeight(), section.getId());
        }
    }

    @Test
    void onlySlopedStatedAnglesAreDimensioned() {
        assertTrue(end1(endCut(0, 45.0, null)).angleDimensioned());
        assertFalse(end1(endCut(25, 90.0, null)).angleDimensioned());
        assertFalse(end1(endCut(25, null, null)).angleDimensioned());
        assertFalse(end1(endCut(25, 10.0, null)).angleDimensioned());
    }

    private static Stiffener stiffener(SectionType type, double flangeDirectionY, EndCutT endCut) {
        var section = new BarSection();
        if (type == SectionType.T_BAR) {
            var bar = FACTORY.createTBar();
            bar.setHeight(quantity(200));
            bar.setWidth(quantity(100));
            section.setTBar(bar);
        } else if (type == SectionType.L_BAR) {
            var bar = FACTORY.createLBar();
            bar.setHeight(quantity(200));
            bar.setWidth(quantity(90));
            section.setLBar(bar);
        } else {
            var bar = FACTORY.createFlatBar();
            bar.setHeight(quantity(200));
            section.setFlatBar(bar);
        }
        var stiffener = new Stiffener();
        var sectionRef = new SectionRef();
        sectionRef.setReferenced(section);
        stiffener.setSectionRef(sectionRef);
        stiffener.setEndCutEnd1(endCut);

        var line = FACTORY.createLine3DT();
        line.setStartPoint(point(0));
        line.setEndPoint(point(5000));
        var curve = FACTORY.createCompositeCurve3DT();
        curve.getPolyLine3DsAndLine3DsAndNURBS3DS().add(line);
        var traceLine = FACTORY.createTraceLine();
        traceLine.setCompositeCurve3D(curve);
        stiffener.setTraceLine(traceLine);

        var inclination = FACTORY.createInclination();
        inclination.setWebDirection(direction(0, 0, 1));
        inclination.setFlangeDirection(direction(0, flangeDirectionY, 0));
        stiffener.getInclinations().add(inclination);
        return stiffener;
    }

    private static Point3DT point(double x) {
        var point = FACTORY.createPoint3DT();
        point.getCoordinates().addAll(java.util.List.of(x, 0.0, 0.0));
        return point;
    }

    private static Vector3DT direction(double x, double y, double z) {
        var vector = FACTORY.createVector3DT();
        vector.getDirections().addAll(java.util.List.of(x, y, z));
        return vector;
    }

    @Test
    void flangeSideFollowsTheFlangeDirection() {
        // looking at the web with X to the right and Z up, +Y points away from the observer
        var away = StiffenerEndCutGeometry.of(stiffener(SectionType.L_BAR, 1, null)).flange();
        var towards = StiffenerEndCutGeometry.of(stiffener(SectionType.L_BAR, -1, null)).flange();
        assertEquals(-1, away.side());
        assertEquals(1, towards.side());
        assertTrue(away.sideKnown());
        assertFalse(away.centred());

        var unknown = stiffener(SectionType.L_BAR, 1, null);
        unknown.setTraceLine(null);
        assertFalse(StiffenerEndCutGeometry.of(unknown).flange().sideKnown());
        assertNull(StiffenerEndCutGeometry.of(stiffener(SectionType.FLAT_BAR, 1, null)).flange());
    }

    @Test
    void flangeCutOfATBar() {
        var endCut = endCut(0, 90.0, null);
        endCut.setFlangeCutBackAngle(quantity(45));
        endCut.setFlangeNoseHeight(quantity(10));
        var geometry = StiffenerEndCutGeometry.of(stiffener(SectionType.T_BAR, 1, endCut));

        assertTrue(geometry.flange().centred());
        assertEquals(50, geometry.flange().reach());
        assertEquals(40, geometry.end1().flange().run(50), 1e-9);
        assertEquals(40, geometry.end1().extent(200, 50), 1e-9);
        assertFalse(geometry.end1().flange().symmetric());
        endCut.setSymmetricFlange(true);
        assertTrue(StiffenerEndCutGeometry.of(stiffener(SectionType.T_BAR, 1, endCut)).end1().flange().symmetric());
    }

    @Test
    void flangeWarnings() {
        var endCut = endCut(0, 90.0, null);
        endCut.setFlangeNoseHeight(quantity(10));
        assertEquals(1, end1(endCut).warnings().size());
        endCut.setFlangeCutBackAngle(quantity(5));
        assertEquals(1, end1(endCut).warnings().size());
        assertFalse(end1(endCut).flange().angleDimensioned());
    }
}
