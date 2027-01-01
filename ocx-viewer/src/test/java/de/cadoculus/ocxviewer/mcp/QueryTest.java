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
import de.cadoculus.ocxviewer.logging.LoggerHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.*;

import static de.cadoculus.ocxviewer.mcp.ModelGraph.Direction.INCOMING;
import static de.cadoculus.ocxviewer.mcp.ModelGraph.Direction.OUTGOING;
import static org.junit.jupiter.api.Assertions.*;

class QueryTest {

    private static ModelGraph sample;

    @BeforeAll
    static void setUp() throws Exception {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
        sample = ModelGraphTest.graph(new OCXParser(new File("data/BarSections/all_barsections_v320.3docx")).parse());
    }

    private static ModelGraph.Step step(String link) {
        return new ModelGraph.Step(link, OUTGOING, null);
    }

    private static ModelGraph.QueryResult query(String type, Map<String, ?> where, ModelGraph.Step... steps) {
        return sample.query(type, where, List.of(steps), false, 25, 0);
    }

    /** A graph of nodes of the type "Thing" with a property "v". */
    private static ModelGraph things(Object... values) {
        var nodes = new LinkedHashMap<String, ModelGraph.Node>();
        for (int i = 0; i < values.length; i++) {
            Map<String, Object> properties = values[i] == null ? Map.of() : Map.of("v", values[i]);
            nodes.put("n" + i, new ModelGraph.Node("n" + i, "Thing", "Node " + i, null, null, properties));
        }
        nodes.put("z", new ModelGraph.Node("z", "Thing", "other", null, null, Map.of("v", "x")));
        return new ModelGraph("h", "f", "3.2.0", null, nodes, List.of());
    }

    private static List<String> ids(ModelGraph graph, Object condition) {
        return graph.search(null, "Thing", Map.of("v", condition), 25, 0).nodes().stream()
                .map(ModelGraph.Node::id).filter(id -> !id.equals("z")).toList();
    }

    @Test
    void positionsInTheFileAreNotProperties() {
        // where an element is in the file is no content of the model, see SourceLocated
        var names = sample.nodes().stream().flatMap(n -> n.properties().keySet().stream())
                .collect(java.util.stream.Collectors.toSet());
        assertFalse(names.isEmpty());
        for (var name : List.of("line", "column", "sourceLine", "sourceColumn")) {
            assertFalse(names.contains(name), name);
        }
    }

    @Test
    void operators() {
        var graph = things(9, 10, 15, 20, "Abc", null);
        assertEquals(List.of("n1", "n2"), ids(graph, Map.of("gte", 10, "lt", 20)));
        assertEquals(List.of("n3"), ids(graph, Map.of("gt", 15)));
        assertEquals(List.of("n0", "n1"), ids(graph, Map.of("lte", 10)));
        assertEquals(List.of("n4"), ids(graph, "ABC"));
        assertEquals(List.of("n4"), ids(graph, Map.of("contains", "b")));
        assertEquals(List.of("n4"), ids(graph, Map.of("startsWith", "ab")));
        assertEquals(List.of("n0", "n4"), ids(graph, Map.of("in", List.of(9, "abc"))));
        // a node without the value matches nothing but exists: false
        assertEquals(List.of("n0", "n1", "n2", "n3"), ids(graph, Map.of("ne", "abc")));
        assertEquals(List.of("n5"), ids(graph, Map.of("exists", false)));
        assertEquals(5, ids(graph, Map.of("exists", true)).size());
        assertEquals(1, graph.search(null, "Thing", Map.of("name", "node 2"), 25, 0).total());
    }

    @Test
    void groupedValuesAndTolerance() {
        var graph = things(Map.of("Weight", 12.000000000000002), Map.of("Weight", 13));
        assertEquals(1, graph.search(null, "Thing", Map.of("v.Weight", 12), 25, 0).total());
        assertEquals(1, graph.search(null, "Thing", Map.of("v.Weight", Map.of("gt", 12)), 25, 0).total());
    }

    @Test
    void conditionsAreInDefaultUnits() {
        // the dimensions are given in mm, the trace of the panel parts in m
        assertEquals(1, query("RectangularTube", Map.of("Height", 120)).total());
        var tube = sample.nodes().stream().filter(n -> n.type().equals("RectangularTube")).findFirst().orElseThrow();
        assertEquals("Umm", ((Map<?, ?>) tube.properties().get("Height")).get("unit"));
        var plate = query("Plate", Map.of("NetArea", 50_000_000));
        assertEquals(1, plate.total());
        // the published value keeps the unit of the file
        assertEquals(50.0, ((Map<?, ?>) plate.nodes().getFirst().properties().get("NetArea")).get("value"));
        assertEquals("Um2", ((Map<?, ?>) plate.nodes().getFirst().properties().get("NetArea")).get("unit"));
        assertEquals(17, query("Stiffener", Map.of("MassProperties.MouldedDryWeight", 100)).total());
    }

