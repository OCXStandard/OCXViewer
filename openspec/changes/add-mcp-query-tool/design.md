# Design

## Context

`ModelGraph` is an immutable snapshot with nodes and adjacency lists. Properties are a map; a quantity is `{value, unit}` with the unit's symbol, grouped values are nested maps, custom properties have keys `custom.<name>`. `search_nodes` compares values as text or number and ignores units.

The viewer's `UnitHelper.getScaleFactor` yields mm, mm² and mm³ for lengths, areas and volumes and handles neither weight nor angles. It applies to any power, also to densities (m⁻³) and moments of inertia (m⁴).

## Goals / Non-Goals

**Goals:** one matcher for both tools; no new dependency; the published node content stays as it is.

**Non-Goals:** aggregates, joins, `or` and nested conditions, sorting, geometry, client-chosen units, a text query language.

## Decisions

**JSON conditions and steps, not a query language.** The need is filtering and traversal only. Alternatives: SQL over an embedded database (dependency, and it has to be secured), Cypher or Gremlin (heavy, or hard to restrict).

**A new tool instead of more arguments on the old ones.** A traversal needs a start set, which neither `search_nodes` nor `get_neighbors` takes.

**Convert when the graph is built.** Only then are the UnitsML root units at hand; the node content keeps just the symbol. The graph keeps the numbers in the default unit beside the published properties, keyed by the identity of the quantity entry. Alternative: parse symbols at query time, which breaks on spellings the file is free to choose.

**Reuse `UnitHelper` for lengths, add weight and angle in the `mcp` package.** A single root unit `meter`, `inch`, `foot` or `yard` with power 1, 2 or 3 is converted by `UnitHelper.getScaleFactor` to mm, mm² or mm³; `gram` with prefix and `metric_ton` are converted to kg; `radian` is converted to degrees and `arc_degree` is taken as it is. Everything else stays unchanged, so `getScaleFactor` is not called for other powers. `UnitHelper` itself is left alone, the viewer relies on its current results.

**Numbers are compared with a relative tolerance of 1e-9**, as conversion produces values such as 12.000000000000002.

**Property lookup:** the exact key first (custom names may contain dots), then the key split at dots into grouped values.

**Errors are checked against the open model** before anything is evaluated: types and link types against those present, property names against the nodes of the type, for a step against the nodes the link type leads to. A valid OCX name which this file does not use is therefore an error too; the message says "not in the open model".

**One path per result node**, the first one found, so that the result stays bounded.

## Risks / Trade-offs

- [`search_nodes` answers change for quantities] → the server is unreleased; state the units in both tool descriptions and in the documentation.
- [Clients read values in file units from `graph://nodes/{id}` but filter in default units] → the tool descriptions say so; converting the published values is not part of this change.
- [A file with an unresolved or unusual unit is compared unconverted] → log it once per unit when the graph is built.
