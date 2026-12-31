# Proposal

## Why

The content of a loaded OCX model can only be explored by hand in the viewer. An MCP server inside the application lets AI assistants query the open model as a graph, without parsing the XML themselves.

## What Changes

- An embedded MCP server (Streamable HTTP, bound to 127.0.0.1) that the user starts and stops from an "MCP" menu in the menu bar, which also shows its status.
- The port is the first free one from 8765 to 9000, shown after start; a warning dialog appears if none is free.
- A subtle glow on that menu, visible in the menu bar, shows that the server is running.
- The open OCX model is published as a graph: nodes for entities, referenced catalogue items and data blocks; links for containment and references alike.
- Read-only access: a tool to list the open models, search and bounded traversal tools, a metamodel resource and a node resource template.
- Results are bounded per call and can be read page by page.
- A script that exports the whole graph to a JSON file through the server.
- Every MCP request is logged on Info level.
- Out of scope: any tool that changes the model (e.g. `connect_nodes` and a write-access switch).

## Capabilities

### New Capabilities
- `mcp-server`: starting, stopping and observing the embedded MCP server: menu bar entry, port selection, local-only access, logging.
- `mcp-model-graph`: how the open OCX model is exposed to MCP clients: graph mapping, identifiers, tools and resources.

### Modified Capabilities

None. The MCP menu belongs to `mcp-server`; existing requirements do not change.

## Impact

- New dependencies: `io.modelcontextprotocol.sdk:mcp:2.2.1`, `org.eclipse.jetty.ee10:jetty-ee10-servlet:12.1.16`, plus their transitive libraries.
- `ocx-viewer`: `pom.xml`, `module-info.java`, `main-view.fxml`, `MainController`, application shutdown, CSS, a new MCP package.
- Packaging: the fat jar and the jpackage module list must still work with the new libraries.
- The application opens a local network port while the server runs.
