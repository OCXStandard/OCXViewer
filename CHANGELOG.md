# Changelog

All notable changes to OCX Viewer are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Linux delivery: `OCXViewer-<version>-linux-x86_64.tar.gz` with a native launcher and its own Java runtime. `install-desktop-entry.sh` adds OCX Viewer with its icon to the application menu of the current user.

### Fixed

- The window icon is sharp in docks and window switchers on Linux.

## [0.7.2] - 2027-01-01

### Added

- Plate page: a *Sketch* tab draws the outer contour of the plate, projected into the plane fitted to it (least squares), seen from fore, starboard or top, with the two ship axes of the view and the position under the mouse. Mass properties and raw material moved to the tab *Dimension*. The plate is filled and casts a shadow like a bracket.
- Plate page: the tabs *CutBy* and *Penetration* list the holes on the plate and the penetrations through it, the holes of the *CutBy* table link to a page of their catalogue shape, the check box *Draw Holes* cuts the holes out of the plate, *Draw Penetrations* draws the outlines of the slots. Both are searched when first needed. A plate of a panel with several plates gets the panel holes which lie at least partly on it (new dependency: JTS).
- *OCX Source*: the file/eye icon button in the line *OCX Source* of the stiffener page shows the loaded file as text at the stiffener, with line numbers, simple syntax colouring and copying of rows. Files of any size can be scrolled, only the visible part is read. Loading records where each element is in the file.
- *Penetrations*: the stiffener and pillar pages list them in a table, and each one has its own page with identification, connected objects, a sketch tab (profile, plates, slot and collar plates with dimensions, and the view name) and the slot parameters. Sides of the slot behind a collar plate are dashed, and warnings say what is missing or does not fit.
- *Edge Reinforcement* page with identification, material, cross section, positioning, mass, custom properties and the landing geometry (edge curve, hole contour, grid or trace line, with links). Until now it said "Not implemented yet".
- List page *Edge Reinforcements* under *Hull Structure* with every edge reinforcement of the panels and brackets.
- The stiffener and pillar pages show their connection configurations in the section *Connection Configuration*: one row per configuration with position, type and links to brackets, web stiffener and other connected parts.
- Page *Endcuts* below a stiffener, opened by *Endcut Sketch And Dimension*: a schematic side view and flange view of both end cuts with dimensions, and their values side by side with warnings for implausible ones. The web and flange cut-back angles are measured between the cut line and the trace line (90° = square cut). All lengths are shown in mm and all angles in degrees, whatever unit the file uses. The length is interrupted by a zig-zag break line. The preference *Cross section at breaks* replaces it by a break whose cut face shows the cross section (a shaft break for round bars and tubes, else a 30° cut), with a note whether the flange points towards the observer.

### Changed

- The colours of the bar section sketch are defined in `light.css` and `dark.css` (`#barSection-text`, `-dimension`, `-cosys`, `-contour`, `-hatchArea`, `-hatchStripe`, `-hatchEdge`); the profile on a penetration page uses the same contour and hatching. They look as before.
- Dimensions on all sketches (bar sections, hole shapes, brackets, end cuts) follow the same rules: texts read from below or from the right, a text too long for its distance stands outside with the arrows pointing inwards, small radii and angles are dimensioned from outside, and texts stay within the drawing.
- Bracket page: the tab *Dimensions* (before *Dimensions & Material*) shows the bracket parameters in two columns, with warnings for opening angles above 120° and for geometry problems.
- Bracket sketch: thin black outline; free edge radii below 10 mm or above 10000 mm are drawn straight; noses and cope are dimensioned; the view is from fore, starboard or top, depending on the bracket plane.

### Fixed

- Smoother window resizing: the window size is stored on exit only, 3D views and sketches no longer log while resizing, and the end cut and bar section sketches are drawn once per layout pass.
- The bracket sketch uses the theme colours as soon as the page opens.
- The bracket page opens even if the outer contour of the bracket cannot be rendered.
- The bracket sketch is drawn as soon as the page opens, instead of staying empty.
- Opening a file reports an error if the application was built without the XML namespaces, instead of showing an empty model.
- A class notation without service factor no longer logs an error.
- The *Header* page opens for files without a `Header` element or with required header attributes missing, and says what is missing.

### Removed

- The links *Endcut 1* and *Endcut 2* of the stiffener page and the page of a single end cut.

### Known issues

