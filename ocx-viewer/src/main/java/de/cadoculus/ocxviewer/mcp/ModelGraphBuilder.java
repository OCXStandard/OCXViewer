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

import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import de.cadoculus.ocxviewer.utils.MaterialHelper;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.annotation.*;
import oasis.unitsml.Unit;
import oasis.unitsml.UnitSymbol;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.*;

import javax.xml.datatype.XMLGregorianCalendar;
import javax.xml.namespace.QName;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Build a {@link ModelGraph} from the JAXB object tree of an OCX file. The tree is walked by reflection over the
 * JAXB annotations, so new schema elements show up without further code. A few rules decide what an element is:
 * <ul>
 *     <li>references become links to the referenced node</li>
 *     <li>geometry is not published</li>
 *     <li>value objects like quantities become properties of the surrounding node</li>
 *     <li>elements which only group others are skipped, their content is linked to the surrounding node</li>
 *     <li>everything else becomes a node, linked from the surrounding node</li>
 * </ul>
 *
 * @author Carsten Zerbst
 */
public final class ModelGraphBuilder {

    private static final Logger LOG = LogManager.getLogger(ModelGraphBuilder.class);

    private static final List<Class<?>> VALUES = List.of(QuantityT.class, CustomProperties.class,
            PhysicalProperties.class, MassProperties.class, CompartmentProperties.class, SectionProperties.class,
            ExternalGeometryRef.class);

    private static final List<Class<?>> GEOMETRY = List.of(Point3DT.class, Vector3DT.class,
            GeometryRepresentationT.class, Contour3DT.class, TraceLineT.class, TransformationT.class,
            Inclination.class, ContourBounds.class, KnotVectorT.class, ControlPtListT.class,
            NURBSPropertiesT.class, Sweep.class);

    /** Elements only grouping others. Hole2DContour is geometry, but carries the reference to the hole. */
    private static final List<Class<?>> WRAPPERS = List.of(ClassCatalogue.class, MaterialCatalogue.class,
            XSectionCatalogue.class, HoleShapeCatalogue.class, BracketCatalogue.class, Arrangement.class,
            ReferenceSurfaces.class, SurfaceCollection.class, ComposedOf.class, StiffenedBy.class, SplitBy.class,
            LimitedByT.class, CutBy.class, PlateCutByT.class, SupportLimitT.class, CellConnection.class,
            RefPlanesT.class, UnboundedGeometry.class, Hole2DContourT.class, Positions.class);

    /** Element names which are changed for the link type. */
    private static final Map<String, String> LINK_NAMES = Map.of("PlateMaterial", "Material");

    private static final Map<Class<?>, List<Field>> FIELDS = new ConcurrentHashMap<>();

    private static final class Draft {
        String id;
        final String type;
        String name;
        String description;
        String xmlId;
        final Map<String, Object> properties = new LinkedHashMap<>();

        Draft(String type) {
            this.type = type;
        }
    }

    private record PendingRef(Draft source, String linkName, Object target) {
    }

    private record PendingLink(Draft source, String linkName, Draft target) {
    }

    private final IdentityHashMap<Object, Draft> drafts = new IdentityHashMap<>();
    private final Map<String, Draft> byId = new LinkedHashMap<>();
    private final List<PendingLink> contained = new ArrayList<>();
    private final List<PendingRef> references = new ArrayList<>();
    /** The numbers in default units of the quantities, by the identity of their entry in the properties. */
    private final IdentityHashMap<Object, Double> converted = new IdentityHashMap<>();

    private ModelGraphBuilder() {
    }

