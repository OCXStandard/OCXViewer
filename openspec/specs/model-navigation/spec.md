# model-navigation Specification

## Purpose

Lets the user move through a loaded OCX model: a navigation tree for the top-level content, detail pages for elements, links to drill down into referenced elements, breadcrumbs, back and forward navigation, and flags for invalid GUIDs.

## Requirements

### Requirement: Start screen before a file is loaded
Before the first file is loaded, the main area SHALL show an animated "OCX Viewer" logo and SHALL NOT show a navigation tree.

#### Scenario: Fresh start
- **WHEN** the application starts
- **THEN** the main area shows the animated logo and no navigation tree

### Requirement: Navigation tree layout
After a file is loaded, the navigation tree SHALL show these groups, in this order: Base Data, Geometry, Design Views (a single entry), Arrangements, Equipments (a single entry), Hull Structure, Catalogue, Units, Internal. Base Data, Hull Structure and Internal SHALL be expanded at first; the other groups collapsed.

#### Scenario: Groups after loading
- **WHEN** a file is loaded for the first time
- **THEN** the tree shows the nine top-level entries in the listed order, with Base Data, Hull Structure and Internal expanded

#### Scenario: Equipments entry
- **WHEN** a file of any supported version is loaded
- **THEN** the tree shows the Equipments entry with a switch icon between Arrangements and Hull Structure, also when the file contains no equipment

### Requirement: Navigation tree entries
Each group SHALL contain these entries:
- Base Data: Header, Classification Society, Principal Particulars, Builder Information, Vessel Data
- Geometry: Tolerances, Coordinate Systems, Reference Surfaces
- Arrangements: Compartments
- Hull Structure: Panels, Plates, Stiffeners, Brackets, Pillars
- Catalogue: Materials, Holes, Bar Sections, Bracket Catalogue (version-dependent)
- Units: Units, Dimensions
- Internal: Log Page, Claude

#### Scenario: Hull Structure entries
- **WHEN** the user expands Hull Structure
- **THEN** it lists Panels, Plates, Stiffeners, Brackets and Pillars

#### Scenario: Claude entry
- **WHEN** a file is loaded
- **THEN** the Internal group lists Claude directly after Log Page, and selecting it shows the Claude page

### Requirement: Select a page from the tree
Selecting a page entry SHALL show that page in the detail area, with a slide-in animation. Clicking a group SHALL only expand or collapse it. Top-level pages SHALL keep their state while the same file stays loaded.

#### Scenario: Select an entry
- **WHEN** the user selects Hull Structure › Panels
- **THEN** the detail area shows the list of panels

#### Scenario: Click a group
- **WHEN** the user clicks the Geometry group
- **THEN** the group expands or collapses and the detail area does not change

### Requirement: Page shown after loading
After each successful load, the system SHALL discard the detail pages of the previous file and select the Header entry. The tree SHALL be updated for the version of the new file.

#### Scenario: Second file
- **WHEN** a second file is loaded while a panel page of the first file is shown
- **THEN** the Header page of the second file is shown

### Requirement: Drill down through references
A reference to another element that has a detail page SHALL be shown as a link. Following the link SHALL open the referenced element's page. Element kinds with detail pages: panel, plate, stiffener, bracket, seam, pillar, edge reinforcement, material, bar section, catalogue bracket, surface, surface collection, reference plane, compartment, physical space, equipment and vessel.

#### Scenario: Follow a link
- **WHEN** on a panel page the user clicks a plate's ID in the Plates tab
- **THEN** that plate's detail page is shown

#### Scenario: Reference without a page
- **WHEN** a reference points to an element kind without a detail page
- **THEN** the reference is shown as plain text, not as a link

#### Scenario: Unresolved reference
- **WHEN** a reference could not be resolved while loading
- **THEN** the page shows a warning label in place of the link

#### Scenario: Reference to an equipment
- **WHEN** a reference resolves to an equipment
- **THEN** it is shown as a link that opens the Equipment page

### Requirement: Breadcrumbs
A drilled-down page SHALL show the path of the pages above it as breadcrumbs, with the current page as the title. Clicking a breadcrumb SHALL show that page and drop the pages after it from the path.

#### Scenario: Return via breadcrumb
- **WHEN** the user went Panels › panel P1 › plate PL1 › material M1 and clicks the "P1" breadcrumb
- **THEN** the panel P1 page is shown and its path ends at P1

