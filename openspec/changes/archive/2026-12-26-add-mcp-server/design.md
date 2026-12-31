# Design

## Context

- The loaded model is a JAXB object tree (`WorkingContext.getOcx()`); references are `ReferenceBaseTImpl` objects filled by `OCXIOReferenceResolver`. There is no graph or query layer.
- A file is loaded on a background thread and announced with `OpenEvent` on the JavaFX thread.
- The main window has a `MenuBar` only.
- Only `EntityBaseT` subclasses (Vessel, Panel, Plate, Stiffener, ...) and some catalogue items carry a GUIDRef. ClassificationData and materials are not entities.
- Before OCX 3.2.0 a GUIDRef need not be a UUID (see `GuidHelper`).
- The application is compiled as a named module and delivered as a jar-with-dependencies run from the classpath.

## Goals / Non-Goals

**Goals:** a self-contained `mcp` package; a graph mapping that works for all OCX 3.x versions without one handler per type.

**Non-Goals:** write tools, several open models, authentication, a headless or STDIO mode, persisting the server state, publishing geometry.

## Decisions

**Embedded Jetty with the MCP Java SDK, Streamable HTTP.** No Spring. STDIO is not usable, as the client cannot spawn an already running GUI. Versions as given in the requirements (latest releases: SDK 2.2.1, Jetty 12.1.16). Alternative: the JDK `HttpServer`, which would mean writing the transport ourselves.

**Immutable graph snapshot.** At server start, which requires a loaded file, and after each further `OpenEvent`, a `ModelGraph` (nodes by ID, outgoing and incoming adjacency, handle) is built off the JavaFX thread and swapped in atomically. Request threads read only the snapshot, so no `Platform.runLater` is needed. Alternative: query JAXB objects per request, which is slow for incoming links and mixes threads.

**Generic reflective mapping.** Walk from the Vessel and the class catalogue over the JAXB fields (`@XmlElement`, `@XmlElementRef`, `@XmlAttribute`), with identity-based cycle protection. A small rule table holds the exceptions:
- value types (quantities, points, vectors, custom properties) become properties;
- geometry types are skipped;
- grouping wrappers without own data (e.g. `ReferenceSurfaces`) are collapsed into their parent;
- all material classes get the node type `Material`.

A `ReferenceBaseTImpl` becomes a link to `getReferenced()`. Alternative: hand-written mapping per type: clearer, but large and likely to miss new schema elements.

**Identifiers.** GUIDRef where present (also non-UUID values from old files, URL-encoded in resource URIs). Otherwise a name-based UUID from parent ID, element name and position. The XML id is not used, as it is only unique per file and export.

**Offset paging.** The graph is immutable and its order fixed, so an offset is enough; no cursors or server state.

**Export as an ordinary client.** `tools/mcp-export/export.py` (Python standard library only, like `tools/xsd-merge`) uses the public tools and resources, so it also tests them. Alternative: an export tool in the server, rejected as its result would flood an assistant's context.

**Port selection by binding.** Try to start the connector on each port from 8765 to 9000 and take the first that binds. Probing first would leave a race. Start and stop run off the JavaFX thread; the menu entry is disabled meanwhile.

**Origin and Host check** with the SDK's `DefaultServerTransportSecurityValidator`, because loopback binding alone does not stop DNS rebinding.

**Logging in one place.** A wrapper around all tool and resource handlers writes the Info entry with Log4j, so entries also appear on the log page. Protocol methods without a handler (initialize, list) and calls which never reach one are logged in a servlet filter. Handlers run on the request thread (`immediateExecution`), so each request gets one entry.

**Module path.** `module-info.java` requires `tools.jackson.databind` and `com.fasterxml.jackson.annotation`: the SDK jars are automatic modules, so without it `javafx:run` leaves databind on the classpath, where the server fails to start.

**UI.** An `MCP` menu in `main-view.fxml` with a status item and one start/stop item. The title is the menu's graphic (a `Label` with an icon), so it can be styled and a `DropShadow` glow animated on it. Alternative: a toolbar, rejected because it costs a line of height.

## Risks / Trade-offs

- [jar-with-dependencies overwrites duplicate `META-INF/services` files, which the SDK relies on] → test the packaged jar; switch to the shade plugin with service merging if needed.
- [SDK dependencies may not work on the module path] → verify compile and `javafx:run` first, before writing features.
- [The trimmed jpackage runtime may lack a JDK module] → check with `jdeps` and on a Windows build.
- [Any local process can read the model while the server runs] → accepted: off by default, loopback only, visible indicator, read-only.
- [The snapshot needs additional memory for large models] → it references JAXB objects instead of copying values; measure with a large interop file.
- [Generic mapping may expose unhelpful node or link types] → test the type lists against sample files and adjust the rule table.
