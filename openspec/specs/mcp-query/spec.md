# mcp-query Specification

## Purpose

Lets MCP clients restrict nodes of the open model by conditions on their values and traverse from them along links, with one call described in JSON.

## Requirements

### Requirement: Query with traversal steps
The tool `query` SHALL take a `start` set, given by a node type and optional conditions, and optional `steps`. Each step follows one link type from the current set, outgoing unless `incoming` is requested, and may restrict the reached nodes by conditions. The result is the set of the last step, each node once.

#### Scenario: Restrict and traverse
- **WHEN** a client starts with type `Panel` where `functionType` starts with `DECK` and follows `Panel2Stiffener`
- **THEN** it receives the stiffeners of the deck panels and no others

#### Scenario: Several steps
- **WHEN** it adds the step `Stiffener2Section`
- **THEN** it receives each section used by those stiffeners once

#### Scenario: Incoming
- **WHEN** a client starts with a material and follows `Stiffener2Material` incoming
- **THEN** it receives the stiffeners of that material

#### Scenario: No steps
- **WHEN** only `start` is given
- **THEN** the matching start nodes are returned

### Requirement: Conditions
Conditions map a property name, `name` or `id` to a value, meaning equals, or to an object of the operators `eq`, `ne`, `in`, `contains`, `startsWith`, `gt`, `gte`, `lt`, `lte` and `exists`. All conditions SHALL hold. Text SHALL be compared ignoring case. A node without the property matches only `exists: false`.

#### Scenario: Range
- **WHEN** a condition is `{"gte": 10, "lt": 20}`
- **THEN** only nodes with a value from 10 up to, but not including, 20 match

#### Scenario: Missing value
- **WHEN** a node has no value for a property with the condition `{"ne": "x"}`
- **THEN** it does not match

#### Scenario: Part of a grouped value
- **WHEN** a condition names `MassProperties.MouldedDryWeight`
- **THEN** that part of the grouped value is compared

### Requirement: Default units
Numbers in conditions SHALL be in mm for lengths, mm² for areas, mm³ for volumes, kg for weights and degrees for angles, whatever unit the file uses. Other quantities SHALL be compared with the number in the file. Conditions SHALL NOT take a unit.

#### Scenario: File in metres
- **WHEN** a length is given as 0.012 m and the condition is `{"eq": 12}`
- **THEN** the node matches

#### Scenario: Weight in tonnes
- **WHEN** a weight is given as 1.5 t and the condition is `{"gt": 1000}`
- **THEN** the node matches

#### Scenario: Volume
- **WHEN** a volume is given as 2 m³ and the condition is `{"eq": 2000000000}`
- **THEN** the node matches

#### Scenario: Angle in radians
- **WHEN** an angle is given as 1.5707963267948966 rad and the condition is `{"eq": 90}`
- **THEN** the node matches

#### Scenario: Other quantity
- **WHEN** a density is given in kg/m³
- **THEN** the condition's number is compared with that number

### Requirement: Query result
`query` SHALL return ID, type and name of the result nodes, the number of all of them and whether more follow, 10 by default and at most 25, with `offset` and the optional model handle working as for `search_nodes`. On request each node SHALL come with one path of node IDs from a start node to it.

#### Scenario: Paging
- **WHEN** 60 nodes match and the client raises `offset` until nothing is truncated
- **THEN** it receives each node exactly once

#### Scenario: Path
- **WHEN** a client asks for paths in a query from panels to stiffeners
- **THEN** each stiffener comes with the ID of the panel which led to it

### Requirement: Invalid queries are errors
`query` SHALL fail with a message naming the fault for an unknown node type, link type, property name or operator, for a value which does not suit the operator, and for more than 5 steps. A name is unknown when the open model has no such type, link or property.

#### Scenario: Mistyped link
- **WHEN** a step names `Panel2Stifener`
- **THEN** the call fails, naming the link, and returns no nodes

#### Scenario: Valid query without matches
- **WHEN** all names are known and no node matches
- **THEN** the call succeeds with an empty list and total 0

### Requirement: Search uses the same conditions
The `properties` of `search_nodes` SHALL accept the same conditions with the same units and errors as `query`.

#### Scenario: Same answer
- **WHEN** a client gives the same type and conditions to `search_nodes` and as `start` of `query`
- **THEN** both return the same nodes
