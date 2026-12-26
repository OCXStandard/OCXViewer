# MCP server of the OCX Viewer

The viewer contains a [Model Context Protocol](https://modelcontextprotocol.io) (MCP) server, which lets an AI
assistant or a script query the open OCX model as a graph.

## Ontology

**No formal ontology is supported.** The server offers no RDF, OWL, SHACL or SPARQL, no namespaces or IRIs for types,
no class hierarchy and no mapping to an external ontology.

What it offers is a **property graph whose vocabulary comes from the OCX XML schema**: node types are OCX types, link
and property names are OCX element and attribute names. The meaning of each term is the one given in the OCX schema
(namespace `org.ocx_schema.v3x`, i.e. OCX 3.x). The server does not publish these definitions, only the names.

The vocabulary is not a fixed list. It is derived by reflection from the classes generated from the schema, and
`graph://metamodel` reports only what the open model contains.

## Connecting

| | |
|---|---|
| Start | open a file, then **MCP > Start MCP server** |
| Transport | Streamable HTTP |
| URL | `http://127.0.0.1:<port>/mcp`, the first free port from 8765 to 9000, shown in the menu title |
| Server name | `ocxviewer` |
| Access | local machine only, requests with a non-local `Origin` or `Host` are rejected |
| Authentication | none: any local program can read the open model while the server runs |
| Capabilities | tools and resources; no prompts, no change notifications, no subscriptions |

```
claude mcp add --transport http ocxviewer http://127.0.0.1:8765/mcp
```

The model cannot be changed: all access to it is read-only. [`open_page`](#open_page) changes which page the viewer
shows. Every request is logged on Info level.

## Tools

Start with `list_models`. Results are JSON, delivered as text content.

### `list_models`

No arguments. Returns `models`, which is empty or holds the one open model: `model` (handle), `file`,
`schemaVersion` and `vessel` (`id`, `type`, `name`).

### `search_nodes`

| Argument | Type | Meaning |
|---|---|---|
| `query` | string | case-insensitive part of the name, ID or XML id |
| `type` | string | node type, case-insensitive |
| `properties` | object | [conditions](#conditions) on property values, all of which must hold |
| `limit` | integer | default 10, at most 25 |
| `offset` | integer | matches to skip |
| `model` | string | handle from `list_models`, optional |

At least one of `query`, `type` and `properties` is required. Returns `nodes` (`id`, `type`, `name`), `total` and
`truncated`.

`properties` takes the same [conditions](#conditions) as `query`. A number for a length, area, volume, weight or angle
therefore means the [default unit](#units), not the unit of the file.

```json
{"type": "Plate", "properties": {"PlateMaterial.Thickness": {"gte": 12}}}
```

### `get_neighbors`

| Argument | Type | Meaning |
|---|---|---|
| `nodeId` | string | start node, required |
| `depth` | integer | hops, default 1, at most 3 |
| `direction` | string | `outgoing`, `incoming` or `both` (default) |
| `offset` | integer | links to skip |
| `model` | string | handle from `list_models`, optional |

Returns `nodes` (`id`, `type`, `name`), `links` (`type`, `source`, `target`), `total` and `truncated`. At most 50
links per call, nearest first.

### `query`

Restricts the nodes of one type and follows links from them, in one call.

| Argument | Type | Meaning |
|---|---|---|
| `start` | object | required: `type`, a node type, and optionally `where`, [conditions](#conditions) |
| `steps` | array | at most 5 steps: `link`, a link type; `direction`, `outgoing` (default) or `incoming`; `where` |
| `paths` | boolean | give each node the IDs of one path from a start node to it |
| `limit` | integer | default 10, at most 25 |
| `offset` | integer | nodes to skip |
| `model` | string | handle from `list_models`, optional |

The result holds the nodes of the **last** step, each once: `nodes` (`id`, `type`, `name`, `path`), `total` and
`truncated`. Without `steps` it is the start set. Node and link types are listed by `graph://metamodel`.

The stiffeners of all deck panels, and of those the sections whose name contains `LBar`:

```json
{
  "start": {"type": "Panel", "where": {"functionType": {"startsWith": "DECK"}}},
  "steps": [
    {"link": "Panel2Stiffener"},
    {"link": "Stiffener2Section", "where": {"name": {"contains": "LBar"}}}
  ],
  "paths": true
}
```

### `open_page`

Shows the user a page of the viewer, as if they had selected it: it has its breadcrumbs, its entry in the navigation
tree is selected and **Back** returns from it. Give either `nodeId` or `page`.

| Argument | Type | Meaning |
|---|---|---|
| `nodeId` | string | the node to show, e.g. a stiffener |
| `page` | string | title of a navigation tree entry, e.g. `Stiffeners`, `Materials` or `Header`, not `Claude` |
| `model` | string | handle from `list_models`, optional |

Returns `opened`, the name of the page. There are pages for the Vessel, panels, plates, stiffeners, brackets, pillars,
seams, edge reinforcements, equipment, materials, bar sections, catalogue brackets, surfaces, surface collections,
reference planes, compartments and physical spaces; other node types give an error. The call answers once the page was
opened and fails if the viewer cannot do that within 10 seconds.

### Conditions

A condition maps a property name, `name` or `id` to a value, meaning *equals*, or to an object of operators:

| Operator | Value | Holds if the property |
|---|---|---|
| `eq`, `ne` | text, number or boolean | equals, or does not equal the value |
| `in` | list | equals one of the values |
| `contains`, `startsWith` | text | contains or starts with the text |
| `gt`, `gte`, `lt`, `lte` | number | is greater or less than the number |
| `exists` | boolean | is given, or is not |

All conditions must hold. Text is compared ignoring case. A node without the property matches only `exists: false`, so
`ne` does not match it either. A dot leads into a grouped value, e.g. `MassProperties.MouldedDryWeight`. There is no
`or` other than `in`.

### Units

Numbers in conditions are converted to these units, whatever the file uses. A condition cannot name a unit.

| Quantity | Unit |
|---|---|
| length | mm |
| area | mm² |
| volume | mm³ |
| weight | kg |
| angle | degrees |

All other quantities, e.g. densities and moments of inertia, are compared with the number in the file.
`graph://nodes/{id}` still gives values **in the units of the file**: a `NetArea` of 50 m² there matches
`{"NetArea": 50000000}`.

### Errors

A failing tool call returns a result marked as error, with a message: no model is open, the handle is outdated
(another file was opened), no search criterion was given, or the node was not found. An unknown node type, link type, property name,
operator or argument of `query` is an error too, so that a typing error does not look like "nothing found". A name is
unknown if the **open model** has no such type, link or property.

## Resources

| URI | Content |
|---|---|
| `graph://metamodel` | `nodeTypes` (each with its property keys) and `linkTypes` of the open model |
| `graph://nodes/{id}` | one node: `id`, `type`, `name`, `description`, `xmlId`, `properties`; URL-encode the ID |

## How the graph is built

* **Scope:** the vessel, the class catalogue and the equipment of the file.
* **Nodes:** the vessel, entities, catalogue items and data blocks. All material kinds have the type `Material`.
  Type names drop the trailing `T` of the schema type.
* **IDs:** the `GUIDRef`. Elements without one, or with a duplicate, get a generated UUID which is the same on every
  load of the unchanged file.
* **Links:** containment and references alike, named `<SourceType>2<Name>`. Name is the XML element without `Ref`, so
  it is not always the target type: `Stiffener2Section` leads to a `BarSection`. `PlateMaterial` gives
  `Plate2Material`.
* **Grouping elements** such as `ComposedOf` or `LimitedBy` are skipped, their content is linked to the node above.
* **Properties:** quantities are `{"value": …, "unit": …}`. Values given with a reference are stored at the source,
  e.g. `PlateMaterial.Thickness`. Custom properties of the file are `custom.<name>`.
* **Geometry is not published:** no points, curves, surfaces or transformations.

## Trying it with mcptools

[f/mcptools](https://github.com/f/mcptools) calls the server from the command line. Build its current source with Go:

```
go install github.com/f/mcptools/cmd/mcptools@e7bd72461183
```

The release v0.7.1 does **not** work: it connects the older SSE way and gets `unexpected status code: 400`. A Homebrew
installation names the program `mcp`.

The example uses the file `data/BarSections/all_barsections_v320.3docx` of this repository. Open it, start the server
and replace the port if it is not 8765:

```
mcptools tools http://127.0.0.1:8765/mcp

mcptools call query --params '{
  "start": {"type": "Panel", "where": {"functionType": {"startsWith": "DECK"}}},
  "steps": [
    {"link": "Panel2Stiffener"},
    {"link": "Stiffener2Section", "where": {"name": {"contains": "LBar"}}}
  ]
}' http://127.0.0.1:8765/mcp
```

The answer to the second call (line breaks added):

```json
{"nodes": [
   {"id": "92272b8a-3b74-58c6-87c1-8674681f2ca2", "type": "BarSection", "name": "LBar"},
   {"id": "aac328df-1ee0-5d48-b9a6-e94e418f2416", "type": "BarSection", "name": "LBarOF"},
   {"id": "ae368e7a-4b82-5fcd-8d4d-7b38c96b3886", "type": "BarSection", "name": "LBarOW"}],
 "total": 3, "truncated": false}
```

Flags go before the URL. The exit code is 0 even if the tool reports an error, so a script has to read the output.

## Node and link types

These are the types found in 83 sample files of this repository (OCX 3.x). Another model may contain further types,
properties or link targets, and no single model contains all of these. `custom.*` stands for the custom properties,
which differ between the exporting CAD systems. Ask `graph://metamodel` for the open model.

### Ship and classification

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `Vessel` | `AngleTolerance`, `DistanceTolerance` | `Bracket` → Bracket<br>`BuilderInformation` → BuilderInformation<br>`ClassificationData` → ClassificationData<br>`Compartment` → Compartment<br>`CoordinateSystem` → CoordinateSystem<br>`DesignView` → DesignView<br>`Panel` → Panel<br>`PhysicalSpace` → PhysicalSpace<br>`Pillar` → Pillar<br>`Plate` → Plate<br>`ShipDesignation` → ShipDesignation<br>`StatutoryData` → StatutoryData<br>`TonnageData` → TonnageData |
| `ShipDesignation` | `callSign`, `numberIMO`, `shipName`, `shipType` | – |
| `BuilderInformation` | `designer`, `owner`, `yard`, `yearOfBuild` | – |
| `StatutoryData` | `flagState`, `portRegistration` | – |
| `TonnageData` | `DeadWeight`, `Tonnage` | – |
| `ClassificationData` | `identification`, `newbuildingSociety`, `society`, `societyName` | `ClassNotation` → ClassNotation<br>`PrincipalParticulars` → PrincipalParticulars |
| `ClassNotation` | `additionalNotations`, `hull`, `machinery`, `serviceArea` | – |
| `PrincipalParticulars` | `AP_Pos`, `BlockCoefficient`, `DeepestEquilibriumWL`, `DesignSpeed`, `FP_Pos`, `FreeboardDeckHeight`, `FreeboardLength`, `HeavyBallastDraught`, `LengthOfWaterline`, `Lpp`, `MinimumBallastDraught`, `MouldedBreadth`, `MouldedDepth`, `NormalBallastDraught`, `RuleLength`, `ScantlingDraught`, `SlammingDraughtEmptyFP`, `SlammingDraughtFullFP`, `SpeedFactor`, `UpperDeckArea`, `WaterPlaneArea`, `ZPosDeckline`, `ZPosOfDeck`, `freeboardType`, `hasBilgeKeel`, `hasDeadweightLessThan`, `numberOfDecksAbove` | – |

### Coordinate system

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `CoordinateSystem` | `XRefPlanes.isMainSystem`, `YRefPlanes.isMainSystem`, `ZRefPlanes.isMainSystem`, `isGlobal` | `RefPlane` → RefPlane |
| `RefPlane` | `ReferenceLocation`, `displayGrid`, `custom.*` | – |

### Structure

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `Panel` | `EdgeCurveRef.Offset`, `GridRef.Offset`, `MassProperties`, `PanelRef.Offset`, `PhysicalProperties`, `StiffenerRef.Offset`, `SurfaceRef.Offset`, `functionType`, `tightness`, `custom.*` | `Bracket` → Bracket<br>`EdgeReinforcement` → EdgeReinforcement<br>`Grid` → RefPlane<br>`Hole` → Hole2D<br>`Panel` → Panel<br>`Pillar` → Pillar<br>`Plate` → Plate<br>`Seam` → Seam<br>`Stiffener` → Stiffener<br>`UnboundedGrid` → RefPlane |
| `Plate` | `EdgeCurveRef.Offset`, `GridRef.Offset`, `MassProperties`, `NetArea`, `Offset`, `PanelRef.Offset`, `PhysicalProperties`, `PlateMaterial.Thickness`, `SeamRef.Offset`, `StiffenerRef.Offset`, `SurfaceRef.Offset`, `functionType`, `custom.*` | `Grid` → RefPlane<br>`Hole` → Hole2D<br>`Material` → Material<br>`Panel` → Panel<br>`Seam` → Seam<br>`Stiffener` → Stiffener<br>`UnboundedGrid` → RefPlane |
| `Stiffener` | `EdgeReinforcementRef.Offset`, `GridRef.Offset`, `MassProperties`, `Offset`, `PanelRef.Offset`, `PhysicalProperties`, `SectionRef.OffsetU`, `SectionRef.OffsetV`, `StiffenerRef.Offset`, `functionType`, `orientationRule`, `custom.*` | `ConnectionConfiguration` → ConnectionConfiguration<br>`EdgeReinforcement` → EdgeReinforcement<br>`EndCutEnd1` → EndCut<br>`EndCutEnd2` → EndCut<br>`Grid` → RefPlane<br>`Material` → Material<br>`Panel` → Panel<br>`Penetration` → Penetration<br>`Section` → BarSection<br>`Stiffener` → Stiffener |
| `Pillar` | `MassProperties`, `SectionRef.OffsetU`, `SectionRef.OffsetV`, `functionType` | `ConnectionConfiguration` → ConnectionConfiguration<br>`Material` → Material<br>`Section` → BarSection |
| `Bracket` | `MassProperties`, `Offset`, `PanelRef.Offset`, `PhysicalProperties`, `PlateMaterial.Thickness`, `StiffenerRef.Offset`, `functionType` | `BracketParameters` → BracketParameters<br>`EdgeReinforcement` → EdgeReinforcement<br>`Material` → Material<br>`Panel` → Panel<br>`Stiffener` → Stiffener |
| `SingleBracket` | – | `ConnectedBracket` → Bracket |
| `EdgeReinforcement` | `EdgeCurveRef.Offset`, `GridRef.Offset`, `MassProperties`, `SectionRef.OffsetU`, `SectionRef.OffsetV`, `functionType`, `orientationRule` | `Grid` → RefPlane<br>`Material` → Material<br>`Section` → BarSection |
| `Seam` | `custom.*` | – |

### Connections and details

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `ConnectionConfiguration` | `StiffenerRef.Offset` | `Plate` → Panel, Plate<br>`SingleBracket` → SingleBracket<br>`Stiffener` → Stiffener |
| `BracketParameters` | `ArmLengthU`, `ArmLengthV`, `FreeEdgeRadius`, `Unose`, `Vnose`, `hasEdgeReinforcement`, `numberOfSupports` | `FeatureCope` → FeatureCope<br>`FlangeEdgeReinforcement` → FlangeEdgeReinforcement |
| `EndCut` | `CutbackDistance`, `FlangeCutBackAngle`, `FlangeNoseHeight`, `WebCutBackAngle`, `WebNoseHeight`, `sniped`, `symmetricFlange` | `FeatureCope` → FeatureCope |
| `FeatureCope` | `CopeHeight`, `CopeLength`, `CopeRadius` | – |
| `FlangeEdgeReinforcement` | `FlangeWidth`, `Radius` | – |
| `Penetration` | `StiffenerRef.Offset`, `tightness` | `Plate` → Plate<br>`SlotParameters` → SlotParameters<br>`Stiffener` → Stiffener<br>`WebStiffener` → WebStiffener |
| `SlotParameters` | `ConnectionLength`, `Height`, `LowerRadius`, `LugPlateRef.ConnectionLength`, `LugPlateRef.DistanceAbove`, `UpperRadius`, `Width`, `asymmetric`, `slotType` | `LugPlate` → Plate |
| `WebStiffener` | – | `WebStiffener` → Stiffener |
| `Hole2D` | – | `ParametricCircle` → ParametricCircle<br>`RectangularHole` → RectangularHole<br>`SuperElliptical` → SuperElliptical<br>`SymmetricalHole` → SymmetricalHole |

### Compartments and cargo

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `Compartment` | `CompartmentProperties`, `compartmentPurpose`, `custom.*` | `BulkCargo` → BulkCargo<br>`CompartmentFace` → CompartmentFace<br>`LiquidCargo` → LiquidCargo<br>`UnitCargo` → UnitCargo |
| `CompartmentFace` | – | `UnboundedGrid` → RefPlane |
| `PhysicalSpace` | `CompartmentProperties`, `compartmentPurpose` | `LiquidCargo` → LiquidCargo<br>`UnitCargo` → UnitCargo |
| `BulkCargo` | `AngleOfRepose`, `Density`, `Permeability`, `StowageFactor`, `bulkCargoType` | – |
| `LiquidCargo` | `CarriagePressure`, `Density`, `liquidCargoType` | – |
| `UnitCargo` | – | – |

### Design views

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `DesignView` | – | `OccurrenceGroup` → OccurrenceGroup<br>`Vessel` → Vessel |
| `OccurrenceGroup` | `type` | `Occurrence` → Occurrence<br>`OccurrenceGroup` → OccurrenceGroup |
| `Occurrence` | `type` | `Bracket` → Bracket<br>`Pillar` → Pillar<br>`Plate` → Plate<br>`Stiffener` → Stiffener<br>`StrEdgeReinforcement` → EdgeReinforcement<br>`StrSeam` → Seam<br>`StrStiffener` → Stiffener |

### Catalogue: materials and bar sections

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `Material` | `Density`, `PoissonRatio`, `ThermalExpansionCoefficient`, `UltimateStress`, `UnweldedTensileStrength`, `UnweldedYieldStrength`, `WeldedTensileStrength`, `WeldedYieldStrength`, `YieldStress`, `YoungsModulus`, `alloyDesignation`, `grade`, `standardReference` | – |
| `BarSection` | `custom.*` | `BulbFlat` → BulbFlat<br>`FlatBar` → FlatBar<br>`HalfRoundBar` → HalfRoundBar<br>`IBar` → IBar<br>`LBar` → LBar<br>`RectangularTube` → RectangularTube<br>`TBar` → TBar<br>`Tube` → Tube<br>`UserDefinedBarSection` → UserDefinedBarSection |
| `FlatBar` | `Height`, `Width` | – |
| `HalfRoundBar` | `Diameter` | – |
| `BulbFlat` | `BulbAngle`, `BulbInnerRadius`, `BulbOuterRadius`, `FlangeWidth`, `Height`, `WebThickness` | – |
| `LBar` | `FlangeThickness`, `Height`, `WebThickness`, `Width` | – |
| `TBar` | `FlangeThickness`, `Height`, `WebThickness`, `Width` | – |
| `IBar` | `FlangeThickness`, `Height`, `WebThickness`, `Width` | – |
| `Tube` | `Diameter`, `Thickness` | – |
| `RectangularTube` | `Height`, `Thickness`, `Width` | – |
| `UserDefinedBarSection` | `SectionProperties` | – |

### Catalogue: hole shapes

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `ParametricCircle` | `Diameter` | – |
| `RectangularHole` | `FilletRadius`, `Height`, `Width` | – |
| `SuperElliptical` | `Height`, `Width`, `exponent` | – |
| `SymmetricalHole` | `Height`, `Width` | – |

### Equipment

| Node type | Properties | Outgoing links (name → target type) |
|---|---|---|
| `Equipments` | – | `Equipment` → Equipment |
| `Equipment` | `ExternalGeometryRef`, `custom.*` | – |

## Export

`tools/mcp-export/export.py` writes the whole graph to a JSON file through the server, see the
[README](../README.md#export-the-whole-model).
