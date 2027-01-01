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

import de.cadoculus.ocxviewer.mcp.ModelGraph;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import org.ocx_schema.v3x.Penetration;
import org.ocx_schema.v3x.EdgeReinforcement;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.Seam;
import org.ocx_schema.v3x.Vessel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The path from the navigation tree to the page of an element, independent of the page currently shown.
 *
 * @author Carsten Zerbst
 */
public final class PagePaths {

    /** The tree page listing the elements of a page. */
    private static final Map<Class<? extends Page>, Class<? extends Page>> TREE_PAGES = Map.ofEntries(
            Map.entry(PanelPage.class, PanelsPage.class),
            Map.entry(PlatePage.class, PlatesPage.class),
            Map.entry(StiffenerPage.class, StiffenersPage.class),
            Map.entry(EdgeReinforcementPage.class, EdgeReinforcementsPage.class),
            Map.entry(BracketPage.class, BracketsPage.class),
            Map.entry(PillarPage.class, PillarsPage.class),
            Map.entry(EquipmentPage.class, EquipmentsPage.class),
            Map.entry(MaterialPage.class, MaterialCataloguePage.class),
            Map.entry(BarSectionPage.class, BarSectionsPage.class),
            Map.entry(HolePage.class, HoleShapePage.class),
            Map.entry(CatalogueBracketPage.class, BracketCataloguePage.class),
            Map.entry(SurfacePage.class, ReferenceSurfacesPage.class),
            Map.entry(SurfaceCollectionPage.class, ReferenceSurfacesPage.class),
            Map.entry(RefPlanePage.class, ReferenceSurfacesPage.class),
            Map.entry(CompartmentPage.class, ArrangementPage.class),
            Map.entry(PhysicalSpacePage.class, ArrangementPage.class));

    private PagePaths() {
    }

    /**
     * @param model  the graph of the open model
     * @param nodeId the ID of a node of the graph
     * @return the breadcrumbs from the tree page to the page of the node, without any page instances
     * @throws IllegalArgumentException if there is no page for the node
     */
    public static List<BreadcrumbRecord> forNode(ModelGraph model, String nodeId) {
        var node = model.node(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("node not found: " + nodeId);
        }
        var noPage = "There is no page for a node of type " + node.type() + ".";
        if (!(model.source(nodeId) instanceof IdBaseT element)) {
            throw new IllegalArgumentException(noPage);
        }
        if (element instanceof Vessel) {
            return List.of(new BreadcrumbRecord(VesselDataPage.NAME, VesselDataPage.class, null, null));
        }
        var pageClass = AbstractDataViewPage.pageClassFor(element);
        if (pageClass == null) {
            throw new IllegalArgumentException(noPage);
        }

        var path = new ArrayList<BreadcrumbRecord>();
        if (element instanceof Seam || element instanceof EdgeReinforcement || element instanceof Penetration) {
            // shown below the page of the element it belongs to, e.g. a panel
            var owner = model.owner(nodeId);
            if (owner == null) {
                throw new IllegalArgumentException(noPage);
            }
            path.addAll(forNode(model, owner));
        } else {
            var tree = TREE_PAGES.get(pageClass);
            if (tree == null) {
                throw new IllegalArgumentException(noPage);
            }
            path.add(new BreadcrumbRecord(tree.getSimpleName(), tree, null, null));
        }
        path.add(new BreadcrumbRecord(element.getId(), pageClass, null, element));
        return path;
    }
}
