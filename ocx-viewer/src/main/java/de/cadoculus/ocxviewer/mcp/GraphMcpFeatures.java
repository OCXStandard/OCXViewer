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

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The read-only tools and resources of the MCP server, working on the graph of the currently open model.
 *
 * @author Carsten Zerbst
 */
final class GraphMcpFeatures {

    private static final String CONDITIONS = "A condition is a value (equals) or an object of the operators eq, ne, "
            + "in, contains, startsWith, gt, gte, lt, lte and exists. Numbers are in mm, mm2, mm3, kg and degrees, "
            + "whatever units the file and graph://nodes/{id} use.";

    static final String QUERY_EXAMPLE = "{\"start\": {\"type\": \"Panel\", \"where\": {\"functionType\": "
            + "{\"startsWith\": \"DECK\"}}}, \"steps\": [{\"link\": \"Panel2Stiffener\"}, "
            + "{\"link\": \"Stiffener2Section\"}]}";

    static final String METAMODEL_URI = "graph://metamodel";
    static final String NODE_PREFIX = "graph://nodes/";
    private static final String JSON = "application/json";

    private final Supplier<ModelGraph> graph;
    private final McpJsonMapper mapper;
    private final McpRequestLog log;

    private final PageNavigator navigator;

    GraphMcpFeatures(Supplier<ModelGraph> graph, McpJsonMapper mapper, McpRequestLog log) {
        this(graph, mapper, log, (model, nodeId, page) -> {
            throw new IllegalStateException("There is no window to show pages.");
        });
    }

    GraphMcpFeatures(Supplier<ModelGraph> graph, McpJsonMapper mapper, McpRequestLog log, PageNavigator navigator) {
        this.navigator = navigator;
        this.graph = graph;
        this.mapper = mapper;
        this.log = log;
    }

    List<SyncToolSpecification> tools() {
        var handle = string("Model handle from list_models. Optional, but detects that another file was opened.");
        return List.of(
                tool("list_models", "Entry point: list the open OCX models with their handle and Vessel node.",
                        Map.of(), List.of(), this::listModels),
                tool("search_nodes", "Find nodes of the open model by keyword, node type or property values. "
                                + "Give at least one of query, type or properties. " + CONDITIONS,
                        Map.of("model", handle,
                                "query", string("Case-insensitive part of the name, ID or XML id"),
                                "type", string("Node type, see the resource graph://metamodel"),
                                "properties", Map.of("type", "object",
                                        "description", "Conditions on property values which must all hold"),
                                "limit", integer("Number of nodes, default 10, at most 25"),
                                "offset", integer("Number of matches to skip, to read further pages")),
                        List.of(), this::searchNodes),
                tool("get_neighbors", "The links of a node and the connected nodes, up to 3 hops and 50 links per page.",
                        Map.of("model", handle,
                                "nodeId", string("ID of the node"),
                                "depth", integer("Number of hops, default 1, at most 3"),
                                "direction", Map.of("type", "string", "enum", List.of("outgoing", "incoming", "both"),
                                        "description", "Links to follow, default both"),
                                "offset", integer("Number of links to skip, to read further pages")),
                        List.of("nodeId"), this::getNeighbors),
                tool("query", "Restrict nodes by conditions and traverse from them: start with a node type, then "
                                + "follow link types step by step, the result are the nodes of the last step. "
                                + CONDITIONS + " Example: " + QUERY_EXAMPLE,
                        Map.of("model", handle,
                                "start", Map.of("type", "object", "description",
                                        "{\"type\": node type, \"where\": conditions}"),
                                "steps", Map.of("type", "array", "items", Map.of("type", "object"),
                                        "description", "At most 5 of {\"link\": link type, \"direction\": "
                                                + "\"outgoing\" (default) or \"incoming\", \"where\": conditions}"),
                                "paths", Map.of("type", "boolean", "description",
                                        "Give with each node the IDs from a start node to it"),
                                "limit", integer("Number of nodes, default 10, at most 25"),
                                "offset", integer("Number of nodes to skip, to read further pages")),
                        List.of("start"), this::query),
                tool("open_page", "Show the user a page of the viewer: the page of a node, e.g. of one stiffener, "
                                + "or a page of the navigation tree. Give either nodeId or page.",
                        Map.of("model", handle,
                                "nodeId", string("ID of the node to show"),
                                "page", string("Title of a navigation tree entry, e.g. Stiffeners, Materials or "
                                        + "Header")),
                        List.of(), this::openPage));
    }