- A penetration sketch shows no slot for slots of type `Direct`, for `Open` asymmetric slots without a connection length and for `Open` symmetric slots with one; the page says so.

### Under the hood

- New dependency JTS Topology Suite (`jts-core` 1.20.0) for the holes on a plate.
- Every class of the data model records where its XML element is in the file.
- The actions are listed in `ActionDispatcher.ACTIONS` instead of being searched for at runtime; a new action must be added there.

## [0.7.1] - 2026-12-26

### Added

- Claude started in the viewer shows example questions about the model, instead of the programming example in the input box.
- MCP tool `open_page`: an AI assistant can show the page of an element, e.g. of one stiffener, or a page of the navigation tree.

### Changed

- Claude is shown in a pane below the data pages instead of on a page of its own. The divider between both can be moved.
- Elements named by Claude are links in the terminal (`ocx:<id>`), a click opens their page.
- One button starts and stops Claude (green *Start Claude*, red *Stop Claude*). Stopping Claude hides the pane.

### Fixed

- The exit confirmation and the *File › Open* dialog belong to the main window, so they no longer open on another monitor.
- Earlier answers of Claude can be reached with the mouse wheel and the scroll bar of the terminal; the wheel no longer
  browses the prompt history.
- The terminal no longer logs "Unhandled Control Sequence" warnings for sequences Claude sends and the terminal does not support.

- *Vessel Data* page: the *Tonnage* field showed the deadweight.
- *Claude* page: the MCP tool `query` can be used without asking for permission, and new project folders describe it in `CLAUDE.md`.
- Units without a symbol caused an error on pages showing them; their English name or ID is now shown.
- Points and coordinates with a unit without a name caused an error; the unit's symbol or ID is now shown.

## [0.7.0] - 2026-12-25

### Added

- The end cut page shows identification, custom properties, the cut-back values, snipe and symmetric flange, and every feature cope; until now it said "Not implemented yet".
- User defined bar sections show their section properties, parameter count and custom properties, and a sketch of the outer and inner shape.
- Bar section pages show name, type code, short ID, manufacture and custom properties, and the thickness of rectangular tubes. In small windows the page scrolls instead of shrinking the sketch.
- The Classification Society page shows the ship identification and the name of the newbuilding society, and shows every society of the schema (as read-only fields instead of selection boxes).
- The Principal Particulars page shows number of decks above, freeboard type, bilge keel and deadweight less than; a missing AP position is no longer marked as an error.
- *Claude* page (*Internal* group of the navigation tree) running Claude Code in a terminal inside the viewer, connected to the MCP server. *Start Claude* starts the server, prepares the project folder `OCXViewer-Claude` and shows whether Claude is connected. Requires an installed Claude Code (`claude` on the `PATH`); what Claude reads from the model is sent to Anthropic. Folder and program location can be set in *View › Preferences…*.
- Exiting while Claude or the MCP server is running asks for confirmation (with *Never ask again*). Claude is closed with `/exit`, or killed after 10 seconds, and no Claude process is left behind.
- MCP server for AI assistants, started (once a file is open) and stopped from the new *MCP* menu, which shows the URL and glows while the server runs. It listens on the local machine only (first free port from 8765 to 9000) and gives read-only access to the open model as a graph: the tools `list_models`, `search_nodes` and `get_neighbors`, the resource `graph://metamodel` and the resource template `graph://nodes/{id}`. Results are limited per call and can be read page by page. Every request is logged.
- MCP tool `query`: restricts nodes by JSON conditions and traverses from them along links, e.g. from deck panels to the sections of their stiffeners. `search_nodes` takes the same conditions; numbers are in mm, mm², mm³, kg and degrees.
- `tools/mcp-export/export.py` writes the whole graph of the open model to a JSON file through the MCP server.

### Changed

- Custom properties are shown like a normal attribute, a label with the table button beside it, instead of a section of their own.
- Going back to a parent page, the current page slides out to the left and uncovers the parent.
- Opening files is faster.

### Fixed

- Every table and page referring to a material shows its name, linked to the material page. Before, the Material columns showed the material ID or an internal object name.
- The Log page stayed empty in the packaged application (the fat jar and the Windows delivery), because the registration of its log appender was lost while packaging.

### Under the hood

- New dependencies: the MCP Java SDK 2.2.1 and Jetty 12.1.16 for the MCP server, JediTermFX 1.1.0 for the terminal of the *Claude* page.
- The jar with dependencies is built with the Maven Shade plugin instead of the Assembly plugin.

