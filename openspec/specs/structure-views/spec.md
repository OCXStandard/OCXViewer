# structure-views Specification

## Purpose

Shows the hull structure of a loaded OCX file: panels and their parts (plates, stiffeners, brackets, seams, pillars, edge reinforcements, holes), with their dimensions, materials and topology.

## Requirements

### Requirement: Structure list pages
The Panels, Plates, Stiffeners, Brackets and Pillars entries SHALL each list their elements with ID (as a link), GUID, name and function, plus material, cross-section or tightness. The Plates, Stiffeners, Brackets and Pillars lists SHALL contain the elements placed directly in the vessel. Parts inside panels are reached through their panel.

#### Scenario: List panels
- **WHEN** the user selects Hull Structure › Panels
- **THEN** every panel of the vessel is listed and its ID links to the panel page

#### Scenario: List pillars
- **WHEN** the user selects Hull Structure › Pillars
- **THEN** the pillars placed directly in the vessel are listed with ID, GUID, name, material, section and function, under the title "An overview on the #N pillars contained directly in the Vessel."

### Requirement: Panel page
A panel page SHALL show the panel's name, GUID, function, tightness and description. It SHALL have tabs listing the panel's plates, stiffeners, brackets, seams, pillars, edge reinforcements (Flanges) and holes. It SHALL link to the panel's topology and geometry page and to its custom properties.

#### Scenario: Parts of a panel
- **WHEN** the user opens a panel with 4 plates and 12 stiffeners
- **THEN** the Plates tab lists 4 plates and the Stiffeners tab lists 12 stiffeners, each with a link to its page

### Requirement: Panel topology and geometry page
The panel topology and geometry page SHALL list the panel's limits (index, type, ID, GUID, start and end point, with links). It SHALL show the panel's outer contour in a 3D view and link to its unbounded geometry: surface, surface collection or grid.

#### Scenario: Limits of a panel
- **WHEN** the user opens the topology and geometry page of a panel limited by two other panels
- **THEN** the Limits tab lists both limits with links to the limiting panels

#### Scenario: Boundary curve
- **WHEN** the user selects the Boundary Curve tab
- **THEN** the panel's outer contour is drawn in an interactive 3D view

### Requirement: Plate page
A plate page SHALL show the plate's identification, thickness, offset, material (as a link) and mass or physical properties. It SHALL also show renewal thickness and point on surface when the file's version defines them.

#### Scenario: Material link
- **WHEN** the user opens a plate whose material reference resolved
- **THEN** the material is shown as a link to its material page

### Requirement: Stiffener page
A stiffener page SHALL show identification, function, cross-section and material (as links), positioning (offsets, inclination, web and flange direction), links to its end cuts and mass properties. It SHALL also show renewal thicknesses, voluntary additions and orientation rule when the file's version defines them.

#### Scenario: Cross-section link
- **WHEN** the user clicks the cross-section of a stiffener
- **THEN** the bar section page of that section is shown

### Requirement: Bracket page
A bracket page SHALL have a "Dimensions & Material" tab and a "Sketch" tab. The first SHALL show thickness, material, offset, local axes, bracket parameters, support limits, catalogue bracket link and mass. The Sketch tab SHALL draw the bracket's contour with dimensions and its coordinate system in 2D, redrawn when the theme changes.

#### Scenario: Bracket sketch
- **WHEN** the user opens the Sketch tab of a bracket
- **THEN** a 2D drawing of the bracket contour with its dimensions is shown

#### Scenario: Catalogue bracket
- **WHEN** a 3.3.0 bracket references a catalogue bracket
- **THEN** the bracket page links to that catalogue bracket

### Requirement: Seam page
A seam page SHALL show the seam's identification and a link to its custom properties.

#### Scenario: Open a seam
- **WHEN** the user follows a seam link in a panel's Seams tab
- **THEN** the seam's identification is shown

### Requirement: Pillar page
A pillar page, titled "Pillar «id»", SHALL show identification (ID, name, GUID, function, description), raw material (material and cross-section as links, offsets), the trace line with its segments, positioning (inclination, flange and web direction), limits, holes and penetrations. Renewal thicknesses, voluntary additions and external geometry SHALL be shown only when the file's version defines them.

#### Scenario: Open a pillar
- **WHEN** the user follows a pillar link in a panel's Pillars tab
- **THEN** the pillar page shows its identification, material, cross-section and trace line

### Requirement: Edge reinforcement placeholder page
Edge reinforcements SHALL be reachable through links, but their page SHALL show only "Not implemented yet".

#### Scenario: Open an edge reinforcement
- **WHEN** the user follows an edge reinforcement link in a panel's Flanges tab
- **THEN** a page with the text "Not implemented yet" is shown

### Requirement: End cut page
An end cut page, titled "Endcut «id»", SHALL show ID, name, the description when given, and a link to the custom properties.

#### Scenario: Open an end cut
- **WHEN** the user follows an end cut link on a stiffener page
- **THEN** the page of that end cut is shown

### Requirement: End cut parameters
An end cut page SHALL show cut-back distance, web cut-back angle, web nose height, flange cut-back angle and flange nose height with units, and whether the end is sniped and the flange symmetric. A missing optional value SHALL NOT be marked as an error.

#### Scenario: All values given
- **WHEN** an end cut states all five values, `sniped="true"` and `symmetricFlange="true"`
- **THEN** the values are shown with units, and sniped and symmetric flange as yes

#### Scenario: Optional values missing
- **WHEN** an end cut states only cut-back distance and web cut-back angle
- **THEN** the other values are shown as not given, and sniped and symmetric flange as no, the schema default

#### Scenario: Mandatory value missing
- **WHEN** an end cut has no web cut-back angle
- **THEN** that field is marked as an error

### Requirement: End cut feature copes
An end cut page SHALL list every feature cope with cope radius, and cope length and height when given. Without a feature cope it SHALL state that there is none.

#### Scenario: Two copes
- **WHEN** an end cut of a 3.3.0 file has two feature copes
- **THEN** both are listed in the order of the file

#### Scenario: No cope
- **WHEN** an end cut has no feature cope
- **THEN** the page states that there is none