    SyncResourceSpecification metamodel() {
        var resource = Resource.builder().uri(METAMODEL_URI).name("Graph metamodel")
                .description("Node types, link types and property keys of the open model.").mimeType(JSON).build();
        return new SyncResourceSpecification(resource, (exchange, request) ->
                log.call("resources/read", request.uri(), null, () -> contents(request.uri(), describe()), r -> false));
    }

    SyncResourceTemplateSpecification node() {
        var template = ResourceTemplate.builder().uriTemplate(NODE_PREFIX + "{id}").name("Graph node")
                .description("One node with its type, name, description and properties.").mimeType(JSON).build();
        return new SyncResourceTemplateSpecification(template, (exchange, request) ->
                log.call("resources/read", request.uri(), null, () -> readNode(request.uri()), r -> false));
    }

    private ReadResourceResult readNode(String uri) {
        var model = graph.get();
        var id = URLDecoder.decode(uri.substring(NODE_PREFIX.length()).replace("+", "%2B"), StandardCharsets.UTF_8);
        var node = model == null ? null : model.node(id);
        if (node == null) {
            throw McpError.RESOURCE_NOT_FOUND.apply(uri);
        }
        var result = summary(node);
        put(result, "description", node.description());
        put(result, "xmlId", node.xmlId());
        result.put("properties", node.properties());
        return contents(uri, result);
    }

    private Map<String, Object> describe() {
        var model = graph.get();
        var result = new LinkedHashMap<String, Object>();
        if (model == null) {
            result.put("message", "No model is open.");
        }
        result.put("nodeTypes", model == null ? Map.of() : model.nodeTypes());
        result.put("linkTypes", model == null ? List.of() : model.linkTypes());
        return result;
    }

    private Object listModels(Map<String, Object> arguments) {
        var model = graph.get();
        if (model == null) {
            return Map.of("models", List.of());
        }
        var entry = new LinkedHashMap<String, Object>();
        entry.put("model", model.handle());
        entry.put("file", model.fileName());
        entry.put("schemaVersion", model.schemaVersion());
        if (model.vessel() != null) {
            entry.put("vessel", summary(model.vessel()));
        }
        return Map.of("models", List.of(entry));
    }

    private Object searchNodes(Map<String, Object> arguments) {
        var model = model(arguments);
        @SuppressWarnings("unchecked")
        var properties = (Map<String, Object>) arguments.get("properties");
        var found = model.search((String) arguments.get("query"), (String) arguments.get("type"), properties,
                number(arguments, "limit", ModelGraph.DEFAULT_SEARCH_LIMIT), number(arguments, "offset", 0));
        return Map.of("nodes", found.nodes().stream().map(GraphMcpFeatures::summary).toList(),
                "total", found.total(), "truncated", found.truncated());
    }

    private Object getNeighbors(Map<String, Object> arguments) {
        var model = model(arguments);
        var direction = arguments.get("direction") instanceof String text
                ? ModelGraph.Direction.valueOf(text.toUpperCase(Locale.ROOT)) : ModelGraph.Direction.BOTH;
        var found = model.neighbors((String) arguments.get("nodeId"), number(arguments, "depth", 1), direction,
                number(arguments, "offset", 0));
        return Map.of("nodes", found.nodes().stream().map(GraphMcpFeatures::summary).toList(),
                "links", found.links().stream()
                        .map(l -> Map.of("type", l.type(), "source", l.source(), "target", l.target())).toList(),
                "total", found.total(), "truncated", found.truncated());
    }

