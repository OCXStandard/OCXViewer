# equipment-views Specification

## Purpose

Shows the equipment of a loaded OCX file: a list of all equipment elements and a detail page per equipment with its identification and external geometry reference.

## Requirements

### Requirement: Equipments list page
The Equipments entry SHALL list every equipment of the file's Equipments container, in document order, with ID (as a link), GUID, name and external geometry reference. The title SHALL state the number of equipments.

#### Scenario: List equipments
- **WHEN** a file with 3 equipments is loaded and the user selects Equipments in the tree
- **THEN** the page lists the 3 equipments with ID, GUID, name and external geometry reference, and the title gives the number 3

#### Scenario: Open an equipment
- **WHEN** the user clicks the ID of an equipment in the list
- **THEN** that equipment's detail page is shown, with the Equipments page as breadcrumb

### Requirement: File without equipment
When the file has no Equipments container, or the container holds no equipment, the Equipments page SHALL show an empty list with a title stating that the file contains no equipment.

#### Scenario: No Equipments container
- **WHEN** a file without an Equipments container is loaded and the user selects Equipments
- **THEN** the page shows an empty list and states that the file contains no equipment

### Requirement: Equipment page identification
An Equipment page, titled "Equipment «id»", SHALL show the equipment's ID, name, GUID and, when given, its description. The GUID SHALL be checked as on the other detail pages.

#### Scenario: Inspect an equipment
- **WHEN** the user opens an equipment with ID `EQ1`, name "Windlass" and a description
- **THEN** the page titled "Equipment EQ1" shows ID, name, GUID and description

#### Scenario: Equipment without name
- **WHEN** an equipment has no name attribute
- **THEN** the name field is empty and no error is shown

### Requirement: Equipment external geometry
When an equipment references external geometry, its page SHALL show an "External Geometry" section with the reference and the geometry format. When it has none, the section SHALL be omitted.

#### Scenario: External STEP geometry
- **WHEN** an equipment has an external geometry reference `windlass.stp` with format `.stp`
- **THEN** the External Geometry section shows `windlass.stp` and `.stp`

#### Scenario: No external geometry
- **WHEN** an equipment has no external geometry reference
- **THEN** the page has no External Geometry section

### Requirement: Equipment custom properties
When an equipment has custom properties, its page SHALL offer the custom properties button that opens the list of its custom properties.

#### Scenario: Equipment with custom properties
- **WHEN** the user presses the custom properties button on an equipment page
- **THEN** a filterable table of the equipment's custom properties is shown
