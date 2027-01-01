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

import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.LugPlateRef;
import org.ocx_schema.v3x.Plate;

import java.util.List;
import java.util.function.BiFunction;

/**
 * The table of the lug plates of a slot, one row per reference, with a search field.
 *
 * @author Carsten Zerbst
 */
final class LugPlateTable {

    private LugPlateTable() {
    }

    /**
     * @param lugs          the references to the lug plates
     * @param referenceNode creates the link to a referenced object of the given type
     * @return the search field and the table
     */
    static VBox create(List<LugPlateRef> lugs, BiFunction<ReferenceBaseTImpl, String, Node> referenceNode) {
        return PenetrationTable.searchable(lugs, "search Lug Plate by name",
                (lug, wanted) -> PenetrationTable.contains(name(lug), wanted)
                        || PenetrationTable.contains(id(lug), wanted),
                List.of(
                        PenetrationTable.nodeColumn("ID", LugPlateTable::id,
                                lug -> PenetrationTable.withText(referenceNode.apply(lug, "Plate"), id(lug))),
                        PenetrationTable.column("GUID", LugPlateRef::getGUIDRef),
                        PenetrationTable.column("Name", LugPlateTable::name),
                        PenetrationTable.quantityColumn("Connection [mm]", LugPlateRef::getConnectionLength),
                        PenetrationTable.quantityColumn("Above [mm]", LugPlateRef::getDistanceAbove)),
                new int[]{90, 150, 110, 130, 100});
    }

    /** @return the referenced plate, null if unresolved */
    private static IdBaseT plate(LugPlateRef lug) {
        var target = lug.getLocalRef() instanceof IdBaseT local ? local : lug.getReferenced();
        return target instanceof IdBaseT element ? element : null;
    }

    private static String id(LugPlateRef lug) {
        var plate = plate(lug);
        return plate == null ? null : plate.getId();
    }

    private static String name(LugPlateRef lug) {
        return plate(lug) instanceof Plate plate ? plate.getName() : null;
    }
}