    private Object query(Map<String, Object> arguments) {
        var model = model(arguments);
        only(arguments, "query", "model", "start", "steps", "paths", "limit", "offset");
        var start = object(arguments.get("start"), "start");
        only(start, "start", "type", "where");
        var steps = new ArrayList<ModelGraph.Step>();
        if (arguments.get("steps") != null) {
            if (!(arguments.get("steps") instanceof List<?> list)) {
                throw new IllegalArgumentException("steps has to be a list");
            }
            for (Object item : list) {
                var step = object(item, "a step");
                only(step, "a step", "link", "direction", "where");
                var direction = step.get("direction") == null ? "outgoing" : step.get("direction");
                if (!direction.equals("outgoing") && !direction.equals("incoming")) {
                    throw new IllegalArgumentException("direction has to be outgoing or incoming");
                }
                if (!(step.get("link") instanceof String link)) {
                    throw new IllegalArgumentException("a step needs a link");
                }
                steps.add(new ModelGraph.Step(link,
                        ModelGraph.Direction.valueOf(direction.toString().toUpperCase(Locale.ROOT)),
                        step.get("where") == null ? null : object(step.get("where"), "where")));
            }
        }
        var found = model.query(start.get("type") instanceof String type ? type : null,
                start.get("where") == null ? null : object(start.get("where"), "where"), steps,
                Boolean.TRUE.equals(arguments.get("paths")),
                number(arguments, "limit", ModelGraph.DEFAULT_SEARCH_LIMIT), number(arguments, "offset", 0));
        var nodes = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < found.nodes().size(); i++) {
            var node = summary(found.nodes().get(i));
            if (found.paths() != null) {
                node.put("path", found.paths().get(i));
            }
            nodes.add(node);
        }
        return Map.of("nodes", nodes, "total", found.total(), "truncated", found.truncated());
    }

    private Object openPage(Map<String, Object> arguments) {
        var model = model(arguments);
        only(arguments, "open_page", "model", "nodeId", "page");
        var nodeId = arguments.get("nodeId") instanceof String text && !text.isBlank() ? text : null;
        var page = arguments.get("page") instanceof String text && !text.isBlank() ? text : null;
        if ((nodeId == null) == (page == null)) {
            throw new IllegalArgumentException("Give either nodeId or page.");
        }
        if (nodeId != null && model.node(nodeId) == null) {
            throw new IllegalArgumentException("node not found: " + nodeId);
        }
        return Map.of("opened", navigator.open(model, nodeId, page));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value, String what) {
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new IllegalArgumentException(what + " has to be an object");
    }

    /** A mistyped key, e.g. "filter" instead of "where", must not be ignored. */
    private static void only(Map<String, Object> map, String what, String... keys) {
        for (var key : map.keySet()) {
            if (!List.of(keys).contains(key)) {
                throw new IllegalArgumentException(
                        "unknown key '" + key + "' in " + what + ", known are " + String.join(", ", keys));
            }
        }
    }

    /** The open model, checked against the handle given by the client. */
    private ModelGraph model(Map<String, Object> arguments) {
        var model = graph.get();
        if (model == null) {
            throw new IllegalStateException("No model is open.");
        }
        var handle = arguments.get("model");
        if (handle != null && !handle.equals(model.handle())) {
            throw new IllegalStateException("The model handle is outdated, call list_models.");
        }
        return model;
    }

    private SyncToolSpecification tool(String name, String description, Map<String, Object> properties,
                                       List<String> required, Function<Map<String, Object>, Object> handler) {
        var tool = Tool.builder(name, Map.of("type", "object", "properties", properties, "required", required))
                .description(description).build();
        return new SyncToolSpecification(tool, (exchange, request) -> {
            Map<String, Object> arguments = request.arguments() == null ? Map.of() : request.arguments();
            return log.call("tools/call", name, arguments, () -> {
                try {
                    return result(json(handler.apply(arguments)), false);
                } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
                    return result(e.getMessage(), true);
                }
            }, r -> Boolean.TRUE.equals(r.isError()));
        });
    }

    private static CallToolResult result(String text, boolean error) {
        return CallToolResult.builder().addTextContent(text).isError(error).build();
    }

    private ReadResourceResult contents(String uri, Object content) {
        return new ReadResourceResult(List.of(new TextResourceContents(uri, JSON, json(content))));
    }

    private String json(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Object> summary(ModelGraph.Node node) {
        var result = new LinkedHashMap<String, Object>();
        result.put("id", node.id());
        result.put("type", node.type());
        put(result, "name", node.name());
        return result;
    }

    private static void put(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.put(key, value);
        }
    }

    private static int number(Map<String, Object> arguments, String key, int fallback) {
        return arguments.get(key) instanceof Number number ? number.intValue() : fallback;
    }

    private static Map<String, Object> string(String description) {
        return Map.of("type", "string", "description", description);
    }

    private static Map<String, Object> integer(String description) {
        return Map.of("type", "integer", "description", description);
    }
}
