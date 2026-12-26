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

import java.util.*;

/**
 * An immutable view of one loaded OCX model as a graph of nodes and links. The graph is built once by
 * {@link ModelGraphBuilder} and only read afterwards, so it can be used from any thread.
 *
 * @author Carsten Zerbst
 */
public final class ModelGraph {

    public static final int DEFAULT_SEARCH_LIMIT = 10;
    public static final int MAX_SEARCH_LIMIT = 25;
    public static final int MAX_DEPTH = 3;
    public static final int MAX_LINKS = 50;
    public static final int MAX_STEPS = 5;

    /** A node of the graph, i.e. one element of the model. */
    public record Node(String id, String type, String name, String description, String xmlId,
                       Map<String, Object> properties) {
    }

    /** A directed link between two nodes, given by containment or by reference. */
    public record Link(String type, String source, String target) {
    }

    /** One page of a search, with the number of all matches. */
    public record SearchResult(List<Node> nodes, int total, boolean truncated) {
    }

    /** One page of a traversal, with the number of all links within the depth. */
    public record Neighborhood(List<Node> nodes, List<Link> links, int total, boolean truncated) {
    }

    /** One step of a query: follow a link type and keep the reached nodes matching the conditions. */
    public record Step(String link, Direction direction, Map<String, ?> where) {
    }

    /** One page of a query. The paths lead from a start node to each node, null if not wanted. */
    public record QueryResult(List<Node> nodes, List<List<String>> paths, int total, boolean truncated) {
    }

    /** The direction in which links are followed. */
    public enum Direction {OUTGOING, INCOMING, BOTH}

    private final String handle;
    private final String fileName;
    private final String schemaVersion;
    private final String vesselId;
    private final Map<String, Node> nodes;
    private final Map<String, List<Link>> outgoing = new HashMap<>();
    private final Map<String, List<Link>> incoming = new HashMap<>();
    private final List<Link> links;

    /** The numbers in default units, by the identity of the quantity in the properties. */
    private final Map<Object, Double> converted;

    ModelGraph(String handle, String fileName, String schemaVersion, String vesselId,
               Map<String, Node> nodes, Collection<Link> links) {
        this(handle, fileName, schemaVersion, vesselId, nodes, links, new IdentityHashMap<>());
    }

    /** The parsed file the graph was built from, its elements and their containment, null or empty if unknown. */
    private Object model;
    private Map<String, Object> sources = Map.of();
    private Map<String, String> owners = Map.of();

    void origin(Object model, Map<String, Object> sources, Map<String, String> owners) {
        this.model = model;
        this.sources = sources;
        this.owners = owners;
    }

    /** The parsed file the graph was built from. */
    public Object model() {
        return model;
    }

    /** The element of the model shown by a node, null if there is none. */
    public Object source(String id) {
        return sources.get(id);
    }

    /** The ID of the node which contains a node, null if there is none. */
    public String owner(String id) {
        return owners.get(id);
    }

    ModelGraph(String handle, String fileName, String schemaVersion, String vesselId,
               Map<String, Node> nodes, Collection<Link> links, Map<Object, Double> converted) {
        this.converted = converted;
        this.handle = handle;
        this.fileName = fileName;
        this.schemaVersion = schemaVersion;
        this.vesselId = vesselId;
        this.nodes = Collections.unmodifiableMap(new LinkedHashMap<>(nodes));
        this.links = List.copyOf(links);
        for (Link link : this.links) {
            outgoing.computeIfAbsent(link.source(), k -> new ArrayList<>()).add(link);
            incoming.computeIfAbsent(link.target(), k -> new ArrayList<>()).add(link);
        }
    }

    public String handle() {
        return handle;
    }

    public String fileName() {
        return fileName;
    }

    public String schemaVersion() {
        return schemaVersion;
    }

    /** The Vessel node, null if the model has none. */
    public Node vessel() {
        return vesselId == null ? null : nodes.get(vesselId);
    }

    public Node node(String id) {
        return nodes.get(id);
    }

    public Collection<Node> nodes() {
        return nodes.values();
    }

    public List<Link> links() {
        return links;
    }

