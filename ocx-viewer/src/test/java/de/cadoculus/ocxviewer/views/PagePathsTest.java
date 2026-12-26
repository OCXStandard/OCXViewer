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

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.logging.LoggerHelper;
import de.cadoculus.ocxviewer.mcp.ModelGraph;
import de.cadoculus.ocxviewer.mcp.ModelGraphBuilder;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Stiffener;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the path from the navigation tree to the page of a node.
 *
 * @author Carsten Zerbst
 */
class PagePathsTest {

    private static ModelGraph graph;

    @BeforeAll
    static void setUp() throws Exception {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
        var result = new OCXParser(new File("data/Schema310/CADMATIC/V3.1.0/TR03_TC10_cadhu.3docx")).parse();
        graph = ModelGraphBuilder.build(result.ocx(), "sample.3docx", result.schemaVersion());
    }

    private static ModelGraph.Node first(String type) {
        return graph.nodes().stream().filter(n -> n.type().equals(type)).findFirst().orElseThrow();
    }

    private static List<?> pages(List<BreadcrumbRecord> path) {
        return path.stream().map(BreadcrumbRecord::pageClazz).toList();
    }

    @Test
    void aNodeKnowsItsElement() {
        var node = first("Stiffener");
        var element = (Stiffener) graph.source(node.id());
        assertEquals(node.xmlId(), element.getId());
    }

    @Test
    void stiffener() {
        var node = first("Stiffener");
        var path = PagePaths.forNode(graph, node.id());
        assertEquals(List.of(StiffenersPage.class, StiffenerPage.class), pages(path));
        assertSame(graph.source(node.id()), path.getLast().object());
    }

    @Test
    void seamIsShownBelowItsPanel() {
        assertEquals(List.of(PanelsPage.class, PanelPage.class, SeamPage.class),
                pages(PagePaths.forNode(graph, first("Seam").id())));
    }

    @Test
    void material() {
        assertEquals(List.of(MaterialCataloguePage.class, MaterialPage.class),
                pages(PagePaths.forNode(graph, first("Material").id())));
    }

    @Test
    void vesselIsATreePage() {
        assertEquals(List.of(VesselDataPage.class), pages(PagePaths.forNode(graph, graph.vessel().id())));
    }

    @Test
    void elementsWithoutPage() {
        var node = first("ClassificationData");
        var error = assertThrows(IllegalArgumentException.class, () -> PagePaths.forNode(graph, node.id()));
        assertTrue(error.getMessage().contains("no page for a node of type ClassificationData"), error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> PagePaths.forNode(graph, "nothing"));
    }
}