    /**
     * Build the graph of a model.
     *
     * @param ocx      the root of the parsed file, with resolved references
     * @param fileName the name of the file
     * @param version  the schema version of the file
     * @return the graph with a new handle
     */
    public static ModelGraph build(OcxXMLT ocx, String fileName, OCXSchemaVersion version) {
        var builder = new ModelGraphBuilder();
        Draft vessel = null;
        if (ocx.getForm() != null && ocx.getForm().getValue() != null) {
            vessel = builder.node(ocx.getForm().getValue(), "Vessel", "", 0);
        }
        if (ocx.getClassCatalogue() != null) {
            builder.walk(ocx.getClassCatalogue(), null, "ClassCatalogue");
        }
        if (ocx.getEquipments() != null) {
            builder.node(ocx.getEquipments(), "Equipments", "", 0);
        }
        var graph = builder.graph(fileName, version, vessel);
        var sources = new HashMap<String, Object>();
        builder.drafts.forEach((element, draft) -> sources.put(draft.id, element));
        var owners = new HashMap<String, String>();
        builder.contained.forEach(c -> owners.putIfAbsent(c.target().id, c.source().id));
        graph.origin(ocx, sources, owners);
        return graph;
    }

    private ModelGraph graph(String fileName, OCXSchemaVersion version, Draft vessel) {
        var nodes = new LinkedHashMap<String, ModelGraph.Node>();
        byId.values().forEach(d -> nodes.put(d.id, new ModelGraph.Node(d.id, d.type, d.name, d.description,
                d.xmlId, Collections.unmodifiableMap(d.properties))));
        var links = new LinkedHashSet<ModelGraph.Link>();
        contained.forEach(c -> links.add(link(c.source(), c.linkName(), c.target())));
        for (PendingRef ref : references) {
            var target = drafts.get(ref.target());
            if (target != null) {
                links.add(link(ref.source(), ref.linkName(), target));
            } else {
                LOG.debug("no node for the {} referenced by {} {}", ref.linkName(), ref.source().type,
                        ref.source().id);
            }
        }
        return new ModelGraph(UUID.randomUUID().toString(), fileName, version.getDisplayName(),
                vessel == null ? null : vessel.id, nodes, links, converted);
    }

    private static ModelGraph.Link link(Draft source, String linkName, Draft target) {
        return new ModelGraph.Link(source.type + "2" + linkName, source.id, target.id);
    }

    /** Create the node for an element, or return the existing one. */
    private Draft node(Object element, String elementName, String parentId, int position) {
        var existing = drafts.get(element);
        if (existing != null) {
            return existing;
        }
        var draft = new Draft(typeName(element));
        drafts.put(element, draft);

        String guid = null;
        for (Field field : fields(element.getClass())) {
            var value = value(field, element);
            if (value == null) {
                continue;
            }
            switch (field.getName()) {
                case "guidRef" -> guid = value.toString();
                case "id" -> draft.xmlId = value.toString();
                case "name" -> draft.name = value.toString();
                case "description" -> draft.description = value.toString();
                default -> {
                }
            }
        }
        draft.id = identifier(guid, parentId, elementName, position);
        byId.put(draft.id, draft);
        walk(element, draft, null);
        return draft;
    }

