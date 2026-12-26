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

import de.cadoculus.ocxviewer.logging.LoggerHelper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.*;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

class McpServerServiceTest {

    private static final List<String> LOGGED = new CopyOnWriteArrayList<>();
    private static AbstractAppender appender;

    private final List<McpServerService> services = new ArrayList<>();

    @BeforeAll
    static void captureLog() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
        appender = new AbstractAppender("mcp-test", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (event.getLevel() == Level.INFO) {
                    LOGGED.add(event.getMessage().getFormattedMessage());
                }
            }
        };
        appender.start();
        logger().addAppender(appender);
    }

    @AfterAll
    static void releaseLog() {
        logger().removeAppender(appender);
    }

    private static Logger logger() {
        return (Logger) LogManager.getLogger("de.cadoculus.ocxviewer.mcp");
    }

    @AfterEach
    void stopServers() {
        services.forEach(McpServerService::stop);
    }

    private McpServerService service(int first, int last) {
        var service = new McpServerService(first, last);
        services.add(service);
        return service;
    }

    /** A port which is free now, together with its successor. */
    private static int freePorts() throws IOException {
        while (true) {
            try (var first = socket(0); var second = socket(first.getLocalPort() + 1)) {
                return first.getLocalPort();
            } catch (IOException e) {
                // the successor is taken, try another one
            }
        }
    }

    private static ServerSocket socket(int port) throws IOException {
        return new ServerSocket(port, 1, InetAddress.getByName(McpServerService.HOST));
    }

    @Test
    void takesTheNextPortIfTheFirstIsBusy() throws Exception {
        int port = freePorts();
        try (var busy = socket(port)) {
            assertEquals(port + 1, service(port, port + 1).start());
        }
    }

    @Test
    void failsIfNoPortIsFree() throws Exception {
        int port = freePorts();
        var service = service(port, port + 1);
        try (var a = socket(port); var b = socket(port + 1)) {
            var error = assertThrows(IOException.class, service::start);
            assertTrue(error.getMessage().contains("No free port"));
            assertFalse(service.isRunning());
        }
    }

    @Test
    void releasesThePortOnStop() throws Exception {
        int port = freePorts();
        var service = service(port, port);
        service.start();
        assertThrows(IOException.class, () -> socket(port).close());
        service.stop();
        assertFalse(service.isRunning());
        assertThrows(IOException.class, () -> new Socket(McpServerService.HOST, port).close());
        assertEquals(port, service.start());
    }

    private static int post(int port, String header, String value) throws Exception {
        var body = """
                {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
                "capabilities":{},"clientInfo":{"name":"test","version":"1"}}}""";
        var request = HttpRequest.newBuilder(URI.create(McpServerService.url(port)))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (header != null) {
            request.header(header, value);
        }
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
        }
    }

    /** HttpClient does not allow to set the Host header, so it is sent over a plain socket. */
    private static String statusForHost(int port, String host) throws IOException {
        try (var socket = new Socket(McpServerService.HOST, port)) {
            var request = "POST /mcp HTTP/1.1\r\nHost: " + host + "\r\nContent-Type: application/json\r\n"
                    + "Accept: application/json, text/event-stream\r\nContent-Length: 2\r\nConnection: close\r\n\r\n{}";
            socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            var response = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return response.substring(0, response.indexOf('\r'));
        }
    }

    @Test
    void rejectsForeignOriginAndHost() throws Exception {
        int port = service(freePorts(), 65000).start();
        assertEquals(200, post(port, null, null));
        assertEquals(200, post(port, "Origin", "http://localhost:3000"));
        assertEquals(403, post(port, "Origin", "https://example.com"));
        var status = statusForHost(port, "example.com:" + port);
        assertTrue(status.contains("421") || status.contains("403"), status);
    }

    private static McpSyncClient client(int port) {
        var client = McpClient.sync(HttpClientStreamableHttpTransport
                .builder("http://" + McpServerService.HOST + ":" + port).build()).build();
        client.initialize();
        return client;
    }

    private static String call(McpSyncClient client, String tool, Map<String, Object> arguments, boolean error) {
        var result = client.callTool(McpSchema.CallToolRequest.builder(tool).arguments(arguments).build());
        assertEquals(error, Boolean.TRUE.equals(result.isError()), result.toString());
        return ((McpSchema.TextContent) result.content().getFirst()).text();
    }

    private static String read(McpSyncClient client, String uri) {
        var result = client.readResource(McpSchema.ReadResourceRequest.builder(uri).build());
        return ((McpSchema.TextResourceContents) result.contents().getFirst()).text();
    }

    @Test
    void answersTheExampleQuery() throws Exception {
        var file = new File("data/BarSections/all_barsections_v320.3docx");
        var read = new de.cadoculus.ocxviewer.io.OCXParser(file).parse();
        var graph = ModelGraphBuilder.build(read.ocx(), file.getName(), read.schemaVersion());
        var mapper = new io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper(
                tools.jackson.databind.json.JsonMapper.builder().build());
        var features = new GraphMcpFeatures(() -> graph, mapper, new McpRequestLog(mapper));
        var query = features.tools().stream().filter(t -> t.tool().name().equals("query")).findFirst().orElseThrow();
        @SuppressWarnings("unchecked")
        Map<String, Object> arguments = tools.jackson.databind.json.JsonMapper.builder().build()
                .readValue(GraphMcpFeatures.QUERY_EXAMPLE, Map.class);
        var result = query.callHandler().apply(null,
                McpSchema.CallToolRequest.builder("query").arguments(arguments).build());
        var text = ((McpSchema.TextContent) result.content().getFirst()).text();
        assertFalse(Boolean.TRUE.equals(result.isError()), text);
        assertTrue(text.contains("\"total\":17") && text.contains("BarSection"), text);

        var mistyped = query.callHandler().apply(null, McpSchema.CallToolRequest.builder("query")
                .arguments(Map.of("start", Map.of("type", "Panel", "filter", Map.of()))).build());
        assertTrue(Boolean.TRUE.equals(mistyped.isError()), mistyped.toString());
    }

    @Test
    void offersToolsAndResourcesAndLogsThem() throws Exception {
        var service = service(freePorts(), 65000);
        LOGGED.clear();
        int port = service.start();
        try (var client = client(port)) {
            assertEquals(List.of("get_neighbors", "list_models", "open_page", "query", "search_nodes"),
                    client.listTools().tools().stream().map(McpSchema.Tool::name).sorted().toList());
            assertEquals("{\"models\":[]}", call(client, "list_models", Map.of(), false));
            call(client, "search_nodes", Map.of("query", "a"), true);
            assertThrows(Exception.class, () -> read(client, "graph://nodes/unknown"));

            var graph = ModelGraphTest.graph();
            service.setGraph(graph);
            var vessel = graph.vessel().id();
            var models = call(client, "list_models", Map.of(), false);
            assertTrue(models.contains(graph.handle()) && models.contains(vessel), models);
            assertTrue(call(client, "search_nodes", Map.of("type", "Panel", "model", graph.handle()), false)
                    .contains("\"Panel\""));
            assertTrue(call(client, "get_neighbors", Map.of("nodeId", vessel), false)
                    .contains("Vessel2ClassificationData"));
            var first = call(client, "search_nodes", Map.of("type", "Stiffener", "limit", 2), false);
            var second = call(client, "search_nodes", Map.of("type", "Stiffener", "limit", 2, "offset", 2), false);
            assertNotEquals(first, second);
            assertTrue(call(client, "get_neighbors", Map.of("nodeId", vessel, "offset", 100000), false)
                    .contains("\"links\":[]"));
            assertTrue(call(client, "get_neighbors", Map.of("nodeId", vessel, "model", "old"), true)
                    .contains("list_models"));

            assertEquals("graph://nodes/{id}",
                    client.listResourceTemplates().resourceTemplates().getFirst().uriTemplate());
            assertTrue(read(client, "graph://nodes/" + vessel).contains("\"Vessel\""));
            assertTrue(read(client, "graph://metamodel").contains("Stiffener2Material"));
        }
        service.stop();

        assertLogged("MCP server started on port " + port);
        assertLogged("MCP server on port " + port + " stopped");
        assertLogged("MCP initialize");
        assertLogged("MCP tools/list");
        assertLogged("MCP tools/call search_nodes {query=a} -> failure");
        assertLogged("MCP resources/read graph://metamodel  -> success");
        assertLogged("MCP resources/read graph://nodes/unknown  -> failure");
        // exactly one entry per call
        assertEquals(2, LOGGED.stream().filter(m -> m.startsWith("MCP tools/call list_models")).count(),
                LOGGED.toString());
        assertTrue(LOGGED.stream().noneMatch(m -> m.startsWith("MCP tools/call {")), LOGGED.toString());
    }

    private static void assertLogged(String start) {
        assertTrue(LOGGED.stream().anyMatch(m -> m.startsWith(start)), start + " not in " + LOGGED);
    }

    /** Call open_page with a navigator which records what it is asked to show. */
    private static String openPage(ModelGraph graph, Map<String, Object> arguments, boolean error,
                                   List<String> opened) {
        var mapper = McpJsonDefaults.getMapper();
        var features = new GraphMcpFeatures(() -> graph, mapper, new McpRequestLog(mapper), (model, nodeId, page) -> {
            var target = nodeId != null ? nodeId : page;
            opened.add(target);
            return target;
        });
        var tool = features.tools().stream().filter(t -> t.tool().name().equals("open_page")).findFirst()
                .orElseThrow();
        var result = tool.callHandler().apply(null,
                McpSchema.CallToolRequest.builder("open_page").arguments(arguments).build());
        assertEquals(error, Boolean.TRUE.equals(result.isError()), result.toString());
        return ((McpSchema.TextContent) result.content().getFirst()).text();
    }

    @Test
    void openPage() throws Exception {
        var graph = ModelGraphTest.graph();
        var node = graph.vessel().id();
        var opened = new java.util.ArrayList<String>();

        assertTrue(openPage(graph, Map.of("nodeId", node), false, opened).contains(node));
        openPage(graph, Map.of("page", "Stiffeners", "model", graph.handle()), false, opened);
        assertEquals(List.of(node, "Stiffeners"), opened);

        assertTrue(openPage(graph, Map.of("nodeId", "nothing"), true, opened).contains("node not found"));
        openPage(graph, Map.of(), true, opened);
        openPage(graph, Map.of("nodeId", node, "page", "Stiffeners"), true, opened);
        openPage(graph, Map.of("pages", "Stiffeners"), true, opened);
        assertTrue(openPage(graph, Map.of("nodeId", node, "model", "old"), true, opened).contains("list_models"));
        assertEquals(2, opened.size(), "nothing is shown for a rejected call");
    }
}
