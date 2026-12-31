# mcp-model-graph Specification

## Purpose

Describes how the currently open OCX model is presented to MCP clients as a read-only graph of nodes and links, with its identifiers, tools and resources.

## Requirements

### Requirement: List open models
The tool `list_models` SHALL return the currently open models, each with a model handle, file name, schema version and the ID, type and name of its Vessel node. It is the entry point for clients.

#### Scenario: One model open
- **WHEN** a file is open and a client calls `list_models`
- **THEN** it receives exactly one entry with a handle and the Vessel node

#### Scenario: No model open
- **WHEN** no file is open
- **THEN** it receives an empty list

#### Scenario: Another file opened
- **WHEN** the user opens another file while the server runs
- **THEN** `list_models` returns a new handle and the new Vessel

### Requirement: Reject outdated handles
`search_nodes` and `get_neighbors` SHALL accept an optional model handle. A handle that does not belong to the currently open model SHALL produce an error telling the client to call `list_models`.

#### Scenario: Stale handle
- **WHEN** a client uses the handle of a file that has since been replaced
- **THEN** the call fails with that error and returns no nodes

### Requirement: Which elements become nodes
The graph SHALL contain a node for the Vessel, for every entity element (`EntityBaseT`), for every catalogue item that can be referenced (material, bar section, hole shape, catalogue bracket), and for every data block holding its own data, such as ClassificationData. Value objects and geometry SHALL NOT be nodes.

#### Scenario: Entities and data blocks
- **WHEN** a model with stiffeners and classification data is open
- **THEN** each stiffener and the ClassificationData are nodes

#### Scenario: Catalogue material
- **WHEN** the catalogue contains a Steel material
- **THEN** it is a node of type `Material`

#### Scenario: Values and geometry
- **WHEN** a plate has a thickness and a contour curve
- **THEN** the thickness is a property of the plate node, and neither is a node

### Requirement: Links for containment and references
A link SHALL connect a node to each node it contains or references. Its type SHALL be `<SourceType>2<Name>`, where Name is the child element name without a `Ref` suffix. Single children, repeated children and references SHALL be treated alike. Elements that only group others SHALL be skipped.

#### Scenario: Containment
- **WHEN** the Vessel contains ClassificationData
- **THEN** there is a `Vessel2ClassificationData` link

#### Scenario: Reference
- **WHEN** a stiffener has a MaterialRef to a material
- **THEN** there is a `Stiffener2Material` link from the stiffener to that material node, and no node for the MaterialRef

#### Scenario: Plate material
- **WHEN** a plate has a PlateMaterial with a thickness
- **THEN** there is a `Plate2Material` link, and the thickness is a property of the plate node

#### Scenario: Unresolved reference
- **WHEN** a reference could not be resolved while loading
- **THEN** no link is created for it

### Requirement: Node identifiers
A node's ID SHALL be the element's GUIDRef. Elements without a GUIDRef SHALL get a generated UUID that is the same whenever the unchanged file is loaded. IDs SHALL be unique within a model.

#### Scenario: Element with GUIDRef
- **WHEN** a panel has a GUIDRef
- **THEN** its node ID is that value

#### Scenario: Element without GUIDRef
- **WHEN** the same file is loaded twice
- **THEN** its ClassificationData node has the same UUID both times

#### Scenario: Duplicate GUIDRef
- **WHEN** two elements carry the same GUIDRef
- **THEN** one keeps it, the other gets a generated UUID, and a warning is logged

### Requirement: Node resource
The resource template `graph://nodes/{id}` SHALL return a node's ID, type, name, description, XML id and properties, with units for quantities.

#### Scenario: Read a node
- **WHEN** a client reads `graph://nodes/<id>` for a plate
- **THEN** it receives the plate's type, name and properties

#### Scenario: Unknown ID
- **WHEN** the ID does not exist or no model is open
- **THEN** the read fails with a "node not found" error

### Requirement: Metamodel resource
The resource `graph://metamodel` SHALL list the node types, link types and property keys present in the open model.

#### Scenario: Read the metamodel
- **WHEN** a client reads `graph://metamodel` with a model containing stiffeners with materials
- **THEN** the result lists the `Stiffener` and `Material` types and the `Stiffener2Material` link

### Requirement: Search nodes
The tool `search_nodes` SHALL find nodes by a case-insensitive keyword in name, ID or XML id, optionally restricted by node type and property values. At least one criterion SHALL be given. It SHALL return ID, type and name, 10 results by default and at most 25, with the number of all matches, and say whether more follow.

#### Scenario: Search by name and type
- **WHEN** a client searches for `deck` with type `Panel`
- **THEN** only panels matching `deck` are returned

#### Scenario: Too many matches
- **WHEN** 200 nodes match and the client asks for 100
- **THEN** 25 are returned, marked as truncated, with a total of 200

### Requirement: Bounded traversal
The tool `get_neighbors` SHALL return the links of a node and the connected nodes, following incoming and outgoing links unless one direction is requested. Depth SHALL be 1 by default and at most 3. At most 50 links SHALL be returned per call, nearest first, with the number of all links, and truncation SHALL be indicated.

#### Scenario: Users of a material
- **WHEN** a client asks for the incoming links of a material
- **THEN** it receives the elements referencing it

#### Scenario: Large neighbourhood
- **WHEN** a node has 500 links
- **THEN** 50 are returned, marked as truncated, with a total of 500

### Requirement: Paging
`search_nodes` and `get_neighbors` SHALL accept an `offset` that skips that many matches or links. The order SHALL stay the same while the same model is open, so that reading successive pages returns every result exactly once.

#### Scenario: Read all pages
- **WHEN** a client repeats a call, raising the offset by the page size, until nothing is truncated
- **THEN** it has received every match or link exactly once

### Requirement: Read-only access
The server SHALL NOT offer any tool or resource that changes the model or the application.

#### Scenario: Tool list
- **WHEN** a client lists the tools
- **THEN** it finds only `list_models`, `search_nodes`, `get_neighbors` and `query`
