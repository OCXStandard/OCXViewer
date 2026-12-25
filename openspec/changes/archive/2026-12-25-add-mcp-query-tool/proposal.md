# Proposal

## Why

`search_nodes` only tests for equal values and `get_neighbors` returns unfiltered links, so "the stiffeners of all deck panels" takes many calls in which the client carries node IDs along. Assistants need to restrict a set of nodes and then traverse from it in one call.

## What Changes

- New MCP tool `query`: a start set (node type and conditions) followed by traversal steps, each with its own conditions, given as JSON.
- Conditions with operators (equals, not equals, one of, contains, starts with, greater and less than, exists), also on parts of grouped values such as `MassProperties.MouldedDryWeight`.
- Quantities are compared in default units: length mm, area mm², volume mm³, weight kg, angle degrees. Clients cannot choose units.
- `search_nodes` uses the same conditions for `properties`, so both tools give the same answer. **BREAKING**: a number for a length, area, volume, weight or angle now means the default unit, not the unit of the file.
- Unknown node types, link types and property names are errors instead of empty results.

No query language text, aggregates, joins or database.

## Capabilities

### New Capabilities
- `mcp-query`: filtering and traversing the model graph with JSON conditions.

### Modified Capabilities
<!-- none: the specs of the MCP server are still in the unarchived change add-mcp-server, see Impact -->

## Impact

- Package `mcp`: `ModelGraph`, `ModelGraphBuilder`, `GraphMcpFeatures` and their tests; `docs/mcp-server.md`; `CHANGELOG.md`.
- No new dependency.
- Builds on the change `add-mcp-server`, which should be archived first. Its scenario "Tool list" names exactly three tools and has to name `query` as well; the tasks cover this.
- The server is not released yet, so the change to `search_nodes` affects no released client.
