# vessel-data-views Specification

## Purpose

Shows the descriptive data of a loaded OCX file: file and header information, the vessel's base data, tolerances, the units it defines, custom properties, and the application log.

## Requirements

### Requirement: Header page
The Header page SHALL show the file name and size, the declared OCX namespace, and the header's time stamp, author, organisation, originating system, application version and documentation. It SHALL offer a button that opens the folder containing the file in the system file manager.

#### Scenario: Inspect the header
- **WHEN** the user selects Base Data › Header
- **THEN** the page shows the file name, the file size, the namespace and the header attributes of the file

#### Scenario: Open the containing folder
- **WHEN** the user presses the open-folder button
- **THEN** the system file manager opens the folder of the loaded file

### Requirement: Classification Society page
The Classification Society page SHALL show the classification society, the class notations for hull and machinery, the ice class, the service area and the service factor.

#### Scenario: Inspect classification data
- **WHEN** the user selects Base Data › Classification Society
- **THEN** the classification data of the vessel is shown

### Requirement: Principal Particulars page
The Principal Particulars page SHALL show the vessel's main lengths and positions, breadths and depths, draughts, speeds, block coefficient and deck heights. Minimum ballast draught SHALL be shown only for versions that define it.

#### Scenario: Inspect principal particulars
- **WHEN** the user selects Base Data › Principal Particulars
- **THEN** the main dimensions are shown with their units

### Requirement: Builder Information and Vessel Data pages
The Builder Information page SHALL show yard, designer, owner and year of build. The Vessel Data page SHALL show ship name, IMO number, call sign, flag state, port of registry, ship type, and tonnage and deadweight data.

#### Scenario: Inspect vessel data
- **WHEN** the user selects Base Data › Vessel Data
- **THEN** the ship's identification and registration data is shown

### Requirement: Tolerances page
The Tolerances page SHALL show the file's angle tolerance and distance tolerance.

#### Scenario: Inspect tolerances
- **WHEN** the user selects Geometry › Tolerances
- **THEN** the angle and distance tolerances are shown with their units

### Requirement: Units page
The Units page SHALL list the units defined in the file with ID, names and symbols. Selecting a unit SHALL show its ID, all names with their language (with a country flag where one is known), symbols, root units and dimension.

#### Scenario: Inspect a unit
- **WHEN** the user selects Units › Units and clicks a unit
- **THEN** the detail panel shows that unit's names per language, symbols, root units and dimension

### Requirement: Dimensions page
The Dimensions page SHALL list the unit dimensions defined in the file with their ID and whether they are dimensionless, and SHALL show details of the selected dimension.

#### Scenario: Inspect a dimension
- **WHEN** the user selects Units › Dimensions and clicks a dimension
- **THEN** its details are shown

### Requirement: Custom properties
Elements with custom properties SHALL show a "Custom Properties" label with a table button (tooltip "View Custom Properties") that opens a page listing them with ID, name, value and unit. The unit SHALL be shown by its first symbol, else its English name, else its ID. A unit reference that could not be resolved SHALL be shown as "unresolved Unit" with its ID.

#### Scenario: Custom properties of a panel
- **WHEN** the user presses the custom properties button on a panel page
- **THEN** a filterable table of the panel's custom properties is shown

### Requirement: Log page
The Log page (Internal › Log Page) SHALL show the application's log messages of level INFO and above, from application start on. Rows SHALL carry an icon and colour by level (info, warning, error), and the tooltip SHALL give level, message and exception text. The page SHALL keep about the last 500 messages.

#### Scenario: Warnings from loading
- **WHEN** a file with unresolvable references was loaded
- **THEN** the Log page lists a warning row for each unresolved reference

#### Scenario: Debug messages
- **WHEN** a DEBUG message is logged
- **THEN** it does not appear on the Log page