    /** The node types with their property keys, sorted by name. */
    public Map<String, Set<String>> nodeTypes() {
        var result = new TreeMap<String, Set<String>>();
        for (Node node : nodes.values()) {
            result.computeIfAbsent(node.type(), k -> new TreeSet<>()).addAll(node.properties().keySet());
        }
        return result;
    }

    public Set<String> linkTypes() {
        var result = new TreeSet<String>();
        links.forEach(l -> result.add(l.type()));
        return result;
    }

    /**
     * Find nodes. All given criteria have to match.
     *
     * @param query      case-insensitive part of the name, ID or XML id, may be null
     * @param type       the node type, case-insensitive, may be null
     * @param properties conditions on property values, see {@link Conditions}, may be empty
     * @param limit      the number of nodes wanted, at most {@link #MAX_SEARCH_LIMIT}
     * @param offset     the number of matches to skip, to read further pages
     * @return the matching nodes, always in the same order
     * @throws IllegalArgumentException if no criterion is given, or a type, property or condition is unknown
     */
    public SearchResult search(String query, String type, Map<String, ?> properties, int limit, int offset) {
        boolean noQuery = query == null || query.isBlank();
        boolean noType = type == null || type.isBlank();
        var filter = properties == null ? Map.<String, Object>of() : properties;
        if (noQuery && noType && filter.isEmpty()) {
            throw new IllegalArgumentException("give at least one of query, type or properties");
        }
        var conditions = Conditions.parse(filter);
        var candidates = noType ? nodes.values() : ofType(type);
        checkProperties(conditions, candidates);
        int max = Math.clamp(limit, 1, MAX_SEARCH_LIMIT);
        var needle = noQuery ? "" : query.toLowerCase(Locale.ROOT);
        int skip = Math.max(offset, 0);
        int total = 0;
        var found = new ArrayList<Node>();
        for (Node node : candidates) {
            if (!noQuery && !(contains(node.name(), needle) || contains(node.id(), needle)
                    || contains(node.xmlId(), needle))) {
                continue;
            }
            if (!conditions.matches(node, converted)) {
                continue;
            }
            if (total >= skip && found.size() < max) {
                found.add(node);
            }
            total++;
        }
        return new SearchResult(found, total, total > (long) skip + found.size());
    }

    private static boolean contains(String text, String needle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(needle);
    }

    private List<Node> ofType(String type) {
        var result = nodes.values().stream().filter(n -> n.type().equalsIgnoreCase(type)).toList();
        if (result.isEmpty()) {
            throw new IllegalArgumentException("no node type '" + type + "' in the open model, see graph://metamodel");
        }
        return result;
    }

    /** A mistyped property must not look like "nothing matches". */
    private void checkProperties(Conditions conditions, Collection<Node> candidates) {
        for (var property : conditions.properties()) {
            if (!property.equals("name") && !property.equals("id")
                    && candidates.stream().allMatch(n -> Conditions.values(n, property, converted).isEmpty())) {
                throw new IllegalArgumentException(
                        "no property '" + property + "' in the open model for these nodes, see graph://metamodel");
            }
        }
    }