### Requirement: Back navigation
Alt+Left and View › Back SHALL show the previous page of the current path. When the path has only one page, Back SHALL do nothing. Back SHALL NOT change the tree selection.

#### Scenario: Back after drill-down
- **WHEN** the user drilled down from a panel to a plate and presses Alt+Left
- **THEN** the panel page is shown again

#### Scenario: Back at a tree page
- **WHEN** a page selected from the tree is shown and the user presses Alt+Left
- **THEN** nothing changes

### Requirement: Forward navigation
Alt+Right and View › Forward SHALL show again the page most recently left with Back. The system SHALL remember up to 10 pages left with Back. Following a link to drill down or selecting a tree entry SHALL clear them. When no page is remembered, Forward SHALL do nothing.

#### Scenario: Forward after back
- **WHEN** the user drilled down from a panel to a plate, pressed Alt+Left, and presses Alt+Right
- **THEN** the plate page is shown again

#### Scenario: Forward after a new drill-down
- **WHEN** the user pressed Alt+Left and then followed another link
- **THEN** Alt+Right does nothing

### Requirement: Selecting a tree entry starts a new path
Selecting a tree entry SHALL replace the current path with that entry's page.

#### Scenario: Tree entry after drill-down
- **WHEN** the user drilled down to a plate and then selects Base Data › Header
- **THEN** the Header page is shown and Back does nothing

### Requirement: Filter list pages
List pages with many elements (panels, plates, stiffeners, brackets, pillars, equipments, custom properties, surfaces of a collection) SHALL offer a search field that filters the rows by name or ID, ignoring case.

#### Scenario: Filter panels
- **WHEN** the user types "DECK" in the Panels search field
- **THEN** only panels whose name or ID contains "deck" in any case are listed

#### Scenario: Filter equipments
- **WHEN** the user types "winch" in the Equipments search field
- **THEN** only equipments whose name or ID contains "winch" in any case are listed

### Requirement: Fall back to the log on page errors
If a page cannot be built, the system SHALL show the Log page instead, and the error SHALL be logged there.

#### Scenario: Page construction fails
- **WHEN** building a detail page throws an error
- **THEN** the Log page is shown with the error

### Requirement: Show quantities in the file's units
Detail pages SHALL show a quantity as its value followed by the unit symbol in brackets, for example `12.5 [mm]`. The tooltip SHALL give the unit's name. Values SHALL be shown in the unit given in the file, without conversion.

#### Scenario: Thickness of a plate
- **WHEN** a plate's thickness is 12.5 with a unit whose symbol is `mm`
- **THEN** the plate page shows `12.5 [mm]`

### Requirement: Mark missing mandatory values
When a value that the schema requires is missing, the detail page SHALL show "no value given" with a red background.

#### Scenario: Missing mandatory value
- **WHEN** a mandatory attribute shown on a page is absent from the file
- **THEN** its field reads "no value given" with a red background

### Requirement: Flag invalid GUIDs
Detail pages of panels, plates, stiffeners, brackets, pillars, seams, materials, bar sections, catalogue brackets, reference planes, surfaces, surface collections and equipments SHALL check the element's GUID. From OCX 3.2.0 on, a GUID SHALL be a UUID written as 8-4-4-4-12 hexadecimal digits. For earlier versions it SHALL be 1 to 40 characters without tabs or line breaks. An invalid GUID SHALL be shown in danger colour, with the problem as tooltip and as a warning box on the page.

#### Scenario: Non-UUID GUID in a 3.2.0 file
- **WHEN** a 3.2.0 plate has the GUID `PL-0815`
- **THEN** the plate page shows the GUID in danger colour and a warning that OCX 3.2.0 requires a UUID formatted as 8-4-4-4-12 hexadecimal digits

#### Scenario: Short GUID in a 3.1.0 file
- **WHEN** a 3.1.0 plate has the GUID `PL-0815`
- **THEN** the plate page shows no GUID warning

#### Scenario: Non-UUID GUID of an equipment
- **WHEN** a 3.3.0 equipment has the GUID `EQ-1`
- **THEN** the equipment page shows the GUID in danger colour and the UUID warning

### Requirement: Detail pages do not change the file
Detail pages SHALL NOT write to the OCX file. The application offers no save function.

#### Scenario: Typing into a field
- **WHEN** the user types into a field of a detail page and loads another file
- **THEN** the file on disk is unchanged
