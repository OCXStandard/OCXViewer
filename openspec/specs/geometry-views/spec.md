# geometry-views Specification

## Purpose

Shows the geometric definitions of a loaded OCX file (coordinate systems, reference planes, reference surfaces, surface collections and design views) and lets the user inspect them in an interactive 3D view.

## Requirements

### Requirement: Coordinate systems
The Coordinate Systems entry SHALL list all coordinate systems with ID (as a link), GUID and whether each is global. A coordinate system page SHALL show its origin and axes and SHALL have X, Y and Z grid tabs listing reference planes with ID, GUID, name, location and display flag. A "3D View" button SHALL open a 3D view of the coordinate system.

#### Scenario: Frame table
- **WHEN** the user opens a coordinate system and selects the X grid tab
- **THEN** the frame planes are listed with their locations

### Requirement: 3D view of a coordinate system
The coordinate system 3D view SHALL draw its reference planes as semi-transparent planes, coloured by direction. By default it SHALL draw only planes marked for display; a plane without a display flag counts as marked. The user SHALL be able to switch to drawing all planes.

#### Scenario: Show all planes
- **WHEN** the user switches the view-settings option from "Honour RefPlane@displayGrid attribute" to ignoring it
- **THEN** planes not marked for display are drawn as well

#### Scenario: Plane without display flag
- **WHEN** a reference plane has no `displayGrid` attribute
- **THEN** it is drawn in the default view

### Requirement: Reference surfaces
The Reference Surfaces entry SHALL list all reference surfaces and surface collections with ID (as a link), GUID, name and type. A surface page SHALL show its identification and type-specific parameters for NURBS (degrees, knots, control points), cylinder, cone, sphere, extruded surface and plane. Other surface types SHALL show "Not implemented yet".

#### Scenario: NURBS control points
- **WHEN** the user opens a NURBS surface
- **THEN** the page shows its degrees and knots, and a Control Points tab lists each point with row, column, X, Y, Z and weight

### Requirement: 3D view of surfaces
A surface page SHALL open a 3D view of the surface. A surface collection page SHALL list its surfaces and open a 3D view of all of them, each with a stable colour and a legend entry. NURBS, cylinder, cone, sphere, extruded and plane surfaces SHALL be rendered; a plane without a boundary SHALL be drawn as a finite rectangle.

#### Scenario: Collection in 3D
- **WHEN** the user opens the 3D view of a surface collection
- **THEN** every supported surface is drawn and the legend lists each one with its colour

#### Scenario: Same colour each time
- **WHEN** the same collection is opened twice
- **THEN** each surface gets the same colour both times

### Requirement: Collection view options
The surface collection 3D view SHALL offer the options Show Boundary (on by default) and Show Ship Grid (on by default). When a plane surface has a face boundary curve, it SHALL be drawn trimmed to that boundary.

#### Scenario: Hide the ship grid
- **WHEN** the user turns off Show Ship Grid
- **THEN** the ship grid is no longer drawn

### Requirement: 3D navigation
3D views SHALL support:
- rotating with left-drag (pitch limited to ±85°)
- panning with middle-drag or the arrow keys
- zooming with Ctrl+scroll, Ctrl+plus/minus or toolbar buttons
- setting the pivot with a middle double-click on geometry
- rotating 10° about X, Y or Z with R, P and Y (1° with Ctrl, opposite direction with Shift)
- a Fit View button

#### Scenario: Fit view
- **WHEN** the user presses Fit View
- **THEN** the whole scene fits in the view

#### Scenario: Fine rotation
- **WHEN** the user presses Ctrl+Shift+R
- **THEN** the scene rotates 1° about the X axis in the opposite direction

### Requirement: Standard view directions
3D views SHALL offer the views SB (default), Top, Fore, PS, Bot and Aft from a selector. The view navigator SHALL offer the face, edge and corner views and further view rotations, as described in the view-navigator capability.
While a 3D view has the keyboard focus, the numeric keypad keys SHALL select the same views as the selector: 1 Fore, 2 Top, 3 SB, 4 Aft, 5 Bot, 6 PS. The selector SHALL then show the chosen view. The digit keys of the main keyboard SHALL NOT select views.

#### Scenario: View from above
- **WHEN** the user clicks the TOP face of the navigator cube
- **THEN** the scene is shown from above

#### Scenario: View from the selector
- **WHEN** the user chooses Fore in the view selector
- **THEN** the scene is shown from forward

#### Scenario: View from the numeric keypad
- **WHEN** the 3D view has the keyboard focus and the user presses 1 on the numeric keypad
- **THEN** the scene is shown from forward, as when choosing Fore in the selector, and the selector shows Fore

#### Scenario: Bottom view from the numeric keypad
- **WHEN** the 3D view has the keyboard focus and the user presses 5 on the numeric keypad
- **THEN** the scene is shown from below and the selector shows Bot

#### Scenario: Main keyboard digits
- **WHEN** the 3D view has the keyboard focus and the user presses 1 on the main keyboard
- **THEN** the view does not change

### Requirement: 3D information display
A 3D view SHALL show the coordinate under the mouse cursor in metres. Clicking a surface in a collection view SHALL show an information panel about it, which hides itself after about 5 seconds. The legend and the skybox SHALL be switchable from the view's bottom bar. The view SHALL redraw in the colours of a new theme.

#### Scenario: Click a surface
- **WHEN** the user clicks a surface in a collection view
- **THEN** an information panel describes the surface and disappears after about 5 seconds

### Requirement: Design views
The Design Views entry SHALL list all design views with ID (as a link), name and description. A design view page SHALL show its identification, a link to the vessel and a design tree listing the referenced elements with type and name, with links.

#### Scenario: Design tree
- **WHEN** the user opens a design view
- **THEN** the design tree lists its elements and each element links to its page
