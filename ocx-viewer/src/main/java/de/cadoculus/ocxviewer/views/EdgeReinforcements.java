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
package de.cadoculus.ocxviewer.views;

import jakarta.xml.bind.JAXBElement;
import org.ocx_schema.v3x.*;

import java.util.*;

/**
 * Finds edge reinforcements and the parts around them in a vessel.
 *
 * @author Carsten Zerbst
 */
final class EdgeReinforcements {

    private EdgeReinforcements() {
    }

    /**
     * @return every edge reinforcement of the vessel's panels and brackets, each once
     */
    static List<EdgeReinforcement> collect(Vessel vessel) {
        var found = Collections.newSetFromMap(new IdentityHashMap<EdgeReinforcement, Boolean>());
        var result = new ArrayList<EdgeReinforcement>();
        if (vessel == null) {
            return result;
        }
        var stiffenedBy = new ArrayList<StiffenedBy>();
        vessel.getPanels().forEach(panel -> stiffenedBy.add(panel.getStiffenedBy()));
        brackets(vessel).forEach(bracket -> stiffenedBy.add(bracket.getStiffenedBy()));
        for (var by : stiffenedBy) {
            if (by == null) {
                continue;
            }
            for (var part : by.getStiffenersAndEdgeReinforcements()) {
                if (part instanceof EdgeReinforcement reinforcement && found.add(reinforcement)) {
                    result.add(reinforcement);
                }
            }
        }
        return result;
    }

    private static List<Bracket> brackets(Vessel vessel) {
        var result = new ArrayList<>(vessel.getBrackets());
        for (Panel panel : vessel.getPanels()) {
            if (panel.getComposedOf() != null) {
                result.addAll(panel.getComposedOf().getBrackets());
            }
        }
        return result;
    }

    /**
     * @param curve a free edge curve or the curve of an inner contour
     * @return the panel, plate or bracket whose limits or cut outs contain the curve, null if there is none
     */
    static IdBaseT ownerOfCurve(Vessel vessel, Object curve) {
        if (vessel == null) {
            return null;
        }
        var plates = new ArrayList<>(vessel.getPlates());
        for (Panel panel : vessel.getPanels()) {
            if (contains(panel.getLimitedBy(), panel.getCutBy(), curve)) {
                return panel;
            }
            if (panel.getComposedOf() != null) {
                plates.addAll(panel.getComposedOf().getPlates());
            }
        }
        for (var plate : plates) {
            if (contains(plate.getLimitedBy(), null, curve)) {
                return plate;
            }
        }
        for (var bracket : brackets(vessel)) {
            if (contains(bracket.getLimitedBy(), bracket.getCutBy(), curve)) {
                return bracket;
            }
        }
        return null;
    }

    private static boolean contains(LimitedBy limits, CutBy cuts, Object curve) {
        var entries = new ArrayList<Object>();
        if (limits != null) {
            entries.addAll(limits.getFreeEdgeCurve3DsAndBoundedReves());
        }
        if (cuts != null) {
            entries.addAll(cuts.getHole2DContoursAndInnerContours());
        }
        for (Object entry : entries) {
            Object value = entry instanceof JAXBElement<?> element ? element.getValue() : entry;
            if (value == curve || value instanceof Contour3DT contour
                    && contour.getCurve3Ds().stream().anyMatch(c -> c.getValue() == curve)) {
                return true;
            }
        }
        return false;
    }
}
