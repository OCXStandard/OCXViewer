# Tasks

## 1. Dependencies

- [x] 1.1 Add the MCP SDK and Jetty to `ocx-viewer/pom.xml` and `module-info.java`, with SLF4J output routed to Log4j; verify `mvn test` passes and a minimal server answers `initialize` both via `javafx:run` and from the jar-with-dependencies

## 2. Model graph

- [x] 2.1 Implement the node mapping and identifiers; verify with unit tests on a sample file: entities, materials and ClassificationData are nodes, values and geometry are not, IDs are identical after reloading, duplicate GUIDRefs are handled
- [x] 2.2 Implement containment and reference links; verify with tests for `Vessel2ClassificationData`, `Stiffener2Material`, unresolved references and collapsed wrappers
- [x] 2.3 Implement properties, metamodel, search and bounded traversal; verify with tests for type and property filters and the limits 10/25, depth 3 and 50 links
- [x] 2.4 Verify the mapping against sample files of OCX 3.0 to 3.3 (and the `interop` profile files), recording node and link types, build time and memory

## 3. Server

- [x] 3.1 Implement server start and stop with port selection on 127.0.0.1; verify with tests for a busy 8765, an exhausted range and port release after stop
- [x] 3.2 Add the Origin/Host filter; verify with a test that a foreign `Origin` or `Host` is rejected and local requests pass
- [x] 3.3 Register the three tools, the metamodel resource and the node template, and swap the snapshot on file open; verify with an SDK client test covering each, a stale handle and no open model
- [x] 3.4 Add Info logging of start, stop and requests; verify with a test capturing log entries

## 4. User interface

- [x] 4.1 Add the MCP menu with status item, start/stop item and glowing title, styled in `light.css` and `dark.css`; verify by hand in both themes
- [x] 4.2 Show the warning dialog on start failure and stop the server on exit (window close and Ctrl+Q); verify by hand with a blocked port range and that the port is free after exit
- [x] 4.3 Document the MCP server (start, URL, client configuration, tools) in `README.md`, the help text and `CHANGELOG.md`; verify a real MCP client connects following the README

## 6. Full extraction

- [x] 6.1 Add `offset` paging and totals to `search_nodes` and `get_neighbors`; verify with tests that successive pages return every match and link exactly once
- [x] 6.2 Add `tools/mcp-export/export.py` and document it in `README.md` and `CHANGELOG.md`; verify its nodes and links equal those of the graph for a sample and a large model
- [x] 6.3 Allow starting the server only after a file was loaded; verify with a test and in the running application

## 5. Integration

- [ ] 5.1 Run `mvn package` and check the Windows app image starts the server (needs a Windows machine)
