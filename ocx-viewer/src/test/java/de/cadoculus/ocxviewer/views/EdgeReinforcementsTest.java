package de.cadoculus.ocxviewer.views;

import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EdgeReinforcementsTest {

    private static final ObjectFactory FACTORY = new ObjectFactory();

    private static StiffenedBy stiffenedBy(StructurePartT... parts) {
        var stiffenedBy = FACTORY.createStiffenedBy();
        stiffenedBy.getStiffenersAndEdgeReinforcements().addAll(List.of(parts));
        return stiffenedBy;
    }

    @Test
    void collectsFromPanelsAndBrackets() {
        var onPanel = List.of(FACTORY.createEdgeReinforcement(), FACTORY.createEdgeReinforcement());
        var onVesselBracket = FACTORY.createEdgeReinforcement();
        var onPanelBracket = FACTORY.createEdgeReinforcement();

        var vessel = FACTORY.createVessel();
        var panel = FACTORY.createPanel();
        panel.setStiffenedBy(stiffenedBy(onPanel.get(0), FACTORY.createStiffener(), onPanel.get(1)));
        var composedOf = FACTORY.createComposedOf();
        var panelBracket = FACTORY.createBracket();
        panelBracket.setStiffenedBy(stiffenedBy(onPanelBracket));
        composedOf.getBrackets().add(panelBracket);
        panel.setComposedOf(composedOf);
        vessel.getPanels().add(panel);
        var bracket = FACTORY.createBracket();
        bracket.setStiffenedBy(stiffenedBy(onVesselBracket));
        vessel.getBrackets().add(bracket);

        var found = EdgeReinforcements.collect(vessel);

        assertEquals(4, found.size());
        assertSame(onPanel.get(0), found.get(0));
        assertSame(onVesselBracket, found.get(2));
        assertSame(onPanelBracket, found.get(3));
    }

    @Test
    void emptyVessel() {
        assertTrue(EdgeReinforcements.collect(FACTORY.createVessel()).isEmpty());
        assertTrue(EdgeReinforcements.collect(null).isEmpty());
    }

    @Test
    void ownerOfAnEdgeCurve() {
        var curve = FACTORY.createFreeEdgeCurve3D();
        var limitedBy = FACTORY.createLimitedBy();
        limitedBy.getFreeEdgeCurve3DsAndBoundedReves().add(curve);
        var plate = FACTORY.createPlate();
        plate.setLimitedBy(limitedBy);
        var vessel = FACTORY.createVessel();
        vessel.getPlates().add(plate);

        assertSame(plate, EdgeReinforcements.ownerOfCurve(vessel, curve));
        assertNull(EdgeReinforcements.ownerOfCurve(vessel, FACTORY.createFreeEdgeCurve3D()));
    }
}