## [0.6.1] - 2026-12-22

### Added

- View navigator in every 3D view: a navigator cube with labelled faces (FORE/AFT, PS/SB, TOP/BOT), chamfered edges and corners. Clicking any of its 26 facets turns the view to that side; a double-click also fits the selected element, or all geometry, into the view.
- View action ring around the navigator cube: buttons to turn the view by 45° left, right, up and down, roll it clockwise and counter-clockwise, return to a home view and flip to the opposite side. Holding a button for half a second turns the view continuously.
- *View › Preferences…* dialog for the navigator corner (top right or bottom right), the cube size and animated view changes. The settings are remembered and apply to open 3D views at once.
- Numeric keypad shortcuts for the standard views while a 3D view has the focus: 1 Fore, 2 Top, 3 SB, 4 Aft, 5 Bot, 6 PS.
- Help text for the 3D views, the view navigator and the keyboard shortcuts.

### Changed

- The old orientation cube is replaced by the view navigator. Its edge bars are gone; edge views are reached through the chamfer facets. The navigator follows the light and dark theme.
- Text fields showing data from the OCX file are read-only. Editable fields, such as search filters and preferences, have a lighter background and a stronger border, and selected text is highlighted more clearly.
- The application uses the bundled IBM Plex fonts (Plex Sans for text, Plex Serif for headings) on all platforms.

### Fixed

- Lengths in inch and foot were converted with slightly wrong factors (25.41 mm and 304.9 mm instead of 25.4 mm and 304.8 mm).
- Units with the prefix mega (`M`) were not recognised and were shown unscaled, and the binary prefixes gibi to yobi had wrong factors.
- Units with a power, such as mm² or m³, were scaled as if the power were 1.
- `CircumArc3D` arcs spanning more than 180° were drawn incorrectly.
- `CircumCircle3D` circles whose defining points lie opposite each other, and very small `Circle3D` circles, could not be drawn.
- NURBS surfaces with an invalid V knot vector, or with a knot vector of the wrong length, were not reported with a clear message.
- Files that declare the OCX namespace as default namespace (without prefix) on their root element were not recognised.
- The *Classification Society* page failed to open unless the *Principal Particulars* page had been opened before.
- Pages showing missing data (e.g. *Tolerances*, *Plate*, *Stiffener*, *Surface*, *Material Catalogue*, *Principal Particulars*) no longer add empty placeholder elements to the loaded model.
- *Stiffener* page: the End 2 end cut link opened the End 1 end cut, warnings overlapped the following row, and the positioning section depended on the wrong value.
- *Surface* page: the V curve form showed the U value, control points were numbered with the wrong row and column, and the warning for `Sweep` surfaces was not shown.
- *Hole Shape* page: the contour drawing started at a wrong point.
- *Bar Section* page: bulb flat sections were drawn with a wrong bulb shape.
- The 3D surface collection legend showed "null" for surfaces without name or ID.
- Navigating back (Alt+Left) after following a link needed two steps for one page.
- A schema or Schematron check opened before loading a file could leave the check pane in a state that came back after the file was loaded.

### Security

- Detecting the OCX version when opening a file now uses the hardened XML parser that does not resolve external entities.

### Under the hood

- The build information plugin is now `io.github.git-commit-id:git-commit-id-maven-plugin` 10.1.1; builds from git worktrees or from a source archive without `.git` work.
- Apache Commons CLI upgraded from 1.4 to 1.11.0, which removes one of the Maven warnings about non-modular jars.
- The Maven parent artifact is renamed `ocxviewer-parent`.
- The schema check and Schematron check dialogues are defined in FXML.
- New unit tests for the view navigator, the preferences, the check dialogues, curve tessellation and unit conversion.

[Unreleased]: https://github.com/OCXStandard/OCXViewer/compare/v0.7.2...HEAD
[0.7.2]: https://github.com/OCXStandard/OCXViewer/compare/v0.7.1...v0.7.2
[0.7.1]: https://github.com/OCXStandard/OCXViewer/compare/v0.7.0...v0.7.1
[0.7.0]: https://github.com/OCXStandard/OCXViewer/compare/v0.6.1...v0.7.0
[0.6.1]: https://github.com/OCXStandard/OCXViewer/compare/v0.6.0...v0.6.1
