# Spec Delta

## MODIFIED Requirements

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
- Internal: Log Page

#### Scenario: Hull Structure entries
- **WHEN** the user expands Hull Structure
- **THEN** it lists Panels, Plates, Stiffeners, Brackets and Pillars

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

### Requirement: Filter list pages
List pages with many elements (panels, plates, stiffeners, brackets, pillars, equipments, custom properties, surfaces of a collection) SHALL offer a search field that filters the rows by name or ID, ignoring case.

#### Scenario: Filter panels
- **WHEN** the user types "DECK" in the Panels search field
- **THEN** only panels whose name or ID contains "deck" in any case are listed

#### Scenario: Filter equipments
- **WHEN** the user types "winch" in the Equipments search field
- **THEN** only equipments whose name or ID contains "winch" in any case are listed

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
