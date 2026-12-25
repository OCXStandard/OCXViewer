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
package de.cadoculus.ocxviewer.mcp;

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.io.OCXReadResult;
import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import de.cadoculus.ocxviewer.logging.LoggerHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.ocx_schema.v3x.Panel;
import org.ocx_schema.v3x.Stiffener;
import org.ocx_schema.v3x.Vessel;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ModelGraphTest {

    static final File SAMPLE = new File("data/Schema310/brackets.3docx");

    @BeforeAll
    static void setUp() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    static ModelGraph graph(OCXReadResult result) {
        return ModelGraphBuilder.build(result.ocx(), "sample.3docx", result.schemaVersion());
    }

    static ModelGraph graph() throws IOException {
        return graph(new OCXParser(SAMPLE).parse());
    }

    private static List<ModelGraph.Node> ofType(ModelGraph graph, String type) {
        return graph.nodes().stream().filter(n -> n.type().equals(type)).toList();
    }

    private static List<ModelGraph.Link> links(ModelGraph graph, String type) {
        return graph.links().stream().filter(l -> l.type().equals(type)).toList();
    }

    @Test
    void entitiesCatalogueItemsAndDataBlocksAreNodes() throws Exception {
        var graph = graph();
        for (var type : List.of("Vessel", "Panel", "Plate", "Stiffener", "Bracket", "Compartment", "Material",
                "BarSection", "Hole2D", "ClassificationData", "PrincipalParticulars")) {
            assertFalse(ofType(graph, type).isEmpty(), type);
        }
        assertEquals("Vessel", graph.vessel().type());
    }

    @Test
    void valuesAndGeometryAreNoNodes() throws Exception {
        var graph = graph();
        var forbidden = Pattern.compile(".*(3D|3DT|Contour|Point|Vector|Quantity|Geometry|TraceLine|Ref)$");
        for (var type : graph.nodeTypes().keySet()) {
            assertFalse(forbidden.matcher(type).matches(), type);
        }
        var thickness = ofType(graph, "Plate").stream()
                .map(n -> n.properties().get("PlateMaterial.Thickness")).filter(Objects::nonNull).findFirst();
        assertTrue(thickness.orElseThrow() instanceof Map<?, ?> map && map.containsKey("value")
                && map.containsKey("unit"));
    }

    @Test
    void identifiersAreGuidsOrStableUuids() throws Exception {
        var result = new OCXParser(SAMPLE).parse();
        var vessel = (Vessel) result.ocx().getForm().getValue();
        var graph = graph(result);
        assertNotNull(graph.node(vessel.getGUIDRef()));

        var again = graph();
        assertEquals(graph.nodes().stream().map(ModelGraph.Node::id).toList(),
                again.nodes().stream().map(ModelGraph.Node::id).toList());
        assertNotEquals(graph.handle(), again.handle());

        var classification = ofType(graph, "ClassificationData").getFirst().id();
        assertEquals(classification, UUID.fromString(classification).toString());
    }

    @Test
    void duplicateGuidGetsItsOwnId() throws Exception {
        var result = new OCXParser(SAMPLE).parse();
        var panel = ((Vessel) result.ocx().getForm().getValue()).getPanels().getFirst();
        var stiffener = firstStiffener((Vessel) result.ocx().getForm().getValue());
        int before = graph(result).nodes().size();
        stiffener.setGUIDRef(panel.getGUIDRef());

        var graph = graph(result);
        assertEquals(before, graph.nodes().size());
        assertEquals("Panel", graph.node(panel.getGUIDRef()).type());
    }

    @Test
    void containmentAndReferencesBecomeLinks() throws Exception {
        var graph = graph();
        var containment = links(graph, "Vessel2ClassificationData");
        assertEquals(1, containment.size());
        assertEquals(graph.vessel().id(), containment.getFirst().source());

        var materials = links(graph, "Stiffener2Material");
        assertFalse(materials.isEmpty());
        for (var link : materials) {
            assertEquals("Stiffener", graph.node(link.source()).type());
            assertEquals("Material", graph.node(link.target()).type());
        }
        // grouping elements are skipped
        assertFalse(links(graph, "Panel2Stiffener").isEmpty());
        assertFalse(links(graph, "Vessel2Compartment").isEmpty());
        for (var type : graph.nodeTypes().keySet()) {
            assertFalse(List.of("StiffenedBy", "ComposedOf", "Arrangement", "ClassCatalogue", "LimitedBy")
                    .contains(type), type);
        }
    }

    @Test
    void unresolvedReferenceHasNoLink() throws Exception {
        var result = new OCXParser(SAMPLE).parse();
        var stiffener = firstStiffener((Vessel) result.ocx().getForm().getValue());
        ((ReferenceBaseTImpl) stiffener.getMaterialRef()).setReferenced(null);

        var graph = graph(result);
        assertTrue(links(graph, "Stiffener2Material").stream()
                .noneMatch(l -> l.source().equals(stiffener.getGUIDRef())));
    }

    private static Stiffener firstStiffener(Vessel vessel) {
        return vessel.getPanels().stream().map(Panel::getStiffenedBy).filter(Objects::nonNull)
                .flatMap(s -> s.getStiffenersAndEdgeReinforcements().stream())
                .filter(Stiffener.class::isInstance).map(Stiffener.class::cast)
                .filter(s -> s.getMaterialRef() != null).findFirst().orElseThrow();
    }

    /** The repository has no 3.0.0 files, so the namespace of a 3.1.0 file is changed. */
    @Test
    void mapsVersion300(@TempDir Path dir) throws Exception {
        var file = dir.resolve("v300.3docx");
        Files.writeString(file, Files.readString(SAMPLE.toPath())
                .replace("V310", "V300").replace("schemaVersion=\"3.1.0\"", "schemaVersion=\"3.0.0\""));
        var result = new OCXParser(file.toFile()).parse();
        assertEquals(OCXSchemaVersion.V300, result.schemaVersion());
        assertEquals(graph().linkTypes(), graph(result).linkTypes());
    }

    @Test
    void mapsVersions320And330() throws Exception {
        var v330 = graph(new OCXParser(new File("data/Equipment/equipments_v330.3docx")).parse());
        assertFalse(ofType(v330, "Equipment").isEmpty());
        assertFalse(links(v330, "Equipments2Equipment").isEmpty());
    }

    @Test
    void searchFiltersByKeywordTypeAndProperties() throws Exception {
        var graph = graph();
        var panel = ofType(graph, "Panel").getFirst();
        var found = graph.search(panel.name().toUpperCase(Locale.ROOT), "panel", null, 10, 0);
        assertTrue(found.nodes().contains(panel));
        assertTrue(found.nodes().stream().allMatch(n -> n.type().equals("Panel")));

        var functionType = panel.properties().get("functionType");
        assertEquals(List.of(panel), graph.search(null, "Panel", Map.of("functionType", functionType), 25, 0).nodes());
        // quantities are compared in default units: before the query tool this was the number of the file (m2), now mm2
        var plate = ofType(graph, "Plate").getFirst();
        var netArea = ((Map<?, ?>) plate.properties().get("NetArea")).get("value");
        assertEquals(List.of(plate), graph.search(null, "Plate", Map.of("NetArea", ((Number) netArea).doubleValue() * 1e6), 25, 0).nodes());
        assertTrue(graph.search(null, "Plate", Map.of("NetArea", "no such value"), 25, 0).nodes().isEmpty());

        assertThrows(IllegalArgumentException.class, () -> graph.search(null, null, Map.of(), 10, 0));
    }

    @Test
    void searchIsLimited() {
        var graph = star(200);
        var result = graph.search("node", null, null, 100, 0);
        assertEquals(25, result.nodes().size());
        assertTrue(result.truncated());
        assertEquals(10, graph.search("node", null, null, ModelGraph.DEFAULT_SEARCH_LIMIT, 0).nodes().size());
    }

    @Test
    void traversalIsBounded() {
        var star = star(500);
        var wide = star.neighbors("hub", 1, ModelGraph.Direction.BOTH, 0);
        assertEquals(50, wide.links().size());
        assertTrue(wide.truncated());

        var chain = chain(6);
        assertEquals(3, chain.neighbors("n0", 99, ModelGraph.Direction.BOTH, 0).links().size());
        assertEquals(1, chain.neighbors("n3", 1, ModelGraph.Direction.INCOMING, 0).links().size());
        assertEquals("n2", chain.neighbors("n3", 1, ModelGraph.Direction.INCOMING, 0).links().getFirst().source());
        assertFalse(chain.neighbors("n0", 1, ModelGraph.Direction.INCOMING, 0).truncated());
        assertThrows(NoSuchElementException.class,
                () -> chain.neighbors("nowhere", 1, ModelGraph.Direction.BOTH, 0));
    }

    @Test
    void pagesReachEveryMatchAndLinkOnce() {
        var graph = star(130);
        var nodes = new ArrayList<ModelGraph.Node>();
        for (int offset = 0; ; offset += 25) {
            var page = graph.search(null, "Thing", null, 25, offset);
            assertEquals(131, page.total());
            nodes.addAll(page.nodes());
            if (!page.truncated()) {
                break;
            }
        }
        assertEquals(131, new HashSet<>(nodes).size());
        assertEquals(131, nodes.size());

        var links = new ArrayList<ModelGraph.Link>();
        for (int offset = 0; ; offset += ModelGraph.MAX_LINKS) {
            var page = graph.neighbors("hub", 1, ModelGraph.Direction.OUTGOING, offset);
            assertEquals(130, page.total());
            // the start node and the targets of this page only
            assertEquals(page.links().size() + 1, page.nodes().size());
            links.addAll(page.links());
            if (!page.truncated()) {
                break;
            }
        }
        assertEquals(graph.links(), links);

        var beyond = graph.neighbors("hub", 1, ModelGraph.Direction.BOTH, Integer.MAX_VALUE);
        assertTrue(beyond.links().isEmpty() && !beyond.truncated());
        assertFalse(graph.search("node", null, null, 25, Integer.MAX_VALUE).truncated());
    }

    private static ModelGraph.Node node(String id) {
        return new ModelGraph.Node(id, "Thing", "node " + id, null, null, Map.of());
    }

    private static ModelGraph star(int size) {
        var nodes = new LinkedHashMap<String, ModelGraph.Node>();
        var links = new ArrayList<ModelGraph.Link>();
        nodes.put("hub", node("hub"));
        for (int i = 0; i < size; i++) {
            nodes.put("n" + i, node("n" + i));
            links.add(new ModelGraph.Link("Thing2Thing", "hub", "n" + i));
        }
        return new ModelGraph("h", "f", "3.1.0", null, nodes, links);
    }

    private static ModelGraph chain(int size) {
        var nodes = new LinkedHashMap<String, ModelGraph.Node>();
        var links = new ArrayList<ModelGraph.Link>();
        for (int i = 0; i < size; i++) {
            nodes.put("n" + i, node("n" + i));
            if (i > 0) {
                links.add(new ModelGraph.Link("Thing2Thing", "n" + (i - 1), "n" + i));
            }
        }
        return new ModelGraph("h", "f", "3.1.0", null, nodes, links);
    }
}
