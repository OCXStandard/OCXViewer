# arrangement-views Specification

## Purpose

Shows the arrangement of a loaded OCX file: its compartments and physical spaces, with their properties, cargo, bounding faces, cells and cross flows.

## Requirements

### Requirement: Compartment list
The Arrangements › Compartments entry SHALL list the vessel's compartments and physical spaces with ID (as a link), name, kind, purpose, cargo, volume and bounding elements. When the vessel has no arrangement, the page SHALL say "The vessel has no arrangement".

#### Scenario: File without arrangement
- **WHEN** a file without an arrangement is loaded and the user selects Compartments
- **THEN** the page says "The vessel has no arrangement"

### Requirement: Compartment and physical space pages
The page of a compartment or physical space SHALL show identification, properties (volume, centre of gravity, filling height, air pipe and relief valve data), its bulk, liquid or unit cargo, and its external geometry. A user-defined purpose and the bulk cargo density SHALL be shown only when the file's version defines them.

#### Scenario: Liquid cargo
- **WHEN** the user opens a tank compartment with liquid cargo
- **THEN** the page shows the cargo's properties

### Requirement: Compartment faces
A compartment page SHALL list its faces with their geometry, boundary curves, and links to the bounding surface or grid.

#### Scenario: Face bounded by a surface
- **WHEN** a compartment face is defined by a reference surface
- **THEN** the face row links to that surface's page

### Requirement: Cells and cross flows
A physical space page SHALL list its cells, each with links to its bounding parts, and its cross flows with links to the connected spaces.

#### Scenario: Cross flow
- **WHEN** a physical space has a cross flow to another space
- **THEN** the Cross Flows table links to the other space