    private String identifier(String guid, String parentId, String elementName, int position) {
        if (guid != null && !guid.isEmpty()) {
            if (!byId.containsKey(guid)) {
                return guid;
            }
            LOG.warn("the GUIDRef '{}' is used more than once, the {} gets a generated ID", guid, elementName);
        }
        var seed = parentId + "|" + elementName + "|" + position;
        var id = UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).toString();
        for (int i = 1; byId.containsKey(id); i++) {
            id = UUID.nameUUIDFromBytes((seed + "|" + i).getBytes(StandardCharsets.UTF_8)).toString();
        }
        return id;
    }

    /**
     * Handle all fields of an element.
     *
     * @param element the element
     * @param owner   the node receiving links and properties, null for the grouping elements of the catalogues
     * @param prefix  if the element is not a node itself, the name used as prefix of its own values
     */
    private void walk(Object element, Draft owner, String prefix) {
        var positions = new HashMap<String, Integer>();
        for (Field field : fields(element.getClass())) {
            var name = field.getName();
            // identity and naming of the node are handled by node(), those of grouping elements are not published
            if (name.equals("guidRef") || name.equals("id") || name.equals("name") || name.equals("description")) {
                continue;
            }
            var value = value(field, element);
            if (value instanceof Collection<?> collection) {
                for (Object item : collection) {
                    handle(field, item, owner, prefix, positions);
                }
            } else if (value != null) {
                handle(field, value, owner, prefix, positions);
            }
        }
    }

    private void handle(Field field, Object value, Draft owner, String prefix, Map<String, Integer> positions) {
        if (value == null) {
            return;
        }
        String name;
        if (value instanceof JAXBElement<?> jaxb) {
            name = jaxb.getName().getLocalPart();
            value = jaxb.getValue();
            if (value == null) {
                return;
            }
        } else {
            name = elementName(field, value);
        }

        if (value instanceof ReferenceBaseTImpl reference) {
            if (owner != null) {
                var linkName = name.endsWith("Ref") ? name.substring(0, name.length() - 3) : name;
                linkName = LINK_NAMES.getOrDefault(linkName, linkName);
                if (reference.getReferenced() != null) {
                    references.add(new PendingRef(owner, linkName, reference.getReferenced()));
                }
                // values given together with the reference, e.g. the thickness of a PlateMaterial
                for (Field own : fields(reference.getClass())) {
                    if (value(own, reference) instanceof QuantityT quantity) {
                        owner.properties.put(name + "." + elementName(own, quantity), quantity(quantity));
                    }
                }
            }
        } else if (isA(value, WRAPPERS)) {
            walk(value, owner, name);
        } else if (isA(value, GEOMETRY)) {
            return;
        } else if (isA(value, VALUES) || isScalar(value)) {
            if (owner != null) {
                var key = prefix == null ? name : prefix + "." + name;
                property(owner, key, value);
            }
        } else if (value.getClass().getPackageName().equals(OcxXMLT.class.getPackageName())) {
            int position = positions.merge(name, 1, Integer::sum);
            var parentId = owner == null ? prefix : owner.id;
            var child = node(value, name, parentId, position);
            if (owner != null) {
                contained.add(new PendingLink(owner, name, child));
            }
        }
    }

    private void property(Draft owner, String key, Object value) {
        if (value instanceof CustomProperties custom) {
            for (CustomProperty property : custom.getCustomProperties()) {
                var entry = new LinkedHashMap<String, Object>();
                entry.put("value", property.getValue());
                if (property.getValue() != null) {
                    try {
                        convert(entry, property.getUnit(), Double.parseDouble(property.getValue().trim()));
                    } catch (NumberFormatException e) {
                        LOG.debug("custom property {} is no number", property.getName());
                    }
                }
                var unit = symbol(property.getUnit());
                if (unit != null) {
                    entry.put("unit", unit);
                }
                owner.properties.put("custom." + property.getName(), unit == null ? property.getValue() : entry);
            }
            return;
        }
        var converted = convert(value);
        if (converted != null) {
            owner.properties.put(key, converted);
        }
    }

    /** Convert a value into a structure of maps, lists, strings, numbers and booleans. */
    private Object convert(Object value) {
        if (value instanceof JAXBElement<?> jaxb) {
            value = jaxb.getValue();
        }
        if (value == null || value instanceof ReferenceBaseTImpl) {
            return null;
        }
        if (value instanceof QuantityT quantity) {
            return quantity(quantity);
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value;
        }
        if (value instanceof Enum<?> || isScalar(value)) {
            return value instanceof Enum<?> e ? enumValue(e) : value.toString();
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::convert).filter(Objects::nonNull).toList();
        }
        var map = new LinkedHashMap<String, Object>();
        for (Field field : fields(value.getClass())) {
            var content = value(field, value);
            if (content instanceof Unit unit) {
                map.put("unit", symbol(unit));
            } else if (content != null) {
                var converted = convert(content);
                if (converted != null) {
                    map.put(elementName(field, content), converted);
                }
            }
        }
        return map.isEmpty() ? null : map;
    }

    private static Object enumValue(Enum<?> value) {
        try {
            return value.getClass().getMethod("value").invoke(value);
        } catch (ReflectiveOperationException e) {
            return value.name();
        }
    }

    private void convert(Map<String, Object> entry, Object unit, double value) {
        if (unit instanceof Unit u) {
            var conversion = DefaultUnits.conversion(u);
            if (conversion != null) {
                converted.put(entry, conversion.applyAsDouble(value));
            }
        } else if (unit != null) {
            LOG.debug("unresolved unit '{}', the value is compared unconverted", unit);
        }
    }

    private Map<String, Object> quantity(QuantityT quantity) {
        var map = new LinkedHashMap<String, Object>();
        map.put("value", quantity.getNumericvalue());
        var unit = symbol(quantity.getUnit());
        if (unit != null) {
            map.put("unit", unit);
        }
        convert(map, quantity.getUnit(), quantity.getNumericvalue());
        return map;
    }

    private static String symbol(Object unit) {
        if (!(unit instanceof Unit u)) {
            return null;
        }
        for (UnitSymbol symbol : u.getUnitSymbols()) {
            var text = new StringBuilder();
            symbol.getContent().stream().filter(String.class::isInstance).forEach(text::append);
            if (!text.toString().isBlank()) {
                return text.toString().trim();
            }
        }
        return u.getId();
    }

    private static boolean isScalar(Object value) {
        return value instanceof String || value instanceof Number || value instanceof Boolean
                || value instanceof Enum<?> || value instanceof XMLGregorianCalendar || value instanceof QName;
    }

    private static boolean isA(Object value, List<Class<?>> classes) {
        return classes.stream().anyMatch(c -> c.isInstance(value));
    }

    private static String typeName(Object element) {
        if (MaterialHelper.isMaterial(element)) {
            return "Material";
        }
        // the schema types end with T, e.g. PillarT
        var name = element.getClass().getSimpleName();
        if (name.length() > 2 && name.endsWith("T") && Character.isLowerCase(name.charAt(name.length() - 2))) {
            return name.substring(0, name.length() - 1);
        }
        return name;
    }

    /** The XML name of the element or attribute holding the value. */
    private static String elementName(Field field, Object value) {
        var choice = field.getAnnotation(XmlElements.class);
        if (choice != null) {
            for (XmlElement element : choice.value()) {
                if (element.type() == value.getClass()) {
                    return element.name();
                }
            }
        }
        var element = field.getAnnotation(XmlElement.class);
        if (element != null && !element.name().startsWith("##")) {
            return element.name();
        }
        var attribute = field.getAnnotation(XmlAttribute.class);
        if (attribute != null && !attribute.name().startsWith("##")) {
            return attribute.name();
        }
        // a choice given without names, e.g. a list of elements of different types
        return isScalar(value) ? field.getName() : typeName(value);
    }

    private static List<Field> fields(Class<?> type) {
        return FIELDS.computeIfAbsent(type, t -> {
            var result = new ArrayList<Field>();
            for (Class<?> c = t; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers()) && isMapped(field)) {
                        field.setAccessible(true);
                        result.add(field);
                    }
                }
            }
            return result;
        });
    }

    private static boolean isMapped(Field field) {
        return field.isAnnotationPresent(XmlElement.class) || field.isAnnotationPresent(XmlElements.class)
                || field.isAnnotationPresent(XmlElementRef.class) || field.isAnnotationPresent(XmlElementRefs.class)
                || field.isAnnotationPresent(XmlAttribute.class) || field.isAnnotationPresent(XmlValue.class);
    }

    private static Object value(Field field, Object element) {
        try {
            return field.get(element);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("cannot read " + field, e);
        }
    }
}