    @Test
    void groupedValuesOfAFileAreConverted() throws Exception {
        var read = new OCXParser(new File("data/BarSections/all_barsections_v320.3docx")).parse();
        var tonne = read.ocx().getUnitsML().getUnitSet().getUnits().stream().filter(u -> "Ut".equals(u.getId()))
                .findFirst().orElseThrow();
        var panel = (org.ocx_schema.v3x.Panel) ((org.ocx_schema.v3x.Vessel) read.ocx().getForm().getValue())
                .getPanels().getFirst();
        var stiffener = (org.ocx_schema.v3x.Stiffener) panel.getStiffenedBy().getStiffenersAndEdgeReinforcements()
                .getFirst();
        stiffener.getMassProperties().getMouldedDryWeight().setUnit(tonne);
        var graph = ModelGraphTest.graph(read);
        var found = graph.query("Stiffener", Map.of("MassProperties.MouldedDryWeight", 100_000), List.of(), false, 25, 0);
        assertEquals(List.of(stiffener.getGUIDRef()), found.nodes().stream().map(ModelGraph.Node::id).toList());
    }

    @Test
    void restrictAndTraverse() {
        var decks = Map.of("functionType", Map.of("startsWith", "DECK"));
        assertEquals(17, query("Panel", decks, step("Panel2Stiffener")).total());
        assertEquals(17, query("Panel", decks, step("Panel2Stiffener"), step("Stiffener2Section")).total());
        assertEquals(0, query("Panel", Map.of("functionType", "none"), step("Panel2Stiffener")).total());
        // each node once, incoming
        assertEquals(17, query("Material", null,
                new ModelGraph.Step("Stiffener2Material", INCOMING, null)).total());
        assertEquals(1, query("Stiffener", null, step("Stiffener2Material")).total());
        var bars = query("Stiffener", null, new ModelGraph.Step("Stiffener2Section", OUTGOING,
                Map.of("name", Map.of("contains", "LBar"))));
        assertEquals(3, bars.total());
    }

    @Test
    void pathsAndPages() {
        var panel = query("Panel", null).nodes().getFirst().id();
        var found = sample.query("Panel", null, List.of(step("Panel2Stiffener")), true, 25, 0);
        for (int i = 0; i < found.nodes().size(); i++) {
            assertEquals(List.of(panel, found.nodes().get(i).id()), found.paths().get(i));
        }
        var all = new HashSet<String>();
        for (int offset = 0; ; offset += 5) {
            var page = sample.query("Stiffener", null, List.of(), false, 5, offset);
            assertNull(page.paths());
            page.nodes().forEach(n -> assertTrue(all.add(n.id())));
            if (!page.truncated()) {
                break;
            }
        }
        assertEquals(17, all.size());
    }

    private static void fails(String part, Runnable call) {
        var error = assertThrows(IllegalArgumentException.class, call::run);
        assertTrue(error.getMessage().contains(part), error.getMessage());
    }

    @Test
    void invalidQueriesAreErrors() {
        fails("Panell", () -> query("Panell", null));
        fails("Panel2Stifener", () -> query("Panel", null, step("Panel2Stifener")));
        fails("functionTyp", () -> query("Panel", Map.of("functionTyp", "x")));
        fails("unknownProperty", () -> query("Panel", null, new ModelGraph.Step("Panel2Stiffener", OUTGOING,
                Map.of("unknownProperty", 1))));
        fails("like", () -> query("Panel", Map.of("functionType", Map.of("like", "x"))));
        fails("startsWith", () -> query("Panel", Map.of("functionType", Map.of("startsWith", 1))));
        fails("gt", () -> query("Plate", Map.of("NetArea", Map.of("gt", "big"))));
        fails("5 steps", () -> query("Panel", null, Collections.nCopies(6, step("Panel2Stiffener"))
                .toArray(ModelGraph.Step[]::new)));
        fails("NoType", () -> sample.search(null, "NoType", null, 10, 0));
        // a fault behind an empty set is still found
        fails("Nope", () -> query("Panel", Map.of("functionType", "none"), step("Nope")));
    }
}