    /**
     * Restrict the nodes of a type and follow links from them.
     *
     * @param type      the node type of the start set
     * @param where     conditions on the start nodes, may be null
     * @param steps     the steps, at most {@link #MAX_STEPS}
     * @param withPaths whether to give a path to each node
     * @param limit     the number of nodes wanted, at most {@link #MAX_SEARCH_LIMIT}
     * @param offset    the number of nodes to skip
     * @return the nodes reached by the last step, each once, always in the same order
     * @throws IllegalArgumentException for unknown names, unsuitable conditions and too many steps
     */
    public QueryResult query(String type, Map<String, ?> where, List<Step> steps, boolean withPaths, int limit,
                             int offset) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("start needs a type");
        }
        if (steps.size() > MAX_STEPS) {
            throw new IllegalArgumentException("at most " + MAX_STEPS + " steps");
        }
        var start = ofType(type);
        var conditions = Conditions.parse(where);
        checkProperties(conditions, start);

        // check all steps before evaluating, an empty set on the way must not hide a fault further on
        var prepared = new ArrayList<Map.Entry<String, Conditions>>();
        var linkTypes = linkTypes();
        for (Step step : steps) {
            var link = linkTypes.stream().filter(l -> l.equalsIgnoreCase(step.link())).findFirst().orElseThrow(
                    () -> new IllegalArgumentException(
                            "no link type '" + step.link() + "' in the open model, see graph://metamodel"));
            var next = Conditions.parse(step.where());
            checkProperties(next, links.stream().filter(l -> l.type().equals(link))
                    .map(l -> nodes.get(step.direction() == Direction.INCOMING ? l.source() : l.target()))
                    .distinct().toList());
            prepared.add(Map.entry(link, next));
        }

        // node ID to the first path which led to it
        var current = new LinkedHashMap<String, List<String>>();
        start.stream().filter(n -> conditions.matches(n, converted))
                .forEach(n -> current.put(n.id(), List.of(n.id())));
        var frontier = current;
        for (int i = 0; i < steps.size(); i++) {
            var direction = steps.get(i).direction();
            var reached = new LinkedHashMap<String, List<String>>();
            for (var entry : frontier.entrySet()) {
                var around = new ArrayList<String>();
                if (direction != Direction.INCOMING) {
                    for (Link l : outgoing.getOrDefault(entry.getKey(), List.of())) {
                        if (l.type().equals(prepared.get(i).getKey())) {
                            around.add(l.target());
                        }
                    }
                }
                if (direction != Direction.OUTGOING) {
                    for (Link l : incoming.getOrDefault(entry.getKey(), List.of())) {
                        if (l.type().equals(prepared.get(i).getKey())) {
                            around.add(l.source());
                        }
                    }
                }
                for (String other : around) {
                    if (!reached.containsKey(other) && prepared.get(i).getValue().matches(nodes.get(other), converted)) {
                        var path = new ArrayList<>(entry.getValue());
                        path.add(other);
                        reached.put(other, path);
                    }
                }
            }
            frontier = reached;
        }

        int skip = Math.max(offset, 0);
        var page = frontier.entrySet().stream().skip(skip).limit(Math.clamp(limit, 1, MAX_SEARCH_LIMIT)).toList();
        return new QueryResult(page.stream().map(e -> nodes.get(e.getKey())).toList(),
                withPaths ? page.stream().map(Map.Entry::getValue).toList() : null,
                frontier.size(), frontier.size() > (long) skip + page.size());
    }

    /**
     * The links around a node and the connected nodes, breadth first, so the nearest links come first.
     *
     * @param id        the start node
     * @param depth     the number of hops, limited to 1 .. {@link #MAX_DEPTH}
     * @param direction the direction to follow
     * @param offset    the number of links to skip, to read further pages
     * @return at most {@link #MAX_LINKS} links, always in the same order, and the nodes they connect including the
     * start node
     * @throws NoSuchElementException if the node does not exist
     */
    public Neighborhood neighbors(String id, int depth, Direction direction, int offset) {
        if (!nodes.containsKey(id)) {
            throw new NoSuchElementException("node not found: " + id);
        }
        int hops = Math.clamp(depth, 1, MAX_DEPTH);
        var seenNodes = new HashSet<String>();
        var seenLinks = new LinkedHashSet<Link>();
        seenNodes.add(id);
        var frontier = List.of(id);
        for (int hop = 0; hop < hops && !frontier.isEmpty(); hop++) {
            var next = new ArrayList<String>();
            for (String current : frontier) {
                var candidates = new ArrayList<Link>();
                if (direction != Direction.INCOMING) {
                    candidates.addAll(outgoing.getOrDefault(current, List.of()));
                }
                if (direction != Direction.OUTGOING) {
                    candidates.addAll(incoming.getOrDefault(current, List.of()));
                }
                for (Link link : candidates) {
                    if (seenLinks.add(link)) {
                        var other = link.source().equals(current) ? link.target() : link.source();
                        if (seenNodes.add(other)) {
                            next.add(other);
                        }
                    }
                }
            }
            frontier = next;
        }
        var page = seenLinks.stream().skip(Math.max(offset, 0)).limit(MAX_LINKS).toList();
        var connected = new LinkedHashSet<String>();
        connected.add(id);
        page.forEach(link -> {
            connected.add(link.source());
            connected.add(link.target());
        });
        boolean truncated = seenLinks.size() > (long) Math.max(offset, 0) + page.size();
        return new Neighborhood(connected.stream().map(nodes::get).toList(), page, seenLinks.size(), truncated);
    }
}
